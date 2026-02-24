package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.AssignCategoryCommand
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import org.springframework.stereotype.Service

@Service
class AssignProductToCategoryUseCase(
    private val productRepository: ProductRepository
) {
    suspend fun execute(command: AssignCategoryCommand) {
        val product = productRepository.findById(command.productId)
            ?: throw EntityNotFoundException("Product", command.productId)

        product.assignToCategory(command.categoryId)
        productRepository.save(product)
    }
}
