# Data Model: Reimplementación del Contexto de Catálogo

**Feature**: 001-catalog-reimpl
**Date**: 2025-12-19
**Status**: Design Complete

## Overview

Este documento define el modelo de datos completo del contexto de Catálogo, incluyendo aggregates, entities, value objects, y su mapping a la base de datos PostgreSQL en el schema `catalog.*`.

---

## Domain Layer

### Aggregates

#### 1. Product (Aggregate Root)

**Responsabilidad**: Gestionar el ciclo de vida completo de un producto, incluyendo precios, inventario, estado y asociaciones.

**Properties**:

| Property | Type | Description | Constraints |
|----------|------|-------------|-------------|
| `id` | `UUID` | Identificador único del producto | Primary key, auto-generated |
| `sku` | `SKU` (Value Object) | Código único del producto | Unique, 8-20 caracteres alfanuméricos |
| `name` | `String` | Nombre del producto | Non-null, max 255 chars |
| `description` | `String` | Descripción del producto | Non-null, max 2000 chars |
| `price` | `Money` (Value Object) | Precio con moneda | Non-null, amount > 0 |
| `stock` | `Int` | Stock disponible | >= 0 |
| `status` | `ProductStatus` (Enum) | Estado del producto | DRAFT, ACTIVE, INACTIVE, DELETED |
| `categoryId` | `UUID` | Categoría asignada | Non-null, referencia lógica (no FK) |
| `slug` | `String` | URL-friendly identifier | Unique, auto-generated from name |
| `featured` | `Boolean` | Producto destacado | Default false |
| `createdAt` | `Instant` | Fecha de creación | Auto-generated |
| `updatedAt` | `Instant` | Última actualización | Auto-updated |
| `version` | `Long` | Optimistic locking | Auto-incremented |

**Behavior Methods**:

```kotlin
class Product private constructor(...) : AggregateRoot<UUID>(id) {
    companion object {
        fun create(sku: String, name: String, description: String, price: Money,
                   initialStock: Int, categoryId: UUID, slug: String): Product
    }

    // Pricing
    fun changePrice(newPrice: Money)

    // Inventory
    fun reserveStock(quantity: Int)
    fun releaseStock(quantity: Int)
    fun adjustStock(newStock: Int)

    // Lifecycle
    fun activate()
    fun deactivate()
    fun markAsDeleted()

    // Features
    fun markAsFeatured()
    fun unmarkAsFeatured()

    // Getters (read-only access)
    fun getName(): String
    fun getPrice(): Money
    fun getStock(): Int
    fun getStatus(): ProductStatus
    fun getVersion(): Long
}
```

**Domain Events**:
- `ProductCreatedEvent(productId, sku, name, price)`
- `ProductPriceChangedEvent(productId, oldPrice, newPrice)`
- `StockReservedEvent(productId, quantity, reservationId)`
- `StockReleasedEvent(productId, quantity, reservationId)`
- `ProductActivatedEvent(productId, activatedAt)`
- `ProductDeactivatedEvent(productId, deactivatedAt)`
- `ProductOutOfStockEvent(productId, occurredAt)`
- `ProductStockLowEvent(productId, currentStock, threshold)`

**Business Rules**:
1. SKU must be unique across all products
2. Price amount must be > 0
3. Stock cannot go negative
4. Only DRAFT products can be activated
5. Only ACTIVE products can be deactivated
6. Cannot reserve more stock than available
7. Can only change price if not DELETED

---

#### 2. Category (Aggregate Root)

**Responsabilidad**: Organizar productos en jerarquía de árbol, gestionar navegación y prevenir ciclos.

**Properties**:

| Property | Type | Description | Constraints |
|----------|------|-------------|-------------|
| `id` | `UUID` | Identificador único de categoría | Primary key, auto-generated |
| `name` | `String` | Nombre de la categoría | Non-null, max 255 chars |
| `description` | `String` | Descripción de la categoría | Nullable, max 1000 chars |
| `parentId` | `UUID?` | Categoría padre (null si es raíz) | Nullable, self-reference |
| `depth` | `Int` | Nivel en la jerarquía | >= 0, auto-calculated |
| `slug` | `String` | URL-friendly identifier | Unique, auto-generated |
| `createdAt` | `Instant` | Fecha de creación | Auto-generated |
| `updatedAt` | `Instant` | Última actualización | Auto-updated |

