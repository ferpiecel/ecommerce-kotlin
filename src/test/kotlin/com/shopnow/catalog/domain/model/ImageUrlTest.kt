package com.shopnow.catalog.domain.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ImageUrlTest : StringSpec({

    "should create valid image URL with jpg" {
        val url = ImageUrl("https://cdn.example.com/images/product.jpg")
        url.value shouldBe "https://cdn.example.com/images/product.jpg"
    }

    "should accept png URL" {
        val url = ImageUrl("https://cdn.example.com/images/product.png")
        url.value shouldBe "https://cdn.example.com/images/product.png"
    }

    "should accept webp URL" {
        ImageUrl("https://cdn.example.com/images/product.webp")
    }

    "should accept gif URL" {
        ImageUrl("https://cdn.example.com/images/product.gif")
    }

    "should accept jpeg URL" {
        ImageUrl("https://cdn.example.com/images/product.jpeg")
    }

    "should accept URL with query params" {
        ImageUrl("https://cdn.example.com/images/product.jpg?w=800&h=600")
    }

    "should reject non-image URL" {
        shouldThrow<IllegalArgumentException> {
            ImageUrl("https://cdn.example.com/file.pdf")
        }
    }

    "should reject non-http URL" {
        shouldThrow<IllegalArgumentException> {
            ImageUrl("ftp://cdn.example.com/images/product.jpg")
        }
    }

    "should reject empty URL" {
        shouldThrow<IllegalArgumentException> {
            ImageUrl("")
        }
    }

    "should have value equality" {
        ImageUrl("https://cdn.example.com/img.jpg") shouldBe ImageUrl("https://cdn.example.com/img.jpg")
    }
})
