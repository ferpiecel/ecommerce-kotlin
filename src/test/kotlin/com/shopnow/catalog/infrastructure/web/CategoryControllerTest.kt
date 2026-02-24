package com.shopnow.catalog.infrastructure.web

import com.shopnow.catalog.infrastructure.IntegrationTestBase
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

// T114 - US4: Integration tests para CategoryController
class CategoryControllerTest : IntegrationTestBase() {

    @Autowired
    lateinit var webTestClient: WebTestClient

    @Autowired
    lateinit var databaseClient: DatabaseClient

    @BeforeEach
    fun setUp() = runTest {
        // Limpiar categorías de test en orden correcto (hijos antes que padres)
        databaseClient.sql("""
            DELETE FROM catalog.categories
            WHERE name LIKE 'CtrlCat%'
            AND id NOT IN (
                SELECT DISTINCT parent_id FROM catalog.categories WHERE parent_id IS NOT NULL
            )
        """.trimIndent())
            .fetch().awaitRowsUpdated()
    }

    @Test
    fun `POST api-categories should create root category`() {
        val request = mapOf(
            "name" to "CtrlCat Electronics",
            "description" to "Electronics category"
        )

        webTestClient.post()
            .uri("/api/categories")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectStatus().isCreated
            .expectBody()
            .jsonPath("$.id").exists()
            .jsonPath("$.name").isEqualTo("CtrlCat Electronics")
            .jsonPath("$.depth").isEqualTo(0)
    }

    @Test
    fun `POST api-categories should create child category with correct depth`() = runTest {
        // Crear categoría padre
        val parentRequest = mapOf("name" to "CtrlCat Parent ${UUID.randomUUID()}")
        val parentResponse = webTestClient.post()
            .uri("/api/categories")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(parentRequest)
            .exchange()
            .expectStatus().isCreated
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val parentId = parentResponse["id"] as String

        // Crear categoría hija
        val childRequest = mapOf(
            "name" to "CtrlCat Child ${UUID.randomUUID()}",
            "parentId" to parentId
        )

        webTestClient.post()
            .uri("/api/categories")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(childRequest)
            .exchange()
            .expectStatus().isCreated
            .expectBody()
            .jsonPath("$.depth").isEqualTo(1)
            .jsonPath("$.parentId").isEqualTo(parentId)
    }

    @Test
    fun `GET api-categories-id should return category`() = runTest {
        val request = mapOf("name" to "CtrlCat GetTest ${UUID.randomUUID()}")
        val createResponse = webTestClient.post()
            .uri("/api/categories")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val categoryId = createResponse["id"] as String

        webTestClient.get()
            .uri("/api/categories/$categoryId")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(categoryId)
    }

    @Test
    fun `GET api-categories-id should return 404 for non-existent category`() {
        webTestClient.get()
            .uri("/api/categories/${UUID.randomUUID()}")
            .exchange()
            .expectStatus().isNotFound
    }

    @Test
    fun `PUT api-categories-id should update category`() = runTest {
        val createResponse = webTestClient.post()
            .uri("/api/categories")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("name" to "CtrlCat UpdateTest ${UUID.randomUUID()}"))
            .exchange()
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val categoryId = createResponse["id"] as String

        webTestClient.put()
            .uri("/api/categories/$categoryId")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("name" to "Updated Category Name", "description" to "New desc"))
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.name").isEqualTo("Updated Category Name")
    }

    @Test
    fun `GET api-categories should return all categories`() {
        webTestClient.get()
            .uri("/api/categories")
            .exchange()
            .expectStatus().isOk
    }

    @Test
    fun `GET api-categories-id-path should return path from root`() = runTest {
        val parent = webTestClient.post()
            .uri("/api/categories")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("name" to "CtrlCat PathParent ${UUID.randomUUID()}"))
            .exchange()
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val parentId = parent["id"] as String

        val child = webTestClient.post()
            .uri("/api/categories")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("name" to "CtrlCat PathChild ${UUID.randomUUID()}", "parentId" to parentId))
            .exchange()
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val childId = child["id"] as String

        webTestClient.get()
            .uri("/api/categories/$childId/path")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.categories").isArray
    }

    @Test
    fun `DELETE api-categories-id should delete empty category`() = runTest {
        val createResponse = webTestClient.post()
            .uri("/api/categories")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("name" to "CtrlCat DeleteTest ${UUID.randomUUID()}"))
            .exchange()
            .expectBody<Map<String, Any>>()
            .returnResult().responseBody!!

        val categoryId = createResponse["id"] as String

        webTestClient.delete()
            .uri("/api/categories/$categoryId")
            .exchange()
            .expectStatus().isNoContent
    }
}
