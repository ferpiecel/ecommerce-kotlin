package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.model.SKU
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.valueobject.Money
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.mockk.*
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import java.util.*

class GetProductsByCategoryUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = GetProductsByCategoryUseCase(productRepository)

    beforeTest { clearMocks(productRepository) }

    "should return products for given category" {
        val categoryId = UUID.randomUUID()
        val products = listOf(
            Product.create(
                sku = SKU.of("SKU-001"), name = "Laptop", description = "Desc",
                price = Money.of(999.99, "USD"), initialStock = 5,
                categoryId = categoryId, slug = Slug.fromName("Laptop")
            )
        )
        coEvery { productRepository.findByCategory(categoryId, 0, 20) } returns products.asFlow()

        val result = useCase.execute(categoryId).toList()

        result shouldHaveSize 1
    }

    "should return empty for category with no products" {
        val categoryId = UUID.randomUUID()
        coEvery { productRepository.findByCategory(categoryId, 0, 20) } returns emptyList<Product>().asFlow()

        val result = useCase.execute(categoryId).toList()

        result shouldHaveSize 0
    }
})
