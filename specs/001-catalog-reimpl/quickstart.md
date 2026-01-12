# Quick Start Guide: Reimplementación del Contexto de Catálogo

**Feature**: 001-catalog-reimpl
**Date**: 2025-12-19
**Audiencia**: Desarrolladores del equipo ShopNow

## Introducción

Esta guía proporciona un inicio rápido para desarrolladores que trabajarán en la reimplementación del contexto de catálogo. Asume conocimiento básico de Kotlin, Spring Boot y DDD.

---

## Prerequisites

### Herramientas requeridas

- **JDK 21** (OpenJDK o Oracle JDK)
- **Kotlin 2.1.0** (incluido en Gradle)
- **Docker Desktop** (para PostgreSQL y Redis)
- **IDE**: IntelliJ IDEA Community/Ultimate (recomendado) o VS Code con Kotlin extension
- **Git**

### Verificar instalación

```bash
# Java
java -version  # Debe mostrar 21.x.x

# Docker
docker --version
docker-compose --version

# Git
git --version
```

---

## Setup del Proyecto

### 1. Clonar y preparar

```bash
# Clonar repositorio
git clone https://github.com/shopnow/ecommerce-kotlin.git
cd ecommerce-kotlin

# Checkout del branch de feature
git checkout 001-catalog-reimpl

# Verificar estructura
ls -la
```

### 2. Levantar infraestructura

```bash
# Iniciar PostgreSQL + Redis
docker-compose up -d

# Verificar que están corriendo
docker-compose ps

# Ver logs (opcional)
docker-compose logs -f postgres
```

**Services disponibles:**
- PostgreSQL: `localhost:5432` (usuario: `shopnow`, password: `shopnow`)
- Redis: `localhost:6379`
- pgAdmin: `http://localhost:5050` (admin@shopnow.local / admin)
- Redis Insight: `http://localhost:5540`

### 3. Ejecutar migraciones

```bash
# Las migraciones se ejecutan automáticamente al iniciar la app
# O manualmente con Gradle:
./gradlew flywayMigrate

# Verificar estado de migraciones
./gradlew flywayInfo
```

### 4. Compilar y correr aplicación

```bash
# Compilar
./gradlew build

# Correr tests
./gradlew test

# Iniciar aplicación
./gradlew bootRun
```

**Aplicación corre en**: `http://localhost:8080`

### 5. Verificar health

```bash
# Health check
curl http://localhost:8080/actuator/health

# Swagger UI (OpenAPI docs)
open http://localhost:8080/swagger-ui.html
```

---

## Estructura del Código (Catalog Context)

### Directory Layout

```
src/main/kotlin/com/shopnow/catalog/
├── domain/                      # ❤️ CORE - Lógica de negocio pura
│   ├── model/                  # Aggregates, Entities, Value Objects
│   │   ├── Product.kt          # Aggregate root
│   │   ├── Category.kt         # Aggregate root
│   │   ├── ProductImage.kt     # Entity
│   │   ├── SKU.kt             # Value object
│   │   ├── Slug.kt            # Value object
│   │   └── events/            # Domain events
│   ├── repository/            # Repository ports (interfaces)
│   │   ├── ProductRepository.kt
│   │   └── CategoryRepository.kt
│   └── specification/         # Specification Pattern (Principio VIII)
│       ├── ProductSpecification.kt
│       ├── Active.kt
│       └── InStock.kt
│
├── application/                # 🎯 USE CASES - Orchestración
│   ├── usecase/               # Application services
│   │   ├── CreateProductUseCase.kt
│   │   ├── ReserveStockUseCase.kt
│   │   └── CreateCategoryUseCase.kt
│   ├── command/               # Commands para write operations
│   │   ├── CreateProductCommand.kt
│   │   └── builders/          # Builder DSL (Principio VIII)
│   └── dto/                   # DTOs para API responses
│       ├── ProductDTO.kt
│       └── CategoryDTO.kt
│
└── infrastructure/             # 🔌 ADAPTERS - Framework & external
    ├── web/                   # Input adapters (REST controllers)
    │   ├── ProductController.kt
    │   └── CategoryController.kt
    └── persistence/           # Output adapters (Database)
        ├── R2dbcProductRepository.kt
        ├── R2dbcCategoryRepository.kt
        └── dsl/              # Query DSL (Principio VIII)
```

---

## Workflow de Desarrollo (TDD)

### 1. Empezar con un test (Domain Layer)