**Behavior Methods**:

```kotlin
class Category private constructor(...) : AggregateRoot<UUID>(id) {
    companion object {
        fun create(name: String, description: String?, parentId: UUID?, depth: Int, slug: String): Category
    }

    // Hierarchy
    fun updateParent(newParentId: UUID?, newDepth: Int)
    fun updateInformation(newName: String, newDescription: String?)

    // Validation
    fun validateNoCycle(proposedParentId: UUID, allCategories: List<Category>): Boolean

    // Getters
    fun getName(): String
    fun getParentId(): UUID?
    fun getDepth(): Int
}
```

**Domain Events**:
- `CategoryCreatedEvent(categoryId, name, parentId, depth)`
- `CategoryUpdatedEvent(categoryId, oldName, newName)`
- `CategoryParentChangedEvent(categoryId, oldParentId, newParentId)`

**Business Rules**:
1. Slug must be unique across all categories
2. parentId must reference existing category (or be null)
3. Cannot create cycles in hierarchy (A → B → C → A)
4. Cannot delete category with assigned products
5. Cannot delete category with subcategories
6. Depth is auto-calculated based on parent's depth + 1

---

### Entities

#### 3. ProductImage (Entity)

**Responsabilidad**: Gestionar imágenes asociadas a un producto con ordenamiento.

**Properties**:

| Property | Type | Description | Constraints |
|----------|------|-------------|-------------|
| `id` | `UUID` | Identificador único de la imagen | Primary key, auto-generated |
| `productId` | `UUID` | Producto propietario | Non-null, owner reference |
| `imageUrl` | `ImageUrl` (Value Object) | URL de la imagen | Non-null, valid URL |
| `displayOrder` | `Int` | Orden de visualización | >= 1, lower = first |
| `createdAt` | `Instant` | Fecha de creación | Auto-generated |

**Behavior Methods**:

```kotlin
class ProductImage private constructor(...) {
    companion object {
        fun create(productId: UUID, imageUrl: ImageUrl, displayOrder: Int): ProductImage
    }

    fun changeDisplayOrder(newOrder: Int)

    // Getters
    fun getImageUrl(): ImageUrl
    fun getDisplayOrder(): Int
}
```

**Business Rules**:
1. imageUrl must be valid and accessible
2. imageUrl must point to image resource (JPEG, PNG, WebP, GIF)
3. displayOrder must be unique per product (auto-adjust on insert)
4. First image (displayOrder = 1) is the thumbnail

---

### Value Objects

#### 4. SKU (Value Object)

**Purpose**: Código único de producto con auto-validación.

```kotlin
data class SKU(val value: String) : ValueObject {
    init {
        require(value.matches(Regex("^[A-Z0-9]{8,20}$"))) {
            "SKU must be 8-20 alphanumeric characters"
        }
    }

    companion object {
        fun of(value: String) = SKU(value.uppercase())
    }
}
```

**Validation Rules**:
- Length: 8-20 characters
- Format: Alphanumeric (A-Z, 0-9)
- Case: Automatically converted to uppercase

---

#### 5. Slug (Value Object)

**Purpose**: Identificador URL-friendly auto-generado.

```kotlin
data class Slug(val value: String) : ValueObject {
    init {
        require(value.matches(Regex("^[a-z0-9-]+$"))) {
            "Slug must be lowercase alphanumeric with hyphens"
        }
        require(value.length <= 255) { "Slug max length 255" }
    }

    companion object {
        fun fromName(name: String): Slug {
            val slug = name.lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
            return Slug(slug)
        }
    }
}
```

**Generation Rules**:
- Convert name to lowercase
- Replace non-alphanumeric with hyphens
- Trim leading/trailing hyphens
- Max 255 characters

---

#### 6. ProductStatus (Enum)

