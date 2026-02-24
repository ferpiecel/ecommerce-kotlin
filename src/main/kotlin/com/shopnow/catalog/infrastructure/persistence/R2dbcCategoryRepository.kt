package com.shopnow.catalog.infrastructure.persistence

import com.shopnow.catalog.domain.model.Category
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.reactive.asFlow
import kotlinx.coroutines.reactive.awaitFirstOrNull
import kotlinx.coroutines.reactor.awaitSingleOrNull
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.*

@Repository
class R2dbcCategoryRepository(
    private val databaseClient: DatabaseClient
) : CategoryRepository {

    override suspend fun save(category: Category): Category {
        val sql = """
            INSERT INTO catalog.categories (id, name, description, parent_id, slug, depth, created_at, updated_at)
            VALUES (:id, :name, :description, :parentId, :slug, :depth, :createdAt, :updatedAt)
            ON CONFLICT (id) DO UPDATE SET
                name = EXCLUDED.name,
                description = EXCLUDED.description,
                updated_at = EXCLUDED.updated_at
        """.trimIndent()

        databaseClient.sql(sql)
            .bind("id", category.id)
            .bind("name", category.getName())
            .let { if (category.getDescription() != null) it.bind("description", category.getDescription()!!) else it.bindNull("description", String::class.java) }
            .let { if (category.parentId != null) it.bind("parentId", category.parentId) else it.bindNull("parentId", UUID::class.java) }
            .bind("slug", category.slug.value)
            .bind("depth", category.depth)
            .bind("createdAt", category.createdAt.atOffset(ZoneOffset.UTC).toLocalDateTime())
            .bind("updatedAt", category.getUpdatedAt().atOffset(ZoneOffset.UTC).toLocalDateTime())
            .fetch()
            .awaitRowsUpdated()

        return category
    }

    override suspend fun findById(id: UUID): Category? {
        return databaseClient.sql(
            """
            SELECT id, name, description, parent_id, slug, depth, created_at, updated_at
            FROM catalog.categories WHERE id = :id
            """.trimIndent()
        )
            .bind("id", id)
            .fetch()
            .one()
            .map { row -> mapToCategory(row) }
            .awaitSingleOrNull()
    }

    override suspend fun findAll(): Flow<Category> {
        return databaseClient.sql(
            "SELECT id, name, description, parent_id, slug, depth, created_at, updated_at FROM catalog.categories ORDER BY depth ASC, name ASC"
        )
            .fetch().all()
            .map { row -> mapToCategory(row) }
            .asFlow()
    }

    override suspend fun findRoots(): Flow<Category> {
        return databaseClient.sql(
            "SELECT id, name, description, parent_id, slug, depth, created_at, updated_at FROM catalog.categories WHERE parent_id IS NULL ORDER BY name ASC"
        )
            .fetch().all()
            .map { row -> mapToCategory(row) }
            .asFlow()
    }

    override suspend fun findChildren(parentId: UUID): Flow<Category> {
        return databaseClient.sql(
            "SELECT id, name, description, parent_id, slug, depth, created_at, updated_at FROM catalog.categories WHERE parent_id = :parentId ORDER BY name ASC"
        )
            .bind("parentId", parentId)
            .fetch().all()
            .map { row -> mapToCategory(row) }
            .asFlow()
    }

    override suspend fun delete(id: UUID) {
        databaseClient.sql("DELETE FROM catalog.categories WHERE id = :id")
            .bind("id", id)
            .fetch()
            .awaitRowsUpdated()
    }

    override suspend fun existsById(id: UUID): Boolean {
        val count = databaseClient.sql("SELECT COUNT(*) FROM catalog.categories WHERE id = :id")
            .bind("id", id)
            .fetch().one()
            .map { row -> (row["count"] as Number).toLong() }
            .awaitSingleOrNull() ?: 0L
        return count > 0
    }

    override suspend fun existsBySlug(slug: String): Boolean {
        val count = databaseClient.sql("SELECT COUNT(*) FROM catalog.categories WHERE slug = :slug")
            .bind("slug", slug)
            .fetch().one()
            .map { row -> (row["count"] as Number).toLong() }
            .awaitSingleOrNull() ?: 0L
        return count > 0
    }

    override suspend fun countProductsInCategory(categoryId: UUID): Long {
        return databaseClient.sql("SELECT COUNT(*) FROM catalog.products WHERE category_id = :categoryId AND status != 'DELETED'")
            .bind("categoryId", categoryId)
            .fetch().one()
            .map { row -> (row["count"] as Number).toLong() }
            .awaitSingleOrNull() ?: 0L
    }

    override suspend fun countChildren(parentId: UUID): Long {
        return databaseClient.sql("SELECT COUNT(*) FROM catalog.categories WHERE parent_id = :parentId")
            .bind("parentId", parentId)
            .fetch().one()
            .map { row -> (row["count"] as Number).toLong() }
            .awaitSingleOrNull() ?: 0L
    }

    override suspend fun getPath(categoryId: UUID): Flow<Category> {
        return databaseClient.sql("SELECT * FROM catalog.get_category_path(:categoryId)")
            .bind("categoryId", categoryId)
            .fetch().all()
            .map { row -> mapPathRowToCategory(row) }
            .asFlow()
    }

    override suspend fun getDescendants(categoryId: UUID): Flow<Category> {
        return databaseClient.sql("SELECT * FROM catalog.get_descendant_categories(:categoryId)")
            .bind("categoryId", categoryId)
            .fetch().all()
            .map { row -> mapDescendantRowToCategory(row) }
            .asFlow()
    }

    // ---- Row mappers ----

    private fun mapToCategory(row: Map<String, Any?>): Category {
        val createdAt = (row["created_at"] as LocalDateTime).toInstant(ZoneOffset.UTC)
        val updatedAt = (row["updated_at"] as LocalDateTime).toInstant(ZoneOffset.UTC)
        return Category.reconstitute(
            id = row["id"] as UUID,
            name = row["name"] as String,
            description = row["description"] as String?,
            parentId = row["parent_id"] as UUID?,
            depth = (row["depth"] as Number).toInt(),
            slug = Slug(row["slug"] as String),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    /** Map the result of get_category_path function (id, name, depth, slug) */
    private fun mapPathRowToCategory(row: Map<String, Any?>): Category {
        val now = Instant.now()
        return Category.reconstitute(
            id = row["id"] as UUID,
            name = row["name"] as String,
            description = null,
            parentId = null,
            depth = (row["depth"] as Number).toInt(),
            slug = Slug(row["slug"] as String),
            createdAt = now,
            updatedAt = now
        )
    }

    /** Map the result of get_descendant_categories function (id, name, depth, slug, parent_id) */
    private fun mapDescendantRowToCategory(row: Map<String, Any?>): Category {
        val now = Instant.now()
        return Category.reconstitute(
            id = row["id"] as UUID,
            name = row["name"] as String,
            description = null,
            parentId = row["parent_id"] as UUID?,
            depth = (row["depth"] as Number).toInt(),
            slug = Slug(row["slug"] as String),
            createdAt = now,
            updatedAt = now
        )
    }
}
