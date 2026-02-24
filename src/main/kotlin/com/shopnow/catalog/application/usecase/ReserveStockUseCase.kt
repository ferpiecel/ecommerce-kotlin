package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.ReserveStockCommand
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import com.shopnow.shared.kernel.domain.OptimisticLockConflictException
import org.springframework.stereotype.Service

private const val MAX_RETRIES = 3

@Service
class ReserveStockUseCase(
    private val productRepository: ProductRepository,
    private val eventPublisher: com.shopnow.shared.kernel.domain.EventPublisher? = null
) {
    /**
     * Reserves stock for a product with retry logic for optimistic lock conflicts.
     */
    suspend fun execute(command: ReserveStockCommand) {
        var attempt = 0
        while (true) {
            try {
                val product = productRepository.findById(command.productId)
                    ?: throw EntityNotFoundException("Product", command.productId)

                product.reserveStock(command.quantity)
                productRepository.save(product)
                eventPublisher?.publish(product.pullDomainEvents())
                return
            } catch (e: OptimisticLockConflictException) {
                attempt++
                if (attempt >= MAX_RETRIES) throw e
                // small backoff before retry
                kotlinx.coroutines.delay(50L * attempt)
            }
        }
    }
}
