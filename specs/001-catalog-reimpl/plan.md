# Plan de Implementación: Reimplementación del Contexto de Catálogo

**Branch**: `001-catalog-reimpl` | **Fecha**: 2025-12-19 | **Spec**: [spec.md](./spec.md)
**Input**: Especificación de feature desde `/specs/001-catalog-reimpl/spec.md`

## Resumen

Reimplementar completamente el contexto de catálogo (Catalog Bounded Context) del sistema ShopNow siguiendo estrictamente los principios de Hexagonal Architecture + DDD + Reactive Programming establecidos en el constitution.md. El alcance incluye:

**Componentes principales:**
- **Aggregates**: Product (completo con eventos), Category (nuevo con tree structure)
- **Value Objects**: SKU, Slug, ProductStatus, StockQuantity, ImageUrl (nuevos)
- **Entities**: ProductImage (nueva)
- **Use Cases**: 12+ casos de uso cubriendo CRUD, búsqueda (básica + full-text), inventario, categorías
- **Infrastructure**: Endpoints REST reactivos, repositorios R2DBC con query DSL, migraciones Flyway
- **Events**: 12+ domain events para integración event-driven con Orders, Shopping, Notification contexts

**Enfoque técnico:**
- Priorizar **código declarativo** sobre imperativo (Principio VIII del constitution)
- Implementar **Specification Pattern** para reglas de dominio complejas
- Usar **Builder DSL** para construcción de commands/queries
- Implementar **Query DSL** para repositorios (reducir SQL strings)
- Full-text search con PostgreSQL GIN indexes
- Optimistic locking para concurrency control en operaciones de inventario

**Estrategia de migración:**
- Parallel implementation en paquete `catalog.v2/` durante desarrollo
- Feature flag para gradual cutover (10% → 50% → 100%)
- Mantener código legacy hasta verificación completa
- Cleanup y renombrado final a `catalog/`

## Contexto Técnico

**Lenguaje/Versión**: Kotlin 2.1.0 con Java 21
**Dependencias Principales**: Spring Boot 3.4.0, Spring WebFlux, Spring Data R2DBC, R2DBC PostgreSQL Driver, Flyway, Kotest, MockK
**Almacenamiento**: PostgreSQL 17 con schema `catalog.*` (aislado), Redis 7 para caching (opcional)
**Testing**: Kotest (domain + application), Testcontainers (infrastructure con PostgreSQL real)
**Plataforma Target**: JVM (backend server), arquitectura reactive end-to-end
**Tipo de Proyecto**: Modular monolith con bounded contexts, arquitectura hexagonal por contexto
**Objetivos de Performance**:
- Búsqueda básica < 1 segundo (percentil 95)
- Full-text search < 500ms (percentil 95)
- Reserva de stock < 100ms (percentil 95)
- Consultas con paginación < 200ms (percentil 95)
- Soporte para 10,000+ consultas concurrentes sin degradación > 10%

**Restricciones**:
- Zero dependencias de frameworks en domain layer (NON-NEGOTIABLE)
- Schema isolation estricto (no FKs a otros schemas)
- 100% reactive (no blocking I/O en request path)
- Event-driven communication para cross-context integration
- Priorizar patrones declarativos (Principio VIII)

**Escala/Alcance**:
- Soporte para 100,000+ productos sin degradación
- Jerarquía de categorías ilimitada (profundidad N)
- 1000+ reservas de stock concurrentes con consistencia garantizada
- 9 User Stories (3 P1, 3 P2, 3 P3)
- 71 Functional Requirements
- 26 Success Criteria medibles

## Constitution Check

*GATE: Debe pasar antes de Phase 0 research. Re-evaluar después de Phase 1 design.*

### ✅ I. Domain-Driven Design (DDD)

**Status**: ✅ **PASS** - Completamente alineado

