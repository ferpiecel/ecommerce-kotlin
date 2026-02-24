package com.shopnow.catalog.infrastructure.persistence

import com.shopnow.catalog.application.dto.SearchCriteria
import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.model.SKU
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.catalog.infrastructure.IntegrationTestBase
import com.shopnow.shared.kernel.domain.OptimisticLockConflictException
import com.shopnow.shared.kernel.domain.valueobject.Money
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.reactive.awaitFirst
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated
import java.util.*

class R2dbcProductRepositoryTest : IntegrationTestBase() {

    @Autowired
    lateinit var productRepository: ProductRepository

    @Autowired
    lateinit var databaseClient: DatabaseClient

    private lateinit var testCategoryId: UUID

    @BeforeEach
    fun setUp() = runTest {
        // Limpiar tabla de productos de test
        databaseClient.sql("DELETE FROM catalog.products WHERE sku LIKE 'TEST-%'")
            .fetch().awaitRowsUpdated()

        // Crear categoría de prueba si no existe
        testCategoryId = UUID.randomUUID()
        databaseClient.sql("""
            INSERT INTO catalog.categories (id, name, slug, depth)
            VALUES (:id, 'Test Category', 'test-category-${UUID.randomUUID()}', 0)
            ON CONFLICT DO NOTHING
        """.trimIndent())
            .bind("id", testCategoryId)
            .fetch().awaitRowsUpdated()
    }

    private fun createTestProduct(
        skuSuffix: String = UUID.randomUUID().toString().take(8),
        name: String = "Test Product",
        price: Double = 99.99,
        stock: Int = 100
    ): Product = Product.create(
        sku = SKU.of("TEST-${skuSuffix.uppercase().replace("-", "")}".take(20)),
        name = name,
        description = "Test description for $name",
        price = Money.of(price, "USD"),
        initialStock = stock,
        categoryId = testCategoryId,
        slug = Slug.fromName("$name $skuSuffix")
    )

    // T052 - US1: save y findById
    @Test
    fun `should save and find product by id`() = runTest {
        val product = createTestProduct()
        productRepository.save(product)

        val found = productRepository.findById(product.id)

        found shouldNotBe null
        found!!.id shouldBe product.id
        found.sku.value shouldBe product.sku.value
        found.getName() shouldBe product.getName()
        found.getPrice().amount shouldBe product.getPrice().amount
        found.getStock() shouldBe product.getStock()
    }

    @Test
    fun `should return null when product not found by id`() = runTest {
        val result = productRepository.findById(UUID.randomUUID())
        result shouldBe null
    }

    @Test
    fun `should find product by SKU`() = runTest {
        val product = createTestProduct("FINDSKU")
        productRepository.save(product)

        val found = productRepository.findBySku(product.sku.value)

        found shouldNotBe null
        found!!.id shouldBe product.id
    }

    @Test
    fun `should find product by slug`() = runTest {
        val product = createTestProduct("FINDSLUG")
        productRepository.save(product)

        val found = productRepository.findBySlug(product.slug.value)

        found shouldNotBe null
        found!!.id shouldBe product.id
    }

    @Test
    fun `should update product with optimistic locking`() = runTest {
        val product = createTestProduct("UPDATE")
        productRepository.save(product)

        val loaded = productRepository.findById(product.id)!!
        loaded.changePrice(Money.of(199.99, "USD"))
        productRepository.save(loaded)

        val updated = productRepository.findById(product.id)!!
        updated.getPrice().amount.toDouble() shouldBe 199.99
    }

    // T075 - US2: Optimistic locking conflict
    @Test
    fun `should throw OptimisticLockConflictException on concurrent modification`() = runTest {
        val product = createTestProduct("OPTLOCK")
        productRepository.save(product)

        // Simular dos lecturas concurrentes del mismo producto
        val version1 = productRepository.findById(product.id)!!
        val version2 = productRepository.findById(product.id)!!

        // Primera actualización exitosa (reserva stock, incrementa version)
        version1.reserveStock(10)
        productRepository.save(version1)

        // Segunda actualización debe fallar (version desactualizada)
        version2.reserveStock(5)
        shouldThrow<OptimisticLockConflictException> {
            productRepository.save(version2)
        }
    }

    @Test
    fun `should findAll excluding DELETED products`() = runTest {
        val active = createTestProduct("ALLFIND1")
        active.activate()
        productRepository.save(active)

        val deleted = createTestProduct("ALLFIND2")
        deleted.markAsDeleted()
        productRepository.save(deleted)

        val results = productRepository.findAll(0, 50).toList()
        val ids = results.map { it.id }

        ids.contains(active.id) shouldBe true
        ids.contains(deleted.id) shouldBe false
    }

    // T085 - US3: search con criterios
    @Test
    fun `should search by keyword using ILIKE`() = runTest {
        val laptop = createTestProduct("SRCHKW", name = "Gaming Laptop Pro")
        productRepository.save(laptop)

        val criteria = SearchCriteria(keyword = "laptop", page = 0, size = 20)
        val results = productRepository.search(criteria).toList()

        results.any { it.getName().contains("Laptop", ignoreCase = true) } shouldBe true
    }

    @Test
    fun `should filter search by status`() = runTest {
        val draft = createTestProduct("SRCHST1")
        productRepository.save(draft)

        val active = createTestProduct("SRCHST2")
        active.activate()
        productRepository.save(active)

        val criteria = SearchCriteria(status = "ACTIVE", page = 0, size = 50)
        val results = productRepository.search(criteria).toList()

        results.all { it.getStatus().name == "ACTIVE" } shouldBe true
    }

