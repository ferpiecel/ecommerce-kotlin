package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import org.springframework.stereotype.Service
import java.util.*

@Service
class DeactivateProductUseCase(
    private val productRepository: ProductRepository
) {
    suspend fun execute(productId: UUID) {
        val product = productRepository.findById(productId)
            ?: throw EntityNotFoundException("Product", productId)

        product.deactivate()
        productRepository.save(product)
    }
}
