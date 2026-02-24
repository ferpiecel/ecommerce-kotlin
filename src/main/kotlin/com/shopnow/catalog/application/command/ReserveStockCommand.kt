package com.shopnow.catalog.application.command

import java.util.*

data class ReserveStockCommand(
    val productId: UUID,
    val quantity: Int,
    val reservationId: UUID = UUID.randomUUID()
)
