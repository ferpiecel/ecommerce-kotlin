package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.dto.ProductDTO
import com.shopnow.catalog.application.dto.toDTO
import com.shopnow.catalog.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.springframework.stereotype.Service

@Service
class GetFeaturedProductsUseCase(
    private val productRepository: ProductRepository
) {
    suspend fun execute(page: Int = 0, size: Int = 20): Flow<ProductDTO> {
        return productRepository.findFeatured(page, size).map { it.toDTO() }
    }
}