**Purpose**: Estados válidos del producto con transiciones permitidas.

```kotlin
enum class ProductStatus {
    DRAFT,      // Creado pero no visible
    ACTIVE,     // Visible y disponible para compra
    INACTIVE,   // Temporalmente oculto
    DELETED;    // Soft delete (no físico)

    fun canTransitionTo(newStatus: ProductStatus): Boolean {
        return when (this) {
            DRAFT -> newStatus in setOf(ACTIVE, DELETED)
            ACTIVE -> newStatus in setOf(INACTIVE, DELETED)
            INACTIVE -> newStatus in setOf(ACTIVE, DELETED)
            DELETED -> false // Cannot transition from DELETED
        }
    }
}
```

**Valid Transitions**:
- DRAFT → ACTIVE (activate)
- DRAFT → DELETED (delete without activating)
- ACTIVE → INACTIVE (deactivate)
- ACTIVE → DELETED (delete active product)
- INACTIVE → ACTIVE (re-activate)
- INACTIVE → DELETED (delete inactive product)
- DELETED → (none - final state)

---

#### 7. StockQuantity (Value Object)

**Purpose**: Cantidad de inventario con validaciones.

```kotlin
data class StockQuantity(val value: Int) : ValueObject {
    init {
        require(value >= 0) { "Stock quantity cannot be negative" }
    }

    companion object {
        val ZERO = StockQuantity(0)
        const val LOW_STOCK_THRESHOLD = 10

        fun of(value: Int) = StockQuantity(value)
    }

    fun isZero() = value == 0
    fun isLow() = value in 1..LOW_STOCK_THRESHOLD
    fun isAvailable(requested: Int) = value >= requested

    operator fun plus(quantity: Int) = StockQuantity(value + quantity)
    operator fun minus(quantity: Int) = StockQuantity(value - quantity)
}
```

---

#### 8. ImageUrl (Value Object)

**Purpose**: URL de imagen con validación.

```kotlin
data class ImageUrl(val value: String) : ValueObject {
    init {
        require(isValidUrl(value)) { "Invalid URL format" }
        require(isImageUrl(value)) { "URL must point to image resource" }
    }

    companion object {
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif")

        private fun isValidUrl(url: String): Boolean {
            return try {
                URL(url)
                url.startsWith("http://") || url.startsWith("https://")
            } catch (e: MalformedURLException) {
                false
            }
        }

        private fun isImageUrl(url: String): Boolean {
            val extension = url.substringAfterLast('.').lowercase()
            return extension in IMAGE_EXTENSIONS
        }
    }
}
```

---

### Money (Shared Kernel - Reused)

**Purpose**: Monto monetario con moneda (ya existe en shared kernel).

```kotlin
data class Money(
    val amount: BigDecimal,
    val currency: String
) : ValueObject {
    init {
        require(amount >= BigDecimal.ZERO) { "Amount must be non-negative" }
        require(currency.length == 3) { "Currency must be ISO 4217 code" }
    }

    companion object {
        fun of(amount: BigDecimal, currency: String) = Money(amount, currency)
        fun of(amount: Double, currency: String) = Money(BigDecimal.valueOf(amount), currency)
    }

    fun add(other: Money): Money {
        require(currency == other.currency) { "Cannot add different currencies" }
        return Money(amount + other.amount, currency)
    }

    fun subtract(other: Money): Money {
        require(currency == other.currency) { "Cannot subtract different currencies" }
        return Money(amount - other.amount, currency)
    }

    fun multiply(multiplier: Int): Money {
        return Money(amount * multiplier.toBigDecimal(), currency)
    }
}
```

---

## Infrastructure Layer (Database Mapping)

### Tables

#### catalog.products