**Evidencia:**
- **Aggregates identificados**: `Product`, `Category` (aggregate roots con identidad y ciclo de vida)
- **Value Objects**: `SKU`, `Slug`, `Money` (shared kernel), `ProductStatus`, `StockQuantity`, `ImageUrl`
- **Domain Events**: 12 eventos identificados (`ProductCreated`, `ProductPriceChanged`, `StockReserved`, `StockReleased`, `ProductActivated`, `ProductDeactivated`, `ProductOutOfStock`, `ProductStockLow`, `CategoryCreated`, `CategoryUpdated`, `ProductAssignedToCategory`, `ProductImageAdded`)
- **Domain Services**: `CategoryTreeService` para navegación de jerarquía (si necesario)
- **Ubiquitous Language**: Términos del dominio reflejados en código (Product, Category, SKU, Inventory, Stock, Featured)

**Requerimientos cumplidos**: FR-069 (Aggregates), FR-068 (Value Objects), FR-006, FR-014, FR-040, FR-044, FR-053 (Domain Events)

---

### ✅ II. Hexagonal Architecture (Ports & Adapters)

**Status**: ✅ **PASS** - Completamente alineado

**Evidencia:**
- **Domain layer**: `com.shopnow.catalog.domain/` - Solo lógica de negocio, zero frameworks
  - `model/` - Aggregates (Product, Category), Entities (ProductImage), Value Objects
  - `repository/` - Ports (interfaces): `ProductRepository`, `CategoryRepository`
  - `event/` - Domain events
- **Application layer**: `com.shopnow.catalog.application/` - Orchestración de use cases
  - `usecase/` - 12+ use cases
  - `command/` - Commands para write operations
  - `dto/` - DTOs para API responses
- **Infrastructure layer**: `com.shopnow.catalog.infrastructure/` - Adapters
  - `web/` - Input adapters (REST controllers con WebFlux)
  - `persistence/` - Output adapters (R2DBC repositories)

**Dependency flow**: Infrastructure → Application → Domain (correcto)

**Requerimientos cumplidos**: FR-059 (Hexagonal Architecture mandatory), FR-060 (Domain purity)

---

### ✅ III. Reactive-First Development

**Status**: ✅ **PASS** - Completamente alineado

**Evidencia:**
- Todos los controllers usan `suspend fun` o `Flow<T>` (Spring WebFlux)
- Todos los repositorios usan R2DBC:
  - `suspend fun findById()` para operaciones single-value
  - `Flow<Product> findAll()` para streaming
- Use cases orquestan operaciones reactivas con `suspend fun`
- JDBC solo en Flyway (migraciones, startup-time, acceptable)
- R2DBC para TODAS las operaciones en runtime

**Requerimientos cumplidos**: FR-061 (R2DBC reactive), FR-062 (WebFlux endpoints)

---

### ✅ IV. Domain Purity (NON-NEGOTIABLE)

**Status**: ✅ **PASS** - Zero violations

**Evidencia:**
- **Zero annotations** de Spring/R2DBC en domain layer
- **Private constructors** + **Factory methods** en aggregates:
  ```kotlin
  class Product private constructor(...) {
      companion object {
          fun create(...): Product
      }
  }
  ```
- **Behavior-rich models** (no anemic):
  - `product.reserveStock(quantity)` - NOT `product.setStock()`
  - `product.changePrice(newPrice)` - NOT `product.setPrice()`
  - `product.activate()` - NOT `product.setStatus(ACTIVE)`
  - `category.validateNoCycles()` - Lógica de negocio compleja
- Repository interfaces en domain, implementaciones en infrastructure

**Requerimientos cumplidos**: FR-060 (Domain purity), FR-070 (Factory methods), FR-071 (Behavior-rich models)

---

### ✅ V. Bounded Contexts & Schema Isolation

**Status**: ✅ **PASS** - Aislamiento estricto

**Evidencia:**
- **Schema dedicado**: `catalog.*` (products, categories, product_images, inventory_movements)
- **Zero FKs cross-schema**: `product.category_id` es UUID sin FK (solo referencia lógica)
- **Comunicación por eventos**:
  - Catalog → Orders: `StockReservedEvent`, `StockReleasedEvent`, `ProductOutOfStockEvent`
  - Catalog → Shopping: `ProductCreatedEvent`, `ProductPriceChanged` (para cache invalidation)
  - Catalog → Notification: `ProductOutOfStockEvent`, `ProductStockLowEvent`
