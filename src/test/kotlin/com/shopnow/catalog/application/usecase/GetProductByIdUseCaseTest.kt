package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.model.SKU
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import com.shopnow.shared.kernel.domain.valueobject.Money
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import java.util.*

class GetProductByIdUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = GetProductByIdUseCase(productRepository)

    beforeTest { clearMocks(productRepository) }

    "should return product DTO when found" {
        val productId = UUID.randomUUID()
        val product = Product.create(
            sku = SKU.of("SKU-001"),
            name = "Test Product",
            description = "Description",
            price = Money.of(99.99, "USD"),
            initialStock = 100,
            categoryId = UUID.randomUUID(),
            slug = Slug.fromName("Test Product")
        )

        coEvery { productRepository.findById(productId) } returns product

        val dto = useCase.execute(productId)

        dto.name shouldBe "Test Product"
        dto.sku shouldBe "SKU-001"
    }

    "should throw EntityNotFoundException when not found" {
        val productId = UUID.randomUUID()
        coEvery { productRepository.findById(productId) } returns null

        shouldThrow<EntityNotFoundException> {
            useCase.execute(productId)
        }
    }
})
