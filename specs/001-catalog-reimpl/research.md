# Research & Decisions: Reimplementación del Contexto de Catálogo

**Feature**: 001-catalog-reimpl
**Date**: 2025-12-19
**Status**: Complete

## Resumen Ejecutivo

Este documento consolida las decisiones de investigación y diseño para la reimplementación del contexto de catálogo de ShopNow. Como el proyecto ya tiene una arquitectura establecida (Hexagonal + DDD + Reactive), no requiere investigación extensiva de patrones nuevos, sino aplicación consistente de patrones existentes con mejoras declarativas.

## Decisiones Arquitecturales

### 1. Enfoque Declarativo vs Imperativo (Principio VIII)

**Decisión**: Implementar Query DSL, Specification Pattern y Builder DSL en lugar de código imperativo

**Rationale**:
- **Legibilidad**: DSL expresa WHAT, no HOW - más fácil de entender
- **Type Safety**: Errores detectados en compile-time, no runtime
- **Refactorability**: Cambios estructurados son más seguros
- **Testability**: Specifications y queries son composables y testeables

**Alternativas consideradas**:
1. **SQL strings directo** (imperativo)
   - ❌ Rechazado: Propenso a errores, sin type safety, difícil de refactor
   - ❌ No detecta typos hasta runtime
2. **Spring Data R2DBC repository methods** (semi-declarativo)
   - ⚠️ Parcialmente útil: Funciona para queries simples
   - ❌ Limitado: No soporta queries complejas sin @Query + SQL strings
3. **Custom Query DSL** ✅ **ELEGIDO**
   - ✅ Type-safe, composable, testable
   - ✅ Flexible para queries complejas
   - ⚠️ Requiere desarrollo inicial del DSL (one-time cost)

**Implementation Strategy**:
```kotlin
// Capa de abstracción sobre R2DBC DatabaseClient
interface QueryDSL {
    fun <T> findBy(spec: QuerySpec<T>): Flow<T>
    suspend fun <T> findOneBy(spec: QuerySpec<T>): T?
}

// Query specification builder
class ProductQueryBuilder {
    infix fun category(id: UUID) = CategorySpec(id)
    infix fun status(status: ProductStatus) = StatusSpec(status)
    fun orderBy(field: SortField, direction: SortDirection) = OrderBySpec(field, direction)
}

// Uso declarativo
val products = productRepository.findBy {
    category equalTo categoryId
    status equalTo ProductStatus.ACTIVE
    orderBy { createdAt.desc() }
}
```

**Metrics de éxito**:
- 80%+ de queries usando DSL (no SQL strings)
- Zero errores de typo en queries (detectados en compile-time)
- Code review velocity +30% (queries son auto-documentadas)

---

### 2. Specification Pattern para Domain Rules

**Decisión**: Usar Specification Pattern en lugar de if/else dispersos

**Rationale**:
- **Reusabilidad**: Specifications son composables y reutilizables
- **Testability**: Cada specification es testeableindependientemente
- **Business Rules as Code**: Reglas del negocio expresadas declarativamente
- **Combinations**: `and`, `or`, `not` permite combinaciones complejas

**Ejemplo comparativo**:

```kotlin
// ❌ IMPERATIVO (actual - difícil de testear, no reusable)
fun isEligibleForPromotion(product: Product): Boolean {
    return product.status == ProductStatus.ACTIVE &&
           product.price.amount >= BigDecimal(100) &&
           product.stock > 0 &&
           !product.isFeatured
}

// ✅ DECLARATIVO (propuesto - composable, testeable, reusable)
sealed class ProductSpecification {
    abstract fun isSatisfiedBy(product: Product): Boolean

    object Active : ProductSpecification() {
        override fun isSatisfiedBy(product: Product) = product.status == ProductStatus.ACTIVE
    }

    class MinPrice(private val min: BigDecimal) : ProductSpecification() {
        override fun isSatisfiedBy(product: Product) = product.price.amount >= min
    }

    object InStock : ProductSpecification() {
        override fun isSatisfiedBy(product: Product) = product.stock > 0
    }

    object NotFeatured : ProductSpecification() {
        override fun isSatisfiedBy(product: Product) = !product.featured
    }

    infix fun and(other: ProductSpecification) = AndSpecification(this, other)
}

// Uso
val eligibleForPromotion = Active and MinPrice(100.bd) and InStock and NotFeatured
if (eligibleForPromotion.isSatisfiedBy(product)) {
    // Apply promotion
}
```