- **Estructura independiente**: `catalog/domain/`, `catalog/application/`, `catalog/infrastructure/`
- **Migraciones prefijadas**: `V{N}__catalog__description.sql`

**Requerimientos cumplidos**: FR-064 (Schema catalog.*), FR-065 (No FKs cross-schema), FR-066 (Event-driven communication)

---

### ✅ VI. Event-Driven Communication

**Status**: ✅ **PASS** - 12 eventos identificados

**Evidencia:**
- **Eventos inmutables** en past tense:
  - Product: `ProductCreatedEvent`, `ProductPriceChangedEvent`, `StockReservedEvent`, `StockReleasedEvent`, `ProductActivatedEvent`, `ProductDeactivatedEvent`, `ProductOutOfStockEvent`, `ProductStockLowEvent`
  - Category: `CategoryCreatedEvent`, `CategoryUpdatedEvent`
  - Assignment: `ProductAssignedToCategoryEvent`
  - Images: `ProductImageAddedEvent`
- **Event metadata**: `eventId`, `occurredAt`, `aggregateId`, `aggregateType`, `eventType`
- **Aggregates registran eventos**: `registerEvent(event)` llamado en métodos de comportamiento
- **Persistencia en event store**: Schema `events.domain_events` (shared)
- **Procesamiento idempotente**: `events.event_processing_log` previene duplicados

**Requerimientos cumplidos**: FR-066 (Event-driven), SC-024, SC-025, SC-026 (Event persistence y latencia)

---

### ✅ VII. Test-Driven Development

**Status**: ✅ **PASS** - Tests en 3 layers

**Evidencia:**
- **Domain tests** (Kotest):
  - `ProductTest` - Behavior tests (reserveStock, changePrice, activate, etc.)
  - `CategoryTest` - Tree navigation, cycle detection
  - Value Object tests - SKU validation, Slug generation, Money operations
  - Property-based testing para validation rules
- **Application tests** (MockK):
  - Use case tests con repositories mockeados
  - Command validation tests
  - DTO mapping tests
- **Infrastructure tests** (Testcontainers):
  - R2DBC repository integration tests con PostgreSQL real
  - Controller integration tests con WebTestClient
  - Full-text search tests
  - Migration tests (Flyway)

**Coverage targets**: Domain > 90%, Application > 80%, Infrastructure > 70%

**Requerimientos cumplidos**: FR-067 (Tests en 3 layers), SC-017 (90% coverage en casos críticos)

---

### ✅ VIII. Declarative Over Imperative Code

**Status**: ✅ **PASS** - Prioridad en patrones declarativos

**Evidencia:**
- **Repository Query DSL** (Phase 1 design):
  ```kotlin
  // Declarative approach
  productRepository.findBy {
      category equalTo categoryId
      status equalTo ProductStatus.ACTIVE
      orderBy { createdAt.desc() }
      limit(20)
  }
  ```
- **Specification Pattern** para domain rules:
  ```kotlin
  val eligibleForDiscount = Active and MinPrice(100.bd) and InStock
  if (eligibleForDiscount.isSatisfiedBy(product)) { ... }
  ```
- **Builder DSL** para Commands:
  ```kotlin
  val command = createProduct {
      sku = "SKU-001"
      name = "Product Name"
      price { amount = 99.99; currency = "USD" }
      autoGenerateSlug()
  }
  ```
- **Fluent APIs** para workflows:
  ```kotlin
  product.create()
      .withSKU("SKU-001")
      .withPrice(Money.of(99.99, "USD"))
      .activate()
  ```

**Excepciones documentadas** (imperativo aceptable):
- SQL migrations (Flyway) - inherently imperative, well-understood
- Simple CRUD donde DSL no agrega valor real
- Performance-critical paths (si profiling lo justifica)

**Rationale**: Código más legible, type-safe, refactorable, testable

---

### Gate Decision

**RESULTADO**: ✅ **TODOS LOS GATES PASAN** - Proceder con Phase 0 Research

