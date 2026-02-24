package com.shopnow.catalog.application.command

import java.util.*

data class CreateCategoryCommand(
    val name: String,
    val description: String?,
    val parentId: UUID?,
    val slug: String? = null
)

data class UpdateCategoryCommand(
    val categoryId: UUID,
    val name: String,
    val description: String?
)
