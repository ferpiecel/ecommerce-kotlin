package com.shopnow.catalog.infrastructure.persistence.dsl

enum class SortDirection { ASC, DESC }

data class SortField(val column: String, val direction: SortDirection = SortDirection.DESC)

data class QueryFilter(
    val column: String,
    val operator: String,
    val value: Any?
)

class QueryBuilder {
    val filters = mutableListOf<QueryFilter>()
    var sortFields = mutableListOf<SortField>()
    var limit: Int = 20
    var offset: Int = 0

    fun where(column: String, operator: String, value: Any?) {
        filters.add(QueryFilter(column, operator, value))
    }

    fun whereEquals(column: String, value: Any?) {
        filters.add(QueryFilter(column, "=", value))
    }

    fun whereIn(column: String, values: Collection<Any>) {
        filters.add(QueryFilter(column, "IN", values))
    }

    fun orderBy(column: String, direction: SortDirection = SortDirection.DESC) {
        sortFields.add(SortField(column, direction))
    }

    fun page(page: Int, size: Int) {
        this.limit = size
        this.offset = page * size
    }

    fun buildWhereClause(): String {
        if (filters.isEmpty()) return ""
        return "WHERE " + filters.mapIndexed { i, f ->
            when (f.operator) {
                "IN" -> "${f.column} IN (:param$i)"
                "IS NULL" -> "${f.column} IS NULL"
                "IS NOT NULL" -> "${f.column} IS NOT NULL"
                "@@" -> "${f.column} @@ :param$i"
                else -> "${f.column} ${f.operator} :param$i"
            }
        }.joinToString(" AND ")
    }

    fun buildOrderByClause(): String {
        if (sortFields.isEmpty()) return "ORDER BY created_at DESC"
        return "ORDER BY " + sortFields.joinToString(", ") { "${it.column} ${it.direction}" }
    }

    fun buildPaginationClause(): String = "LIMIT $limit OFFSET $offset"

    fun getBindParams(): Map<String, Any?> {
        return filters.mapIndexedNotNull { i, f ->
            if (f.operator in setOf("IS NULL", "IS NOT NULL")) null
            else "param$i" to f.value
        }.toMap()
    }
}
