package com.shopnow.catalog.application.dto

import com.shopnow.catalog.domain.model.ProductImage
import java.util.*

data class ProductImageDTO(
    val id: UUID,
    val productId: UUID,
    val imageUrl: String,
    val displayOrder: Int,
    val createdAt: String
)

fun ProductImage.toDTO(): ProductImageDTO = ProductImageDTO(
    id = id,
    productId = productId,
    imageUrl = getImageUrl().value,
    displayOrder = getDisplayOrder(),
    createdAt = createdAt.toString()
)
