package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.dto.ProductImageDTO
import com.shopnow.catalog.application.dto.toDTO
import com.shopnow.catalog.domain.model.ImageUrl
import com.shopnow.catalog.domain.model.ProductImage
import com.shopnow.catalog.domain.repository.ProductImageRepository
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.catalog.infrastructure.storage.StorageService
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.util.*

@Service
class AddProductImageUseCase(
    private val productRepository: ProductRepository,
    private val productImageRepository: ProductImageRepository,
    private val storageService: StorageService
) {
    suspend fun execute(productId: UUID, file: MultipartFile): ProductImageDTO {
        val product = productRepository.findById(productId)
            ?: throw EntityNotFoundException("Product", productId)

        validateImageFile(file)

        val imageCount = productImageRepository.countByProduct(productId)
        val displayOrder = (imageCount + 1).toInt()

        val key = "products/$productId/${UUID.randomUUID()}.${getExtension(file)}"
        
        val imageUrl = storageService.uploadImage(
            key = key,
            inputStream = file.inputStream,
            contentType = file.contentType ?: "image/jpeg",
            size = file.size
        )

        val image = ProductImage.create(
            productId = productId,
            imageUrl = ImageUrl.of(imageUrl),
            displayOrder = displayOrder
        )

        val saved = productImageRepository.save(image)
        return saved.toDTO()
    }

    private fun validateImageFile(file: MultipartFile) {
        require(!file.isEmpty) { "Image file cannot be empty" }
        val contentType = file.contentType
        require(contentType != null && contentType.startsWith("image/")) {
            "File must be an image (got: $contentType)"
        }
        require(file.size <= MAX_FILE_SIZE) {
            "Image size must be <= ${MAX_FILE_SIZE / (1024 * 1024)}MB"
        }
    }

    private fun getExtension(file: MultipartFile): String {
        val contentType = file.contentType ?: return "jpg"
        return when (contentType) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "jpg"
        }
    }

    companion object {
        private const val MAX_FILE_SIZE = 10L * 1024 * 1024 // 10MB
    }
}

@Service
class GetProductImagesUseCase(
    private val productImageRepository: ProductImageRepository
) {
    suspend fun execute(productId: UUID): List<ProductImageDTO> {
        return productImageRepository.findByProductId(productId)
            .map { it.toDTO() }
            .toList()
    }
}

@Service
class DeleteProductImageUseCase(
    private val productImageRepository: ProductImageRepository,
    private val storageService: StorageService
) {
    suspend fun execute(imageId: UUID) {
        val image = productImageRepository.findById(imageId)
            ?: throw EntityNotFoundException("ProductImage", imageId)

        val key = extractKeyFromUrl(image.getImageUrl().value)
        storageService.deleteImage(key)
        productImageRepository.delete(imageId)
    }

    private fun extractKeyFromUrl(url: String): String {
        return url.substringAfter("/products/")
    }
}
