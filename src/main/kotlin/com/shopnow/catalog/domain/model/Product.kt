package com.shopnow.catalog.domain.model

import com.shopnow.catalog.domain.model.events.*
import com.shopnow.catalog.domain.model.events.ProductImageAddedEvent
import com.shopnow.shared.kernel.domain.AggregateRoot
import com.shopnow.shared.kernel.domain.InsufficientStockException
import com.shopnow.shared.kernel.domain.InvalidStateException
import com.shopnow.shared.kernel.domain.valueobject.Money
import java.time.Instant
import java.util.*

class Product private constructor(
    override val id: UUID,
    val sku: SKU,
    private var name: String,
    private var description: String,
    private var price: Money,
    private var stockQuantity: Int,
    private var status: ProductStatus,
    private var categoryId: UUID,
    val slug: Slug,
    private var featured: Boolean,
    private var version: Long,
    val createdAt: Instant,
    private var updatedAt: Instant
) : AggregateRoot<UUID>() {

    companion object {
        fun create(
            sku: SKU,
            name: String,
            description: String,
            price: Money,
            initialStock: Int,
            categoryId: UUID,
            slug: Slug
        ): Product {
            require(name.isNotBlank()) { "Name cannot be blank" }
            require(description.isNotBlank()) { "Description cannot be blank" }
            require(price.isPositive()) { "Price must be positive" }
            require(initialStock >= 0) { "Initial stock cannot be negative" }

            val now = Instant.now()
            val product = Product(
                id = UUID.randomUUID(),
                sku = sku,
                name = name,
                description = description,
                price = price,
                stockQuantity = initialStock,
                status = ProductStatus.DRAFT,
                categoryId = categoryId,
                slug = slug,
                featured = false,
                version = 0,
                createdAt = now,
                updatedAt = now
            )

            product.registerEvent(ProductCreatedEvent(product.id, sku.value, name, price))
            return product
        }

        /**
         * Reconstruct from persistence (used by infrastructure layer via reflection)
         */
        internal fun reconstitute(
            id: UUID,
            sku: SKU,
            name: String,
            description: String,
            price: Money,
            stockQuantity: Int,
            status: ProductStatus,
            categoryId: UUID,
            slug: Slug,
            featured: Boolean,
            version: Long,
            createdAt: Instant,
            updatedAt: Instant
        ): Product = Product(
            id = id,
            sku = sku,
            name = name,
            description = description,
            price = price,
            stockQuantity = stockQuantity,
            status = status,
            categoryId = categoryId,
            slug = slug,
            featured = featured,
            version = version,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    // --- Pricing ---

    fun changePrice(newPrice: Money) {
        requireNotDeleted("changePrice")
        require(newPrice.isPositive()) { "Price must be positive" }
        val oldPrice = price
        price = newPrice
        touch()
        registerEvent(ProductPriceChangedEvent(id, oldPrice, newPrice))
    }

    // --- Info ---

    fun updateInfo(newName: String, newDescription: String) {
        requireNotDeleted("updateInfo")
        require(newName.isNotBlank()) { "Name cannot be blank" }
        require(newDescription.isNotBlank()) { "Description cannot be blank" }
        name = newName
        description = newDescription
        touch()
        registerEvent(ProductInfoUpdatedEvent(id, name, description))
    }

    // --- Inventory ---

    fun reserveStock(quantity: Int) {
        requireNotDeleted("reserveStock")
        require(quantity > 0) { "Quantity must be positive" }
        if (stockQuantity < quantity) {
            throw InsufficientStockException(id, quantity, stockQuantity)
        }
        stockQuantity -= quantity
        version++
        touch()
        registerEvent(StockReservedEvent(id, quantity, stockQuantity))

        if (stockQuantity == 0) {
            registerEvent(ProductOutOfStockEvent(id))
        } else if (stockQuantity <= StockQuantity.LOW_STOCK_THRESHOLD) {
            registerEvent(ProductStockLowEvent(id, stockQuantity, StockQuantity.LOW_STOCK_THRESHOLD))
        }
    }

    fun releaseStock(quantity: Int) {
        requireNotDeleted("releaseStock")
        require(quantity > 0) { "Quantity must be positive" }
        stockQuantity += quantity
        version++
        touch()
        registerEvent(StockReleasedEvent(id, quantity, stockQuantity))
    }

    // --- Lifecycle ---

    fun activate() {
        if (!status.canTransitionTo(ProductStatus.ACTIVE)) {
            throw InvalidStateException(status.name, "activate")
        }
        status = ProductStatus.ACTIVE
        touch()
        registerEvent(ProductActivatedEvent(id))
    }

    fun deactivate() {
        if (!status.canTransitionTo(ProductStatus.INACTIVE)) {
            throw InvalidStateException(status.name, "deactivate")
        }
        status = ProductStatus.INACTIVE
        touch()
        registerEvent(ProductDeactivatedEvent(id))
    }

    fun markAsDeleted() {
        if (!status.canTransitionTo(ProductStatus.DELETED)) {
            throw InvalidStateException(status.name, "markAsDeleted")
        }
        status = ProductStatus.DELETED
        touch()
        registerEvent(ProductDeletedEvent(id))
    }

    // --- Featured ---

    fun markAsFeatured() {
        requireNotDeleted("markAsFeatured")
        if (!featured) {
            featured = true
            touch()
            registerEvent(ProductMarkedAsFeaturedEvent(id))
        }
    }

    fun unmarkAsFeatured() {
        requireNotDeleted("unmarkAsFeatured")
        if (featured) {
            featured = false
            touch()
            registerEvent(ProductUnmarkedAsFeaturedEvent(id))
        }
    }

    // --- Category ---

    fun assignToCategory(newCategoryId: UUID) {
        requireNotDeleted("assignToCategory")
        if (categoryId != newCategoryId) {
            val oldCategoryId = categoryId
            categoryId = newCategoryId
            touch()
            registerEvent(ProductAssignedToCategoryEvent(id, oldCategoryId, newCategoryId))
        }
    }

    // --- Images ---

    fun addImage(imageId: UUID, imageUrl: String, displayOrder: Int) {
        requireNotDeleted("addImage")
        registerEvent(ProductImageAddedEvent(id, imageId, imageUrl, displayOrder))
    }

    // --- Getters ---

    fun getName(): String = name
    fun getDescription(): String = description
    fun getPrice(): Money = price
    fun getStock(): Int = stockQuantity
    fun getStatus(): ProductStatus = status
    fun getCategoryId(): UUID = categoryId
    fun isFeatured(): Boolean = featured
    fun getVersion(): Long = version
    fun getUpdatedAt(): Instant = updatedAt

    fun hasStock(): Boolean = stockQuantity > 0
    fun isInStock(quantity: Int): Boolean = stockQuantity >= quantity

    // --- Private ---

    private fun requireNotDeleted(operation: String) {
        if (status == ProductStatus.DELETED) {
            throw InvalidStateException(status.name, operation)
        }
    }

    private fun touch() {
        updatedAt = Instant.now()
    }
}
