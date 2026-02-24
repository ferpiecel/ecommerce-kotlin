package com.shopnow.catalog.domain.specification

import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.model.SKU
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.shared.kernel.domain.valueobject.Money
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.math.BigDecimal
import java.util.*

class ProductSpecificationsTest : StringSpec({

    fun makeProduct(price: Double = 100.0, stock: Int = 10, activate: Boolean = false): Product {
        val p = Product.create(
            sku = SKU.of("SKU-SPEC"),
            name = "Spec Product",
            description = "Test product for specifications",
            price = Money.of(price, "USD"),
            initialStock = stock,
            categoryId = UUID.randomUUID(),
            slug = Slug.fromName("Spec Product")
        )
        if (activate) p.activate()
        return p
    }

    "ActiveProductSpecification should return true for ACTIVE product" {
        val product = makeProduct(activate = true)
        ActiveProductSpecification().isSatisfiedBy(product) shouldBe true
    }

    "ActiveProductSpecification should return false for DRAFT product" {
        val product = makeProduct(activate = false)
        ActiveProductSpecification().isSatisfiedBy(product) shouldBe false
    }

    "MinPriceSpecification should return true when price >= min" {
        val product = makeProduct(price = 150.0)
        MinPriceSpecification(BigDecimal("100.00")).isSatisfiedBy(product) shouldBe true
    }

    "MinPriceSpecification should return false when price < min" {
        val product = makeProduct(price = 50.0)
        MinPriceSpecification(BigDecimal("100.00")).isSatisfiedBy(product) shouldBe false
    }

    "MaxPriceSpecification should return true when price <= max" {
        val product = makeProduct(price = 80.0)
        MaxPriceSpecification(BigDecimal("100.00")).isSatisfiedBy(product) shouldBe true
    }

    "MaxPriceSpecification should return false when price > max" {
        val product = makeProduct(price = 150.0)
        MaxPriceSpecification(BigDecimal("100.00")).isSatisfiedBy(product) shouldBe false
    }

    "InStockSpecification should return true when stock > 0" {
        val product = makeProduct(stock = 5)
        InStockSpecification().isSatisfiedBy(product) shouldBe true
    }

    "InStockSpecification should return false when stock = 0" {
        val product = makeProduct(stock = 0)
        InStockSpecification().isSatisfiedBy(product) shouldBe false
    }

    "And combinator: active AND in stock" {
        val activeInStock = makeProduct(stock = 5, activate = true)
        val activeNoStock = makeProduct(stock = 0, activate = true)
        val draftInStock = makeProduct(stock = 5, activate = false)

        val spec = ActiveProductSpecification() and InStockSpecification()

        spec.isSatisfiedBy(activeInStock) shouldBe true
        spec.isSatisfiedBy(activeNoStock) shouldBe false
        spec.isSatisfiedBy(draftInStock) shouldBe false
    }

    "Or combinator: active OR in stock" {
        val activeNoStock = makeProduct(stock = 0, activate = true)
        val draftInStock = makeProduct(stock = 5, activate = false)
        val draftNoStock = makeProduct(stock = 0, activate = false)

        val spec = ActiveProductSpecification() or InStockSpecification()

        spec.isSatisfiedBy(activeNoStock) shouldBe true
        spec.isSatisfiedBy(draftInStock) shouldBe true
        spec.isSatisfiedBy(draftNoStock) shouldBe false
    }

    "Not combinator: not active" {
        val activeProduct = makeProduct(activate = true)
        val draftProduct = makeProduct(activate = false)

        val spec = !ActiveProductSpecification()

        spec.isSatisfiedBy(activeProduct) shouldBe false
        spec.isSatisfiedBy(draftProduct) shouldBe true
    }

    "Price range specification: combined min AND max" {
        val inRange = makeProduct(price = 75.0)
        val tooLow = makeProduct(price = 30.0)
        val tooHigh = makeProduct(price = 200.0)

        val spec = MinPriceSpecification(BigDecimal("50.00")) and MaxPriceSpecification(BigDecimal("100.00"))

        spec.isSatisfiedBy(inRange) shouldBe true
        spec.isSatisfiedBy(tooLow) shouldBe false
        spec.isSatisfiedBy(tooHigh) shouldBe false
    }
})
