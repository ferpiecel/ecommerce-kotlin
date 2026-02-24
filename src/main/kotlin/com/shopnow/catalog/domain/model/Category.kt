package com.shopnow.catalog.domain.model

import com.shopnow.catalog.domain.model.events.CategoryCreatedEvent
import com.shopnow.catalog.domain.model.events.CategoryDeletedEvent
import com.shopnow.catalog.domain.model.events.CategoryUpdatedEvent
import com.shopnow.shared.kernel.domain.AggregateRoot
import java.time.Instant
import java.util.*

/**
 * Category Aggregate Root
 *
 * Represents a product category in the catalog.
 * Supports hierarchical structure (tree) via parentId.
 */
class Category private constructor(
    override val id: UUID,
    private var name: String,
    private var description: String?,
    val parentId: UUID?,
    val depth: Int,
    val slug: Slug,
    val createdAt: Instant,
    private var updatedAt: Instant
) : AggregateRoot<UUID>() {

    companion object {
        fun create(
            name: String,
            description: String?,
            parentId: UUID?,
            parentDepth: Int,
            slug: Slug
        ): Category {
            require(name.isNotBlank()) { "Category name cannot be blank" }

            val now = Instant.now()
            val depth = if (parentId == null) 0 else parentDepth + 1
            val category = Category(
                id = UUID.randomUUID(),
                name = name,
                description = description,
                parentId = parentId,
                depth = depth,
                slug = slug,
                createdAt = now,
                updatedAt = now
            )
            category.registerEvent(CategoryCreatedEvent(category.id, name, slug.value, parentId))
            return category
        }

        /**
         * Reconstruct from persistence
         */
        fun reconstitute(
            id: UUID,
            name: String,
            description: String?,
            parentId: UUID?,
            depth: Int,
            slug: Slug,
            createdAt: Instant,
            updatedAt: Instant
        ): Category = Category(
            id = id,
            name = name,
            description = description,
            parentId = parentId,
            depth = depth,
            slug = slug,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    /**
     * Update name and description (FR-041).
     */
    fun updateInfo(newName: String, newDescription: String?) {
        require(newName.isNotBlank()) { "Category name cannot be blank" }
        name = newName
        description = newDescription
        touch()
        registerEvent(CategoryUpdatedEvent(id, name, description))
    }

    fun delete() {
        touch()
        registerEvent(CategoryDeletedEvent(id))
    }

    // --- Getters ---

    fun getName(): String = name
    fun getDescription(): String? = description
    fun getUpdatedAt(): Instant = updatedAt

    private fun touch() {
        updatedAt = Instant.now()
    }
}
