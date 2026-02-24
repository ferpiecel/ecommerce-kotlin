package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.CreateProductCommand
import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.BusinessRuleViolationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldNotBe
import io.mockk.*
import java.util.*

class CreateProductUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = CreateProductUseCase(productRepository)

    beforeTest { clearMocks(productRepository) }

    "should create product when SKU and slug are unique" {
        val command = CreateProductCommand(
            sku = "SKU-001",
            name = "Test Product",
            description = "A test product",
            price = 99.99,
            currency = "USD",
            initialStock = 100,
            categoryId = UUID.randomUUID()
        )

        coEvery { productRepository.existsBySku("SKU-001") } returns false
        coEvery { productRepository.existsBySlug(any()) } returns false
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        val result = useCase.execute(command)

        result shouldNotBe null
        coVerify { productRepository.save(any()) }
    }

    "should throw when SKU already exists" {
        val command = CreateProductCommand(
            sku = "SKU-001",
            name = "Test Product",
            description = "A test product",
            price = 99.99,
            initialStock = 10,
            categoryId = UUID.randomUUID()
        )

        coEvery { productRepository.existsBySku("SKU-001") } returns true

        shouldThrow<BusinessRuleViolationException> {
            useCase.execute(command)
        }
    }

    "should throw when slug already exists" {
        val command = CreateProductCommand(
            sku = "SKU-002",
            name = "Test Product",
            description = "A test product",
            price = 99.99,
            initialStock = 10,
            categoryId = UUID.randomUUID(),
            slug = "test-product"
        )

        coEvery { productRepository.existsBySku("SKU-002") } returns false
        coEvery { productRepository.existsBySlug("test-product") } returns true

        shouldThrow<BusinessRuleViolationException> {
            useCase.execute(command)
        }
    }

    "should auto-generate slug from name when not provided" {
        val command = CreateProductCommand(
            sku = "SKU-003",
            name = "My Test Product",
            description = "A test product",
            price = 49.99,
            initialStock = 50,
            categoryId = UUID.randomUUID()
        )

        coEvery { productRepository.existsBySku("SKU-003") } returns false
        coEvery { productRepository.existsBySlug("my-test-product") } returns false
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        val result = useCase.execute(command)

        result shouldNotBe null
        coVerify {
            productRepository.existsBySlug("my-test-product")
            productRepository.save(any())
        }
    }
})
