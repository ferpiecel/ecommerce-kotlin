package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.dto.ProductDTO
import com.shopnow.catalog.application.dto.toDTO
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import org.springframework.stereotype.Service
import java.util.*

@Service
class GetProductByIdUseCase(
    private val productRepository: ProductRepository
) {
    suspend fun execute(productId: UUID): ProductDTO {
        val product = productRepository.findById(productId)
            ?: throw EntityNotFoundException("Product", productId)
        return product.toDTO()
    }
}
