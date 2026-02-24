package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.AssignCategoryCommand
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

class AssignProductToCategoryUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = AssignProductToCategoryUseCase(productRepository)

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

    "should assign product to new category" {
        val product = createProduct()
        val newCategoryId = UUID.randomUUID()
        val command = AssignCategoryCommand(productId = UUID.randomUUID(), categoryId = newCategoryId)

        coEvery { productRepository.findById(command.productId) } returns product
        coEvery { productRepository.save(any()) } coAnswers { firstArg() }

        useCase.execute(command)

        product.getCategoryId() shouldBe newCategoryId
        coVerify { productRepository.save(any()) }
    }

    "should throw EntityNotFoundException when product not found" {
        val command = AssignCategoryCommand(productId = UUID.randomUUID(), categoryId = UUID.randomUUID())

        coEvery { productRepository.findById(command.productId) } returns null

        shouldThrow<EntityNotFoundException> {
            useCase.execute(command)
        }
    }
})