**Resumen:**
- ✅ 8/8 principios cumplidos
- ✅ Zero violations sin justificación
- ✅ Complexity Tracking vacío (no hay excepciones necesarias)
- ✅ Arquitectura completamente alineada con constitution
- ✅ Nuevo principio VIII (Declarative Code) adoptado y aplicado

**Next Steps:**
1. Proceder con Phase 0 (Research) para resolver detalles de implementación
2. Re-evaluar Constitution Check después de Phase 1 (Design)

## Estructura del Proyecto

### Documentación (esta feature)

```text
specs/001-catalog-reimpl/
├── spec.md              # Especificación de feature (✅ completa)
├── plan.md              # Este archivo (en progreso)
├── research.md          # Phase 0 output (próximo)
├── data-model.md        # Phase 1 output (próximo)
├── quickstart.md        # Phase 1 output (próximo)
├── contracts/           # Phase 1 output (próximo)
│   ├── product-api.yaml # OpenAPI spec para Product endpoints
│   └── category-api.yaml # OpenAPI spec para Category endpoints
├── checklists/          # Quality checklists
│   └── requirements.md  # Spec quality checklist (✅ completa)
└── tasks.md             # Phase 2 output (/speckit.tasks command - NO creado por /speckit.plan)
```

### Código Fuente (repository root)

**Estructura existente del proyecto:**

