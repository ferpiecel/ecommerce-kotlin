package com.shopnow.catalog.domain.model

import com.shopnow.catalog.domain.model.events.CategoryCreatedEvent
import com.shopnow.catalog.domain.model.events.CategoryUpdatedEvent
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.util.*

class CategoryTest : StringSpec({

    fun createRootCategory(name: String = "Electronics"): Category = Category.create(
        name = name,
        description = "Electronics category",
        parentId = null,
        parentDepth = 0,
        slug = Slug.fromName(name)
    )

    "should create a root category with depth 0" {
        val category = createRootCategory()

        category.id shouldNotBe null
        category.getName() shouldBe "Electronics"
        category.parentId shouldBe null
        category.depth shouldBe 0
        category.slug.value shouldBe "electronics"
    }

    "should create a child category with depth 1" {
        val parentId = UUID.randomUUID()
        val child = Category.create(
            name = "Laptops",
            description = null,
            parentId = parentId,
            parentDepth = 0,
            slug = Slug.fromName("Laptops")
        )

        child.parentId shouldBe parentId
        child.depth shouldBe 1
    }

    "should emit CategoryCreatedEvent on create" {
        val category = createRootCategory()
        val events = category.pullDomainEvents()

        events.size shouldBe 1
        events[0].shouldBeInstanceOf<CategoryCreatedEvent>()
        (events[0] as CategoryCreatedEvent).name shouldBe "Electronics"
    }

    "should update name and description" {
        val category = createRootCategory()
        category.pullDomainEvents() // clear creation event

        category.updateInfo("Consumer Electronics", "Updated description")

        category.getName() shouldBe "Consumer Electronics"
        category.getDescription() shouldBe "Updated description"
    }

    "should emit CategoryUpdatedEvent on updateInfo" {
        val category = createRootCategory()
        category.pullDomainEvents()

        category.updateInfo("New Name", "New desc")
        val events = category.pullDomainEvents()

        events.size shouldBe 1
        events[0].shouldBeInstanceOf<CategoryUpdatedEvent>()
    }

    "should reject blank name on create" {
        shouldThrow<IllegalArgumentException> {
            Category.create(
                name = "  ",
                description = null,
                parentId = null,
                parentDepth = 0,
                slug = Slug.fromName("something")
            )
        }
    }

    "should reject blank name on updateInfo" {
        val category = createRootCategory()
        shouldThrow<IllegalArgumentException> {
            category.updateInfo("", null)
        }
    }

    "reconstituted category should preserve all fields" {
        val id = UUID.randomUUID()
        val parentId = UUID.randomUUID()
        val now = java.time.Instant.now()
        val category = Category.reconstitute(
            id = id,
            name = "Phones",
            description = "Mobile phones",
            parentId = parentId,
            depth = 1,
            slug = Slug("phones"),
            createdAt = now,
            updatedAt = now
        )

        category.id shouldBe id
        category.getName() shouldBe "Phones"
        category.parentId shouldBe parentId
        category.depth shouldBe 1
        category.pullDomainEvents().size shouldBe 0 // reconstitute should not fire events
    }
})
