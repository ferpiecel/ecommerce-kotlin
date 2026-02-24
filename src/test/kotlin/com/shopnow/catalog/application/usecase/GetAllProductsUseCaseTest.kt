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

class GetAllProductsUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = GetAllProductsUseCase(productRepository)

    beforeTest { clearMocks(productRepository) }

    fun makeProduct(skuValue: String, name: String): Product = Product.create(
        sku = SKU.of(skuValue),
        name = name,
        description = "Descripción",
        price = Money.of(99.99, "USD"),
        initialStock = 10,
        categoryId = UUID.randomUUID(),
        slug = Slug.fromName(name)
    )

    "should return empty list when no products" {
        coEvery { productRepository.findAll(0, 20) } returns emptyList<Product>().asFlow()

        val result = useCase.execute().toList()

        result shouldHaveSize 0
    }

    "should return all products as DTOs" {
        val products = listOf(
            makeProduct("SKU-001", "Product One"),
            makeProduct("SKU-002", "Product Two"),
            makeProduct("SKU-003", "Product Three")
        )
        coEvery { productRepository.findAll(0, 20) } returns products.asFlow()

        val result = useCase.execute().toList()

        result shouldHaveSize 3
    }

    "should respect page and size parameters" {
        coEvery { productRepository.findAll(1, 10) } returns emptyList<Product>().asFlow()

        useCase.execute(page = 1, size = 10).toList()

        coVerify { productRepository.findAll(1, 10) }
    }
})
