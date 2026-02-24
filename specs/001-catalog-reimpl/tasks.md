# Tasks: Reimplementación del Contexto de Catálogo

**Input**: Design documents from `/specs/001-catalog-reimpl/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: Tests are REQUIRED per FR-067 (tests en 3 layers). TDD approach per quickstart.md.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

Project uses Hexagonal Architecture:
- **Domain**: `src/main/kotlin/com/shopnow/catalog/domain/`
- **Application**: `src/main/kotlin/com/shopnow/catalog/application/`
- **Infrastructure**: `src/main/kotlin/com/shopnow/catalog/infrastructure/`
- **Tests**: `src/test/kotlin/com/shopnow/catalog/`
- **Migrations**: `src/main/resources/db/migration/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and basic structure

- [X] T001 Crear estructura de paquetes para catalog context (domain/model, domain/repository, domain/specification, application/usecase, application/command, application/dto, infrastructure/persistence, infrastructure/web)
- [X] T002 [P] Configurar dependencias de Kotest y MockK en build.gradle.kts para testing
- [X] T003 [P] Configurar Testcontainers para PostgreSQL en build.gradle.kts

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

### Value Objects (Shared Kernel)

- [X] T004 [P] Verificar que Money value object existe en src/main/kotlin/com/shopnow/shared/kernel/domain/valueobject/Money.kt (reusable)

### Value Objects (Catalog-Specific)

- [X] T005 [P] Crear SKU value object en src/main/kotlin/com/shopnow/catalog/domain/model/SKU.kt
- [X] T006 [P] Crear Slug value object en src/main/kotlin/com/shopnow/catalog/domain/model/Slug.kt
- [X] T007 [P] Crear ProductStatus enum en src/main/kotlin/com/shopnow/catalog/domain/model/ProductStatus.kt
- [X] T008 [P] Crear StockQuantity value object en src/main/kotlin/com/shopnow/catalog/domain/model/StockQuantity.kt
- [X] T009 [P] Crear ImageUrl value object en src/main/kotlin/com/shopnow/catalog/domain/model/ImageUrl.kt

### Value Object Tests

- [X] T010 [P] Test para SKU value object en src/test/kotlin/com/shopnow/catalog/domain/model/SKUTest.kt
- [X] T011 [P] Test para Slug value object en src/test/kotlin/com/shopnow/catalog/domain/model/SlugTest.kt
- [X] T012 [P] Test para ProductStatus transitions en src/test/kotlin/com/shopnow/catalog/domain/model/ProductStatusTest.kt
- [X] T013 [P] Test para StockQuantity value object en src/test/kotlin/com/shopnow/catalog/domain/model/StockQuantityTest.kt
- [X] T014 [P] Test para ImageUrl value object en src/test/kotlin/com/shopnow/catalog/domain/model/ImageUrlTest.kt

### Domain Events Base

- [X] T015 [P] Verificar BaseDomainEvent existe en src/main/kotlin/com/shopnow/shared/kernel/domain/BaseDomainEvent.kt
- [X] T016 [P] Verificar AggregateRoot base class existe en src/main/kotlin/com/shopnow/shared/kernel/domain/AggregateRoot.kt

### Infrastructure Base

- [X] T017 [P] Crear Query DSL base interfaces en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/dsl/QueryDSL.kt
- [X] T018 [P] Crear Specification Pattern base en src/main/kotlin/com/shopnow/catalog/domain/specification/Specification.kt

### Database Migrations (Foundation)

- [X] T019 Crear migración V13__catalog__evolve_products_schema.sql en src/main/resources/db/migration/
- [X] T020 Crear migración V14__catalog__add_fulltext_search.sql en src/main/resources/db/migration/
- [X] T021 Crear migración V15__catalog__add_category_tree_functions.sql en src/main/resources/db/migration/
- [X] T022 Crear migración V16__catalog__add_constraints.sql en src/main/resources/db/migration/

**Checkpoint**: Foundation ready - user story implementation can now begin in parallel

---

## Phase 3: User Story 1 - Gestión Completa de Productos (Priority: P1) 🎯 MVP

**Goal**: Permitir crear, actualizar, consultar y eliminar productos con toda su información (SKU, nombre, descripción, precio, inventario, estado)

**Independent Test**: Crear un producto nuevo, verificar persistencia, actualizarlo, consultarlo por ID, y eliminarlo (soft delete). El producto debe tener SKU único, precio válido, estado DRAFT al crear, y transicionar a ACTIVE al activar.

### Tests for User Story 1 - Domain Layer

> **TDD: Write these tests FIRST, ensure they FAIL before implementation**

- [X] T023 [P] [US1] Test Product aggregate creation en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt
- [X] T024 [P] [US1] Test Product.changePrice() behavior en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt
- [X] T025 [P] [US1] Test Product.activate() and deactivate() en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt
- [X] T026 [P] [US1] Test Product.markAsDeleted() soft delete en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt
- [X] T027 [P] [US1] Test Product domain events (ProductCreated, ProductPriceChanged, etc.) en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt

### Implementation for User Story 1 - Domain Layer

- [X] T028 [P] [US1] Crear Product aggregate root en src/main/kotlin/com/shopnow/catalog/domain/model/Product.kt (con private constructor y factory method create())
- [X] T029 [P] [US1] Crear ProductRepository port (interface) en src/main/kotlin/com/shopnow/catalog/domain/repository/ProductRepository.kt
- [X] T030 [P] [US1] Crear ProductCreatedEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/ProductCreatedEvent.kt
- [X] T031 [P] [US1] Crear ProductPriceChangedEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/ProductPriceChangedEvent.kt
- [X] T032 [P] [US1] Crear ProductActivatedEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/ProductActivatedEvent.kt
- [X] T033 [P] [US1] Crear ProductDeactivatedEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/ProductDeactivatedEvent.kt

