# CLAUDE.md - ShopNow E-Commerce Backend

## Project Overview

Modular monolith e-commerce backend using Hexagonal Architecture + DDD + Event-Driven Architecture. Fully reactive (non-blocking end-to-end).

**Stack:** Kotlin 2.1.0, Java 21, Spring Boot 3.4.0 + WebFlux, R2DBC + PostgreSQL 17, Redis 7, Flyway, Kotest + MockK

## Commands

```bash
docker-compose up -d                    # Start PostgreSQL + Redis
docker-compose --profile dev up -d      # + pgAdmin (5050) + Redis Insight (5540)
gradlew.bat bootRun                     # Run app (Windows)
gradlew.bat test                        # Run tests
gradlew.bat test --tests "ClassName"    # Specific test
gradlew.bat flywayMigrate              # Run migrations
gradlew.bat flywayInfo                 # Migration status
gradlew.bat clean build                # Full build
```

**Endpoints:** API `localhost:8080/api`, Swagger `localhost:8080/swagger-ui.html`, Health `localhost:8080/actuator/health`

## Architecture Rules (MUST follow)

### Hexagonal Architecture - Dependency Rule

Dependencies point inward: `infrastructure -> application -> domain`

```
com.shopnow.<context>/
  domain/           # ZERO framework dependencies. Pure Kotlin only.
    model/          # Aggregates, Value Objects, Events
    repository/     # Port interfaces (suspend fun + Flow<T>)
  application/      # Use case orchestration
    command/        # Input commands
    dto/            # API response DTOs
    usecase/        # @Service use cases
  infrastructure/   # Framework concerns
    persistence/    # R2DBC repository adapters (@Repository)
    web/            # REST controllers (@RestController)
```

### Domain Layer Purity

- **NO** Spring annotations (`@Service`, `@Repository`, `@Component`) in `domain/`
- **NO** framework imports in `domain/` (no Spring, no R2DBC)
- Aggregates use private constructors + factory methods (`Product.create()`)
- All state changes through behavior methods (`product.reserveStock()`, NOT `product.setStock()`)
- All state changes MUST register domain events (past tense: `ProductCreatedEvent`)
- Value Objects are immutable (`data class` with `val`, operations return new instances)
- Repository ports use `suspend fun` for single values, `Flow<T>` for collections

### Schema Isolation

- Each bounded context has its own PostgreSQL schema
- **NEVER** create foreign keys across schemas
- Reference other contexts by ID only (e.g., `product_id UUID`, not FK)
- Cross-context communication via events only (no cross-schema joins)

### Reactive Consistency

- **NEVER** mix blocking I/O with reactive code
- R2DBC (`DatabaseClient`) for ALL runtime database operations
- JDBC is ONLY for Flyway migrations (startup-time)
- Use `suspend fun` for single async values, `Flow<T>` for streaming
- R2DBC repositories reconstruct aggregates via reflection (preserves private constructors)

### Database Patterns

- UUID primary keys (`gen_random_uuid()`)
- `created_at`, `updated_at` timestamps
- Soft deletes (`status = 'DELETED'`)
- JSONB for flexible data (event_data, metadata)
- Migration naming: `V{number}__{context}__{description}.sql`

## Bounded Contexts

| Context | Status | Package |
|---------|--------|---------|
| catalog | Implemented | `com.shopnow.catalog` (Product aggregate) |
| identity | Implemented | `com.shopnow.identity` (User aggregate) |
| shopping | Schema only | cart, wishlist, reviews |
| orders | Schema only | order lifecycle |
| payment | Schema only | payments, refunds |
| shipping | Schema only | shipments, tracking |
| promotion | Schema only | promotions, coupons |
| partner | Schema only | affiliates, commissions |
| notification | Schema only | templates, delivery |
| audit | Schema only | audit logs |

**Shared kernel:** `com.shopnow.shared.kernel.domain` (AggregateRoot, ValueObject, Money, Email, Address, DomainException)

**Event store:** `events` schema (domain_events, event_subscriptions, event_processing_log, aggregate_snapshots)

## Naming Conventions

| Type | Pattern | Example |
|------|---------|---------|
| Aggregate | `<Name>` | `Product`, `User` |
| Value Object | `<Name>` | `Money`, `Email`, `Password` |
| Domain Event | `<Name>Event` | `ProductCreatedEvent` |
| Command | `<Action><Name>Command` | `CreateProductCommand` |
| DTO | `<Name>DTO` | `ProductDTO` |
| Use Case | `<Action><Name>UseCase` | `CreateProductUseCase` |
| Repository Port | `<Name>Repository` | `ProductRepository` |
| Repository Impl | `R2dbc<Name>Repository` | `R2dbcProductRepository` |
| Controller | `<Name>Controller` | `ProductController` |

## Kotlin Conventions

- `data class` for DTOs and Value Objects
- `sealed class` for event hierarchies
- Prefer `val` over `var`
- Extension functions for mapping: `fun Product.toDTO(): ProductDTO`
- Use `coEvery`/`coVerify` (MockK) for suspend function mocking

## Testing

- **Kotest** StringSpec for test classes
- **MockK** for mocking (`mockk<T>()`, `coEvery`, `coVerify`)
- **Testcontainers** for integration tests (PostgreSQL 17, Redis 7)
- Domain tests: test aggregate behavior + events in isolation
- Use case tests: mock repository ports, verify orchestration
- Integration tests: WebTestClient + Testcontainers

## Adding New Code

**New aggregate in existing context:** domain/model -> domain/repository (port) -> application/usecase -> infrastructure/persistence (R2DBC) -> infrastructure/web (controller) -> migration SQL

**New bounded context:** Create schema in migration -> package structure following pattern above -> add schema to Flyway config in application.yml
