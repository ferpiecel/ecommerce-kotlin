package com.shopnow.catalog.domain.model

enum class ProductStatus {
    DRAFT,
    ACTIVE,
    INACTIVE,
    DELETED;

    fun canTransitionTo(newStatus: ProductStatus): Boolean = when (this) {
        DRAFT -> newStatus in setOf(ACTIVE, DELETED)
        ACTIVE -> newStatus in setOf(INACTIVE, DELETED)
        INACTIVE -> newStatus in setOf(ACTIVE, DELETED)
        DELETED -> false
    }
}
