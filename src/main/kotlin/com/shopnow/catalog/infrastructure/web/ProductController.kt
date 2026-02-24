package com.shopnow.catalog.infrastructure.web

import com.shopnow.catalog.application.command.AssignCategoryCommand
import com.shopnow.catalog.application.command.CreateProductCommand
import com.shopnow.catalog.application.command.ReleaseStockCommand
import com.shopnow.catalog.application.command.ReserveStockCommand
import com.shopnow.catalog.application.command.UpdateProductCommand
import com.shopnow.catalog.application.dto.ProductDTO
import com.shopnow.catalog.application.dto.ProductImageDTO
import com.shopnow.catalog.application.dto.SearchCriteria
import com.shopnow.catalog.application.usecase.*
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import kotlinx.coroutines.flow.Flow
import jakarta.validation.Valid
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.net.URI
import java.util.*

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Product Catalog Management")
class ProductController(
    private val createProductUseCase: CreateProductUseCase,
    private val getAllProductsUseCase: GetAllProductsUseCase,
    private val getProductByIdUseCase: GetProductByIdUseCase,
    private val updateProductUseCase: UpdateProductUseCase,
    private val activateProductUseCase: ActivateProductUseCase,
    private val deactivateProductUseCase: DeactivateProductUseCase,
    private val deleteProductUseCase: DeleteProductUseCase,
    private val reserveStockUseCase: ReserveStockUseCase,
    private val releaseStockUseCase: ReleaseStockUseCase,
    private val searchProductsUseCase: SearchProductsUseCase,
    private val getFeaturedProductsUseCase: GetFeaturedProductsUseCase,
    private val assignProductToCategoryUseCase: AssignProductToCategoryUseCase,
    private val getProductsByCategoryUseCase: GetProductsByCategoryUseCase,
    private val addProductImageUseCase: AddProductImageUseCase,
    private val getProductImagesUseCase: GetProductImagesUseCase,
    private val deleteProductImageUseCase: DeleteProductImageUseCase
) {

    @GetMapping
    @Operation(summary = "Get all products", description = "Retrieves all products with pagination")
    suspend fun getAllProducts(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): Flow<ProductDTO> {
        return getAllProductsUseCase.execute(page, size)
    }

    @GetMapping("/featured")
    @Operation(summary = "Get featured products", description = "Retrieves all active featured products")
    suspend fun getFeaturedProducts(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): Flow<ProductDTO> {
        return getFeaturedProductsUseCase.execute(page, size)
    }

    @GetMapping("/search")
    @Operation(summary = "Search products", description = "Search products by keyword, category, price, stock")
    suspend fun searchProducts(
        @RequestParam(required = false) keyword: String?,
        @RequestParam(required = false) categoryId: UUID?,
        @RequestParam(required = false) status: String?,
        @RequestParam(required = false) minPrice: Double?,
        @RequestParam(required = false) maxPrice: Double?,
        @RequestParam(required = false) inStock: Boolean?,
        @RequestParam(required = false) sortBy: String?,
        @RequestParam(required = false) sortDirection: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): Flow<ProductDTO> {
        val criteria = SearchCriteria(
            keyword = keyword,
            categoryId = categoryId,
            status = status,
            minPrice = minPrice,
            maxPrice = maxPrice,
            inStock = inStock,
            sortBy = sortBy,
            sortDirection = sortDirection,
            page = page,
            size = size
        )
        return searchProductsUseCase.execute(criteria)
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID")
    suspend fun getProductById(@PathVariable id: UUID): ResponseEntity<ProductDTO> {
        val product = getProductByIdUseCase.execute(id)
        return ResponseEntity.ok(product)
    }

    @PostMapping
    @Operation(summary = "Create a new product")
    suspend fun createProduct(@Valid @RequestBody request: CreateProductRequest): ResponseEntity<CreateProductResponse> {
        val command = CreateProductCommand(
            sku = request.sku,
            name = request.name,
            description = request.description,
            price = request.price,
            currency = request.currency,
            initialStock = request.initialStock,
            categoryId = request.categoryId,
            slug = request.slug
        )

        val productId = createProductUseCase.execute(command)

        return ResponseEntity
            .created(URI.create("/api/products/$productId"))
            .body(CreateProductResponse(productId))
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a product")
    suspend fun updateProduct(
        @PathVariable id: UUID,
        @RequestBody request: UpdateProductRequest
    ): ResponseEntity<ProductDTO> {
        val command = UpdateProductCommand(
            productId = id,
            name = request.name,
            description = request.description,
            price = request.price,
            currency = request.currency
        )

        val product = updateProductUseCase.execute(command)
        return ResponseEntity.ok(product)
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Activate a product")
    suspend fun activateProduct(@PathVariable id: UUID): ResponseEntity<Void> {
        activateProductUseCase.execute(id)
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Deactivate a product")
    suspend fun deactivateProduct(@PathVariable id: UUID): ResponseEntity<Void> {
        deactivateProductUseCase.execute(id)
        return ResponseEntity.noContent().build()
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft delete a product")
    suspend fun deleteProduct(@PathVariable id: UUID): ResponseEntity<Void> {
        deleteProductUseCase.execute(id)
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/{id}/stock/reserve")
    @Operation(summary = "Reserve stock", description = "Decreases available stock atomically")
    suspend fun reserveStock(
        @PathVariable id: UUID,
        @RequestBody request: StockOperationRequest
    ): ResponseEntity<Void> {
        reserveStockUseCase.execute(ReserveStockCommand(productId = id, quantity = request.quantity))
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/{id}/stock/release")
    @Operation(summary = "Release stock", description = "Increases available stock (releases reservation)")
    suspend fun releaseStock(
        @PathVariable id: UUID,
        @RequestBody request: StockOperationRequest
    ): ResponseEntity<Void> {
        releaseStockUseCase.execute(ReleaseStockCommand(productId = id, quantity = request.quantity))
        return ResponseEntity.noContent().build()
    }

    @PutMapping("/{productId}/category")
    @Operation(summary = "Assign product to category")
    suspend fun assignCategory(
        @PathVariable productId: UUID,
        @RequestBody request: AssignCategoryRequest
    ): ResponseEntity<Void> {
        assignProductToCategoryUseCase.execute(AssignCategoryCommand(productId = productId, categoryId = request.categoryId))
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/{id}/images")
    @Operation(summary = "Get product images")
    suspend fun getProductImages(@PathVariable id: UUID): ResponseEntity<List<ProductImageDTO>> {
        val images = getProductImagesUseCase.execute(id)
        return ResponseEntity.ok(images)
    }

    @PostMapping("/{id}/images", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @Operation(summary = "Upload product image")
    suspend fun uploadProductImage(
        @PathVariable id: UUID,
        @RequestPart("file") file: MultipartFile
    ): ResponseEntity<ProductImageDTO> {
        val image = addProductImageUseCase.execute(id, file)
        return ResponseEntity
            .created(URI.create("/api/products/$id/images/${image.id}"))
            .body(image)
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @Operation(summary = "Delete product image")
    suspend fun deleteProductImage(
        @PathVariable id: UUID,
        @PathVariable imageId: UUID
    ): ResponseEntity<Void> {
        deleteProductImageUseCase.execute(imageId)
        return ResponseEntity.noContent().build()
    }
}

data class CreateProductRequest(
    val sku: String,
    val name: String,
    val description: String,
    val price: Double,
    val currency: String = "USD",
    val initialStock: Int,
    val categoryId: UUID,
    val slug: String? = null
)

data class CreateProductResponse(
    val id: UUID
)

data class UpdateProductRequest(
    val name: String? = null,
    val description: String? = null,
    val price: Double? = null,
    val currency: String? = null
)

data class StockOperationRequest(
    val quantity: Int
)

data class AssignCategoryRequest(
    val categoryId: UUID
)