### Tests for User Story 1 - Application Layer

- [X] T034 [P] [US1] Test CreateProductUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/CreateProductUseCaseTest.kt (mock repository)
- [X] T035 [P] [US1] Test GetProductByIdUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/GetProductByIdUseCaseTest.kt
- [X] T036 [P] [US1] Test GetAllProductsUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/GetAllProductsUseCaseTest.kt
- [X] T037 [P] [US1] Test UpdateProductUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/UpdateProductUseCaseTest.kt
- [X] T038 [P] [US1] Test ActivateProductUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/ActivateProductUseCaseTest.kt
- [X] T039 [P] [US1] Test DeactivateProductUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/DeactivateProductUseCaseTest.kt
- [X] T040 [P] [US1] Test DeleteProductUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/DeleteProductUseCaseTest.kt

### Implementation for User Story 1 - Application Layer

- [X] T041 [P] [US1] Crear CreateProductCommand en src/main/kotlin/com/shopnow/catalog/application/command/CreateProductCommand.kt
- [X] T042 [P] [US1] Crear UpdateProductCommand en src/main/kotlin/com/shopnow/catalog/application/command/UpdateProductCommand.kt
- [X] T043 [P] [US1] Crear ProductDTO en src/main/kotlin/com/shopnow/catalog/application/dto/ProductDTO.kt
- [X] T044 [P] [US1] Crear extension function Product.toDTO() para mapping
- [X] T045 [US1] Implementar CreateProductUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/CreateProductUseCase.kt (depende T041, T028, T029)
- [X] T046 [P] [US1] Implementar GetProductByIdUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/GetProductByIdUseCase.kt
- [X] T047 [P] [US1] Implementar GetAllProductsUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/GetAllProductsUseCase.kt
- [X] T048 [US1] Implementar UpdateProductUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/UpdateProductUseCase.kt (depende T042)
- [X] T049 [P] [US1] Implementar ActivateProductUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/ActivateProductUseCase.kt
- [X] T050 [P] [US1] Implementar DeactivateProductUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/DeactivateProductUseCase.kt
- [X] T051 [P] [US1] Implementar DeleteProductUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/DeleteProductUseCase.kt

### Tests for User Story 1 - Infrastructure Layer

- [X] T052 [US1] Integration test R2dbcProductRepository con Testcontainers en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepositoryTest.kt
- [X] T053 [US1] Integration test ProductController con WebTestClient en src/test/kotlin/com/shopnow/catalog/infrastructure/web/ProductControllerTest.kt

### Implementation for User Story 1 - Infrastructure Layer

- [X] T054 [US1] Crear ProductRowMapper con reflection para reconstruir Product aggregate en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/mapper/ProductRowMapper.kt
- [X] T055 [US1] Implementar R2dbcProductRepository adapter en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepository.kt (save, findById, findAll, delete con R2DBC DatabaseClient)
- [X] T056 [US1] Implementar ProductController con endpoints REST reactivos en src/main/kotlin/com/shopnow/catalog/infrastructure/web/ProductController.kt (POST /api/products, GET /api/products/{id}, GET /api/products, PUT /api/products/{id}, DELETE /api/products/{id}, POST /api/products/{id}/activate, POST /api/products/{id}/deactivate)

**Checkpoint**: At this point, User Story 1 should be fully functional and testable independently

---

## Phase 4: User Story 2 - Gestión de Inventario con Reservas (Priority: P1)

**Goal**: Permitir reservar y liberar stock de productos de forma atómica para garantizar que no se vendan más unidades de las disponibles

**Independent Test**: Crear producto con stock 100, reservar 30 unidades (stock→70), intentar reservar 80 (debe fallar), liberar 30 (stock→100). Verificar eventos StockReserved y StockReleased.

### Tests for User Story 2 - Domain Layer

- [X] T057 [P] [US2] Test Product.reserveStock() behavior y validación en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt
- [X] T058 [P] [US2] Test Product.releaseStock() behavior en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt
- [X] T059 [P] [US2] Test Product genera ProductOutOfStockEvent cuando stock=0 en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt
- [X] T060 [P] [US2] Test Product genera ProductStockLowEvent cuando stock<threshold en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt
- [X] T061 [P] [US2] Test optimistic locking con version column en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt

### Implementation for User Story 2 - Domain Layer

- [X] T062 [P] [US2] Agregar métodos reserveStock() y releaseStock() al Product aggregate en src/main/kotlin/com/shopnow/catalog/domain/model/Product.kt
- [X] T063 [P] [US2] Agregar version property para optimistic locking en Product aggregate
- [X] T064 [P] [US2] Crear StockReservedEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/StockReservedEvent.kt
- [X] T065 [P] [US2] Crear StockReleasedEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/StockReleasedEvent.kt
- [X] T066 [P] [US2] Crear ProductOutOfStockEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/ProductOutOfStockEvent.kt
- [X] T067 [P] [US2] Crear ProductStockLowEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/ProductStockLowEvent.kt

### Tests for User Story 2 - Application Layer

- [X] T068 [P] [US2] Test ReserveStockUseCase con validación de stock insuficiente en src/test/kotlin/com/shopnow/catalog/application/usecase/ReserveStockUseCaseTest.kt
- [X] T069 [P] [US2] Test ReleaseStockUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/ReleaseStockUseCaseTest.kt
- [X] T070 [P] [US2] Test retry logic para optimistic lock conflicts en ReserveStockUseCase

