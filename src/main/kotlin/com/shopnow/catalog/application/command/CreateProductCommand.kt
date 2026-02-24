package com.shopnow.catalog.application.command

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive
import java.util.*

data class CreateProductCommand(
    @field:NotBlank val sku: String,
    @field:NotBlank val name: String,
    @field:NotBlank val description: String,
    @field:Positive val price: Double,
    val currency: String = "USD",
    @field:Min(0) val initialStock: Int,
    val categoryId: UUID,
    val slug: String? = null
)