**Ejemplo**: Implementar `Product.reserveStock()`

```kotlin
// src/test/kotlin/com/shopnow/catalog/domain/model/ProductTest.kt
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ProductTest : StringSpec({
    "should reserve stock when available" {
        // Given
        val product = Product.create(
            sku = "SKU-001",
            name = "Test Product",
            description = "Description",
            price = Money.of(99.99, "USD"),
            initialStock = 100,
            categoryId = UUID.randomUUID(),
            slug = "test-product"
        )

        // When
        product.reserveStock(30)

        // Then
        product.getStock() shouldBe 70
        val events = product.pullDomainEvents()
        events.last() shouldBeInstanceOf<StockReservedEvent>()
    }

    "should throw exception when reserving more stock than available" {
        // Given
        val product = Product.create(..., initialStock = 10, ...)

        // When/Then
        shouldThrow<InsufficientStockException> {
            product.reserveStock(20)
        }
    }
})
```

### 2. Implementar el test (Domain Layer)

```kotlin
// src/main/kotlin/com/shopnow/catalog/domain/model/Product.kt
class Product private constructor(
    id: UUID,
    val sku: SKU,
    private var name: String,
    private var description: String,
    private var price: Money,
    private var stock: Int,
    private var status: ProductStatus,
    val categoryId: UUID,
    val slug: String,
    private var featured: Boolean = false,
    private var version: Long = 0
) : AggregateRoot<UUID>(id) {

    companion object {
        fun create(...): Product {
            val product = Product(...)
            product.registerEvent(ProductCreatedEvent(...))
            return product
        }
    }

    fun reserveStock(quantity: Int) {
        // Validations (business rules)
        require(quantity > 0) { "Quantity must be positive" }
        require(stock >= quantity) {
            throw InsufficientStockException("Cannot reserve $quantity units. Only $stock available")
        }
        require(status != ProductStatus.DELETED) {
            "Cannot reserve stock on deleted product"
        }

        // State change
        stock -= quantity
        version++ // Optimistic locking

        // Register event
        registerEvent(StockReservedEvent(
            productId = id,
            quantity = quantity,
            reservationId = UUID.randomUUID()
        ))
    }

    // Getters (read-only)
    fun getStock() = stock
    fun getVersion() = version
}
```

### 3. Application Layer (Use Case)

```kotlin
// src/test/kotlin/com/shopnow/catalog/application/usecase/ReserveStockUseCaseTest.kt
class ReserveStockUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = ReserveStockUseCase(productRepository)

    beforeTest {
        clearMocks(productRepository)
    }

    "should reserve stock successfully" {
        val productId = UUID.randomUUID()
        val product = Product.create(..., initialStock = 100, ...)

        coEvery { productRepository.findById(productId) } returns product
        coEvery { productRepository.save(any()) } returns product

        val command = ReserveStockCommand(productId, quantity = 30)
        useCase.execute(command)

        product.getStock() shouldBe 70
        coVerify { productRepository.save(product) }
    }
})
```

```kotlin
// src/main/kotlin/com/shopnow/catalog/application/usecase/ReserveStockUseCase.kt
@Service
class ReserveStockUseCase(
    private val productRepository: ProductRepository
) {
    suspend fun execute(command: ReserveStockCommand) {
        // 1. Load aggregate
        val product = productRepository.findById(command.productId)
            ?: throw ProductNotFoundException(command.productId)

        // 2. Execute domain logic
        product.reserveStock(command.quantity)

        // 3. Save aggregate
        productRepository.save(product)

        // 4. Publish events (future)
        // eventPublisher.publishAll(product.pullDomainEvents())
    }
}
```

### 4. Infrastructure Layer (Repository)

```kotlin
// src/main/kotlin/com/shopnow/catalog/infrastructure/persistence/R2dbcProductRepository.kt
@Repository
class R2dbcProductRepository(
    private val databaseClient: DatabaseClient
) : ProductRepository {

    override suspend fun save(product: Product): Product {
        val rowsUpdated = databaseClient.sql("""
            UPDATE catalog.products
            SET stock = :stock,
                version = :newVersion,
                updated_at = NOW()
            WHERE id = :id AND version = :oldVersion
        """)
            .bind("stock", product.getStock())
            .bind("newVersion", product.getVersion())
            .bind("id", product.id)
            .bind("oldVersion", product.getVersion() - 1)
            .fetch()
            .rowsUpdated()
            .awaitSingle()

        if (rowsUpdated == 0L) {
            throw OptimisticLockException("Product was modified concurrently")
        }

        return product
    }

    override suspend fun findById(id: UUID): Product? {
        return databaseClient.sql("SELECT * FROM catalog.products WHERE id = :id")
            .bind("id", id)
            .map { row, _ -> mapToProduct(row) }
            .awaitFirstOrNull()
    }

    private fun mapToProduct(row: Row): Product {
        // Use reflection to call private constructor
        val constructor = Product::class.java.getDeclaredConstructor(...)
        constructor.isAccessible = true
        return constructor.newInstance(...)
    }
}
```

