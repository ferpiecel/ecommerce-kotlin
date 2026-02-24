# Reimplementación del Contexto de Catálogo

## Resumen

Reimplementación completa del bounded context `catalog` siguiendo estrictamente Hexagonal Architecture + DDD + Event-Driven Architecture.

## User Stories Implementadas

| US | Prioridad | Descripción |
|----|-----------|-------------|
| US1 | P1 (MVP) | Gestión básica de productos (CRUD + ciclo de vida DRAFT→ACTIVE→INACTIVE→DELETED) |
| US2 | P1 (MVP) | Inventario con reservas y optimistic locking |
| US3 | P1 (MVP) | Búsqueda básica de productos con filtros |
| US4 | P2 | Gestión de categorías jerárquicas (árbol N niveles) |
| US5 | P2 | Asignación de productos a categorías |
| US6 | P2 | Búsqueda avanzada con Full-Text Search y ranking por relevancia |
| US7 | P3 | Gestión de imágenes de producto con orden de visualización |
| US8 | P3 | Productos destacados (featured) |
| US9 | P3 | Filtros avanzados y ordenamiento multi-criterio |

## Arquitectura

```
catalog/
  domain/
    model/          # Product, Category, ProductImage, SKU, Slug, StockQuantity, ImageUrl, ProductStatus
    repository/     # ProductRepository, CategoryRepository, ProductImageRepository (ports)
    service/        # CategoryTreeService (ciclo de detección)
    specification/  # ProductSpecifications (pattern)
    model/events/   # 13+ domain events
  application/
    command/        # Commands con validaciones Jakarta
    command/builders/ # DSL builders para creación declarativa
    dto/            # ProductDTO, CategoryDTO, SearchCriteria
    usecase/        # 20+ use cases @Service
  infrastructure/
    persistence/    # R2dbcProductRepository, R2dbcCategoryRepository, R2dbcProductImageRepository
    persistence/dsl/ # ProductQueryBuilder (SQL dinámico)
    storage/        # StorageService, MinioStorageService
    web/            # ProductController, CategoryController
```

## Características Técnicas

### Optimistic Locking
Columna `version` en tabla `products`. `R2dbcProductRepository.save()` verifica `WHERE version = :oldVersion` y lanza `OptimisticLockConflictException` si 0 filas fueron actualizadas.

`ReserveStockUseCase` reintenta automáticamente hasta 3 veces ante conflictos concurrentes.

### Full-Text Search
Columna `search_vector tsvector` con pesos: nombre (A) > descripción (B) > SKU (C). Índice GIN para búsqueda eficiente. Soporta `sortBy=relevance` con `ts_rank()`.

### Event Publishing
`EventPublisher` interface en shared kernel. `R2dbcEventPublisher` adapter persiste en `events.domain_events`. Use cases publican eventos al modificar aggregates.

### Specification Pattern
`Specification<T>` base con combinadores `and`/`or`/`not`. Implementaciones: `ActiveProductSpecification`, `MinPriceSpecification`, `MaxPriceSpecification`, `InStockSpecification`, `FeaturedProductSpecification`.

### Categorías Jerárquicas
Funciones PostgreSQL `get_category_path()` y `get_category_descendants()` implementadas en V15. Detección de ciclos en `CategoryTreeService`.

## API Endpoints

### Productos
| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/products` | Listar con paginación |
| POST | `/api/products` | Crear producto |
| GET | `/api/products/{id}` | Obtener por ID |
| PUT | `/api/products/{id}` | Actualizar |
| DELETE | `/api/products/{id}` | Soft delete (→DELETED) |
| POST | `/api/products/{id}/activate` | Activar |
| POST | `/api/products/{id}/deactivate` | Desactivar |
| POST | `/api/products/{id}/stock/reserve` | Reservar stock |
| POST | `/api/products/{id}/stock/release` | Liberar stock |
| GET | `/api/products/search` | Buscar con filtros |
| GET | `/api/products/featured` | Productos destacados |
| PUT | `/api/products/{id}/category` | Asignar categoría |
| POST | `/api/products/{id}/images` | Agregar imagen |
| GET | `/api/products/{id}/images` | Listar imágenes |
| DELETE | `/api/products/{id}/images/{imageId}` | Eliminar imagen |

### Categorías
| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/categories` | Listar todas |
| POST | `/api/categories` | Crear |
| GET | `/api/categories/{id}` | Obtener por ID |
| PUT | `/api/categories/{id}` | Actualizar |
| DELETE | `/api/categories/{id}` | Eliminar (solo si vacía) |
| GET | `/api/categories/{id}/path` | Ruta raíz→hoja |
| GET | `/api/categories/{id}/descendants` | Descendientes recursivos |
| GET | `/api/categories/{id}/children` | Hijos directos |
| GET | `/api/categories/{id}/products` | Productos en categoría |

## Tests

### Cobertura por Capa
- **Domain**: 90%+ — Tests de aggregates, value objects, eventos, specification pattern
- **Application**: 80%+ — Tests unitarios con MockK para cada use case
- **Infrastructure**: 70%+ — Tests de integración con Testcontainers PostgreSQL 17

### Archivos de Test
```
src/test/kotlin/com/shopnow/catalog/
  domain/model/          # ProductTest, CategoryTest, ProductImageTest, SKUTest, SlugTest...
  domain/specification/  # ProductSpecificationsTest
  application/usecase/   # 13 archivos de test por use case
  infrastructure/
    IntegrationTestBase.kt  # Base abstract con Testcontainers
    persistence/            # R2dbcProductRepositoryTest, R2dbcCategoryRepositoryTest, R2dbcProductImageRepositoryTest
    web/                    # ProductControllerTest, CategoryControllerTest
```

## Migraciones DB

| Migración | Descripción |
|-----------|-------------|
| V13 | Evolucionar schema: status, version, price_amount/currency, índices |
| V14 | Full-text search: search_vector column, GIN index, trigger auto-update |
| V15 | Funciones PostgreSQL: get_category_path(), get_category_descendants() |
| V16 | Constraints adicionales: unique slugs, check constraints |
| V17 | Tabla product_images con display_order |

## Command Builder DSL

```kotlin
// Creación declarativa de commands (Principio VIII - Declarative Code)
val command = createProduct {
    sku = "LAPTOP-001"
    name = "Laptop Gaming Dell G15"
    price = 1299.99
    initialStock = 50
    categoryId = electronicsId
}

val reserveCommand = reserveStock {
    productId = laptopId
    quantity = 5
}
```