```text
src/main/kotlin/com/shopnow/
├── ShopNowApplication.kt                    # Main application
├── shared/
│   └── kernel/
│       └── domain/
│           ├── AggregateRoot.kt             # Base class para aggregates
│           ├── ValueObject.kt               # Marker interface
│           ├── DomainException.kt           # Base exception
│           └── valueobject/
│               ├── Money.kt                 # ✅ Reusar (shared kernel)
│               ├── Email.kt                 # ✅ Reusar
│               └── Address.kt               # ✅ Reusar
│
├── infrastructure/
│   ├── config/
│   │   ├── FlywayConfig.kt                  # ✅ Reusar
│   │   └── OpenApiConfig.kt                 # ✅ Reusar
│   └── web/
│       └── GlobalExceptionHandler.kt        # ✅ Reusar
│
├── catalog/                                  # 🔄 REIMPLEMENTAR (este feature)
│   ├── domain/
│   │   ├── model/
│   │   │   ├── Product.kt                   # 🔄 Mejorar (agregar métodos, eventos)
│   │   │   ├── Category.kt                  # ➕ NUEVO (tree structure)
│   │   │   ├── ProductImage.kt              # ➕ NUEVO (entity)
│   │   │   ├── ProductStatus.kt             # ➕ NUEVO (enum/value object)
│   │   │   ├── SKU.kt                       # ➕ NUEVO (value object)
│   │   │   ├── Slug.kt                      # ➕ NUEVO (value object)
│   │   │   ├── StockQuantity.kt             # ➕ NUEVO (value object)
│   │   │   ├── ImageUrl.kt                  # ➕ NUEVO (value object)
│   │   │   └── events/                      # ➕ NUEVO (domain events)
│   │   │       ├── ProductCreatedEvent.kt
│   │   │       ├── ProductPriceChangedEvent.kt
│   │   │       ├── StockReservedEvent.kt
│   │   │       ├── StockReleasedEvent.kt
│   │   │       ├── ProductActivatedEvent.kt
│   │   │       ├── ProductDeactivatedEvent.kt
│   │   │       ├── ProductOutOfStockEvent.kt
│   │   │       ├── ProductStockLowEvent.kt
│   │   │       ├── CategoryCreatedEvent.kt
│   │   │       ├── CategoryUpdatedEvent.kt
│   │   │       ├── ProductAssignedToCategoryEvent.kt
│   │   │       └── ProductImageAddedEvent.kt
│   │   ├── repository/
│   │   │   ├── ProductRepository.kt         # 🔄 Expandir (más query methods)
│   │   │   └── CategoryRepository.kt        # ➕ NUEVO
│   │   ├── specification/                   # ➕ NUEVO (Specification Pattern - Principio VIII)
│   │   │   ├── ProductSpecification.kt
│   │   │   ├── Active.kt
│   │   │   ├── MinPrice.kt
│   │   │   ├── InStock.kt
│   │   │   └── AndSpecification.kt
│   │   └── service/                         # ➕ NUEVO (si necesario)
│   │       └── CategoryTreeService.kt       # Domain service para tree operations
│   │
│   ├── application/
│   │   ├── usecase/
│   │   │   ├── CreateProductUseCase.kt      # ✅ Reusar (minor updates)
│   │   │   ├── GetProductByIdUseCase.kt     # ✅ Reusar
│   │   │   ├── GetAllProductsUseCase.kt     # ✅ Reusar
│   │   │   ├── UpdateProductUseCase.kt      # ➕ NUEVO
│   │   │   ├── ActivateProductUseCase.kt    # ➕ NUEVO
│   │   │   ├── DeactivateProductUseCase.kt  # ➕ NUEVO
│   │   │   ├── DeleteProductUseCase.kt      # ➕ NUEVO
│   │   │   ├── ReserveStockUseCase.kt       # ➕ NUEVO (crítico)
│   │   │   ├── ReleaseStockUseCase.kt       # ➕ NUEVO (crítico)
│   │   │   ├── SearchProductsUseCase.kt     # ➕ NUEVO
│   │   │   ├── GetFeaturedProductsUseCase.kt # ➕ NUEVO
│   │   │   ├── CreateCategoryUseCase.kt     # ➕ NUEVO
│   │   │   ├── GetCategoryByIdUseCase.kt    # ➕ NUEVO
│   │   │   ├── GetAllCategoriesUseCase.kt   # ➕ NUEVO
│   │   │   ├── GetCategoryPathUseCase.kt    # ➕ NUEVO
│   │   │   ├── GetDescendantCategoriesUseCase.kt # ➕ NUEVO
│   │   │   ├── AssignProductToCategoryUseCase.kt # ➕ NUEVO
│   │   │   ├── GetProductsByCategoryUseCase.kt # ➕ NUEVO
│   │   │   ├── AddProductImageUseCase.kt    # ➕ NUEVO
│   │   │   └── UpdateProductImageOrderUseCase.kt # ➕ NUEVO
│   │   ├── command/
│   │   │   ├── CreateProductCommand.kt      # ✅ Reusar
│   │   │   ├── UpdateProductCommand.kt      # ➕ NUEVO
│   │   │   ├── ReserveStockCommand.kt       # ➕ NUEVO
│   │   │   ├── ReleaseStockCommand.kt       # ➕ NUEVO
│   │   │   ├── CreateCategoryCommand.kt     # ➕ NUEVO
│   │   │   ├── AssignCategoryCommand.kt     # ➕ NUEVO
│   │   │   ├── AddProductImageCommand.kt    # ➕ NUEVO
│   │   │   └── builders/                    # ➕ NUEVO (Builder DSL - Principio VIII)
│   │   │       ├── ProductCommandBuilder.kt
│   │   │       └── CategoryCommandBuilder.kt
│   │   └── dto/
│   │       ├── ProductDTO.kt                # ✅ Reusar (minor updates)
│   │       ├── CategoryDTO.kt               # ➕ NUEVO
│   │       ├── ProductImageDTO.kt           # ➕ NUEVO
│   │       └── CategoryPathDTO.kt           # ➕ NUEVO
│   │
│   └── infrastructure/
│       ├── persistence/
│       │   ├── R2dbcProductRepository.kt    # 🔄 Reimplementar (Query DSL - Principio VIII)
│       │   ├── R2dbcCategoryRepository.kt   # ➕ NUEVO
│       │   ├── dsl/                         # ➕ NUEVO (Query DSL - Principio VIII)
│       │   │   ├── QueryDSL.kt
│       │   │   ├── ProductQueryBuilder.kt
│       │   │   └── CategoryQueryBuilder.kt
│       │   └── mapper/
│       │       ├── ProductRowMapper.kt      # Reflection para private constructors
│       │       └── CategoryRowMapper.kt
│       └── web/
│           ├── ProductController.kt         # 🔄 Expandir (más endpoints)
│           └── CategoryController.kt        # ➕ NUEVO
│
└── identity/                                # ✅ Existente (no tocar)
    └── ... (User, Role, Permission)

src/main/resources/
└── db/migration/
    ├── V1__create_all_schemas.sql           # ✅ Existente
    ├── V2__catalog__create_tables.sql       # ✅ Existente (básico)
    ├── V3__identity__create_tables.sql      # ✅ Existente
    ├── V4__events__create_event_store.sql   # ✅ Existente
    ├── V13__catalog__add_product_images_table.sql # ➕ NUEVO
    ├── V14__catalog__add_fulltext_search.sql # ➕ NUEVO
    ├── V15__catalog__add_category_tree_functions.sql # ➕ NUEVO
    └── V16__catalog__add_constraints.sql    # ➕ NUEVO

src/test/kotlin/com/shopnow/catalog/
├── domain/
│   ├── model/
│   │   ├── ProductTest.kt                   # 🔄 Expandir
│   │   ├── CategoryTest.kt                  # ➕ NUEVO
│   │   ├── SKUTest.kt                       # ➕ NUEVO
│   │   ├── SlugTest.kt                      # ➕ NUEVO
│   │   └── StockQuantityTest.kt             # ➕ NUEVO
│   └── specification/
│       └── ProductSpecificationTest.kt      # ➕ NUEVO
├── application/
│   └── usecase/
│       ├── CreateProductUseCaseTest.kt      # ✅ Reusar
│       ├── ReserveStockUseCaseTest.kt       # ➕ NUEVO
│       ├── ReleaseStockUseCaseTest.kt       # ➕ NUEVO
│       ├── CreateCategoryUseCaseTest.kt     # ➕ NUEVO
│       └── ...
└── infrastructure/
    ├── persistence/
    │   ├── R2dbcProductRepositoryTest.kt    # 🔄 Expandir (Testcontainers)
    │   └── R2dbcCategoryRepositoryTest.kt   # ➕ NUEVO (Testcontainers)
    └── web/
        ├── ProductControllerTest.kt         # 🔄 Expandir (WebTestClient)
        └── CategoryControllerTest.kt        # ➕ NUEVO (WebTestClient)
```