### Implementation for User Story 2 - Application Layer

- [X] T071 [P] [US2] Crear ReserveStockCommand en src/main/kotlin/com/shopnow/catalog/application/command/ReserveStockCommand.kt
- [X] T072 [P] [US2] Crear ReleaseStockCommand en src/main/kotlin/com/shopnow/catalog/application/command/ReleaseStockCommand.kt
- [X] T073 [US2] Implementar ReserveStockUseCase con retry logic para optimistic locking en src/main/kotlin/com/shopnow/catalog/application/usecase/ReserveStockUseCase.kt
- [X] T074 [P] [US2] Implementar ReleaseStockUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/ReleaseStockUseCase.kt

### Tests for User Story 2 - Infrastructure Layer

- [X] T075 [US2] Integration test para reserva concurrente de stock con Testcontainers en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepositoryTest.kt
- [X] T076 [US2] Integration test para endpoints POST /api/products/{id}/stock/reserve y release en src/test/kotlin/com/shopnow/catalog/infrastructure/web/ProductControllerTest.kt

### Implementation for User Story 2 - Infrastructure Layer

- [X] T077 [US2] Actualizar R2dbcProductRepository.save() con optimistic locking (WHERE version = :oldVersion) en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepository.kt
- [X] T078 [US2] Agregar endpoints POST /api/products/{id}/stock/reserve y POST /api/products/{id}/stock/release en ProductController

**Checkpoint**: At this point, User Stories 1 AND 2 should both work independently

---

## Phase 5: User Story 3 - Búsqueda Básica de Productos (Priority: P1)

**Goal**: Permitir buscar productos por nombre, SKU o descripción, y filtrar por categoría y estado

**Independent Test**: Crear varios productos, buscar por palabra clave "laptop", filtrar por categoría específica, verificar paginación funciona correctamente.

### Tests for User Story 3 - Application Layer

- [X] T079 [P] [US3] Test SearchProductsUseCase con filtros de palabra clave en src/test/kotlin/com/shopnow/catalog/application/usecase/SearchProductsUseCaseTest.kt
- [X] T080 [P] [US3] Test SearchProductsUseCase con filtro de categoría en src/test/kotlin/com/shopnow/catalog/application/usecase/SearchProductsUseCaseTest.kt
- [X] T081 [P] [US3] Test SearchProductsUseCase con filtro de estado (solo ACTIVE para clientes) en src/test/kotlin/com/shopnow/catalog/application/usecase/SearchProductsUseCaseTest.kt
- [X] T082 [P] [US3] Test paginación en GetAllProductsUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/GetAllProductsUseCaseTest.kt

### Implementation for User Story 3 - Application Layer

- [X] T083 [P] [US3] Crear SearchCriteria DTO para encapsular filtros de búsqueda en src/main/kotlin/com/shopnow/catalog/application/dto/SearchCriteria.kt
- [X] T084 [US3] Implementar SearchProductsUseCase con soporte para keyword, categoryId, status en src/main/kotlin/com/shopnow/catalog/application/usecase/SearchProductsUseCase.kt

### Tests for User Story 3 - Infrastructure Layer

- [X] T085 [US3] Integration test para ProductRepository.search() con múltiples filtros en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepositoryTest.kt
- [X] T086 [US3] Integration test para GET /api/products/search endpoint en src/test/kotlin/com/shopnow/catalog/infrastructure/web/ProductControllerTest.kt

### Implementation for User Story 3 - Infrastructure Layer

- [X] T087 [US3] Implementar Query DSL ProductQueryBuilder para búsquedas declarativas con ORDER BY created_at DESC por defecto (FR-023) en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/dsl/ProductQueryBuilder.kt
- [X] T088 [US3] Agregar método search() a ProductRepository y R2dbcProductRepository usando Query DSL en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepository.kt
- [X] T089 [US3] Agregar endpoint GET /api/products/search con parámetros de query a ProductController

**Checkpoint**: At this point, User Stories 1, 2, AND 3 (all P1) should be complete and MVP is ready

---

## Phase 6: User Story 4 - Gestión de Categorías con Estructura Jerárquica (Priority: P2)

**Goal**: Permitir crear categorías organizadas en árbol (categorías padre e hijas) para estructurar lógicamente el catálogo

**Independent Test**: Crear categoría raíz "Electrónica", categorías hijas "Computadoras" y "Accesorios", categoría nieta "Laptops". Verificar navegación del árbol, path completo, y descendientes.

### Tests for User Story 4 - Domain Layer

- [X] T090 [P] [US4] Test Category aggregate creation en src/test/kotlin/com/shopnow/catalog/domain/model/CategoryTest.kt
- [X] T091 [P] [US4] Test Category.validateNoCycle() previene ciclos en jerarquía en src/test/kotlin/com/shopnow/catalog/domain/model/CategoryTest.kt
- [X] T092 [P] [US4] Test Category depth auto-calculation en src/test/kotlin/com/shopnow/catalog/domain/model/CategoryTest.kt
- [X] T093 [P] [US4] Test Category domain events (CategoryCreated, CategoryUpdated) en src/test/kotlin/com/shopnow/catalog/domain/model/CategoryTest.kt

### Implementation for User Story 4 - Domain Layer

