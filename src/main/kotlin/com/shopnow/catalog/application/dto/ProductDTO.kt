package com.shopnow.catalog.application.dto

import com.shopnow.catalog.domain.model.Product
import java.util.*

data class ProductDTO(
    val id: UUID,
    val sku: String,
    val name: String,
    val description: String,
    val price: Double,
    val currency: String,
    val stockQuantity: Int,
    val categoryId: UUID,
    val slug: String,
    val status: String,
    val featured: Boolean
)

fun Product.toDTO(): ProductDTO = ProductDTO(
    id = id,
    sku = sku.value,
    name = getName(),
    description = getDescription(),
    price = getPrice().amount.toDouble(),
    currency = getPrice().currency.currencyCode,
    stockQuantity = getStock(),
    categoryId = getCategoryId(),
    slug = slug.value,
    status = getStatus().name,
    featured = isFeatured()
)
