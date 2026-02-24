package com.shopnow.catalog.domain.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class StockQuantityTest : StringSpec({

    "should create valid stock quantity" {
        val stock = StockQuantity(100)
        stock.value shouldBe 100
    }

    "should create zero stock" {
        StockQuantity.ZERO.value shouldBe 0
    }

    "should reject negative stock" {
        shouldThrow<IllegalArgumentException> {
            StockQuantity(-1)
        }
    }

    "should detect zero stock" {
        StockQuantity.ZERO.isZero() shouldBe true
        StockQuantity(1).isZero() shouldBe false
    }

    "should detect low stock" {
        StockQuantity(5).isLow() shouldBe true
        StockQuantity(10).isLow() shouldBe true
        StockQuantity(11).isLow() shouldBe false
        StockQuantity(0).isLow() shouldBe false
    }

    "should check availability" {
        val stock = StockQuantity(10)
        stock.isAvailable(5) shouldBe true
        stock.isAvailable(10) shouldBe true
        stock.isAvailable(11) shouldBe false
    }

    "should add quantity" {
        val stock = StockQuantity(10)
        (stock + 5).value shouldBe 15
    }

    "should subtract quantity" {
        val stock = StockQuantity(10)
        (stock - 5).value shouldBe 5
    }

    "should throw when subtraction results in negative" {
        shouldThrow<IllegalArgumentException> {
            StockQuantity(5) - 10
        }
    }

    "should have value equality" {
        StockQuantity(10) shouldBe StockQuantity(10)
    }
})