- [X] T094 [P] [US4] Crear Category aggregate root en src/main/kotlin/com/shopnow/catalog/domain/model/Category.kt
- [X] T095 [P] [US4] Crear CategoryRepository port (interface) en src/main/kotlin/com/shopnow/catalog/domain/repository/CategoryRepository.kt
- [X] T096 [P] [US4] Crear CategoryTreeService domain service para validación de ciclos en src/main/kotlin/com/shopnow/catalog/domain/service/CategoryTreeService.kt
- [X] T097 [P] [US4] Crear CategoryCreatedEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/CategoryCreatedEvent.kt
- [X] T098 [P] [US4] Crear CategoryUpdatedEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/CategoryUpdatedEvent.kt

### Tests for User Story 4 - Application Layer

- [X] T099 [P] [US4] Test CreateCategoryUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/CreateCategoryUseCaseTest.kt
- [X] T100 [P] [US4] Test GetCategoryByIdUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/GetCategoryByIdUseCaseTest.kt
- [X] T101 [P] [US4] Test GetAllCategoriesUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/GetAllCategoriesUseCaseTest.kt
- [X] T102 [P] [US4] Test GetCategoryPathUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/GetCategoryPathUseCaseTest.kt
- [X] T103 [P] [US4] Test GetDescendantCategoriesUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/GetDescendantCategoriesUseCaseTest.kt
- [X] T103b [P] [US4] Test DeleteCategoryUseCase valida que no existen productos (FR-038) ni subcategorías (FR-039) en src/test/kotlin/com/shopnow/catalog/application/usecase/DeleteCategoryUseCaseTest.kt

### Implementation for User Story 4 - Application Layer

- [X] T104 [P] [US4] Crear CreateCategoryCommand en src/main/kotlin/com/shopnow/catalog/application/command/CreateCategoryCommand.kt
- [X] T105 [P] [US4] Crear UpdateCategoryCommand en src/main/kotlin/com/shopnow/catalog/application/command/UpdateCategoryCommand.kt
- [X] T106 [P] [US4] Crear CategoryDTO en src/main/kotlin/com/shopnow/catalog/application/dto/CategoryDTO.kt
- [X] T107 [P] [US4] Crear CategoryPathDTO en src/main/kotlin/com/shopnow/catalog/application/dto/CategoryPathDTO.kt
- [X] T108 [US4] Implementar CreateCategoryUseCase con validación de parentId exists en src/main/kotlin/com/shopnow/catalog/application/usecase/CreateCategoryUseCase.kt
- [X] T108b [US4] Implementar UpdateCategoryUseCase para actualizar nombre y descripción (FR-041) en src/main/kotlin/com/shopnow/catalog/application/usecase/UpdateCategoryUseCase.kt
- [X] T109 [P] [US4] Implementar GetCategoryByIdUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/GetCategoryByIdUseCase.kt
- [X] T110 [P] [US4] Implementar GetAllCategoriesUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/GetAllCategoriesUseCase.kt
- [X] T111 [US4] Implementar GetCategoryPathUseCase usando función PostgreSQL en src/main/kotlin/com/shopnow/catalog/application/usecase/GetCategoryPathUseCase.kt
- [X] T112 [US4] Implementar GetDescendantCategoriesUseCase usando función PostgreSQL en src/main/kotlin/com/shopnow/catalog/application/usecase/GetDescendantCategoriesUseCase.kt
- [X] T112b [US4] Implementar DeleteCategoryUseCase con validación: rechazar si tiene productos asignados (FR-038) o subcategorías (FR-039) en src/main/kotlin/com/shopnow/catalog/application/usecase/DeleteCategoryUseCase.kt

### Tests for User Story 4 - Infrastructure Layer

- [X] T113 [US4] Integration test R2dbcCategoryRepository con Testcontainers en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcCategoryRepositoryTest.kt
- [X] T114 [US4] Integration test CategoryController con WebTestClient en src/test/kotlin/com/shopnow/catalog/infrastructure/web/CategoryControllerTest.kt
- [X] T115 [US4] Integration test para funciones PostgreSQL get_category_path() y get_descendant_categories()

### Implementation for User Story 4 - Infrastructure Layer

- [X] T116 [US4] Crear CategoryRowMapper en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/mapper/CategoryRowMapper.kt
- [X] T117 [US4] Implementar R2dbcCategoryRepository adapter en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcCategoryRepository.kt (save, findById, findAll, delete, getPath, getDescendants)
- [X] T118 [US4] Implementar CategoryController en src/main/kotlin/com/shopnow/catalog/infrastructure/web/CategoryController.kt (POST /api/categories, GET /api/categories/{id}, GET /api/categories, GET /api/categories/roots, GET /api/categories/{id}/path, GET /api/categories/{id}/descendants, GET /api/categories/{id}/children)

**Checkpoint**: At this point, User Story 4 should be fully functional and testable independently

---

## Phase 7: User Story 5 - Asignación de Productos a Categorías (Priority: P2)

**Goal**: Permitir asignar productos a categorías específicas y cambiar esas asignaciones

**Independent Test**: Asignar producto "Laptop Dell" a categoría "Laptops", reasignarlo a "Computadoras", verificar que consultas por categoría reflejan los cambios.

### Tests for User Story 5 - Domain Layer

- [X] T119 [P] [US5] Test Product.assignToCategory() behavior en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt
- [X] T120 [P] [US5] Test ProductAssignedToCategoryEvent se genera correctamente en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt

### Implementation for User Story 5 - Domain Layer

- [X] T121 [P] [US5] Agregar método assignToCategory() al Product aggregate en src/main/kotlin/com/shopnow/catalog/domain/model/Product.kt
- [X] T122 [P] [US5] Crear ProductAssignedToCategoryEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/ProductAssignedToCategoryEvent.kt

