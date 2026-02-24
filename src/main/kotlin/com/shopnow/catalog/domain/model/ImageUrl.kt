package com.shopnow.catalog.domain.model

import com.shopnow.shared.kernel.domain.ValueObject

data class ImageUrl(val value: String) : ValueObject {
    init {
        require(value.matches(URL_REGEX)) { "Invalid URL format: $value" }
        require(hasImageExtension(value)) { "URL must point to an image resource (jpg, jpeg, png, webp, gif): $value" }
    }

    companion object {
        private val URL_REGEX = Regex("^https?://.+")
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif")

        private fun hasImageExtension(url: String): Boolean {
            val path = url.substringBefore('?').substringBefore('#')
            val extension = path.substringAfterLast('.').lowercase()
            return extension in IMAGE_EXTENSIONS
        }

        fun of(url: String): ImageUrl = ImageUrl(url)
    }

    override fun toString(): String = value
}
