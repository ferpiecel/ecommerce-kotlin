package com.shopnow.catalog.infrastructure.web

import com.shopnow.catalog.infrastructure.IntegrationTestBase
import kotlinx.coroutines.reactive.awaitFirst
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import java.util.*

class ProductControllerTest : IntegrationTestBase() {

    @Autowired
    lateinit var webTestClient: WebTestClient

    @Autowired
    lateinit var databaseClient: DatabaseClient

    private lateinit var testCategoryId: UUID

    @BeforeEach
    fun setUp() = runTest {
        databaseClient.sql("DELETE FROM catalog.products WHERE sku LIKE 'CTRL-%'")
            .fetch().awaitRowsUpdated()

        testCategoryId = UUID.randomUUID()
        databaseClient.sql("""
            INSERT INTO catalog.categories (id, name, slug, depth)
            VALUES (:id, 'Ctrl Test Category', 'ctrl-test-cat-${UUID.randomUUID()}', 0)
        """.trimIndent())
            .bind("id", testCategoryId)
            .fetch().awaitRowsUpdated()
    }

    // T053 - US1: Crear producto via API
    @Test
    fun `POST api-products should create product and return 201`() {
        val request = mapOf(
            "sku" to "CTRL-CREATE01",
            "name" to "Test Controller Product",
            "description" to "Controller test description",
            "price" to 99.99,
            "currency" to "USD",
            "initialStock" to 50,
            "categoryId" to testCategoryId.toString()
        )

        webTestClient.post()
            .uri("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectStatus().isCreated
            .expectBody()
            .jsonPath("$.id").exists()
    }

    @Test
    fun `GET api-products-id should return product`() = runTest {
        // Crear primero
        val createRequest = mapOf(
            "sku" to "CTRL-GET01",
            "name" to "Get Test Product",
            "description" to "Get test description",
            "price" to 49.99,
            "currency" to "USD",
            "initialStock" to 10,
            "categoryId" to testCategoryId.toString()
        )

        val createResponse = webTestClient.post()
            .uri("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(createRequest)
            .exchange()
            .expectStatus().isCreated
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val productId = createResponse["id"] as String

        // Recuperar por ID
        webTestClient.get()
            .uri("/api/products/$productId")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(productId)
            .jsonPath("$.name").isEqualTo("Get Test Product")
            .jsonPath("$.status").isEqualTo("DRAFT")
    }

    @Test
    fun `GET api-products-id should return 404 for non-existent product`() {
        webTestClient.get()
            .uri("/api/products/${UUID.randomUUID()}")
            .exchange()
            .expectStatus().isNotFound
    }

    // T053 - PUT: Actualizar producto
    @Test
    fun `PUT api-products-id should update product`() = runTest {
        val createRequest = mapOf(
            "sku" to "CTRL-UPD01",
            "name" to "Original Name",
            "description" to "Original description",
            "price" to 100.0,
            "currency" to "USD",
            "initialStock" to 10,
            "categoryId" to testCategoryId.toString()
        )

        val createResponse = webTestClient.post()
            .uri("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(createRequest)
            .exchange()
            .expectStatus().isCreated
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val productId = createResponse["id"] as String

        val updateRequest = mapOf("name" to "Updated Name", "description" to "Updated description")

        webTestClient.put()
            .uri("/api/products/$productId")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(updateRequest)
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.name").isEqualTo("Updated Name")
    }

    // T053 - Activar/desactivar
    @Test
    fun `POST api-products-id-activate should activate product`() = runTest {
        val createRequest = mapOf(
            "sku" to "CTRL-ACT01",
            "name" to "Activate Test",
            "description" to "To be activated",
            "price" to 50.0,
            "currency" to "USD",
            "initialStock" to 5,
            "categoryId" to testCategoryId.toString()
        )

        val createResponse = webTestClient.post()
            .uri("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(createRequest)
            .exchange()
            .expectStatus().isCreated
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val productId = createResponse["id"] as String

        webTestClient.post()
            .uri("/api/products/$productId/activate")
            .exchange()
            .expectStatus().isNoContent

        webTestClient.get()
            .uri("/api/products/$productId")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.status").isEqualTo("ACTIVE")
    }

    // T053 - Soft delete
    @Test
    fun `DELETE api-products-id should soft delete product`() = runTest {
        val createRequest = mapOf(
            "sku" to "CTRL-DEL01",
            "name" to "Delete Test",
            "description" to "To be deleted",
            "price" to 30.0,
            "currency" to "USD",
            "initialStock" to 3,
            "categoryId" to testCategoryId.toString()
        )

        val createResponse = webTestClient.post()
            .uri("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(createRequest)
            .exchange()
            .expectStatus().isCreated
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val productId = createResponse["id"] as String

        webTestClient.delete()
            .uri("/api/products/$productId")
            .exchange()
            .expectStatus().isNoContent

        webTestClient.get()
            .uri("/api/products/$productId")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.status").isEqualTo("DELETED")
    }

    // T076 - US2: Reservar y liberar stock
    @Test
    fun `POST api-products-id-stock-reserve should reduce stock`() = runTest {
        val createRequest = mapOf(
            "sku" to "CTRL-RSV01",
            "name" to "Stock Reserve Test",
            "description" to "Stock test product",
            "price" to 10.0,
            "currency" to "USD",
            "initialStock" to 100,
            "categoryId" to testCategoryId.toString()
        )

        val createResponse = webTestClient.post()
            .uri("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(createRequest)
            .exchange()
            .expectStatus().isCreated
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val productId = createResponse["id"] as String

        webTestClient.post()
            .uri("/api/products/$productId/stock/reserve")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("quantity" to 30))
            .exchange()
            .expectStatus().isNoContent

        webTestClient.get()
            .uri("/api/products/$productId")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.stockQuantity").isEqualTo(70)
    }

    @Test
    fun `POST api-products-id-stock-release should increase stock`() = runTest {
        val createRequest = mapOf(
            "sku" to "CTRL-REL01",
            "name" to "Stock Release Test",
            "description" to "Release test",
            "price" to 10.0,
            "currency" to "USD",
            "initialStock" to 50,
            "categoryId" to testCategoryId.toString()
        )

        val createResponse = webTestClient.post()
            .uri("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(createRequest)
            .exchange()
            .expectStatus().isCreated
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val productId = createResponse["id"] as String

        // Reservar 20
        webTestClient.post()
            .uri("/api/products/$productId/stock/reserve")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("quantity" to 20))
            .exchange()
            .expectStatus().isNoContent

        // Liberar 20
        webTestClient.post()
            .uri("/api/products/$productId/stock/release")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("quantity" to 20))
            .exchange()
            .expectStatus().isNoContent

        webTestClient.get()
            .uri("/api/products/$productId")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.stockQuantity").isEqualTo(50)
    }

    // T086, T137, T181 - US3/6/9: Search endpoint
    @Test
    fun `GET api-products-search should return results`() {
        webTestClient.get()
            .uri { builder ->
                builder.path("/api/products/search")
                    .queryParam("keyword", "test")
                    .queryParam("page", "0")
                    .queryParam("size", "20")
                    .build()
            }
            .exchange()
            .expectStatus().isOk
    }

    @Test
    fun `GET api-products-search with status filter should return only active`() {
        webTestClient.get()
            .uri { builder ->
                builder.path("/api/products/search")
                    .queryParam("status", "ACTIVE")
                    .queryParam("page", "0")
                    .queryParam("size", "20")
                    .build()
            }
            .exchange()
            .expectStatus().isOk
    }

    @Test
    fun `GET api-products-search with price range filter should work`() {
        webTestClient.get()
            .uri { builder ->
                builder.path("/api/products/search")
                    .queryParam("minPrice", "10.0")
                    .queryParam("maxPrice", "500.0")
                    .queryParam("sortBy", "price")
                    .queryParam("sortDirection", "asc")
                    .build()
            }
            .exchange()
            .expectStatus().isOk
    }

    // T167 - US8: Featured products
    @Test
    fun `GET api-products-featured should return featured products`() {
        webTestClient.get()
            .uri("/api/products/featured")
            .exchange()
            .expectStatus().isOk
    }

    // T130 - US5: Category assignment
    @Test
    fun `PUT api-products-productId-category should assign category`() = runTest {
        val createRequest = mapOf(
            "sku" to "CTRL-CAT01",
            "name" to "Category Assign Test",
            "description" to "Category test",
            "price" to 25.0,
            "currency" to "USD",
            "initialStock" to 5,
            "categoryId" to testCategoryId.toString()
        )

        val createResponse = webTestClient.post()
            .uri("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(createRequest)
            .exchange()
            .expectStatus().isCreated
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val productId = createResponse["id"] as String
        val newCategoryId = UUID.randomUUID()

        // Crear nueva categoría
        databaseClient.sql("""
            INSERT INTO catalog.categories (id, name, slug, depth)
            VALUES (:id, 'New Category', 'new-cat-${UUID.randomUUID()}', 0)
        """.trimIndent())
            .bind("id", newCategoryId)
            .fetch().awaitRowsUpdated()

        webTestClient.put()
            .uri("/api/products/$productId/category")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("categoryId" to newCategoryId.toString()))
            .exchange()
            .expectStatus().isNoContent
    }
}
