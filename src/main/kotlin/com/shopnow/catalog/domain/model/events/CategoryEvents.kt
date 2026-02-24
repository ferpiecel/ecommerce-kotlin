package com.shopnow.catalog.domain.model.events

import com.shopnow.shared.kernel.domain.BaseDomainEvent
import java.util.*

class CategoryCreatedEvent(
    aggregateId: UUID,
    val name: String,
    val slug: String,
    val parentId: UUID?
) : BaseDomainEvent(aggregateId, "CategoryCreated")

class CategoryUpdatedEvent(
    aggregateId: UUID,
    val name: String,
    val description: String?
) : BaseDomainEvent(aggregateId, "CategoryUpdated")

class CategoryDeletedEvent(
    aggregateId: UUID
) : BaseDomainEvent(aggregateId, "CategoryDeleted")