```sql
CREATE TABLE catalog.products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sku VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    price_amount DECIMAL(19, 4) NOT NULL CHECK (price_amount > 0),
    price_currency CHAR(3) NOT NULL,
    stock INT NOT NULL DEFAULT 0 CHECK (stock >= 0),
    status VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT', 'ACTIVE', 'INACTIVE', 'DELETED')),
    category_id UUID NOT NULL,  -- Logical reference (NO FK cross-schema)
    slug VARCHAR(255) NOT NULL UNIQUE,
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    search_vector tsvector,  -- Full-text search (V14 migration)
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX products_category_idx ON catalog.products(category_id);
CREATE INDEX products_status_idx ON catalog.products(status);
CREATE INDEX products_featured_idx ON catalog.products(featured) WHERE featured = TRUE;
CREATE INDEX products_search_idx ON catalog.products USING GIN(search_vector);
```

---

#### catalog.categories

```sql
CREATE TABLE catalog.categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    parent_id UUID REFERENCES catalog.categories(id) ON DELETE RESTRICT,
    depth INT NOT NULL DEFAULT 0 CHECK (depth >= 0),
    slug VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX categories_parent_idx ON catalog.categories(parent_id);
CREATE INDEX categories_depth_idx ON catalog.categories(depth);
```

---

#### catalog.product_images

```sql
CREATE TABLE catalog.product_images (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL,  -- Logical reference (ownership)
    image_url VARCHAR(500) NOT NULL,
    display_order INT NOT NULL CHECK (display_order >= 1),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(product_id, display_order)
);

CREATE INDEX product_images_product_idx ON catalog.product_images(product_id);
```

---

#### catalog.inventory_movements (Audit Trail)

```sql
CREATE TABLE catalog.inventory_movements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL,
    movement_type VARCHAR(20) NOT NULL CHECK (movement_type IN ('RESERVE', 'RELEASE', 'ADJUST', 'INITIAL')),
    quantity INT NOT NULL,
    previous_stock INT NOT NULL,
    new_stock INT NOT NULL,
    reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX inventory_movements_product_idx ON catalog.inventory_movements(product_id);
CREATE INDEX inventory_movements_created_idx ON catalog.inventory_movements(created_at DESC);
```

---

## Relationships

### Entity Relationship Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                      CATALOG SCHEMA                             │
└─────────────────────────────────────────────────────────────────┘

categories (1) ────┐
    │              │
    │ self-ref     │
    │ (parent_id)  │
    │              │
    └──────────────┘
    │
    │ (logical reference, no FK)
    │
    ▼
products (N) ────── category_id
    │
    │ (logical ownership)
    │
    ▼
product_images (N) ── product_id
    │
    │ (audit trail)
    │
    ▼
