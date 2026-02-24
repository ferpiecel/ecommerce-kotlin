package com.shopnow.catalog.application.usecase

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

class GetFeaturedProductsUseCaseTest : StringSpec({
    val productRepository = mockk<ProductRepository>()
    val useCase = GetFeaturedProductsUseCase(productRepository)

    fun createFeaturedProduct(name: String): Product {
        val product = Product.create(
            sku = SKU.of("SKU-${name.take(5).uppercase()}"),
            name = name,
            description = "Desc",
            price = Money.of(99.99, "USD"),
            initialStock = 100,
            categoryId = UUID.randomUUID(),
            slug = Slug.fromName(name)
        )
        product.activate()
        product.markAsFeatured()
        product.pullDomainEvents()
        return product
    }

    beforeTest { clearMocks(productRepository) }

    "should return only active featured products" {
        val featured = createFeaturedProduct("Featured Laptop")
        coEvery { productRepository.findFeatured(0, 20) } returns flowOf(featured)

        val results = useCase.execute().toList()

        results.size shouldBe 1
        results[0].featured shouldBe true
        results[0].status shouldBe "ACTIVE"
    }

    "should return empty when no featured products" {
        coEvery { productRepository.findFeatured(0, 20) } returns flowOf()

        val results = useCase.execute().toList()

        results.size shouldBe 0
    }

    "should support pagination parameters" {
        coEvery { productRepository.findFeatured(1, 10) } returns flowOf()

        useCase.execute(page = 1, size = 10).toList()

        coVerify { productRepository.findFeatured(1, 10) }
    }
})
