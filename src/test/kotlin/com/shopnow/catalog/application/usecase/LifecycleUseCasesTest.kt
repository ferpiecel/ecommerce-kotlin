package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.model.SKU
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import com.shopnow.shared.kernel.domain.InvalidStateException
import com.shopnow.shared.kernel.domain.valueobject.Money
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.mockk.*
import java.util.*

class LifecycleUseCasesTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val activateUseCase = ActivateProductUseCase(productRepository)
    val deactivateUseCase = DeactivateProductUseCase(productRepository)
    val deleteUseCase = DeleteProductUseCase(productRepository)

    fun createProduct(): Product = Product.create(
        sku = SKU.of("SKU-001"),
        name = "Test Product",
        description = "Desc",
        price = Money.of(99.99, "USD"),
        initialStock = 10,
        categoryId = UUID.randomUUID(),
        slug = Slug.fromName("Test Product")
    )

    beforeTest { clearMocks(productRepository) }

    "activate should transition DRAFT to ACTIVE" {
        val productId = UUID.randomUUID()
        val product = createProduct()

        coEvery { productRepository.findById(productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        activateUseCase.execute(productId)

        coVerify { productRepository.save(any()) }
    }

    "activate should throw when product not found" {
        val productId = UUID.randomUUID()
        coEvery { productRepository.findById(productId) } returns null

        shouldThrow<EntityNotFoundException> {
            activateUseCase.execute(productId)
        }
    }

    "deactivate should transition ACTIVE to INACTIVE" {
        val productId = UUID.randomUUID()
        val product = createProduct()
        product.activate()
        product.clearDomainEvents()

        coEvery { productRepository.findById(productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        deactivateUseCase.execute(productId)

        coVerify { productRepository.save(any()) }
    }

    "deactivate should throw when product is in DRAFT" {
        val productId = UUID.randomUUID()
        val product = createProduct()

        coEvery { productRepository.findById(productId) } returns product

        shouldThrow<InvalidStateException> {
            deactivateUseCase.execute(productId)
        }
    }

    "delete should soft delete a product" {
        val productId = UUID.randomUUID()
        val product = createProduct()

        coEvery { productRepository.findById(productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        deleteUseCase.execute(productId)

        coVerify { productRepository.save(any()) }
    }

    "delete should throw when product not found" {
        val productId = UUID.randomUUID()
        coEvery { productRepository.findById(productId) } returns null

        shouldThrow<EntityNotFoundException> {
            deleteUseCase.execute(productId)
        }
    }
})