**Benefits**:
- Tests unitarios por specification: `ActiveTest`, `MinPriceTest`, etc.
- Reuso cross-features: `InStock` usable en Orders, Shopping, etc.
- Documentación viva: Specification names explican business rules

---

### 3. Full-Text Search con PostgreSQL

**Decisión**: PostgreSQL GIN indexes + tsvector para full-text search

**Rationale**:
- **Native support**: PostgreSQL tiene FTS nativo (no requiere Elasticsearch)
- **Performance**: GIN indexes son rápidos para búsquedas de texto
- **Simplicity**: No requiere infrastructure adicional
- **Spanish support**: Configuración de idioma español para stemming correcto

**Alternativas consideradas**:
1. **Elasticsearch** (search engine dedicado)
   - ✅ Más features (facets, suggestions, analytics)
   - ❌ Overhead de infrastructure (otro servicio para mantener)
   - ❌ Eventual consistency (sync de datos PostgreSQL → ES)
   - ❌ Overkill para 100k productos
2. **PostgreSQL LIKE queries** (simple pattern matching)
   - ✅ Muy simple de implementar
   - ❌ No soporta ranking por relevancia
   - ❌ Performance O(n) - no escalable
3. **PostgreSQL Full-Text Search** ✅ **ELEGIDO**
   - ✅ Native, fast (GIN indexes)
   - ✅ Ranking por relevancia
   - ✅ Stemming en español
   - ✅ No requiere services adicionales
   - ⚠️ Menos features que ES (pero suficiente para nuestro scope)

**Implementation**:
```sql
-- Migration V14__catalog__add_fulltext_search.sql
ALTER TABLE catalog.products
ADD COLUMN search_vector tsvector;

CREATE INDEX products_search_idx
ON catalog.products
USING GIN(search_vector);

-- Trigger para auto-actualizar search_vector
CREATE OR REPLACE FUNCTION catalog.update_products_search_vector()
RETURNS trigger AS $$
BEGIN
    NEW.search_vector :=
        setweight(to_tsvector('spanish', coalesce(NEW.name, '')), 'A') ||
        setweight(to_tsvector('spanish', coalesce(NEW.description, '')), 'B') ||
        setweight(to_tsvector('spanish', coalesce(NEW.sku, '')), 'C');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER products_search_vector_update
BEFORE INSERT OR UPDATE ON catalog.products
FOR EACH ROW EXECUTE FUNCTION catalog.update_products_search_vector();
```

**Weights**:
- `A` (highest): `name` - Mayor relevancia
- `B` (medium): `description` - Media relevancia
- `C` (lower): `sku` - Menor relevancia

**Query example**:
```kotlin
// Repository method
suspend fun searchProducts(query: String, limit: Int): Flow<Product> {
    return databaseClient.sql("""
        SELECT *, ts_rank(search_vector, to_tsquery('spanish', :query)) as rank
        FROM catalog.products
        WHERE search_vector @@ to_tsquery('spanish', :query)
        ORDER BY rank DESC, created_at DESC
        LIMIT :limit
    """)
        .bind("query", query.split(" ").joinToString(" & "))
        .bind("limit", limit)
        .map { row, _ -> mapToProduct(row) }
        .flow()
}
```

**Metrics de éxito**:
- Search latency < 500ms (percentil 95) para 100k productos
- Relevance: Top 5 results contienen match esperado en 90%+ casos

---

### 4. Optimistic Locking para Concurrency Control

**Decisión**: Usar optimistic locking (version column) para operaciones de inventario

**Rationale**:
- **Concurrency**: Previene lost updates en reservas de stock simultáneas
- **Performance**: No locks pesimistas que bloquean threads
- **Reactive-friendly**: Compatible con non-blocking I/O
- **Simple**: Solo requiere `version` column + validation

**Alternativas consideradas**:
1. **Pessimistic locking** (SELECT FOR UPDATE)
   - ❌ Bloquea database connections (no compatible con reactive)
   - ❌ Puede causar deadlocks
2. **No locking** (last-write-wins)
   - ❌ Peligroso: Puede causar sobreventa (stock negativo)
3. **Optimistic locking** ✅ **ELEGIDO**
   - ✅ Reactive-compatible
   - ✅ Performant (no locks)
   - ⚠️ Requiere retry logic en caso de conflict

