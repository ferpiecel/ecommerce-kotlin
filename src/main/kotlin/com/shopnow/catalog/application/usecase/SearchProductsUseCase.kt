package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.dto.ProductDTO
import com.shopnow.catalog.application.dto.SearchCriteria
import com.shopnow.catalog.application.dto.toDTO
import com.shopnow.catalog.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.springframework.stereotype.Service

@Service
class SearchProductsUseCase(
    private val productRepository: ProductRepository
) {
    suspend fun execute(criteria: SearchCriteria): Flow<ProductDTO> {
        return productRepository.search(criteria).map { it.toDTO() }
    }
}