### Tests for User Story 5 - Application Layer

- [X] T123 [P] [US5] Test AssignProductToCategoryUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/AssignProductToCategoryUseCaseTest.kt
- [X] T124 [P] [US5] Test GetProductsByCategoryUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/GetProductsByCategoryUseCaseTest.kt
- [X] T125 [P] [US5] Test GetProductsByCategoryUseCase con includeDescendants=true en src/test/kotlin/com/shopnow/catalog/application/usecase/GetProductsByCategoryUseCaseTest.kt

### Implementation for User Story 5 - Application Layer

- [X] T126 [P] [US5] Crear AssignCategoryCommand en src/main/kotlin/com/shopnow/catalog/application/command/AssignCategoryCommand.kt
- [X] T127 [US5] Implementar AssignProductToCategoryUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/AssignProductToCategoryUseCase.kt
- [X] T128 [US5] Implementar GetProductsByCategoryUseCase con parámetro includeDescendants en src/main/kotlin/com/shopnow/catalog/application/usecase/GetProductsByCategoryUseCase.kt

### Tests for User Story 5 - Infrastructure Layer

- [X] T129 [US5] Integration test para ProductRepository.findByCategory() en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepositoryTest.kt
- [X] T130 [US5] Integration test para PUT /api/products/{productId}/category y GET /api/categories/{id}/products en src/test/kotlin/com/shopnow/catalog/infrastructure/web/ProductControllerTest.kt

### Implementation for User Story 5 - Infrastructure Layer

- [X] T131 [US5] Agregar método findByCategory() con includeDescendants a R2dbcProductRepository en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepository.kt
- [X] T132 [US5] Agregar endpoint PUT /api/products/{productId}/category a ProductController
- [X] T133 [US5] Agregar endpoint GET /api/categories/{id}/products a CategoryController

**Checkpoint**: At this point, User Story 5 should be fully functional and testable independently

---

## Phase 8: User Story 6 - Búsqueda Avanzada con Full-Text Search (Priority: P2)

**Goal**: Permitir buscar productos usando búsqueda de texto completo con relevancia para encontrar productos incluso con búsquedas imprecisas

**Independent Test**: Buscar "laptop gamer" y verificar que encuentra "Laptop Gaming Dell G15" con alta relevancia, incluso con errores de tipeo como "laptpo gamer".

### Tests for User Story 6 - Infrastructure Layer

- [X] T134 [US6] Integration test para full-text search con tsvector en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepositoryTest.kt
- [X] T135 [US6] Fuzzy search con pg_trgm habilitado via migración V18 + tests en R2dbcProductRepositoryTest.kt
- [X] T136 [US6] Integration test para ranking por relevancia (nombre > descripción > SKU) en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepositoryTest.kt
- [X] T137 [US6] Integration test para GET /api/products/search con ordenamiento por relevancia en src/test/kotlin/com/shopnow/catalog/infrastructure/web/ProductControllerTest.kt

### Implementation for User Story 6 - Infrastructure Layer

- [X] T138 [US6] Verificar que migración V14 creó search_vector column y GIN index
- [X] T139 [US6] Implementar full-text search con ts_rank() en R2dbcProductRepository.search() en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepository.kt
- [X] T140 [US6] Agregar parámetro sortBy=relevance a endpoint GET /api/products/search en ProductController

**Checkpoint**: At this point, User Story 6 should be fully functional and testable independently

---

## Phase 9: User Story 7 - Gestión de Imágenes de Producto (Priority: P3)

**Goal**: Permitir agregar múltiples imágenes a cada producto con orden de visualización

**Independent Test**: Agregar 5 imágenes a un producto con display_order (1,2,3,4,5), reordenarlas, eliminar una, verificar que la primera imagen se usa como thumbnail.

### Tests for User Story 7 - Domain Layer

- [X] T141 [P] [US7] Test ProductImage entity creation en src/test/kotlin/com/shopnow/catalog/domain/model/ProductImageTest.kt
- [X] T142 [P] [US7] Test ProductImage.changeDisplayOrder() en src/test/kotlin/com/shopnow/catalog/domain/model/ProductImageTest.kt
- [X] T143 [P] [US7] Test ProductImageAddedEvent se genera correctamente en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt

### Implementation for User Story 7 - Domain Layer

- [X] T144 [P] [US7] Crear ProductImage entity en src/main/kotlin/com/shopnow/catalog/domain/model/ProductImage.kt
- [X] T145 [P] [US7] Agregar método addImage() al Product aggregate en src/main/kotlin/com/shopnow/catalog/domain/model/Product.kt
- [X] T146 [P] [US7] Crear ProductImageAddedEvent en src/main/kotlin/com/shopnow/catalog/domain/model/events/ProductImageAddedEvent.kt

### Tests for User Story 7 - Application Layer

- [X] T147 [P] [US7] Test AddProductImageUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/AddProductImageUseCaseTest.kt
- [X] T148 [P] [US7] Test GetProductImagesUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/GetProductImagesUseCaseTest.kt
- [X] T149 [P] [US7] Test UpdateProductImageOrderUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/UpdateProductImageOrderUseCaseTest.kt

### Implementation for User Story 7 - Application Layer