### 5. Web Layer (Controller)

```kotlin
// src/main/kotlin/com/shopnow/catalog/infrastructure/web/ProductController.kt
@RestController
@RequestMapping("/api/products")
class ProductController(
    private val reserveStockUseCase: ReserveStockUseCase
) {

    @PostMapping("/{id}/stock/reserve")
    suspend fun reserveStock(
        @PathVariable id: UUID,
        @RequestBody request: ReserveStockRequest
    ): ResponseEntity<ReserveStockResponse> {
        try {
            val command = ReserveStockCommand(id, request.quantity)
            reserveStockUseCase.execute(command)

            return ResponseEntity.ok(ReserveStockResponse(
                reservationId = UUID.randomUUID(),
                reservedQuantity = request.quantity
            ))
        } catch (e: InsufficientStockException) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, e.message)
        } catch (e: ProductNotFoundException) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, e.message)
        } catch (e: OptimisticLockException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Product was modified. Please retry.")
        }
    }
}
```

---

## Patrones Declarativos (Principio VIII)

### Specification Pattern (Domain Layer)

```kotlin
// Define specifications
sealed class ProductSpecification {
    abstract fun isSatisfiedBy(product: Product): Boolean

    object Active : ProductSpecification() {
        override fun isSatisfiedBy(product: Product) =
            product.getStatus() == ProductStatus.ACTIVE
    }

    class MinPrice(private val min: BigDecimal) : ProductSpecification() {
        override fun isSatisfiedBy(product: Product) =
            product.getPrice().amount >= min
    }

    object InStock : ProductSpecification() {
        override fun isSatisfiedBy(product: Product) =
            product.getStock() > 0
    }

    infix fun and(other: ProductSpecification) =
        AndSpecification(this, other)
}

// Uso declarativo
val eligibleForPromotion = Active and MinPrice(100.bd) and InStock

if (eligibleForPromotion.isSatisfiedBy(product)) {
    // Apply promotion
}
```

### Query DSL (Infrastructure Layer)

```kotlin
// En lugar de SQL strings imperativos
val products = productRepository.findBy {
    category equalTo categoryId
    status equalTo ProductStatus.ACTIVE
    orderBy { createdAt.desc() }
    limit(20)
}
```

### Builder DSL (Application Layer)

```kotlin
// En lugar de constructores con muchos parámetros
val command = createProduct {
    sku = "SKU-001"
    name = "Product Name"
    price {
        amount = 99.99
        currency = "USD"
    }
    stock = 100
    autoGenerateSlug()
}
```

---

## Testing

### Correr todos los tests

```bash
# Todos los tests
./gradlew test

# Solo domain tests
./gradlew test --tests "com.shopnow.catalog.domain.*"

# Solo integration tests
./gradlew test --tests "com.shopnow.catalog.infrastructure.*"

# Test específico
./gradlew test --tests "ProductTest"

# Con coverage
./gradlew test jacocoTestReport
```

### Testcontainers (Integration Tests)

```kotlin
@Testcontainers
class R2dbcProductRepositoryIntegrationTest : StringSpec({
    val postgres = PostgreSQLContainer<Nothing>("postgres:17")
        .withDatabaseName("shopnow_test")
        .withUsername("test")
        .withPassword("test")

    lateinit var repository: R2dbcProductRepository

    beforeSpec {
        postgres.start()

        // Apply migrations
        Flyway.configure()
            .dataSource(postgres.jdbcUrl, postgres.username, postgres.password)
            .schemas("catalog")
            .load()
            .migrate()

        // Setup repository
        val connectionFactory = ConnectionFactories.get(
            "r2dbc:postgresql://${postgres.host}:${postgres.firstMappedPort}/${postgres.databaseName}"
        )
        repository = R2dbcProductRepository(DatabaseClient.create(connectionFactory))
    }

    afterSpec {
        postgres.stop()
    }

    "should save and retrieve product" {
        val product = Product.create(...)
        repository.save(product)

        val retrieved = repository.findById(product.id)
        retrieved shouldNotBe null
        retrieved?.sku shouldBe product.sku
    }
})
```

