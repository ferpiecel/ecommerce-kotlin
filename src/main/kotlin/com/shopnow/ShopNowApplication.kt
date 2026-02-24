package com.shopnow

import com.shopnow.catalog.infrastructure.storage.StorageProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(StorageProperties::class)
class ShopNowApplication

fun main(args: Array<String>) {
    runApplication<ShopNowApplication>(*args)
}

