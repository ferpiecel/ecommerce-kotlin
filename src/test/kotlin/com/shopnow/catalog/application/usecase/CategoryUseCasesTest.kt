package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.CreateCategoryCommand
import com.shopnow.catalog.application.command.UpdateCategoryCommand
import com.shopnow.catalog.domain.model.Category
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.CategoryRepository
import com.shopnow.shared.kernel.domain.BusinessRuleViolationException
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import java.time.Instant
import java.util.*

class CategoryUseCasesTest : StringSpec({

    val categoryRepository = mockk<CategoryRepository>()
    val createUseCase = CreateCategoryUseCase(categoryRepository)
    val updateUseCase = UpdateCategoryUseCase(categoryRepository)
    val deleteUseCase = DeleteCategoryUseCase(categoryRepository)
    val getByIdUseCase = GetCategoryByIdUseCase(categoryRepository)
    val getAllUseCase = GetAllCategoriesUseCase(categoryRepository)

    fun makeCategory(name: String = "Electronics", parentId: UUID? = null, depth: Int = 0): Category =
        Category.reconstitute(
            id = UUID.randomUUID(),
            name = name,
            description = null,
            parentId = parentId,
            depth = depth,
            slug = Slug.fromName(name),
            createdAt = Instant.now(),
            updatedAt = Instant.now()
        )

    beforeTest { clearMocks(categoryRepository) }

    // --- CreateCategoryUseCase ---

    "create should succeed when slug is not taken" {
        val command = CreateCategoryCommand(name = "Electronics", description = null, parentId = null)

        coEvery { categoryRepository.existsBySlug("electronics") } returns false
        coEvery { categoryRepository.save(any()) } coAnswers { firstArg() }

        val result = createUseCase.execute(command)

        result shouldNotBe null
        result.name shouldBe "Electronics"
        result.depth shouldBe 0
    }

    "create should throw when slug is already taken" {
        val command = CreateCategoryCommand(name = "Electronics", description = null, parentId = null)

        coEvery { categoryRepository.existsBySlug("electronics") } returns true

        shouldThrow<BusinessRuleViolationException> {
            createUseCase.execute(command)
        }
    }

    "create with parentId should resolve parent depth" {
        val parentId = UUID.randomUUID()
        val parent = makeCategory("Electronics", depth = 0)
        val command = CreateCategoryCommand(name = "Laptops", description = null, parentId = parentId)

        coEvery { categoryRepository.existsBySlug("laptops") } returns false
        coEvery { categoryRepository.findById(parentId) } returns parent
        coEvery { categoryRepository.save(any()) } coAnswers { firstArg() }

        val result = createUseCase.execute(command)

        result.depth shouldBe 1
        result.parentId shouldBe parentId
    }

    "create with non-existent parentId should throw EntityNotFoundException" {
        val parentId = UUID.randomUUID()
        val command = CreateCategoryCommand(name = "Laptops", description = null, parentId = parentId)

        coEvery { categoryRepository.existsBySlug("laptops") } returns false
        coEvery { categoryRepository.findById(parentId) } returns null

        shouldThrow<EntityNotFoundException> {
            createUseCase.execute(command)
        }
    }

    // --- UpdateCategoryUseCase ---

    "update should modify name and description" {
        val category = makeCategory("Electronics")
        val command = UpdateCategoryCommand(category.id, "Consumer Electronics", "Updated desc")

        coEvery { categoryRepository.findById(category.id) } returns category
        coEvery { categoryRepository.save(any()) } coAnswers { firstArg() }

        val result = updateUseCase.execute(command)

        result.name shouldBe "Consumer Electronics"
        result.description shouldBe "Updated desc"
    }

    "update should throw when category not found" {
        val command = UpdateCategoryCommand(UUID.randomUUID(), "New Name", null)

        coEvery { categoryRepository.findById(command.categoryId) } returns null

        shouldThrow<EntityNotFoundException> {
            updateUseCase.execute(command)
        }
    }

    // --- GetCategoryByIdUseCase ---

    "getById should return category DTO" {
        val category = makeCategory("Electronics")
        coEvery { categoryRepository.findById(category.id) } returns category

        val result = getByIdUseCase.execute(category.id)

        result.id shouldBe category.id
        result.name shouldBe "Electronics"
    }

    "getById should throw when not found" {
        coEvery { categoryRepository.findById(any()) } returns null

        shouldThrow<EntityNotFoundException> {
            getByIdUseCase.execute(UUID.randomUUID())
        }
    }

    // --- DeleteCategoryUseCase ---

    "delete should succeed for empty leaf category" {
        val category = makeCategory("Empty Category")
        coEvery { categoryRepository.findById(category.id) } returns category
        coEvery { categoryRepository.countChildren(category.id) } returns 0L
        coEvery { categoryRepository.countProductsInCategory(category.id) } returns 0L
        coEvery { categoryRepository.delete(category.id) } returns Unit

        deleteUseCase.execute(category.id)

        coVerify { categoryRepository.delete(category.id) }
    }

    "delete should throw when category has children" {
        val category = makeCategory("Parent")
        coEvery { categoryRepository.findById(category.id) } returns category
        coEvery { categoryRepository.countChildren(category.id) } returns 3L

        shouldThrow<BusinessRuleViolationException> {
            deleteUseCase.execute(category.id)
        }
    }

    "delete should throw when category has products" {
        val category = makeCategory("Category with products")
        coEvery { categoryRepository.findById(category.id) } returns category
        coEvery { categoryRepository.countChildren(category.id) } returns 0L
        coEvery { categoryRepository.countProductsInCategory(category.id) } returns 5L

        shouldThrow<BusinessRuleViolationException> {
            deleteUseCase.execute(category.id)
        }
    }

    // --- GetAllCategoriesUseCase ---

    "getAll should return all categories as DTOs" {
        val categories = listOf(makeCategory("Electronics"), makeCategory("Books"))
        coEvery { categoryRepository.findAll() } returns flowOf(*categories.toTypedArray())

        val results = getAllUseCase.execute().toList()

        results.size shouldBe 2
    }
})
