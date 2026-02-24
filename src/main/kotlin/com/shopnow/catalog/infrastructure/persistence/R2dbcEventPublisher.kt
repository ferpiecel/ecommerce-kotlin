package com.shopnow.catalog.infrastructure.persistence

import com.fasterxml.jackson.databind.ObjectMapper
import com.shopnow.shared.kernel.domain.DomainEvent
import com.shopnow.shared.kernel.domain.EventPublisher
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.stereotype.Component

@Component
class R2dbcEventPublisher(
    private val databaseClient: DatabaseClient,
    private val objectMapper: ObjectMapper
) : EventPublisher {

    override suspend fun publish(events: List<DomainEvent>) {
        for (event in events) {
            val payload = objectMapper.writeValueAsString(event)
            databaseClient.sql("""
                INSERT INTO events.domain_events (
                    id, aggregate_id, aggregate_type, event_type, payload, occurred_at
                ) VALUES (
                    :id, :aggregateId, :aggregateType, :eventType, :payload::jsonb, :occurredAt
                )
            """.trimIndent())
                .bind("id", event.eventId)
                .bind("aggregateId", event.aggregateId)
                .bind("aggregateType", extractAggregateType(event.eventType))
                .bind("eventType", event.eventType)
                .bind("payload", payload)
                .bind("occurredAt", java.time.LocalDateTime.ofInstant(event.occurredAt, java.time.ZoneOffset.UTC))
                .fetch()
                .awaitRowsUpdated()
        }
    }

    private fun extractAggregateType(eventType: String): String = when {
        eventType.startsWith("Product") || eventType.startsWith("Stock") -> "Product"
        eventType.startsWith("Category") -> "Category"
        else -> "Unknown"
    }
}
