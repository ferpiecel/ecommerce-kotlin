package com.shopnow.catalog.domain.service

import com.shopnow.catalog.domain.repository.CategoryRepository
import java.util.*

/**
 * CategoryTreeService – Domain Service
 *
 * Validates that creating a parent-child relationship will not introduce
 * a cycle in the category hierarchy.
 */
class CategoryTreeService(
    private val categoryRepository: CategoryRepository
) {
    /**
     * Validates that setting [candidateParentId] as parent of [categoryId] won't create a cycle.
     *
     * A cycle exists when [categoryId] is an ancestor of [candidateParentId].
     * Walks up the ancestor chain of [candidateParentId] and checks if we ever reach [categoryId].
     *
     * @throws IllegalStateException if a cycle would be introduced.
     */
    suspend fun validateNoCycle(categoryId: UUID, candidateParentId: UUID) {
        var parentId: UUID? = candidateParentId
        val visited = mutableSetOf<UUID>()

        while (parentId != null) {
            if (parentId == categoryId) {
                throw IllegalStateException(
                    "Setting category '$candidateParentId' as parent of '$categoryId' would create a cycle"
                )
            }
            if (!visited.add(parentId)) break // cycle in existing data – should not happen

            val parent = categoryRepository.findById(parentId) ?: break
            parentId = parent.parentId
        }
    }
}