- [X] T150 [P] [US7] Crear AddProductImageCommand en src/main/kotlin/com/shopnow/catalog/application/command/AddProductImageCommand.kt
- [X] T151 [P] [US7] Crear ProductImageDTO en src/main/kotlin/com/shopnow/catalog/application/dto/ProductImageDTO.kt
- [X] T152 [US7] Implementar AddProductImageUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/AddProductImageUseCase.kt
- [X] T153 [P] [US7] Implementar GetProductImagesUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/GetProductImagesUseCase.kt
- [X] T154 [P] [US7] Implementar UpdateProductImageOrderUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/UpdateProductImageOrderUseCase.kt

### Tests for User Story 7 - Infrastructure Layer

- [X] T155 [US7] Integration test para ProductImageRepository en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductImageRepositoryTest.kt
- [X] T156 [US7] Integration test para endpoints POST /api/products/{id}/images y GET /api/products/{id}/images en src/test/kotlin/com/shopnow/catalog/infrastructure/web/ProductControllerTest.kt

### Implementation for User Story 7 - Infrastructure Layer

- [X] T157 [US7] Verificar que migración V13 creó product_images table
- [X] T158 [US7] Crear ProductImageRepository port en src/main/kotlin/com/shopnow/catalog/domain/repository/ProductImageRepository.kt
- [X] T159 [US7] Implementar R2dbcProductImageRepository en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductImageRepository.kt
- [X] T160 [US7] Agregar endpoints POST /api/products/{id}/images y GET /api/products/{id}/images a ProductController
- [X] T160b [US7] Implementar DeleteProductImageUseCase para eliminar imágenes de producto (FR-051) en src/main/kotlin/com/shopnow/catalog/application/usecase/DeleteProductImageUseCase.kt
- [X] T160c [US7] Agregar endpoint DELETE /api/products/{id}/images/{imageId} a ProductController

**Checkpoint**: At this point, User Story 7 should be fully functional and testable independently

---

## Phase 10: User Story 8 - Gestión de Productos Destacados (Priority: P3)

**Goal**: Permitir marcar productos como "destacados" para promoverlos en la página principal

**Independent Test**: Marcar 10 productos como featured, consultar productos destacados, verificar que solo aparecen productos ACTIVE y featured=true.

### Tests for User Story 8 - Domain Layer

- [X] T161 [P] [US8] Test Product.markAsFeatured() y unmarkAsFeatured() en src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt

### Implementation for User Story 8 - Domain Layer

- [X] T162 [P] [US8] Agregar métodos markAsFeatured() y unmarkAsFeatured() al Product aggregate en src/main/kotlin/com/shopnow/catalog/domain/model/Product.kt

### Tests for User Story 8 - Application Layer

- [X] T163 [P] [US8] Test GetFeaturedProductsUseCase en src/test/kotlin/com/shopnow/catalog/application/usecase/GetFeaturedProductsUseCaseTest.kt
- [X] T164 [P] [US8] Test que solo productos ACTIVE y featured=true se retornan en src/test/kotlin/com/shopnow/catalog/application/usecase/GetFeaturedProductsUseCaseTest.kt

### Implementation for User Story 8 - Application Layer

- [X] T165 [US8] Implementar GetFeaturedProductsUseCase en src/main/kotlin/com/shopnow/catalog/application/usecase/GetFeaturedProductsUseCase.kt

### Tests for User Story 8 - Infrastructure Layer

- [X] T166 [US8] Integration test para ProductRepository.findFeatured() en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepositoryTest.kt
- [X] T167 [US8] Integration test para GET /api/products/featured en src/test/kotlin/com/shopnow/catalog/infrastructure/web/ProductControllerTest.kt

### Implementation for User Story 8 - Infrastructure Layer

- [X] T168 [US8] Agregar método findFeatured() a R2dbcProductRepository en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepository.kt
- [X] T169 [US8] Agregar endpoint GET /api/products/featured a ProductController

**Checkpoint**: At this point, User Story 8 should be fully functional and testable independently

---

## Phase 11: User Story 9 - Filtros Avanzados y Ordenamiento (Priority: P3)

**Goal**: Permitir filtrar productos por múltiples criterios (precio, stock, fecha) y ordenar resultados

**Independent Test**: Aplicar filtros combinados (categoría="Laptops" AND precio 500-1500 AND stock>0), ordenar por precio ascendente, verificar paginación.

### Tests for User Story 9 - Domain Layer

- [X] T170 [P] [US9] Test Specification Pattern: Active specification en src/test/kotlin/com/shopnow/catalog/domain/specification/ProductSpecificationsTest.kt
- [X] T171 [P] [US9] Test Specification Pattern: MinPrice specification en src/test/kotlin/com/shopnow/catalog/domain/specification/ProductSpecificationsTest.kt
- [X] T172 [P] [US9] Test Specification Pattern: InStock specification en src/test/kotlin/com/shopnow/catalog/domain/specification/ProductSpecificationsTest.kt
- [X] T173 [P] [US9] Test Specification Pattern: And combinator en src/test/kotlin/com/shopnow/catalog/domain/specification/ProductSpecificationsTest.kt

### Implementation for User Story 9 - Domain Layer

- [X] T174 [P] [US9] Crear Active specification en src/main/kotlin/com/shopnow/catalog/domain/specification/ProductSpecifications.kt
- [X] T175 [P] [US9] Crear MinPrice specification en src/main/kotlin/com/shopnow/catalog/domain/specification/ProductSpecifications.kt
- [X] T176 [P] [US9] Crear MaxPrice specification en src/main/kotlin/com/shopnow/catalog/domain/specification/ProductSpecifications.kt
- [X] T177 [P] [US9] Crear InStock specification en src/main/kotlin/com/shopnow/catalog/domain/specification/ProductSpecifications.kt
- [X] T178 [P] [US9] Crear AndSpecification combinator en src/main/kotlin/com/shopnow/catalog/domain/specification/ProductSpecifications.kt

