package com.shopnow.catalog.application.dto

import com.shopnow.catalog.domain.model.Category
import java.time.Instant
import java.util.*

data class CategoryDTO(
    val id: UUID,
    val name: String,
    val description: String?,
    val parentId: UUID?,
    val depth: Int,
    val slug: String
)

data class CategoryPathDTO(
    val categories: List<CategoryDTO>
)

fun Category.toDTO(): CategoryDTO = CategoryDTO(
    id = id,
    name = getName(),
    description = getDescription(),
    parentId = parentId,
    depth = depth,
    slug = slug.value
)
