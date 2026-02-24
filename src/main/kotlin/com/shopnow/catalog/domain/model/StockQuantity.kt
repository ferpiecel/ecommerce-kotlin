package com.shopnow.catalog.domain.model

import com.shopnow.shared.kernel.domain.ValueObject

data class StockQuantity(val value: Int) : ValueObject {
    init {
        require(value >= 0) { "Stock quantity cannot be negative: $value" }
    }

    companion object {
        val ZERO = StockQuantity(0)
        const val LOW_STOCK_THRESHOLD = 10

        fun of(value: Int): StockQuantity = StockQuantity(value)
    }

    fun isZero(): Boolean = value == 0
    fun isLow(): Boolean = value in 1..LOW_STOCK_THRESHOLD
    fun isAvailable(requested: Int): Boolean = value >= requested

    operator fun plus(quantity: Int): StockQuantity = StockQuantity(value + quantity)
    operator fun minus(quantity: Int): StockQuantity = StockQuantity(value - quantity)

    override fun toString(): String = value.toString()
}