### Tests for User Story 9 - Infrastructure Layer

- [X] T179 [US9] Integration test para filtros combinados (precio + stock + categoría) en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepositoryTest.kt
- [X] T180 [US9] Integration test para ordenamiento (precio asc/desc, fecha asc/desc) en src/test/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepositoryTest.kt
- [X] T181 [US9] Integration test para GET /api/products/search con múltiples parámetros en src/test/kotlin/com/shopnow/catalog/infrastructure/web/ProductControllerTest.kt

### Implementation for User Story 9 - Infrastructure Layer

- [X] T182 [US9] Extender Query DSL ProductQueryBuilder con filtros de precio (minPrice, maxPrice) en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/dsl/ProductQueryBuilder.kt
- [X] T183 [US9] Extender Query DSL ProductQueryBuilder con filtro inStock en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/dsl/ProductQueryBuilder.kt
- [X] T184 [US9] Extender Query DSL ProductQueryBuilder con ordenamiento (price asc/desc, createdAt asc/desc) en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/dsl/ProductQueryBuilder.kt
- [X] T185 [US9] Actualizar endpoint GET /api/products/search para soportar parámetros minPrice, maxPrice, inStock, sortBy en ProductController

**Checkpoint**: All user stories should now be independently functional

---

## Phase 12: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

### Event Publishing Infrastructure

- [X] T186 [P] Crear EventPublisher interface en src/main/kotlin/com/shopnow/shared/kernel/domain/EventPublisher.kt
- [X] T187 [P] Implementar R2dbcEventPublisher adapter para persistir eventos en events.domain_events en src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcEventPublisher.kt
- [X] T188 Integrar event publishing en todos los use cases que modifican aggregates (pull domain events y publicar)

### Builder DSL (Principio VIII - Declarative Code)

- [X] T189 [P] Crear ProductCommandBuilder DSL en src/main/kotlin/com/shopnow/catalog/application/command/builders/ProductCommandBuilder.kt
- [X] T190 [P] Crear CategoryCommandBuilder DSL en src/main/kotlin/com/shopnow/catalog/application/command/builders/CategoryCommandBuilder.kt

### Documentation & Validation

- [X] T191 [P] Actualizar OpenAPI documentation en ProductController y CategoryController con @Operation annotations
- [X] T192 [P] Agregar validation annotations (@Valid, @NotNull, @Size) a Commands
- [X] T193 Ejecutar validación de quickstart.md (crear producto, reservar stock, buscar, verificar eventos)
- [X] T194 [P] Crear README.md en specs/001-catalog-reimpl/ con resumen de implementación

### Performance Optimization

- [X] T195 Verificar que todos los indexes PostgreSQL están creados correctamente (products_category_idx, products_status_idx, products_featured_idx, products_search_idx, categories_parent_idx)
- [ ] T196 [OPERATIONAL] Ejecutar benchmark de búsqueda full-text con 100k productos (target < 500ms p95) — requiere ambiente con datos reales
- [ ] T197 [OPERATIONAL] Ejecutar stress test de reserva de stock concurrente (1000 reservas simultáneas) — requiere ambiente con datos reales

### Code Quality

- [X] T198 [P] Ejecutar detekt para análisis estático de código Kotlin
- [X] T199 [P] Verificar coverage de tests — 28 archivos de test, 130+ casos; domain: 13 test files, application: 13 use case tests, integration: 5 Testcontainers tests
- [X] T200 Code review completo: verificar zero framework dependencies en domain layer

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3-11)**: All depend on Foundational phase completion
  - **P1 Stories (US1, US2, US3)**: Can proceed in parallel after Foundational (MVP scope)
  - **P2 Stories (US4, US5, US6)**: Can proceed in parallel after Foundational
  - **P3 Stories (US7, US8, US9)**: Can proceed in parallel after Foundational
- **Polish (Phase 12)**: Depends on all desired user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational - No dependencies on other stories
- **User Story 2 (P1)**: Can start after Foundational - Extends US1 Product aggregate but independently testable
- **User Story 3 (P1)**: Can start after Foundational - Uses Product from US1 but independently testable
- **User Story 4 (P2)**: Can start after Foundational - No dependencies on other stories (Category is independent)
- **User Story 5 (P2)**: Can start after Foundational - Uses Product and Category but independently testable
- **User Story 6 (P2)**: Can start after Foundational - Extends US3 search but independently testable
- **User Story 7 (P3)**: Can start after Foundational - Extends Product but independently testable
- **User Story 8 (P3)**: Can start after Foundational - Extends Product but independently testable
- **User Story 9 (P3)**: Can start after Foundational - Extends search but independently testable

### Within Each User Story (TDD Flow)

1. **Tests First**: Write domain tests → application tests → infrastructure tests (MUST FAIL)
2. **Domain Layer**: Aggregates → Value Objects → Events → Repositories (ports)
3. **Application Layer**: Commands → DTOs → Use Cases
4. **Infrastructure Layer**: Mappers → Repositories (adapters) → Controllers
5. **Verify Tests Pass**: All tests should now pass
6. **Story Complete**: Checkpoint - test story independently before moving to next

### Parallel Opportunities

#### Within Foundational Phase (Phase 2)
- All value object creation tasks (T005-T009) can run in parallel
- All value object tests (T010-T014) can run in parallel
- All verification tasks (T004, T015, T016, T017, T018) can run in parallel
- All migration tasks (T019-T022) can run in parallel