---

## Debugging

### IntelliJ IDEA

1. Set breakpoint en el código
2. Click "Debug" button (o Shift+F9)
3. Navegar con F8 (step over), F7 (step into), F9 (resume)

### Logs

```kotlin
import org.slf4j.LoggerFactory

class ProductController {
    private val logger = LoggerFactory.getLogger(javaClass)

    @PostMapping
    suspend fun createProduct(@RequestBody command: CreateProductCommand) {
        logger.info("Creating product with SKU: ${command.sku}")
        // ...
        logger.debug("Product created with ID: $productId")
    }
}
```

### Ver logs de PostgreSQL

```bash
docker-compose logs -f postgres
```

---

## Common Tasks

### Agregar una migración

```bash
# Crear archivo
touch src/main/resources/db/migration/V17__catalog__add_new_feature.sql

# Escribir SQL
cat > src/main/resources/db/migration/V17__catalog__add_new_feature.sql <<EOF
-- Add new column
ALTER TABLE catalog.products ADD COLUMN new_field VARCHAR(255);
EOF

# Ejecutar migración
./gradlew flywayMigrate
```

### Agregar un nuevo Value Object

```kotlin
// 1. Crear test
// src/test/kotlin/com/shopnow/catalog/domain/model/NewValueObjectTest.kt

// 2. Implementar
// src/main/kotlin/com/shopnow/catalog/domain/model/NewValueObject.kt
data class NewValueObject(val value: String) : ValueObject {
    init {
        require(value.isNotBlank()) { "Value cannot be blank" }
    }
}
```

### Agregar un nuevo endpoint

1. Actualizar contract (OpenAPI): `specs/001-catalog-reimpl/contracts/product-api.yaml`
2. Crear use case test
3. Implementar use case
4. Crear controller test
5. Implementar controller endpoint
6. Verificar en Swagger UI: `http://localhost:8080/swagger-ui.html`

---

## Troubleshooting

### PostgreSQL no inicia

```bash
# Ver logs
docker-compose logs postgres

# Reiniciar
docker-compose restart postgres

# Limpiar y reiniciar
docker-compose down -v
docker-compose up -d
```

### Tests fallan por database

```bash
# Verificar que PostgreSQL Testcontainer puede descargar imagen
docker pull postgres:17

# Verificar permisos de Docker
docker ps
```

### Build falla

```bash
# Limpiar build
./gradlew clean

# Rebuild
./gradlew build --refresh-dependencies
```

---

## Resources

### Documentación del proyecto

- [CLAUDE.md](../../../CLAUDE.md) - Arquitectura y patrones
- [PRD.md](../../../docs/PRD.md) - Product Requirements
- [constitution.md](../../../.specify/memory/constitution.md) - Principios arquitecturales
- [spec.md](./spec.md) - Especificación de feature
- [plan.md](./plan.md) - Plan de implementación
- [data-model.md](./data-model.md) - Modelo de datos
- [research.md](./research.md) - Decisiones de diseño

### API Contracts

- [product-api.yaml](./contracts/product-api.yaml) - OpenAPI spec para Products
- [category-api.yaml](./contracts/category-api.yaml) - OpenAPI spec para Categories

### External Resources

- [Kotlin Docs](https://kotlinlang.org/docs/home.html)
- [Spring Boot WebFlux](https://docs.spring.io/spring-framework/reference/web/webflux.html)
- [R2DBC](https://r2dbc.io/)
- [Kotest](https://kotest.io/)
- [Domain-Driven Design](https://www.domainlanguage.com/ddd/)

---

## Next Steps

1. ✅ Setup completo
2. ✅ Leer documentación (spec.md, plan.md, data-model.md)
3. ⏭️ Empezar con TDD: Pick a task from tasks.md (cuando esté disponible)
4. ⏭️ Implementar siguiendo workflow: Test → Domain → Application → Infrastructure
5. ⏭️ Commit frecuente con mensajes descriptivos
6. ⏭️ Code review antes de merge

---

**Happy Coding! 🚀**

**Version**: 1.0
**Last Updated**: 2025-12-19
