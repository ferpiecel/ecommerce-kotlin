package com.shopnow.catalog.application.dto

import java.util.*

data class SearchCriteria(
    val keyword: String? = null,
    val categoryId: UUID? = null,
    val status: String? = null,
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val inStock: Boolean? = null,
    val sortBy: String? = null,        // createdAt, price, relevance
    val sortDirection: String? = null, // asc, desc
    val page: Int = 0,
    val size: Int = 20
)
