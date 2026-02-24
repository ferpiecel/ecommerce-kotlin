package com.shopnow.catalog.domain.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class SlugTest : StringSpec({

    "should create valid slug" {
        val slug = Slug("test-product")
        slug.value shouldBe "test-product"
    }

    "should generate slug from name" {
        val slug = Slug.fromName("Test Product Name")
        slug.value shouldBe "test-product-name"
    }

    "should generate slug from name with special characters" {
        val slug = Slug.fromName("Laptop Dell G15 - Gaming 2024!")
        slug.value shouldBe "laptop-dell-g15-gaming-2024"
    }

    "should reject slug with uppercase" {
        shouldThrow<IllegalArgumentException> {
            Slug("Test-Product")
        }
    }

    "should reject slug with spaces" {
        shouldThrow<IllegalArgumentException> {
            Slug("test product")
        }
    }

    "should reject empty slug" {
        shouldThrow<IllegalArgumentException> {
            Slug("")
        }
    }

    "should throw when generating slug from blank name" {
        shouldThrow<IllegalArgumentException> {
            Slug.fromName("   ")
        }
    }

    "should have value equality" {
        Slug("test-product") shouldBe Slug("test-product")
    }
})
