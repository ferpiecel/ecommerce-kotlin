package com.shopnow.catalog.infrastructure.persistence

import com.shopnow.catalog.domain.model.ImageUrl
import com.shopnow.catalog.domain.model.ProductImage
import com.shopnow.catalog.domain.model.SKU
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.ProductImageRepository
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.catalog.infrastructure.IntegrationTestBase
import com.shopnow.shared.kernel.domain.valueobject.Money
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated
import com.shopnow.catalog.domain.model.Product
import java.util.*

// T155 - US7: Tests de integración para ProductImageRepository
class R2dbcProductImageRepositoryTest : IntegrationTestBase() {

    @Autowired
    lateinit var productImageRepository: ProductImageRepository

    @Autowired
    lateinit var productRepository: ProductRepository

    @Autowired
    lateinit var databaseClient: DatabaseClient

    private lateinit var testProductId: UUID
    private lateinit var testCategoryId: UUID

    @BeforeEach
    fun setUp() = runTest {
        databaseClient.sql("DELETE FROM catalog.product_images WHERE image_url LIKE '%img-test%'")
            .fetch().awaitRowsUpdated()

        testCategoryId = UUID.randomUUID()
        databaseClient.sql("""
            INSERT INTO catalog.categories (id, name, slug, depth)
            VALUES (:id, 'ImgTest Category', 'imgtest-cat-${UUID.randomUUID()}', 0)
        """.trimIndent())
            .bind("id", testCategoryId)
            .fetch().awaitRowsUpdated()

        val product = Product.create(
            sku = SKU.of("IMG-${UUID.randomUUID().toString().take(8).uppercase()}"),
            name = "Image Test Product",
            description = "Product for image tests",
            price = Money.of(50.0, "USD"),
            initialStock = 10,
            categoryId = testCategoryId,
            slug = Slug.fromName("Image Test Product ${UUID.randomUUID()}")
        )
        productRepository.save(product)
        testProductId = product.id
    }

    private fun createImage(order: Int): ProductImage = ProductImage.create(
        productId = testProductId,
        imageUrl = ImageUrl.of("https://example.com/img-test-$order-${UUID.randomUUID()}.jpg"),
        displayOrder = order
    )

    @Test
    fun `should save and find image by id`() = runTest {
        val image = createImage(1)
        productImageRepository.save(image)

        val found = productImageRepository.findById(image.id)

        found shouldNotBe null
        found!!.id shouldBe image.id
        found.productId shouldBe testProductId
        found.getDisplayOrder() shouldBe 1
    }

    @Test
    fun `should find all images by product id ordered by display_order`() = runTest {
        val img1 = createImage(1)
        val img2 = createImage(2)
        val img3 = createImage(3)
        listOf(img3, img1, img2).forEach { productImageRepository.save(it) }

        val images = productImageRepository.findByProductId(testProductId).toList()

        images.size shouldBe 3
        images.map { it.getDisplayOrder() } shouldBe listOf(1, 2, 3)
    }

    @Test
    fun `should find primary image (display_order = 1)`() = runTest {
        val img1 = createImage(1)
        val img2 = createImage(2)
        listOf(img1, img2).forEach { productImageRepository.save(it) }

        val primary = productImageRepository.findPrimaryImage(testProductId)

        primary shouldNotBe null
        primary!!.getDisplayOrder() shouldBe 1
    }

    @Test
    fun `should count images by product`() = runTest {
        val img1 = createImage(1)
        val img2 = createImage(2)
        listOf(img1, img2).forEach { productImageRepository.save(it) }

        val count = productImageRepository.countByProduct(testProductId)

        count shouldBe 2
    }

    @Test
    fun `should delete image by id`() = runTest {
        val image = createImage(1)
        productImageRepository.save(image)

        productImageRepository.delete(image.id)

        val found = productImageRepository.findById(image.id)
        found shouldBe null
    }

    @Test
    fun `should update display order`() = runTest {
        val image = createImage(1)
        productImageRepository.save(image)

        productImageRepository.updateDisplayOrder(image.id, 5)

        val updated = productImageRepository.findById(image.id)
        updated!!.getDisplayOrder() shouldBe 5
    }

    @Test
    fun `should delete all images by product id`() = runTest {
        val img1 = createImage(1)
        val img2 = createImage(2)
        listOf(img1, img2).forEach { productImageRepository.save(it) }

        productImageRepository.deleteByProductId(testProductId)

        val remaining = productImageRepository.findByProductId(testProductId).toList()
        remaining shouldBe emptyList()
    }
}
