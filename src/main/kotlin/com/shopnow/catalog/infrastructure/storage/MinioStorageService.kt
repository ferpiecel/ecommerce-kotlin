package com.shopnow.catalog.infrastructure.storage

import io.minio.*
import io.minio.http.Method
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.io.InputStream
import java.util.concurrent.TimeUnit

@Service
class MinioStorageService(
    private val properties: StorageProperties
) : StorageService {

    private val logger = LoggerFactory.getLogger(javaClass)
    
    private val minioClient: MinioClient by lazy {
        MinioClient.builder()
            .endpoint(properties.endpoint)
            .credentials(properties.accessKey, properties.secretKey)
            .build()
    }

    init {
        createBucketIfNotExists()
    }

    private fun createBucketIfNotExists() {
        try {
            val exists = minioClient.bucketExists(
                BucketExistsArgs.builder()
                    .bucket(properties.bucket)
                    .build()
            )
            if (!exists) {
                minioClient.makeBucket(
                    MakeBucketArgs.builder()
                        .bucket(properties.bucket)
                        .build()
                )
                logger.info("Created MinIO bucket: ${properties.bucket}")
            }
        } catch (e: Exception) {
            logger.error("Failed to create bucket: ${e.message}")
        }
    }

    override suspend fun uploadImage(
        key: String,
        inputStream: InputStream,
        contentType: String,
        size: Long
    ): String = withContext(Dispatchers.IO) {
        minioClient.putObject(
            PutObjectArgs.builder()
                .bucket(properties.bucket)
                .`object`(key)
                .stream(inputStream, size, -1)
                .contentType(contentType)
                .build()
        )
        logger.info("Uploaded image: $key")
        getImageUrl(key)
    }

    override suspend fun deleteImage(key: String) = withContext(Dispatchers.IO) {
        minioClient.removeObject(
            RemoveObjectArgs.builder()
                .bucket(properties.bucket)
                .`object`(key)
                .build()
        )
        logger.info("Deleted image: $key")
    }

    override fun getImageUrl(key: String): String {
        return "${
            properties.endpoint.replace(
                "minio",
                "localhost"
            )
        }/${properties.bucket}/$key"
    }
}
