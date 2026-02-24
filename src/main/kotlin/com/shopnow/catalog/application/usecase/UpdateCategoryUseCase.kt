package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.UpdateCategoryCommand
import com.shopnow.catalog.application.dto.CategoryDTO
import com.shopnow.catalog.application.dto.toDTO
import com.shopnow.catalog.domain.repository.CategoryRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import org.springframework.stereotype.Service

@Service
class UpdateCategoryUseCase(
    private val categoryRepository: CategoryRepository
) {
    suspend fun execute(command: UpdateCategoryCommand): CategoryDTO {
        val category = categoryRepository.findById(command.categoryId)
            ?: throw EntityNotFoundException("Category", command.categoryId)

        category.updateInfo(command.name, command.description)

        return categoryRepository.save(category).toDTO()
    }
}
