package com.shopnow.catalog.domain.model.events

import com.shopnow.shared.kernel.domain.BaseDomainEvent
import com.shopnow.shared.kernel.domain.valueobject.Money
import java.util.*

class ProductCreatedEvent(
    aggregateId: UUID,
    val sku: String,
    val name: String,
    val price: Money
) : BaseDomainEvent(aggregateId, "ProductCreated")

class ProductPriceChangedEvent(
    aggregateId: UUID,
    val oldPrice: Money,
    val newPrice: Money
) : BaseDomainEvent(aggregateId, "ProductPriceChanged")

class ProductInfoUpdatedEvent(
    aggregateId: UUID,
    val name: String,
    val description: String
) : BaseDomainEvent(aggregateId, "ProductInfoUpdated")

class ProductActivatedEvent(
    aggregateId: UUID
) : BaseDomainEvent(aggregateId, "ProductActivated")

class ProductDeactivatedEvent(
    aggregateId: UUID
) : BaseDomainEvent(aggregateId, "ProductDeactivated")

class ProductDeletedEvent(
    aggregateId: UUID
) : BaseDomainEvent(aggregateId, "ProductDeleted")

class StockReservedEvent(
    aggregateId: UUID,
    val quantity: Int,
    val remainingStock: Int,
    val reservationId: UUID = UUID.randomUUID()
) : BaseDomainEvent(aggregateId, "StockReserved")

class StockReleasedEvent(
    aggregateId: UUID,
    val quantity: Int,
    val newStockLevel: Int
) : BaseDomainEvent(aggregateId, "StockReleased")

class ProductOutOfStockEvent(
    aggregateId: UUID
) : BaseDomainEvent(aggregateId, "ProductOutOfStock")

class ProductStockLowEvent(
    aggregateId: UUID,
    val currentStock: Int,
    val threshold: Int
) : BaseDomainEvent(aggregateId, "ProductStockLow")

class ProductMarkedAsFeaturedEvent(
    aggregateId: UUID
) : BaseDomainEvent(aggregateId, "ProductMarkedAsFeatured")

class ProductUnmarkedAsFeaturedEvent(
    aggregateId: UUID
) : BaseDomainEvent(aggregateId, "ProductUnmarkedAsFeatured")

class ProductAssignedToCategoryEvent(
    aggregateId: UUID,
    val oldCategoryId: UUID,
    val newCategoryId: UUID
) : BaseDomainEvent(aggregateId, "ProductAssignedToCategory")
