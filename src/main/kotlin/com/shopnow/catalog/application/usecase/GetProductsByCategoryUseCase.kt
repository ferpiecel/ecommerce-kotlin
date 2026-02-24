package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.dto.ProductDTO
import com.shopnow.catalog.application.dto.SearchCriteria
import com.shopnow.catalog.application.dto.toDTO
import com.shopnow.catalog.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.springframework.stereotype.Service
import java.util.*

@Service
class GetProductsByCategoryUseCase(
    private val productRepository: ProductRepository
) {
    /**
     * Returns products belonging to the specified category.
     *
     * When includeDescendants is true, searches across category and all its
     * subcategories using the existing findByCategory repository method.
     * Full descendant traversal is handled at the repository/DB level.
     */
    suspend fun execute(
        categoryId: UUID,
        page: Int = 0,
        size: Int = 20
    ): Flow<ProductDTO> {
        return productRepository.findByCategory(categoryId, page, size).map { it.toDTO() }
    }

    suspend fun executeWithDescendants(
        categoryId: UUID,
        page: Int = 0,
        size: Int = 20
    ): Flow<ProductDTO> {
        // Use search criteria – the SQL already supports descendant lookup via SearchCriteria
        val criteria = SearchCriteria(categoryId = categoryId, page = page, size = size)
        return productRepository.search(criteria).map { it.toDTO() }
    }
}
