package com.shopnow.catalog.application.command.builders

import com.shopnow.catalog.application.command.CreateProductCommand
import com.shopnow.catalog.application.command.ReserveStockCommand
import com.shopnow.catalog.application.command.ReleaseStockCommand
import com.shopnow.catalog.application.command.UpdateProductCommand
import java.util.*

// T189 - Builder DSL for Product commands (Declarative Programming Principle)

fun createProduct(block: CreateProductCommandBuilder.() -> Unit): CreateProductCommand =
    CreateProductCommandBuilder().apply(block).build()

fun reserveStock(block: StockCommandBuilder.() -> Unit): ReserveStockCommand =
    StockCommandBuilder().apply(block).buildReserve()

fun releaseStock(block: StockCommandBuilder.() -> Unit): ReleaseStockCommand =
    StockCommandBuilder().apply(block).buildRelease()

fun updateProduct(id: UUID, block: UpdateProductCommandBuilder.() -> Unit): UpdateProductCommand =
    UpdateProductCommandBuilder(id).apply(block).build()

class CreateProductCommandBuilder {
    var sku: String = ""
    var name: String = ""
    var description: String = ""
    var price: Double = 0.0
    var currency: String = "USD"
    var initialStock: Int = 0
    var categoryId: UUID = UUID.randomUUID()
    var slug: String? = null

    fun build() = CreateProductCommand(
        sku = sku,
        name = name,
        description = description,
        price = price,
        currency = currency,
        initialStock = initialStock,
        categoryId = categoryId,
        slug = slug
    )
}

class UpdateProductCommandBuilder(private val productId: UUID) {
    var name: String? = null
    var description: String? = null
    var price: Double? = null
    var currency: String? = null

    fun build() = UpdateProductCommand(
        productId = productId,
        name = name,
        description = description,
        price = price,
        currency = currency
    )
}

class StockCommandBuilder {
    var productId: UUID = UUID.randomUUID()
    var quantity: Int = 0

    fun buildReserve() = ReserveStockCommand(productId = productId, quantity = quantity)
    fun buildRelease() = ReleaseStockCommand(productId = productId, quantity = quantity)
}
