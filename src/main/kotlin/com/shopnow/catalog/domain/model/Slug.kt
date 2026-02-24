package com.shopnow.catalog.domain.model

import com.shopnow.shared.kernel.domain.ValueObject

data class Slug(val value: String) : ValueObject {
    init {
        require(value.matches(FORMAT_REGEX)) {
            "Slug must be lowercase alphanumeric with hyphens: $value"
        }
        require(value.length <= 255) { "Slug max length is 255 characters" }
    }

    companion object {
        private val FORMAT_REGEX = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")

        fun fromName(name: String): Slug {
            val slug = name.lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
            return Slug(slug.ifEmpty { throw IllegalArgumentException("Cannot generate slug from blank name") })
        }
    }

    override fun toString(): String = value
}
