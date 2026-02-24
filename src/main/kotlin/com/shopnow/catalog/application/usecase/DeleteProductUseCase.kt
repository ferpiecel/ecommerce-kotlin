package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import org.springframework.stereotype.Service
import java.util.*

@Service
class DeleteProductUseCase(
    private val productRepository: ProductRepository,
    private val eventPublisher: com.shopnow.shared.kernel.domain.EventPublisher? = null
) {
    suspend fun execute(productId: UUID) {
        val product = productRepository.findById(productId)
            ?: throw EntityNotFoundException("Product", productId)

        product.markAsDeleted()
        productRepository.save(product)
        eventPublisher?.publish(product.pullDomainEvents())
    }
}
