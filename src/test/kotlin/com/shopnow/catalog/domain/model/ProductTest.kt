package com.shopnow.catalog.domain.model

import com.shopnow.catalog.domain.model.events.*
import com.shopnow.shared.kernel.domain.InsufficientStockException
import com.shopnow.shared.kernel.domain.InvalidStateException
import com.shopnow.shared.kernel.domain.valueobject.Money
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.instanceOf
import io.kotest.matchers.types.shouldBeInstanceOf
import java.util.*

class ProductTest : StringSpec({

    fun createTestProduct(
        initialStock: Int = 100,
        name: String = "Test Product",
        price: Money = Money.usd(99.99)
    ): Product = Product.create(
        sku = SKU("SKU-TEST001"),
        name = name,
        description = "Test description",
        price = price,
        initialStock = initialStock,
        categoryId = UUID.randomUUID(),
        slug = Slug("test-product")
    )

    // T023 - Product creation
    "should create product with DRAFT status" {
        val product = createTestProduct()
        product.getName() shouldBe "Test Product"
        product.getStock() shouldBe 100
        product.getStatus() shouldBe ProductStatus.DRAFT
        product.isFeatured() shouldBe false
        product.getVersion() shouldBe 0
    }

    "should reject product with blank name" {
        shouldThrow<IllegalArgumentException> {
            Product.create(
                sku = SKU("SKU-TEST001"),
                name = "",
                description = "Desc",
                price = Money.usd(99.99),
                initialStock = 10,
                categoryId = UUID.randomUUID(),
                slug = Slug("test")
            )
        }
    }

    "should reject product with zero price" {
        shouldThrow<IllegalArgumentException> {
            createTestProduct(price = Money.usd(0.0))
        }
    }

    "should reject product with negative stock" {
        shouldThrow<IllegalArgumentException> {
            createTestProduct(initialStock = -1)
        }
    }

    // T024 - changePrice
    "should change price and register event" {
        val product = createTestProduct()
        product.pullDomainEvents() // clear creation event

        val newPrice = Money.usd(149.99)
        product.changePrice(newPrice)

        product.getPrice() shouldBe newPrice
        val events = product.pullDomainEvents()
        events.size shouldBe 1
        events[0].shouldBeInstanceOf<ProductPriceChangedEvent>()
    }

    "should reject non-positive price change" {
        val product = createTestProduct()
        shouldThrow<IllegalArgumentException> {
            product.changePrice(Money.usd(0.0))
        }
    }

    // T025 - activate / deactivate
    "should activate draft product" {
        val product = createTestProduct()
        product.pullDomainEvents()

        product.activate()

        product.getStatus() shouldBe ProductStatus.ACTIVE
        product.pullDomainEvents()[0].shouldBeInstanceOf<ProductActivatedEvent>()
    }

    "should deactivate active product" {
        val product = createTestProduct()
        product.activate()
        product.pullDomainEvents()

        product.deactivate()

        product.getStatus() shouldBe ProductStatus.INACTIVE
        product.pullDomainEvents()[0].shouldBeInstanceOf<ProductDeactivatedEvent>()
    }

    "should re-activate inactive product" {
        val product = createTestProduct()
        product.activate()
        product.deactivate()
        product.pullDomainEvents()

        product.activate()

        product.getStatus() shouldBe ProductStatus.ACTIVE
    }

    "should not activate deleted product" {
        val product = createTestProduct()
        product.markAsDeleted()

        shouldThrow<InvalidStateException> {
            product.activate()
        }
    }

    "should not deactivate draft product" {
        val product = createTestProduct()

        shouldThrow<InvalidStateException> {
            product.deactivate()
        }
    }

    // T026 - soft delete
    "should soft delete draft product" {
        val product = createTestProduct()
        product.pullDomainEvents()

        product.markAsDeleted()

        product.getStatus() shouldBe ProductStatus.DELETED
        product.pullDomainEvents()[0].shouldBeInstanceOf<ProductDeletedEvent>()
    }

    "should soft delete active product" {
        val product = createTestProduct()
        product.activate()
        product.pullDomainEvents()

        product.markAsDeleted()

        product.getStatus() shouldBe ProductStatus.DELETED
    }

    "should not allow operations on deleted product" {
        val product = createTestProduct()
        product.markAsDeleted()

        shouldThrow<InvalidStateException> { product.changePrice(Money.usd(50.0)) }
        shouldThrow<InvalidStateException> { product.reserveStock(1) }
        shouldThrow<InvalidStateException> { product.markAsFeatured() }
    }

    // T027 - domain events
    "should register ProductCreatedEvent on creation" {
        val product = createTestProduct()
        val events = product.pullDomainEvents()

        events.size shouldBe 1
        val event = events[0].shouldBeInstanceOf<ProductCreatedEvent>()
        event.sku shouldBe "SKU-TEST001"
        event.name shouldBe "Test Product"
    }

    "should register StockReservedEvent on reserve" {
        val product = createTestProduct(initialStock = 100)
        product.pullDomainEvents()

        product.reserveStock(30)

        val events = product.pullDomainEvents()
        events[0].shouldBeInstanceOf<StockReservedEvent>()
        (events[0] as StockReservedEvent).quantity shouldBe 30
        (events[0] as StockReservedEvent).remainingStock shouldBe 70
    }

    "should register ProductOutOfStockEvent when stock reaches zero" {
        val product = createTestProduct(initialStock = 5)
        product.pullDomainEvents()

        product.reserveStock(5)

        val events = product.pullDomainEvents()
        events.size shouldBe 2
        events[0].shouldBeInstanceOf<StockReservedEvent>()
        events[1].shouldBeInstanceOf<ProductOutOfStockEvent>()
    }

    "should register ProductStockLowEvent when stock is low" {
        val product = createTestProduct(initialStock = 15)
        product.pullDomainEvents()

        product.reserveStock(10)

        val events = product.pullDomainEvents()
        events.size shouldBe 2
        events[0].shouldBeInstanceOf<StockReservedEvent>()
        events[1].shouldBeInstanceOf<ProductStockLowEvent>()
        (events[1] as ProductStockLowEvent).currentStock shouldBe 5
    }

    // Stock operations
    "should reserve stock when available" {
        val product = createTestProduct(initialStock = 100)

        product.reserveStock(30)

        product.getStock() shouldBe 70
    }

    "should throw InsufficientStockException when reserving more than available" {
        val product = createTestProduct(initialStock = 5)

        shouldThrow<InsufficientStockException> {
            product.reserveStock(10)
        }
    }

    "should release stock" {
        val product = createTestProduct(initialStock = 70)
        product.pullDomainEvents()

        product.releaseStock(30)

        product.getStock() shouldBe 100
        product.pullDomainEvents()[0].shouldBeInstanceOf<StockReleasedEvent>()
    }

    "should increment version on stock operations" {
        val product = createTestProduct(initialStock = 100)

        product.reserveStock(10)
        product.getVersion() shouldBe 1

        product.releaseStock(5)
        product.getVersion() shouldBe 2
    }

    // Featured
    "should mark as featured" {
        val product = createTestProduct()
        product.pullDomainEvents()

        product.markAsFeatured()

        product.isFeatured() shouldBe true
        product.pullDomainEvents()[0].shouldBeInstanceOf<ProductMarkedAsFeaturedEvent>()
    }

    "should unmark as featured" {
        val product = createTestProduct()
        product.markAsFeatured()
        product.pullDomainEvents()

        product.unmarkAsFeatured()

        product.isFeatured() shouldBe false
        product.pullDomainEvents()[0].shouldBeInstanceOf<ProductUnmarkedAsFeaturedEvent>()
    }

    // Category assignment
    "should assign to new category" {
        val product = createTestProduct()
        product.pullDomainEvents()
        val newCategoryId = UUID.randomUUID()

        product.assignToCategory(newCategoryId)

        product.getCategoryId() shouldBe newCategoryId
        product.pullDomainEvents()[0].shouldBeInstanceOf<ProductAssignedToCategoryEvent>()
    }

    "should not fire event when assigning same category" {
        val product = createTestProduct()
        val categoryId = product.getCategoryId()
        product.pullDomainEvents()

        product.assignToCategory(categoryId)

        product.pullDomainEvents().size shouldBe 0
    }

    "addImage should register ProductImageAddedEvent" {
        val product = Product.create(
            sku = SKU.of("SKU-IMGTEST"),
            name = "Image Test Product",
            description = "Test product for image events",
            price = Money.of(50.0, "USD"),
            initialStock = 10,
            categoryId = UUID.randomUUID(),
            slug = Slug.fromName("Image Test Product")
        )
        product.clearDomainEvents()

        val imageId = UUID.randomUUID()
        product.addImage(imageId, "https://example.com/image.jpg", 1)

        val events = product.pullDomainEvents()
        events shouldHaveSize 1
        events.first() shouldBe instanceOf<com.shopnow.catalog.domain.model.events.ProductImageAddedEvent>()
    }
})
