package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.dto.CategoryDTO
import com.shopnow.catalog.application.dto.CategoryPathDTO
import com.shopnow.catalog.application.dto.toDTO
import com.shopnow.catalog.domain.repository.CategoryRepository
import com.shopnow.shared.kernel.domain.BusinessRuleViolationException
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.springframework.stereotype.Service
import java.util.*

@Service
class GetCategoryByIdUseCase(
    private val categoryRepository: CategoryRepository
) {
    suspend fun execute(id: UUID): CategoryDTO {
        val category = categoryRepository.findById(id)
            ?: throw EntityNotFoundException("Category", id)
        return category.toDTO()
    }
}

@Service
class GetAllCategoriesUseCase(
    private val categoryRepository: CategoryRepository
) {
    suspend fun execute(): Flow<CategoryDTO> {
        return categoryRepository.findAll().map { it.toDTO() }
    }
}

@Service
class GetCategoryPathUseCase(
    private val categoryRepository: CategoryRepository
) {
    suspend fun execute(categoryId: UUID): CategoryPathDTO {
        val path = categoryRepository.getPath(categoryId).map { it.toDTO() }.toList()
        return CategoryPathDTO(path)
    }
}

@Service
class GetDescendantCategoriesUseCase(
    private val categoryRepository: CategoryRepository
) {
    suspend fun execute(categoryId: UUID): Flow<CategoryDTO> {
        return categoryRepository.getDescendants(categoryId).map { it.toDTO() }
    }
}

@Service
class GetCategoryChildrenUseCase(
    private val categoryRepository: CategoryRepository
) {
    suspend fun execute(parentId: UUID): Flow<CategoryDTO> {
        return categoryRepository.findChildren(parentId).map { it.toDTO() }
    }
}

@Service
class DeleteCategoryUseCase(
    private val categoryRepository: CategoryRepository
) {
    suspend fun execute(categoryId: UUID) {
        val category = categoryRepository.findById(categoryId)
            ?: throw EntityNotFoundException("Category", categoryId)

        val childCount = categoryRepository.countChildren(categoryId)
        if (childCount > 0) {
            throw BusinessRuleViolationException(
                "category-has-children",
                "Category '$categoryId' has $childCount child categories and cannot be deleted"
            )
        }

        val productCount = categoryRepository.countProductsInCategory(categoryId)
        if (productCount > 0) {
            throw BusinessRuleViolationException(
                "category-has-products",
                "Category '$categoryId' contains $productCount products and cannot be deleted"
            )
        }

        category.delete()
        categoryRepository.delete(categoryId)
    }
}
