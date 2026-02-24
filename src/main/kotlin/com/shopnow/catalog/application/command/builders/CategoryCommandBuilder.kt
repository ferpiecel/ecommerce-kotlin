package com.shopnow.catalog.application.command.builders

import com.shopnow.catalog.application.command.CreateCategoryCommand
import com.shopnow.catalog.application.command.UpdateCategoryCommand
import java.util.*

// T190 - Builder DSL for Category commands (Declarative Programming Principle)

fun createCategory(block: CreateCategoryCommandBuilder.() -> Unit): CreateCategoryCommand =
    CreateCategoryCommandBuilder().apply(block).build()

fun updateCategory(id: UUID, block: UpdateCategoryCommandBuilder.() -> Unit): UpdateCategoryCommand =
    UpdateCategoryCommandBuilder(id).apply(block).build()

class CreateCategoryCommandBuilder {
    var name: String = ""
    var description: String? = null
    var parentId: UUID? = null
    var slug: String? = null

    fun build() = CreateCategoryCommand(
        name = name,
        description = description,
        parentId = parentId,
        slug = slug
    )
}

class UpdateCategoryCommandBuilder(private val categoryId: UUID) {
    var name: String = ""
    var description: String? = null

    fun build() = UpdateCategoryCommand(
        categoryId = categoryId,
        name = name,
        description = description
    )
}