**Implementation**:
```kotlin
// Domain aggregate
class Product private constructor(
    // ...
    private var version: Long = 0
) {
    fun reserveStock(quantity: Int) {
        require(stock >= quantity) { "Insufficient stock" }
        stock -= quantity
        version++ // Optimistic lock
        registerEvent(StockReservedEvent(id, quantity))
    }
}

// Repository (infrastructure)
override suspend fun save(product: Product): Product {
    val rowsUpdated = databaseClient.sql("""
        UPDATE catalog.products
        SET stock = :stock, version = :newVersion, updated_at = NOW()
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
        throw OptimisticLockException("Product ${product.id} was modified concurrently")
    }

    return product
}
```

**Retry logic** (en Use Case layer):
```kotlin
suspend fun reserveStockWithRetry(productId: UUID, quantity: Int, maxRetries: Int = 3): Product {
    repeat(maxRetries) { attempt ->
        try {
            val product = productRepository.findById(productId) ?: throw ProductNotFoundException()
            product.reserveStock(quantity)
            return productRepository.save(product)
        } catch (e: OptimisticLockException) {
            if (attempt == maxRetries - 1) throw e
            delay(100 * (attempt + 1)) // Exponential backoff
        }
    }
    throw OptimisticLockException("Failed after $maxRetries retries")
}
```

**Metrics de éxito**:
- Zero casos de stock negativo
- Conflict rate < 1% en escenarios de 1000 reservas concurrentes
- Success rate > 99% con 3 retries

---

### 5. Category Tree Structure

**Decisión**: Usar self-referential foreign key + materialized path

**Rationale**:
- **Simple**: `parent_id` crea árbol jerárquico
- **Flexible**: Profundidad ilimitada
- **Query-friendly**: PostgreSQL recursive CTEs para traversal

**Alternativas consideradas**:
1. **Nested Sets** (left/right boundaries)
   - ✅ Queries rápidas para subtrees
   - ❌ Inserts/updates muy costosos (recalcular todos los nodos)
   - ❌ Complejo de mantener
2. **Materialized Path** (path como string)
   - ✅ Queries rápidas con LIKE
   - ⚠️ Paths pueden ser largos
   - ⚠️ Updates complejos al mover nodos
3. **Adjacency List (parent_id)** ✅ **ELEGIDO**
   - ✅ Simple y flexible
   - ✅ Easy updates
   - ✅ PostgreSQL recursive CTEs son performant
   - ⚠️ Requiere recursive queries

**Implementation**:
```sql
-- Table structure
CREATE TABLE catalog.categories (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    parent_id UUID REFERENCES catalog.categories(id),
    depth INT NOT NULL DEFAULT 0,
    slug VARCHAR(255) UNIQUE NOT NULL,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX categories_parent_idx ON catalog.categories(parent_id);

-- Function to get full path
CREATE OR REPLACE FUNCTION catalog.get_category_path(category_id UUID)
RETURNS TEXT[] AS $$
    WITH RECURSIVE path AS (
        SELECT id, name, parent_id, ARRAY[name] as path
        FROM catalog.categories
        WHERE id = category_id

        UNION ALL

        SELECT c.id, c.name, c.parent_id, c.name || p.path
        FROM catalog.categories c
        INNER JOIN path p ON c.id = p.parent_id
    )
    SELECT path FROM path WHERE parent_id IS NULL;
$$ LANGUAGE SQL;

-- Function to get all descendants
CREATE OR REPLACE FUNCTION catalog.get_descendant_categories(category_id UUID)
RETURNS TABLE(id UUID, name VARCHAR, depth INT) AS $$
    WITH RECURSIVE descendants AS (
        SELECT id, name, depth, 0 as relative_depth
        FROM catalog.categories
        WHERE id = category_id

        UNION ALL

        SELECT c.id, c.name, c.depth, d.relative_depth + 1
        FROM catalog.categories c
        INNER JOIN descendants d ON c.parent_id = d.id
    )
    SELECT id, name, depth FROM descendants WHERE relative_depth > 0;
$$ LANGUAGE SQL;
```

**Cycle detection**:
```kotlin
// Domain service
class CategoryTreeService {
    suspend fun validateNoCycle(categoryId: UUID, newParentId: UUID, repository: CategoryRepository): Boolean {
        var currentId: UUID? = newParentId
        while (currentId != null) {
            if (currentId == categoryId) return false // Cycle detected!
            val parent = repository.findById(currentId)
            currentId = parent?.parentId
        }
        return true // No cycle
    }
}
```

---

### 6. Event Store Integration

**Decisión**: Persistir domain events en `events.domain_events` después de save aggregate

