package com.shopnow.catalog.domain.model

import com.shopnow.shared.kernel.domain.ValueObject

data class SKU(val value: String) : ValueObject {
    init {
        require(value.matches(FORMAT_REGEX)) {
            "SKU must be 3-20 uppercase alphanumeric characters with optional hyphens: $value"
        }
    }

    companion object {
        private val FORMAT_REGEX = Regex("^[A-Z0-9][A-Z0-9-]{1,18}[A-Z0-9]$")

        fun of(value: String): SKU = SKU(value.uppercase().trim())
    }

    override fun toString(): String = value
}
