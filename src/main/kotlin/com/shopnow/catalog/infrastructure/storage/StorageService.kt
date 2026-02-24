package com.shopnow.catalog.infrastructure.storage

import java.io.InputStream

interface StorageService {
    suspend fun uploadImage(
        key: String,
        inputStream: InputStream,
        contentType: String,
        size: Long
    ): String
    
    suspend fun deleteImage(key: String)
    
    fun getImageUrl(key: String): String
}
