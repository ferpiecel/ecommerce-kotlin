package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.ReleaseStockCommand
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import org.springframework.stereotype.Service

@Service
class ReleaseStockUseCase(
    private val productRepository: ProductRepository
) {
    suspend fun execute(command: ReleaseStockCommand) {
        val product = productRepository.findById(command.productId)
            ?: throw EntityNotFoundException("Product", command.productId)

        product.releaseStock(command.quantity)
        productRepository.save(product)
    }
}
