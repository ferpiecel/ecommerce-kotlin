package com.shopnow.catalog.infrastructure.persistence

import com.shopnow.catalog.domain.model.ImageUrl
import com.shopnow.catalog.domain.model.ProductImage
import com.shopnow.catalog.domain.repository.ProductImageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.reactive.asFlow
import kotlinx.coroutines.reactive.awaitFirstOrNull
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.*

@Repository
class R2dbcProductImageRepository(
    private val databaseClient: DatabaseClient
) : ProductImageRepository {

    override suspend fun save(image: ProductImage): ProductImage {
        val sql = """
            INSERT INTO catalog.product_images (id, product_id, image_url, display_order, created_at)
            VALUES (:id, :productId, :imageUrl, :displayOrder, :createdAt)
            ON CONFLICT (id) DO UPDATE SET
                image_url = EXCLUDED.image_url,
                display_order = EXCLUDED.display_order
        """.trimIndent()

        databaseClient.sql(sql)
            .bind("id", image.id)
            .bind("productId", image.productId)
            .bind("imageUrl", image.getImageUrl().value)
            .bind("displayOrder", image.getDisplayOrder())
            .bind("createdAt", LocalDateTime.ofInstant(image.createdAt, ZoneOffset.UTC))
            .fetch()
            .awaitRowsUpdated()

        return image
    }

    override suspend fun findById(id: UUID): ProductImage? {
        return databaseClient.sql("SELECT * FROM catalog.product_images WHERE id = :id")
            .bind("id", id)
            .fetch()
            .one()
            .map { row -> mapToProductImage(row) }
            .awaitFirstOrNull()
    }

    override suspend fun findByProductId(productId: UUID): Flow<ProductImage> {
        return databaseClient.sql(
            "SELECT * FROM catalog.product_images WHERE product_id = :productId ORDER BY display_order ASC"
        )
            .bind("productId", productId)
            .fetch()
            .all()
            .map { row -> mapToProductImage(row) }
            .asFlow()
    }

    override suspend fun findPrimaryImage(productId: UUID): ProductImage? {
        return databaseClient.sql(
            "SELECT * FROM catalog.product_images WHERE product_id = :productId AND display_order = 1"
        )
            .bind("productId", productId)
            .fetch()
            .one()
            .map { row -> mapToProductImage(row) }
            .awaitFirstOrNull()
    }

    override suspend fun countByProduct(productId: UUID): Long {
        val count = databaseClient.sql(
            "SELECT COUNT(*) as count FROM catalog.product_images WHERE product_id = :productId"
        )
            .bind("productId", productId)
            .fetch()
            .one()
            .map { row -> (row["count"] as? Number)?.toLong() ?: 0L }
            .awaitFirstOrNull() ?: 0L
        return count
    }

    override suspend fun delete(id: UUID) {
        databaseClient.sql("DELETE FROM catalog.product_images WHERE id = :id")
            .bind("id", id)
            .fetch()
            .awaitRowsUpdated()
    }

    override suspend fun deleteByProductId(productId: UUID) {
        databaseClient.sql("DELETE FROM catalog.product_images WHERE product_id = :productId")
            .bind("productId", productId)
            .fetch()
            .awaitRowsUpdated()
    }

    override suspend fun updateDisplayOrder(id: UUID, newOrder: Int) {
        databaseClient.sql("UPDATE catalog.product_images SET display_order = :newOrder WHERE id = :id")
            .bind("id", id)
            .bind("newOrder", newOrder)
            .fetch()
            .awaitRowsUpdated()
    }

    private fun mapToProductImage(row: Map<String, Any>): ProductImage {
        val createdAt = when (val ts = row["created_at"]) {
            is LocalDateTime -> ts.toInstant(ZoneOffset.UTC)
            is Instant -> ts
            else -> Instant.now()
        }

        return ProductImage.reconstitute(
            id = row["id"] as UUID,
            productId = row["product_id"] as UUID,
            imageUrl = ImageUrl(row["image_url"] as String),
            displayOrder = (row["display_order"] as Number).toInt(),
            createdAt = createdAt
        )
    }
}
