package com.shopnow.catalog.domain.model

import com.shopnow.shared.kernel.domain.Entity
import java.time.Instant
import java.util.*

class ProductImage private constructor(
    override val id: UUID,
    val productId: UUID,
    private var imageUrl: ImageUrl,
    private var displayOrder: Int,
    val createdAt: Instant
) : Entity<UUID>() {

    companion object {
        fun create(
            productId: UUID,
            imageUrl: ImageUrl,
            displayOrder: Int
        ): ProductImage {
            require(displayOrder >= 1) { "Display order must be >= 1" }
            return ProductImage(
                id = UUID.randomUUID(),
                productId = productId,
                imageUrl = imageUrl,
                displayOrder = displayOrder,
                createdAt = Instant.now()
            )
        }

        fun reconstitute(
            id: UUID,
            productId: UUID,
            imageUrl: ImageUrl,
            displayOrder: Int,
            createdAt: Instant
        ): ProductImage = ProductImage(
            id = id,
            productId = productId,
            imageUrl = imageUrl,
            displayOrder = displayOrder,
            createdAt = createdAt
        )
    }

    fun changeDisplayOrder(newOrder: Int) {
        require(newOrder >= 1) { "Display order must be >= 1" }
        displayOrder = newOrder
    }

    fun getImageUrl(): ImageUrl = imageUrl
    fun getDisplayOrder(): Int = displayOrder
}
