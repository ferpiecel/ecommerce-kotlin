package com.shopnow.catalog.domain.repository

import com.shopnow.catalog.domain.model.Category
import kotlinx.coroutines.flow.Flow
import java.util.*

/**
 * Category Repository Port (Interface)
 *
 * Defines the contract for category persistence.
 * Implementations are adapters in the infrastructure layer.
 */
interface CategoryRepository {
    suspend fun save(category: Category): Category
    suspend fun findById(id: UUID): Category?
    suspend fun findAll(): Flow<Category>
    suspend fun findRoots(): Flow<Category>
    suspend fun findChildren(parentId: UUID): Flow<Category>
    suspend fun delete(id: UUID)
    suspend fun existsById(id: UUID): Boolean
    suspend fun existsBySlug(slug: String): Boolean
    suspend fun countProductsInCategory(categoryId: UUID): Long
    suspend fun countChildren(parentId: UUID): Long
    suspend fun getPath(categoryId: UUID): Flow<Category>
    suspend fun getDescendants(categoryId: UUID): Flow<Category>
}
