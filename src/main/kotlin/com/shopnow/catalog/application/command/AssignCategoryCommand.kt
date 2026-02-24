package com.shopnow.catalog.application.command

import java.util.*

data class AssignCategoryCommand(
    val productId: UUID,
    val categoryId: UUID
)
