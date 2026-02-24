package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.CreateCategoryCommand
import com.shopnow.catalog.application.dto.CategoryDTO
import com.shopnow.catalog.application.dto.toDTO
import com.shopnow.catalog.domain.model.Category
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.CategoryRepository
import com.shopnow.shared.kernel.domain.BusinessRuleViolationException
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import org.springframework.stereotype.Service

@Service
class CreateCategoryUseCase(
    private val categoryRepository: CategoryRepository
) {
    suspend fun execute(command: CreateCategoryCommand): CategoryDTO {
        // Determine slug
        val slug = if (command.slug != null) {
            Slug(command.slug)
        } else {
            Slug.fromName(command.name)
        }

        if (categoryRepository.existsBySlug(slug.value)) {
            throw BusinessRuleViolationException("category-slug-uniqueness", "Slug '${slug.value}' is already taken")
        }

        // Determine parent depth
        val parentDepth = if (command.parentId != null) {
            val parent = categoryRepository.findById(command.parentId)
                ?: throw EntityNotFoundException("Category", command.parentId)
            parent.depth
        } else 0

        val category = Category.create(
            name = command.name,
            description = command.description,
            parentId = command.parentId,
            parentDepth = parentDepth,
            slug = slug
        )

        return categoryRepository.save(category).toDTO()
    }
}