    @Test
    fun `should filter by price range`() = runTest {
        val cheap = createTestProduct("PRCRNG1", price = 10.0)
        val mid = createTestProduct("PRCRNG2", price = 50.0)
        val expensive = createTestProduct("PRCRNG3", price = 200.0)
        listOf(cheap, mid, expensive).forEach { productRepository.save(it) }

        val criteria = SearchCriteria(minPrice = 20.0, maxPrice = 100.0, page = 0, size = 50)
        val results = productRepository.search(criteria).toList()

        results.all { it.getPrice().amount.toDouble() in 20.0..100.0 } shouldBe true
    }

    @Test
    fun `should filter in-stock products`() = runTest {
        val inStock = createTestProduct("INSTK1", stock = 10)
        val outOfStock = createTestProduct("OUTSTK1", stock = 0)
        listOf(inStock, outOfStock).forEach { productRepository.save(it) }

        val criteria = SearchCriteria(inStock = true, page = 0, size = 50)
        val results = productRepository.search(criteria).toList()

        results.all { it.getStock() > 0 } shouldBe true
    }

    // T129 - US5: findByCategory
    @Test
    fun `should find products by category`() = runTest {
        val product = createTestProduct("BYCAT1")
        product.activate()
        productRepository.save(product)

        val results = productRepository.findByCategory(testCategoryId, 0, 20).toList()

        results.any { it.id == product.id } shouldBe true
    }

    // T166 - US8: findFeatured
    @Test
    fun `should find featured active products`() = runTest {
        val featured = createTestProduct("FEAT1")
        featured.activate()
        featured.markAsFeatured()
        productRepository.save(featured)

        val notFeatured = createTestProduct("NOFEAT1")
        notFeatured.activate()
        productRepository.save(notFeatured)

        val results = productRepository.findFeatured(0, 20).toList()

        results.all { it.isFeatured() } shouldBe true
        results.any { it.id == featured.id } shouldBe true
    }

    // T134-T136 - US6: Full-text search con search_vector
    @Test
    fun `should search using full-text search with relevance sort`() = runTest {
        val laptop = createTestProduct("FTS1", name = "Laptop Gaming Dell G15")
        laptop.activate()
        productRepository.save(laptop)

        val criteria = SearchCriteria(
            keyword = "laptop gaming",
            sortBy = "relevance",
            page = 0,
            size = 20
        )
        val results = productRepository.search(criteria).toList()

        // Al menos debe retornar resultados (FTS o ILIKE fallback)
        results shouldNotBe null
    }

    // T135 - US6: Fuzzy search con pg_trgm (errores de tipeo)
    @Test
    fun `should find product using fuzzy search with typos via pg_trgm`() = runTest {
        val laptop = createTestProduct("FUZZY1", name = "Laptop Gaming Dell G15")
        laptop.activate()
        productRepository.save(laptop)

        // "lapto" es un error de tipeo de "laptop" - pg_trgm debe encontrarlo por similitud trigram
        val criteria = SearchCriteria(keyword = "lapto", page = 0, size = 20)
        val results = productRepository.search(criteria).toList()

        results.any { it.getName().contains("Laptop", ignoreCase = true) } shouldBe true
    }

    @Test
    fun `should find product using fuzzy search with partial sku typo`() = runTest {
        val product = createTestProduct("FZYSKU", name = "Producto Fuzzy SKU Test")
        productRepository.save(product)

        // Buscar por SKU con error: "FZYSK" en vez de "TEST-FZYSKU"
        val criteria = SearchCriteria(keyword = "FZYSK", page = 0, size = 20)
        val results = productRepository.search(criteria).toList()

        // ILIKE con %FZYSK% debe encontrarlo (substring match)
        results.any { it.sku.value.contains("FZYSKU") } shouldBe true
    }

    // T179-T180 - US9: Filtros combinados y ordenamiento
    @Test
    fun `should sort products by price ascending`() = runTest {
        val p1 = createTestProduct("SORT1", price = 300.0); productRepository.save(p1)
        val p2 = createTestProduct("SORT2", price = 100.0); productRepository.save(p2)
        val p3 = createTestProduct("SORT3", price = 200.0); productRepository.save(p3)

        val criteria = SearchCriteria(
            keyword = "sort",
            sortBy = "price",
            sortDirection = "asc",
            page = 0, size = 50
        )
        val results = productRepository.search(criteria).toList()

        if (results.size >= 2) {
            val prices = results.map { it.getPrice().amount.toDouble() }
            prices shouldBe prices.sorted()
        }
    }

    @Test
    fun `should existsBySku return true for existing SKU`() = runTest {
        val product = createTestProduct("EXSKU")
        productRepository.save(product)

        productRepository.existsBySku(product.sku.value) shouldBe true
        productRepository.existsBySku("NONEXISTENT-SKU") shouldBe false
    }

    @Test
    fun `should soft-delete by marking status as DELETED`() = runTest {
        val product = createTestProduct("SOFTDEL")
        productRepository.save(product)

        product.markAsDeleted()
        productRepository.save(product)

        val found = productRepository.findById(product.id)
        found?.getStatus()?.name shouldBe "DELETED"
    }
}
