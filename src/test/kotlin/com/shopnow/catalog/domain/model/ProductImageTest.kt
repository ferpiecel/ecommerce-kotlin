package com.shopnow.catalog.domain.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.util.*

class ProductImageTest : StringSpec({

    "should create ProductImage with valid data" {
        val productId = UUID.randomUUID()
        val imageUrl = ImageUrl.of("https://example.com/image.jpg")

        val image = ProductImage.create(
            productId = productId,
            imageUrl = imageUrl,
            displayOrder = 1
        )

        image.productId shouldBe productId
        image.getImageUrl().value shouldBe "https://example.com/image.jpg"
        image.getDisplayOrder() shouldBe 1
    }

    "should reject displayOrder less than 1" {
        shouldThrow<IllegalArgumentException> {
            ProductImage.create(
                productId = UUID.randomUUID(),
                imageUrl = ImageUrl.of("https://example.com/image.png"),
                displayOrder = 0
            )
        }
    }

    "should change display order" {
        val image = ProductImage.create(
            productId = UUID.randomUUID(),
            imageUrl = ImageUrl.of("https://example.com/image.webp"),
            displayOrder = 1
        )

        image.changeDisplayOrder(3)

        image.getDisplayOrder() shouldBe 3
    }

    "should reject display order change to 0" {
        val image = ProductImage.create(
            productId = UUID.randomUUID(),
            imageUrl = ImageUrl.of("https://example.com/image.jpg"),
            displayOrder = 1
        )

        shouldThrow<IllegalArgumentException> {
            image.changeDisplayOrder(0)
        }
    }

    "should reconstitute from persistence" {
        val id = UUID.randomUUID()
        val productId = UUID.randomUUID()
        val imageUrl = ImageUrl.of("https://example.com/image.jpg")
        val now = java.time.Instant.now()

        val image = ProductImage.reconstitute(
            id = id,
            productId = productId,
            imageUrl = imageUrl,
            displayOrder = 2,
            createdAt = now
        )

        image.id shouldBe id
        image.productId shouldBe productId
        image.getDisplayOrder() shouldBe 2
        image.createdAt shouldBe now
    }
})
