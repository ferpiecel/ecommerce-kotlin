package com.shopnow.catalog.application.command

import java.util.*

data class ReleaseStockCommand(
    val productId: UUID,
    val quantity: Int
)