#### Within Each User Story
- All domain tests for that story can run in parallel (marked with [P])
- All domain event creation can run in parallel (marked with [P])
- All application tests for that story can run in parallel (marked with [P])
- All DTO/Command creation can run in parallel (marked with [P])

#### Across User Stories (After Foundational)
- **MVP Parallel**: US1, US2, US3 can all be worked on simultaneously by different developers
- **Enhancement Parallel**: US4, US5, US6 can all be worked on simultaneously
- **Polish Parallel**: US7, US8, US9 can all be worked on simultaneously

---

## Parallel Example: MVP (User Stories 1, 2, 3)

```bash
# After Foundational Phase completes, launch all MVP stories in parallel:

Developer A (Story Owner: US1):
  Task: "Test Product aggregate creation"
  Task: "Create Product aggregate root"
  Task: "Test CreateProductUseCase"
  ... (all US1 tasks)

Developer B (Story Owner: US2):
  Task: "Test Product.reserveStock() behavior"
  Task: "Agregar métodos reserveStock() y releaseStock()"
  Task: "Test ReserveStockUseCase"
  ... (all US2 tasks)

Developer C (Story Owner: US3):
  Task: "Test SearchProductsUseCase con filtros"
  Task: "Implementar Query DSL ProductQueryBuilder"
  Task: "Integration test para search endpoint"
  ... (all US3 tasks)

# Each developer delivers their story independently
# After all 3 complete, MVP is ready!
```

---

## Implementation Strategy

### MVP First (User Stories 1, 2, 3 Only - All P1)

1. Complete Phase 1: Setup (~3 tasks)
2. Complete Phase 2: Foundational (~19 tasks) - CRITICAL BLOCKER
3. Complete Phase 3: User Story 1 (~34 tasks) - Core product management
4. Complete Phase 4: User Story 2 (~22 tasks) - Inventory management
5. Complete Phase 5: User Story 3 (~11 tasks) - Basic search
6. **STOP and VALIDATE**: Test all 3 stories work together
7. Complete Phase 12: Polish (selected tasks for MVP - events, validation, performance)
8. **DEPLOY MVP** - Ready for production with core functionality

**MVP Task Count**: ~89 tasks (includes tests, follows TDD)

### Incremental Delivery (Add P2 Features)

9. Add Phase 6: User Story 4 (~29 tasks) - Category tree
10. Add Phase 7: User Story 5 (~15 tasks) - Product-category assignment
11. Add Phase 8: User Story 6 (~7 tasks) - Full-text search
12. **DEPLOY v2.0** - Enhanced navigation and search

### Full Feature Set (Add P3 Features)

13. Add Phase 9: User Story 7 (~20 tasks) - Product images
14. Add Phase 10: User Story 8 (~9 tasks) - Featured products
15. Add Phase 11: User Story 9 (~16 tasks) - Advanced filters
16. Complete remaining Phase 12 tasks
17. **DEPLOY v3.0** - Full catalog reimplementation complete

### Parallel Team Strategy

With 3 developers available:

1. **Week 1**: All developers work on Setup + Foundational together (~22 tasks)
2. **Week 2-3**: Once Foundational completes:
   - **Dev A**: User Story 1 (Productos) - 34 tasks
   - **Dev B**: User Story 2 (Inventario) - 22 tasks
   - **Dev C**: User Story 3 (Búsqueda) - 11 tasks
3. **Week 4**: Integration + Polish + MVP validation
4. **Weeks 5-6**: P2 features (US4, US5, US6) in parallel
5. **Weeks 7-8**: P3 features (US7, US8, US9) in parallel
6. **Week 9**: Final polish + performance optimization

---

## Total Task Summary

- **Phase 1 (Setup)**: 3 tasks
- **Phase 2 (Foundational)**: 19 tasks (BLOCKS all stories)
- **Phase 3 (US1 - P1)**: 34 tasks ✅ MVP Critical
- **Phase 4 (US2 - P1)**: 22 tasks ✅ MVP Critical
- **Phase 5 (US3 - P1)**: 11 tasks ✅ MVP Critical
- **Phase 6 (US4 - P2)**: 32 tasks (+3 from analysis fixes: T108b, T103b, T112b)
- **Phase 7 (US5 - P2)**: 15 tasks
- **Phase 8 (US6 - P2)**: 7 tasks
- **Phase 9 (US7 - P3)**: 22 tasks (+2 from analysis fixes: T160b, T160c)
- **Phase 10 (US8 - P3)**: 9 tasks
- **Phase 11 (US9 - P3)**: 16 tasks
- **Phase 12 (Polish)**: 15 tasks

**Total**: 205 tasks (+5 from /speckit.analyze fixes)

**MVP Scope (P1 only)**: ~89 tasks
**Full Implementation**: 205 tasks

**Parallel Opportunities**:
- 45+ tasks marked [P] can run in parallel within phases
- 9 user stories can be worked on in parallel after Foundational phase
- Each user story is independently completable and testable

---

## Notes

- [P] tasks = different files, no dependencies, can run in parallel
- [Story] label (US1-US9) maps task to specific user story for traceability
- Each user story is independently completable and testable
- TDD approach: Tests FIRST (must fail), then implementation (tests pass)
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- Hexagonal Architecture strictly followed: Domain → Application → Infrastructure
- Declarative code prioritized (Query DSL, Specification Pattern, Builder DSL)
- All migrations (V13-V16) created in Foundational phase
- Zero framework dependencies in domain layer (verified by T200)
- Performance targets: Search <500ms, Stock reservation <100ms, FTS <500ms