### Decisión de Estructura

**Estructura seleccionada**: Modular Monolith con Bounded Contexts

**Rationale:**
- El proyecto ShopNow sigue arquitectura de **modular monolith** con 10 bounded contexts
- Cada bounded context tiene su propia estructura hexagonal (domain/application/infrastructure)
- Schema isolation en PostgreSQL (un schema por contexto)
- Esta feature reimplementa **solo el contexto Catalog** sin afectar otros contextos
- Estructura permite evolución futura a microservices extrayendo bounded contexts independientes

**Directories reales capturados:**
- `src/main/kotlin/com/shopnow/catalog/` - Catalog bounded context
- `src/main/kotlin/com/shopnow/identity/` - Identity bounded context (existente, no tocar)
- `src/main/kotlin/com/shopnow/shared/kernel/` - Shared kernel (reusar value objects existentes)
- `src/main/resources/db/migration/` - Flyway migrations (agregar V13-V16 para catalog)
- `src/test/kotlin/com/shopnow/catalog/` - Tests en 3 layers

## Tracking de Complejidad

> **Se llena SOLO si Constitution Check tiene violations que deben justificarse**

**Status**: ✅ **VACÍO** - No hay violations

**Justificación**: Todos los 8 principios del constitution pasan sin excepciones. La arquitectura propuesta está completamente alineada con:
- DDD (aggregates, value objects, events bien definidos)
- Hexagonal Architecture (separación estricta de layers)
- Reactive-First (100% reactive stack)
- Domain Purity (zero framework dependencies en domain)
- Schema Isolation (catalog.* aislado)
- Event-Driven (12 domain events)
- TDD (tests en 3 layers)
- Declarative Code (DSL prioritized, imperative solo donde justificado)

No se requieren trade-offs de complejidad.