inventory_movements (N) ── product_id
```

**Key Points**:
- `categories.parent_id` → `categories.id` (self-reference, FK allowed within same schema)
- `products.category_id` → `categories.id` (logical reference, NO FK - bounded context isolation)
- `product_images.product_id` → `products.id` (logical ownership, NO FK - aggregate boundary)
- `inventory_movements.product_id` → `products.id` (audit trail, NO FK)

**Why No Foreign Keys?**
1. **Bounded Context Isolation**: Products don't hard-depend on Categories (can exist independently)
2. **Aggregate Boundaries**: ProductImage is part of Product aggregate (loaded together)
3. **Flexibility**: Allows eventual microservice extraction
4. **Event-Driven**: Consistency maintained via domain events, not DB constraints

---

## Validation Rules Summary

| Entity | Property | Validation | Enforced By |
|--------|----------|------------|-------------|
| Product | sku | Unique, 8-20 alphanumeric | Domain (SKU VO) + DB unique index |
| Product | price.amount | > 0 | Domain (Money VO) + DB check constraint |
| Product | stock | >= 0 | Domain + DB check constraint |
| Product | status | Valid enum values | Domain (ProductStatus) + DB check constraint |
| Product | slug | Unique, URL-friendly | Domain (Slug VO) + DB unique index |
| Category | slug | Unique, URL-friendly | Domain (Slug VO) + DB unique index |
| Category | parent_id | No cycles | Domain (CategoryTreeService) + application logic |
| Category | parent_id | Exists if not null | DB foreign key |
| ProductImage | imageUrl | Valid URL, image format | Domain (ImageUrl VO) |
| ProductImage | displayOrder | >= 1, unique per product | Domain + DB unique constraint |

---

## Mapping Strategy

### Domain → Database (Persistence)

**Product Aggregate**:
```kotlin
fun Product.toRow(): Map<String, Any?> = mapOf(
    "id" to id,
    "sku" to sku.value,
    "name" to name,
    "description" to description,
    "price_amount" to price.amount,
    "price_currency" to price.currency,
    "stock" to stock,
    "status" to status.name,
    "category_id" to categoryId,
    "slug" to slug,
    "featured" to featured,
    "version" to version
)
```

**Database → Domain (Reconstruction)**:
```kotlin
fun Row.toProduct(): Product {
    val constructor = Product::class.java.getDeclaredConstructor(
        UUID::class.java, SKU::class.java, String::class.java,
        String::class.java, Money::class.java, Int::class.javaPrimitiveType,
        ProductStatus::class.java, UUID::class.java, String::class.java,
        Boolean::class.javaPrimitiveType, Long::class.javaPrimitiveType
    )
    constructor.isAccessible = true

    return constructor.newInstance(
        this.get("id", UUID::class.java),
        SKU(this.get("sku", String::class.java)!!),
        this.get("name", String::class.java),
        this.get("description", String::class.java),
        Money(
            this.get("price_amount", BigDecimal::class.java)!!,
            this.get("price_currency", String::class.java)!!
        ),
        this.get("stock", Integer::class.java)?.toInt(),
        ProductStatus.valueOf(this.get("status", String::class.java)!!),
        this.get("category_id", UUID::class.java),
        this.get("slug", String::class.java)!!,
        this.get("featured", java.lang.Boolean::class.java)?.booleanValue() ?: false,
        this.get("version", java.lang.Long::class.java)?.toLong() ?: 0L
    )
}
```

**Rationale for Reflection**: Preserva private constructors del domain layer (Domain Purity)

---

## Migrations

### Migration Sequence

1. **V1__create_all_schemas.sql** (✅ Existente)
   - Crea schema `catalog`

2. **V2__catalog__create_tables.sql** (✅ Existente, básico)
   - Crea `products` y `categories` (schema básico)

3. **V13__catalog__add_product_images_table.sql** (➕ NUEVO)
   - Crea `product_images` table
   - Index en `product_id`

4. **V14__catalog__add_fulltext_search.sql** (➕ NUEVO)
   - Agrega `search_vector` column a `products`
   - GIN index
   - Trigger para auto-update

5. **V15__catalog__add_category_tree_functions.sql** (➕ NUEVO)
   - Function `get_category_path()`
   - Function `get_descendant_categories()`
   - Function `validate_no_cycle()`

6. **V16__catalog__add_constraints.sql** (➕ NUEVO)
   - Unique constraints (sku, slug)
   - Check constraints (price > 0, stock >= 0)
   - Triggers para `updated_at`

---

## Performance Considerations

### Indexes

| Table | Index | Type | Purpose |
|-------|-------|------|---------|
| products | id | B-tree (PK) | Primary key lookups |
| products | sku | B-tree unique | SKU lookups |
| products | slug | B-tree unique | Slug lookups |
| products | category_id | B-tree | Filter by category |
| products | status | B-tree | Filter by status |
| products | featured | Partial B-tree | Featured products only |
| products | search_vector | GIN | Full-text search |
| categories | id | B-tree (PK) | Primary key lookups |
| categories | parent_id | B-tree | Tree traversal |
| categories | slug | B-tree unique | Slug lookups |
| product_images | product_id | B-tree | Load images for product |
| product_images | (product_id, display_order) | B-tree unique | Order enforcement |

### Query Optimization

1. **Full-text search**: GIN index + tsvector (O(log n))
2. **Category tree**: Recursive CTE (efficient for depth < 10)
3. **Pagination**: LIMIT + OFFSET with index on `created_at DESC`
4. **Joins avoided**: No joins across schemas (event-driven instead)

---

## Version History

**Version**: 1.0
**Last Updated**: 2025-12-19
**Status**: ✅ Design Complete - Ready for Implementation
