package com.shopnow.shared.kernel.domain

/**
 * Port for publishing domain events to the event store.
 * Implementations are infrastructure adapters.
 */
interface EventPublisher {
    suspend fun publish(events: List<DomainEvent>)
    suspend fun publishOne(event: DomainEvent) = publish(listOf(event))
}
