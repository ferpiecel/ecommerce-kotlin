package com.shopnow.catalog.domain.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class SKUTest : StringSpec({

    "should create valid SKU" {
        val sku = SKU("SKU-12345")
        sku.value shouldBe "SKU-12345"
    }

    "should create SKU from lowercase via factory" {
        val sku = SKU.of("sku-12345")
        sku.value shouldBe "SKU-12345"
    }

    "should reject blank SKU" {
        shouldThrow<IllegalArgumentException> {
            SKU("")
        }
    }

    "should reject SKU shorter than 3 characters" {
        shouldThrow<IllegalArgumentException> {
            SKU("AB")
        }
    }

    "should reject SKU with special characters" {
        shouldThrow<IllegalArgumentException> {
            SKU("SKU@123!")
        }
    }

    "should accept SKU with hyphens in middle" {
        val sku = SKU("SKU-001-ABC")
        sku.value shouldBe "SKU-001-ABC"
    }

    "should reject SKU starting with hyphen" {
        shouldThrow<IllegalArgumentException> {
            SKU("-SKU001")
        }
    }

    "should reject SKU ending with hyphen" {
        shouldThrow<IllegalArgumentException> {
            SKU("SKU001-")
        }
    }

    "should have value equality" {
        SKU("SKU-12345") shouldBe SKU("SKU-12345")
    }
})
