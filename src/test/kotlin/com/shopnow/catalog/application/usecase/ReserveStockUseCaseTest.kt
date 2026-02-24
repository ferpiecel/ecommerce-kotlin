package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.ReserveStockCommand
import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.model.SKU
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import com.shopnow.shared.kernel.domain.InsufficientStockException
import com.shopnow.shared.kernel.domain.valueobject.Money
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import java.util.*

class ReserveStockUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = ReserveStockUseCase(productRepository)

    fun createProduct(stock: Int = 100): Product = Product.create(
        sku = SKU.of("SKU-001"),
        name = "Test Product",
        description = "Desc",
        price = Money.of(99.99, "USD"),
        initialStock = stock,
        categoryId = UUID.randomUUID(),
        slug = Slug.fromName("Test Product")
    )

    beforeTest { clearMocks(productRepository) }

    "should reserve stock when available" {
        val product = createProduct(stock = 100)
        val command = ReserveStockCommand(productId = UUID.randomUUID(), quantity = 30)

        coEvery { productRepository.findById(command.productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        useCase.execute(command)

        product.getStock() shouldBe 70
        coVerify { productRepository.save(any()) }
    }

    "should throw InsufficientStockException when not enough stock" {
        val product = createProduct(stock = 10)
        val command = ReserveStockCommand(productId = UUID.randomUUID(), quantity = 50)

        coEvery { productRepository.findById(command.productId) } returns product

        shouldThrow<InsufficientStockException> {
            useCase.execute(command)
        }
    }

    "should throw EntityNotFoundException when product not found" {
        val command = ReserveStockCommand(productId = UUID.randomUUID(), quantity = 10)

        coEvery { productRepository.findById(command.productId) } returns null

        shouldThrow<EntityNotFoundException> {
            useCase.execute(command)
        }
    }

    "should increment product version on successful reserve" {
        val product = createProduct(stock = 100)
        val command = ReserveStockCommand(productId = UUID.randomUUID(), quantity = 10)

        coEvery { productRepository.findById(command.productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        useCase.execute(command)

        product.getVersion() shouldBe 1
    }

    "should retry when OptimisticLockConflictException is thrown and succeed on retry" {
        val product = createProduct(stock = 100)
        val command = ReserveStockCommand(productId = UUID.randomUUID(), quantity = 10)
        var callCount = 0

        coEvery { productRepository.findById(command.productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers {
            callCount++
            if (callCount == 1) throw com.shopnow.shared.kernel.domain.OptimisticLockConflictException("Product", product.id)
            firstArg()
        }

        useCase.execute(command)

        callCount shouldBe 2
    }

    "should throw OptimisticLockConflictException after MAX_RETRIES exhausted" {
        val product = createProduct(stock = 100)
        val command = ReserveStockCommand(productId = UUID.randomUUID(), quantity = 10)

        coEvery { productRepository.findById(command.productId) } returns product
        coEvery { productRepository.save(any()) } throws com.shopnow.shared.kernel.domain.OptimisticLockConflictException("Product", product.id)

        shouldThrow<com.shopnow.shared.kernel.domain.OptimisticLockConflictException> {
            useCase.execute(command)
        }
    }
})
