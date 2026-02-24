package com.shopnow.catalog.infrastructure.persistence.dsl

import com.shopnow.catalog.application.dto.SearchCriteria
import java.util.*

/**
 * Declarative query builder for Product searches.
 *
 * Translates a SearchCriteria DTO into parameterized SQL using the
 * QueryBuilder DSL infrastructure.
 */
class ProductQueryBuilder {

    /**
     * Builds a complete SELECT query from catalog.products based on SearchCriteria.
     *
     * Returns (sql, bindParams).
     */
    fun build(criteria: SearchCriteria): Pair<String, Map<String, Any?>> {
        val params = mutableMapOf<String, Any?>()
        val conditions = mutableListOf<String>()

        // Exclude DELETED by default
        conditions.add("status != 'DELETED'")

        // keyword search: FTS con ts_rank si sortBy=relevance, sino ILIKE + fuzzy (pg_trgm)
        criteria.keyword?.takeIf { it.isNotBlank() }?.let { keyword ->
            if (criteria.sortBy?.lowercase() == "relevance") {
                // Use FTS for relevance sorting
                conditions.add("search_vector @@ plainto_tsquery('spanish', :tsQuery)")
                params["tsQuery"] = keyword
            } else {
                // ILIKE para coincidencias exactas/parciales + pg_trgm para fuzzy (errores de tipeo)
                conditions.add(
                    "(" +
                        "name ILIKE :keyword OR " +
                        "description ILIKE :keyword OR " +
                        "sku ILIKE :keyword OR " +
                        "name % :fuzzyKeyword OR " +
                        "sku % :fuzzyKeyword" +
                    ")"
                )
                params["keyword"] = "%$keyword%"
                params["fuzzyKeyword"] = keyword
            }
        }

        // category filter
        criteria.categoryId?.let { catId ->
            conditions.add("category_id = :categoryId")
            params["categoryId"] = catId
        }

        // status filter
        criteria.status?.takeIf { it.isNotBlank() }?.let { status ->
            conditions.add("status = :status")
            params["status"] = status
        }

        // price range
        criteria.minPrice?.let { min ->
            conditions.add("price_amount >= :minPrice")
            params["minPrice"] = min.toBigDecimal()
        }
        criteria.maxPrice?.let { max ->
            conditions.add("price_amount <= :maxPrice")
            params["maxPrice"] = max.toBigDecimal()
        }

        // in stock
        if (criteria.inStock == true) {
            conditions.add("stock_quantity > 0")
        }

        val whereClause = if (conditions.isEmpty()) "" else "WHERE " + conditions.joinToString(" AND ")

        val orderByClause = buildOrderBy(criteria)

        // Full-text relevance search
        if (criteria.sortBy?.lowercase() == "relevance" && !criteria.keyword.isNullOrBlank()) {
            params["tsQuery"] = criteria.keyword
        }

        params["limit"] = criteria.size
        params["offset"] = criteria.page * criteria.size

        val sql = """
            SELECT id, sku, name, description, price_amount, price_currency,
                   stock_quantity, category_id, slug, status, is_featured,
                   version, created_at, updated_at
            FROM catalog.products
            $whereClause
            $orderByClause
            LIMIT :limit OFFSET :offset
        """.trimIndent()

        return sql to params
    }

    private fun buildOrderBy(criteria: SearchCriteria): String {
        val direction = if (criteria.sortDirection?.lowercase() == "asc") "ASC" else "DESC"
        return when (criteria.sortBy?.lowercase()) {
            "price" -> "ORDER BY price_amount $direction"
            "createdat", "created_at" -> "ORDER BY created_at $direction"
            "name" -> "ORDER BY name $direction"
            "relevance" -> "ORDER BY ts_rank(search_vector, plainto_tsquery('spanish', :tsQuery)) DESC"
            else -> "ORDER BY created_at DESC"
        }
    }
}
