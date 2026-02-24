package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.dto.SearchCriteria
import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.model.SKU
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.valueobject.Money
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import java.util.*

class SearchProductsUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = SearchProductsUseCase(productRepository)

    fun createProduct(name: String, stock: Int = 100): Product = Product.create(
        sku = SKU.of("SKU-${name.take(5).uppercase()}"),
        name = name,
        description = "Desc for $name",
        price = Money.of(99.99, "USD"),
        initialStock = stock,
        categoryId = UUID.randomUUID(),
        slug = Slug.fromName(name)
    )

    beforeTest { clearMocks(productRepository) }

    "should search products by keyword" {
        val product = createProduct("Laptop Dell")
        val criteria = SearchCriteria(keyword = "laptop")

        coEvery { productRepository.search(criteria) } returns flowOf(product)

        val results = useCase.execute(criteria).toList()

        results.size shouldBe 1
        results[0].name shouldBe "Laptop Dell"
    }

    "should filter products by category" {
        val catId = UUID.randomUUID()
        val product = createProduct("Gaming Laptop")
        val criteria = SearchCriteria(categoryId = catId)

        coEvery { productRepository.search(criteria) } returns flowOf(product)

        val results = useCase.execute(criteria).toList()

        results.size shouldBe 1
    }

    "should filter products by ACTIVE status only" {
        val product = createProduct("Active Product")
        val criteria = SearchCriteria(status = "ACTIVE")

        coEvery { productRepository.search(criteria) } returns flowOf(product)

        val results = useCase.execute(criteria).toList()

        results.size shouldBe 1
        coVerify { productRepository.search(criteria) }
    }

    "should return empty flow when no products match" {
        val criteria = SearchCriteria(keyword = "nonexistent")

        coEvery { productRepository.search(criteria) } returns flowOf()

        val results = useCase.execute(criteria).toList()

        results.size shouldBe 0
    }

    "should support pagination" {
        val criteria = SearchCriteria(page = 2, size = 10)
        coEvery { productRepository.search(criteria) } returns flowOf()

        useCase.execute(criteria).toList()

        coVerify { productRepository.search(criteria) }
    }
})
