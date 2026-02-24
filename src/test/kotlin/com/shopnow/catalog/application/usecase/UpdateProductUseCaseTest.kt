package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.UpdateProductCommand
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

class UpdateProductUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = UpdateProductUseCase(productRepository)

    beforeTest { clearMocks(productRepository) }

    "should update product name and description" {
        val productId = UUID.randomUUID()
        val product = Product.create(
            sku = SKU.of("SKU-001"),
            name = "Old Name",
            description = "Old Desc",
            price = Money.of(99.99, "USD"),
            initialStock = 10,
            categoryId = UUID.randomUUID(),
            slug = Slug.fromName("Old Name")
        )

        coEvery { productRepository.findById(productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        val command = UpdateProductCommand(
            productId = productId,
            name = "New Name",
            description = "New Desc"
        )

        val result = useCase.execute(command)

        result.name shouldBe "New Name"
        result.description shouldBe "New Desc"
    }

    "should update product price" {
        val productId = UUID.randomUUID()
        val product = Product.create(
            sku = SKU.of("SKU-001"),
            name = "Product",
            description = "Desc",
            price = Money.of(99.99, "USD"),
            initialStock = 10,
            categoryId = UUID.randomUUID(),
            slug = Slug.fromName("Product")
        )

        coEvery { productRepository.findById(productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        val command = UpdateProductCommand(
            productId = productId,
            price = 149.99
        )

        val result = useCase.execute(command)

        result.price shouldBe 149.99
    }

    "should throw when product not found" {
        val productId = UUID.randomUUID()
        coEvery { productRepository.findById(productId) } returns null

        shouldThrow<EntityNotFoundException> {
            useCase.execute(UpdateProductCommand(productId = productId, name = "X"))
        }
    }
})
