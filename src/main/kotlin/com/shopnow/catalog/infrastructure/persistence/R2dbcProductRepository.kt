package com.shopnow.catalog.infrastructure.persistence

import com.shopnow.catalog.application.dto.SearchCriteria
import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.model.ProductStatus
import com.shopnow.catalog.domain.model.SKU
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.catalog.infrastructure.persistence.dsl.ProductQueryBuilder
import com.shopnow.shared.kernel.domain.OptimisticLockConflictException
import com.shopnow.shared.kernel.domain.valueobject.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.reactive.asFlow
import kotlinx.coroutines.reactive.awaitFirstOrNull
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.*

@Repository
class R2dbcProductRepository(
    private val databaseClient: DatabaseClient,
    private val productQueryBuilder: ProductQueryBuilder = ProductQueryBuilder()
) : ProductRepository {

    companion object {
        private const val SELECT_COLUMNS = """
            id, sku, name, description, price_amount, price_currency,
            stock_quantity, category_id, slug, status, is_featured,
            version, created_at, updated_at
        """
    }

    override suspend fun save(product: Product): Product {
        val existing = findById(product.id)

        return if (existing == null) {
            insertProduct(product)
        } else {
            updateProductWithOptimisticLock(product, existing.getVersion())
        }
    }

    private suspend fun insertProduct(product: Product): Product {
        val sql = """
            INSERT INTO catalog.products (
                id, sku, name, description, price_amount, price_currency,
                stock_quantity, category_id, slug, status, is_featured, version,
                created_at, updated_at
            ) VALUES (
                :id, :sku, :name, :description, :priceAmount, :priceCurrency,
                :stockQuantity, :categoryId, :slug, :status, :isFeatured, :version,
                :createdAt, :updatedAt
            )
        """.trimIndent()

        databaseClient.sql(sql)
            .bind("id", product.id)
            .bind("sku", product.sku.value)
            .bind("name", product.getName())
            .bind("description", product.getDescription())
            .bind("priceAmount", product.getPrice().amount)
            .bind("priceCurrency", product.getPrice().currency.currencyCode)
            .bind("stockQuantity", product.getStock())
            .bind("categoryId", product.getCategoryId())
            .bind("slug", product.slug.value)
            .bind("status", product.getStatus().name)
            .bind("isFeatured", product.isFeatured())
            .bind("version", product.getVersion())
            .bind("createdAt", LocalDateTime.ofInstant(product.createdAt, ZoneOffset.UTC))
            .bind("updatedAt", LocalDateTime.ofInstant(product.getUpdatedAt(), ZoneOffset.UTC))
            .fetch()
            .awaitRowsUpdated()

        return product
    }

    private suspend fun updateProductWithOptimisticLock(product: Product, oldVersion: Long): Product {
        val sql = """
            UPDATE catalog.products SET
                name = :name,
                description = :description,
                price_amount = :priceAmount,
                price_currency = :priceCurrency,
                stock_quantity = :stockQuantity,
                category_id = :categoryId,
                status = :status,
                is_featured = :isFeatured,
                version = :newVersion,
                updated_at = :updatedAt
            WHERE id = :id AND version = :oldVersion
        """.trimIndent()

        val rowsUpdated = databaseClient.sql(sql)
            .bind("id", product.id)
            .bind("name", product.getName())
            .bind("description", product.getDescription())
            .bind("priceAmount", product.getPrice().amount)
            .bind("priceCurrency", product.getPrice().currency.currencyCode)
            .bind("stockQuantity", product.getStock())
            .bind("categoryId", product.getCategoryId())
            .bind("status", product.getStatus().name)
            .bind("isFeatured", product.isFeatured())
            .bind("newVersion", product.getVersion())
            .bind("oldVersion", oldVersion)
            .bind("updatedAt", LocalDateTime.ofInstant(product.getUpdatedAt(), ZoneOffset.UTC))
            .fetch()
            .awaitRowsUpdated()

        if (rowsUpdated == 0L) {
            throw OptimisticLockConflictException("Product", product.id)
        }

        return product
    }

    override suspend fun findById(id: UUID): Product? {
        return databaseClient.sql("SELECT $SELECT_COLUMNS FROM catalog.products WHERE id = :id")
            .bind("id", id)
            .fetch()
            .one()
            .map { row -> mapToProduct(row) }
            .awaitFirstOrNull()
    }

    override suspend fun findBySku(sku: String): Product? {
        return databaseClient.sql("SELECT $SELECT_COLUMNS FROM catalog.products WHERE sku = :sku")
            .bind("sku", sku)
            .fetch()
            .one()
            .map { row -> mapToProduct(row) }
            .awaitFirstOrNull()
    }

    override suspend fun findBySlug(slug: String): Product? {
        return databaseClient.sql("SELECT $SELECT_COLUMNS FROM catalog.products WHERE slug = :slug")
            .bind("slug", slug)
            .fetch()
            .one()
            .map { row -> mapToProduct(row) }
            .awaitFirstOrNull()
    }

    override suspend fun findAll(page: Int, size: Int): Flow<Product> {
        val sql = """
            SELECT $SELECT_COLUMNS FROM catalog.products
            WHERE status != 'DELETED'
            ORDER BY created_at DESC
            LIMIT :limit OFFSET :offset
        """.trimIndent()

        return databaseClient.sql(sql)
            .bind("limit", size)
            .bind("offset", page * size)
            .fetch()
            .all()
            .map { row -> mapToProduct(row) }
            .asFlow()
    }

    override suspend fun findByCategory(categoryId: UUID, page: Int, size: Int): Flow<Product> {
        val sql = """
            SELECT $SELECT_COLUMNS FROM catalog.products
            WHERE category_id = :categoryId AND status = 'ACTIVE'
            ORDER BY created_at DESC
            LIMIT :limit OFFSET :offset
        """.trimIndent()

        return databaseClient.sql(sql)
            .bind("categoryId", categoryId)
            .bind("limit", size)
            .bind("offset", page * size)
            .fetch()
            .all()
            .map { row -> mapToProduct(row) }
            .asFlow()
    }

    override suspend fun findFeatured(page: Int, size: Int): Flow<Product> {
        val sql = """
            SELECT $SELECT_COLUMNS FROM catalog.products
            WHERE is_featured = true AND status = 'ACTIVE'
            ORDER BY created_at DESC
            LIMIT :limit OFFSET :offset
        """.trimIndent()

        return databaseClient.sql(sql)
            .bind("limit", size)
            .bind("offset", page * size)
            .fetch()
            .all()
            .map { row -> mapToProduct(row) }
            .asFlow()
    }

    override suspend fun searchByName(query: String, page: Int, size: Int): Flow<Product> {
        val sql = """
            SELECT $SELECT_COLUMNS FROM catalog.products
            WHERE to_tsvector('english', name) @@ plainto_tsquery('english', :query)
              AND status != 'DELETED'
            ORDER BY created_at DESC
            LIMIT :limit OFFSET :offset
        """.trimIndent()

        return databaseClient.sql(sql)
            .bind("query", query)
            .bind("limit", size)
            .bind("offset", page * size)
            .fetch()
            .all()
            .map { row -> mapToProduct(row) }
            .asFlow()
    }

    override suspend fun search(criteria: SearchCriteria): Flow<Product> {
        val (sql, params) = productQueryBuilder.build(criteria)
        var spec = databaseClient.sql(sql)
        for ((key, value) in params) {
            spec = if (value == null) spec.bindNull(key, Any::class.java) else spec.bind(key, value)
        }
        return spec.fetch().all().map { row -> mapToProduct(row) }.asFlow()
    }

    override suspend fun delete(id: UUID) {
        databaseClient.sql("DELETE FROM catalog.products WHERE id = :id")
            .bind("id", id)
            .fetch()
            .awaitRowsUpdated()
    }

    override suspend fun existsBySku(sku: String): Boolean {
        val count = databaseClient.sql("SELECT COUNT(*) as count FROM catalog.products WHERE sku = :sku")
            .bind("sku", sku)
            .fetch()
            .one()
            .map { row -> (row["count"] as? Number)?.toLong() ?: 0L }
            .awaitFirstOrNull() ?: 0L
        return count > 0
    }

    override suspend fun existsBySlug(slug: String): Boolean {
        val count = databaseClient.sql("SELECT COUNT(*) as count FROM catalog.products WHERE slug = :slug")
            .bind("slug", slug)
            .fetch()
            .one()
            .map { row -> (row["count"] as? Number)?.toLong() ?: 0L }
            .awaitFirstOrNull() ?: 0L
        return count > 0
    }

    private fun mapToProduct(row: Map<String, Any>): Product {
        val createdAt = when (val ts = row["created_at"]) {
            is LocalDateTime -> ts.toInstant(ZoneOffset.UTC)
            is Instant -> ts
            else -> Instant.now()
        }
        val updatedAt = when (val ts = row["updated_at"]) {
            is LocalDateTime -> ts.toInstant(ZoneOffset.UTC)
            is Instant -> ts
            else -> Instant.now()
        }

        return Product.reconstitute(
            id = row["id"] as UUID,
            sku = SKU(row["sku"] as String),
            name = row["name"] as String,
            description = (row["description"] as? String) ?: "",
            price = Money.of(
                row["price_amount"] as BigDecimal,
                row["price_currency"] as String
            ),
            stockQuantity = (row["stock_quantity"] as Number).toInt(),
            status = ProductStatus.valueOf(row["status"] as String),
            categoryId = row["category_id"] as UUID,
            slug = Slug(row["slug"] as String),
            featured = (row["is_featured"] as? Boolean) ?: false,
            version = (row["version"] as? Number)?.toLong() ?: 0L,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }
}
