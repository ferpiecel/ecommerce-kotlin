package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.domain.model.ImageUrl
import com.shopnow.catalog.domain.model.ProductImage
import com.shopnow.catalog.domain.repository.ProductImageRepository
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.mockk.*
import kotlinx.coroutines.flow.asFlow
import java.time.Instant
import java.util.*

class ProductImageUseCasesTest : StringSpec({
    val productImageRepository = mockk<ProductImageRepository>()

    beforeTest { clearMocks(productImageRepository) }

    fun makeImage(order: Int = 1): ProductImage = ProductImage.reconstitute(
        id = UUID.randomUUID(),
        productId = UUID.randomUUID(),
        imageUrl = ImageUrl.of("https://example.com/image$order.jpg"),
        displayOrder = order,
        createdAt = Instant.now()
    )

    "GetProductImagesUseCase should return all images for a product" {
        val productId = UUID.randomUUID()
        val images = listOf(makeImage(1), makeImage(2), makeImage(3))
        val useCase = GetProductImagesUseCase(productImageRepository)

        coEvery { productImageRepository.findByProductId(productId) } returns images.asFlow()

        val result = useCase.execute(productId)

        result shouldHaveSize 3
    }

    "GetProductImagesUseCase should return empty list when no images" {
        val productId = UUID.randomUUID()
        val useCase = GetProductImagesUseCase(productImageRepository)

        coEvery { productImageRepository.findByProductId(productId) } returns emptyList<ProductImage>().asFlow()

        val result = useCase.execute(productId)

        result shouldHaveSize 0
    }

    "DeleteProductImageUseCase should delete when image exists" {
        val storageService = mockk<com.shopnow.catalog.infrastructure.storage.StorageService>()
        val useCase = DeleteProductImageUseCase(productImageRepository, storageService)
        val imageId = UUID.randomUUID()
        val image = makeImage(1)

        coEvery { productImageRepository.findById(imageId) } returns image
        coEvery { storageService.deleteImage(any()) } returns Unit
        coEvery { productImageRepository.delete(imageId) } returns Unit

        useCase.execute(imageId)

        coVerify { productImageRepository.delete(imageId) }
    }

    "DeleteProductImageUseCase should throw when image not found" {
        val storageService = mockk<com.shopnow.catalog.infrastructure.storage.StorageService>()
        val useCase = DeleteProductImageUseCase(productImageRepository, storageService)
        val imageId = UUID.randomUUID()

        coEvery { productImageRepository.findById(imageId) } returns null

        shouldThrow<EntityNotFoundException> {
            useCase.execute(imageId)
        }
    }

    "UpdateProductImageOrderUseCase should update order when image exists" {
        val useCase = UpdateProductImageOrderUseCase(productImageRepository)
        val imageId = UUID.randomUUID()
        val image = makeImage(1)

        coEvery { productImageRepository.findById(imageId) } returns image
        coEvery { productImageRepository.updateDisplayOrder(imageId, 3) } returns Unit

        useCase.execute(imageId, 3)

        coVerify { productImageRepository.updateDisplayOrder(imageId, 3) }
    }

    "UpdateProductImageOrderUseCase should throw when image not found" {
        val useCase = UpdateProductImageOrderUseCase(productImageRepository)
        val imageId = UUID.randomUUID()

        coEvery { productImageRepository.findById(imageId) } returns null

        shouldThrow<EntityNotFoundException> {
            useCase.execute(imageId, 2)
        }
    }
})
