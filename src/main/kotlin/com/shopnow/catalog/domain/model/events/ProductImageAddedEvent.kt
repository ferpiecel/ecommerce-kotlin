package com.shopnow.catalog.domain.model.events

import com.shopnow.shared.kernel.domain.BaseDomainEvent
import java.util.*

class ProductImageAddedEvent(
    aggregateId: UUID,
    val imageId: UUID,
    val imageUrl: String,
    val displayOrder: Int
) : BaseDomainEvent(aggregateId, "ProductImageAdded")
