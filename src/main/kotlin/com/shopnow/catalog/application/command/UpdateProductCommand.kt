package com.shopnow.catalog.application.command

import java.util.*

data class UpdateProductCommand(
    val productId: UUID,
    val name: String? = null,
    val description: String? = null,
    val price: Double? = null,
    val currency: String? = null
)
