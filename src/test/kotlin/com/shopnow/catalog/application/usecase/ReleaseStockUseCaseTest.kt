package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.ReleaseStockCommand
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

class ReleaseStockUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = ReleaseStockUseCase(productRepository)

    fun createProduct(stock: Int = 70): Product = Product.create(
        sku = SKU.of("SKU-001"),
        name = "Test Product",
        description = "Desc",
        price = Money.of(99.99, "USD"),
        initialStock = stock,
        categoryId = UUID.randomUUID(),
        slug = Slug.fromName("Test Product")
    )

    beforeTest { clearMocks(productRepository) }

    "should release stock and increase quantity" {
        val product = createProduct(stock = 70)
        val command = ReleaseStockCommand(productId = UUID.randomUUID(), quantity = 30)

        coEvery { productRepository.findById(command.productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        useCase.execute(command)

        product.getStock() shouldBe 100
        coVerify { productRepository.save(any()) }
    }

    "should throw EntityNotFoundException when product not found" {
        val command = ReleaseStockCommand(productId = UUID.randomUUID(), quantity = 10)

        coEvery { productRepository.findById(command.productId) } returns null

        shouldThrow<EntityNotFoundException> {
            useCase.execute(command)
        }
    }

    "should increment version on stock release" {
        val product = createProduct(stock = 70)
        val command = ReleaseStockCommand(productId = UUID.randomUUID(), quantity = 30)

        coEvery { productRepository.findById(command.productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        useCase.execute(command)

        product.getVersion() shouldBe 1
    }
})
