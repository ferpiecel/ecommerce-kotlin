package com.shopnow.catalog.domain.repository

import com.shopnow.catalog.domain.model.ProductImage
import kotlinx.coroutines.flow.Flow
import java.util.*

interface ProductImageRepository {
    suspend fun save(image: ProductImage): ProductImage
    suspend fun findById(id: UUID): ProductImage?
    suspend fun findByProductId(productId: UUID): Flow<ProductImage>
    suspend fun findPrimaryImage(productId: UUID): ProductImage?
    suspend fun countByProduct(productId: UUID): Long
    suspend fun delete(id: UUID)
    suspend fun deleteByProductId(productId: UUID)
    suspend fun updateDisplayOrder(id: UUID, newOrder: Int)
}