**Rationale**:
- **Event Sourcing ready**: Infrastructure lista para ES si se necesita
- **Cross-context communication**: Otros contexts suscriben a eventos
- **Audit trail**: Historial completo de cambios
- **Idempotence**: `event_processing_log` previene duplicados

**Implementation pattern**:
```kotlin
// Use case
@Service
class CreateProductUseCase(
    private val productRepository: ProductRepository,
    private val eventPublisher: EventPublisher
) {
    suspend fun execute(command: CreateProductCommand): UUID {
        // 1. Create aggregate
        val product = Product.create(...)

        // 2. Save aggregate
        productRepository.save(product)

        // 3. Pull events from aggregate
        val events = product.pullDomainEvents()

        // 4. Publish to event store
        eventPublisher.publishAll(events)

        // 5. Return result
        return product.id
    }
}
```

**Event Publisher** (infrastructure):
```kotlin
@Component
class R2dbcEventPublisher(
    private val databaseClient: DatabaseClient
) : EventPublisher {
    override suspend fun publishAll(events: List<BaseDomainEvent>) {
        events.forEach { event ->
            databaseClient.sql("""
                INSERT INTO events.domain_events
                (event_id, event_type, aggregate_id, aggregate_type, event_data, occurred_at)
                VALUES (:eventId, :eventType, :aggregateId, :aggregateType, :eventData, :occurredAt)
            """)
                .bind("eventId", event.eventId)
                .bind("eventType", event.eventType)
                .bind("aggregateId", event.aggregateId)
                .bind("aggregateType", event.aggregateType)
                .bind("eventData", objectMapper.writeValueAsString(event))
                .bind("occurredAt", event.occurredAt)
                .await()
        }
    }
}
```

---

## Best Practices Adoptadas

### Kotlin-Specific

1. **Data classes para Value Objects**: Inmutables, equality by value
2. **Sealed classes para eventos**: Type-safe event hierarchies
3. **Extension functions para mapping**: `fun Product.toDTO()`
4. **Companion objects para factory methods**: `Product.create()`
5. **Coroutines everywhere**: `suspend fun`, `Flow<T>`

### Testing

1. **Kotest** para domain tests (BDD style)
2. **Property-based testing** para validation rules
3. **Testcontainers** para integration tests (PostgreSQL real)
4. **MockK** para application layer (mock repositories)

### Database

1. **Flyway naming**: `V{N}__catalog__description.sql`
2. **Schema prefixes**: `catalog.products`, nunca `products` solo
3. **Triggers para timestamps**: `updated_at` auto-updated
4. **Functions para tree operations**: Encapsular lógica compleja

---

## Risks & Mitigations

| Risk | Probability | Impact | Mitigation |
|------|-------------|--------|------------|
| Query DSL adds complexity | Medium | Medium | Start simple, iterate. Document patterns. |
| Optimistic locking conflicts | Low | Medium | Retry logic with exponential backoff. Monitor conflict rate. |
| Full-text search performance | Low | High | Benchmark with 100k products. GIN indexes. Paginate results. |
| Category tree cycles | Low | High | Validation in domain service. Database constraint if possible. |
| Event store write latency | Medium | Medium | Async processing. Batch writes if needed. Monitor latency. |

---

## Success Metrics

**Code Quality**:
- 80%+ queries usando Query DSL (no SQL strings)
- 90%+ domain test coverage
- Zero framework dependencies en domain layer (verified by build)

**Performance**:
- Search < 500ms (p95)
- Stock reservation < 100ms (p95)
- Category tree traversal < 200ms (p95)
- Event publishing < 50ms (p95)

**Reliability**:
- Zero stock negativos (100% prevented)
- < 1% optimistic lock conflicts
- 99.9%+ event persistence success rate

---

## References

- [PostgreSQL Full-Text Search](https://www.postgresql.org/docs/17/textsearch.html)
- [Specification Pattern - Martin Fowler](https://www.martinfowler.com/apsupp/spec.pdf)
- [Optimistic Locking - Hibernate](https://docs.jboss.org/hibernate/orm/6.0/userguide/html_single/Hibernate_User_Guide.html#locking-optimistic)
- [R2DBC Specification](https://r2dbc.io/spec/0.9.1.RELEASE/spec/html/)
- [Kotlin DSL Design](https://kotlinlang.org/docs/type-safe-builders.html)

---

**Version**: 1.0
**Last Updated**: 2025-12-19
**Status**: ✅ Complete - Ready for Phase 1 (Design)
