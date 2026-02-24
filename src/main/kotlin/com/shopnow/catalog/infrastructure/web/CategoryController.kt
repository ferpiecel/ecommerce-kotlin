package com.shopnow.catalog.infrastructure.web

import com.shopnow.catalog.application.command.CreateCategoryCommand
import com.shopnow.catalog.application.command.UpdateCategoryCommand
import com.shopnow.catalog.application.dto.CategoryDTO
import com.shopnow.catalog.application.dto.CategoryPathDTO
import com.shopnow.catalog.application.dto.ProductDTO
import com.shopnow.catalog.application.usecase.*
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import kotlinx.coroutines.flow.Flow
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.net.URI
import java.util.*

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "Product Category Management")
class CategoryController(
    private val createCategoryUseCase: CreateCategoryUseCase,
    private val updateCategoryUseCase: UpdateCategoryUseCase,
    private val deleteCategoryUseCase: DeleteCategoryUseCase,
    private val getCategoryByIdUseCase: GetCategoryByIdUseCase,
    private val getAllCategoriesUseCase: GetAllCategoriesUseCase,
    private val getCategoryPathUseCase: GetCategoryPathUseCase,
    private val getDescendantCategoriesUseCase: GetDescendantCategoriesUseCase,
    private val getCategoryChildrenUseCase: GetCategoryChildrenUseCase,
    private val getProductsByCategoryUseCase: GetProductsByCategoryUseCase
) {

    @GetMapping
    @Operation(summary = "Get all categories", description = "Returns all categories ordered by depth then name")
    suspend fun getAllCategories(): Flow<CategoryDTO> {
        return getAllCategoriesUseCase.execute()
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get category by ID")
    suspend fun getCategoryById(@PathVariable id: UUID): ResponseEntity<CategoryDTO> {
        return ResponseEntity.ok(getCategoryByIdUseCase.execute(id))
    }

    @GetMapping("/{id}/path")
    @Operation(summary = "Get full path from root to category")
    suspend fun getCategoryPath(@PathVariable id: UUID): ResponseEntity<CategoryPathDTO> {
        return ResponseEntity.ok(getCategoryPathUseCase.execute(id))
    }

    @GetMapping("/{id}/descendants")
    @Operation(summary = "Get all descendant categories recursively")
    suspend fun getDescendants(@PathVariable id: UUID): Flow<CategoryDTO> {
        return getDescendantCategoriesUseCase.execute(id)
    }

    @GetMapping("/{id}/children")
    @Operation(summary = "Get immediate children of a category")
    suspend fun getChildren(@PathVariable id: UUID): Flow<CategoryDTO> {
        return getCategoryChildrenUseCase.execute(id)
    }

    @GetMapping("/{id}/products")
    @Operation(summary = "Get products in a category")
    suspend fun getProductsByCategory(
        @PathVariable id: UUID,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): Flow<ProductDTO> {
        return getProductsByCategoryUseCase.execute(id, page, size)
    }

    @PostMapping
    @Operation(summary = "Create a new category")
    suspend fun createCategory(@RequestBody request: CreateCategoryRequest): ResponseEntity<CategoryDTO> {
        val command = CreateCategoryCommand(
            name = request.name,
            description = request.description,
            parentId = request.parentId,
            slug = request.slug
        )
        val category = createCategoryUseCase.execute(command)
        return ResponseEntity
            .created(URI.create("/api/categories/${category.id}"))
            .body(category)
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a category's name and description")
    suspend fun updateCategory(
        @PathVariable id: UUID,
        @RequestBody request: UpdateCategoryRequest
    ): ResponseEntity<CategoryDTO> {
        val command = UpdateCategoryCommand(
            categoryId = id,
            name = request.name,
            description = request.description
        )
        return ResponseEntity.ok(updateCategoryUseCase.execute(command))
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a category (only if empty)")
    suspend fun deleteCategory(@PathVariable id: UUID): ResponseEntity<Void> {
        deleteCategoryUseCase.execute(id)
        return ResponseEntity.noContent().build()
    }
}

data class CreateCategoryRequest(
    val name: String,
    val description: String? = null,
    val parentId: UUID? = null,
    val slug: String? = null
)

data class UpdateCategoryRequest(
    val name: String,
    val description: String? = null
)
