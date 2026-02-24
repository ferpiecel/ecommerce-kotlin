package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.domain.repository.ProductImageRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import org.springframework.stereotype.Service
import java.util.*

@Service
class UpdateProductImageOrderUseCase(
    private val productImageRepository: ProductImageRepository
) {
    suspend fun execute(imageId: UUID, newOrder: Int) {
        require(newOrder >= 1) { "Display order must be >= 1" }
        productImageRepository.findById(imageId)
            ?: throw EntityNotFoundException("ProductImage", imageId)
        productImageRepository.updateDisplayOrder(imageId, newOrder)
    }
}
