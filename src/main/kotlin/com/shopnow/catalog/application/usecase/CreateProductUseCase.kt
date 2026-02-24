package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.CreateProductCommand
import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.model.SKU
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.BusinessRuleViolationException
import com.shopnow.shared.kernel.domain.valueobject.Money
import org.springframework.stereotype.Service
import java.util.*

@Service
class CreateProductUseCase(
    private val productRepository: ProductRepository,
    private val eventPublisher: com.shopnow.shared.kernel.domain.EventPublisher? = null
) {
    suspend fun execute(command: CreateProductCommand): UUID {
        val sku = SKU.of(command.sku)
        val slug = if (command.slug != null) Slug(command.slug) else Slug.fromName(command.name)

        if (productRepository.existsBySku(sku.value)) {
            throw BusinessRuleViolationException("UniqueSKU", "Product with SKU '${sku.value}' already exists")
        }

        if (productRepository.existsBySlug(slug.value)) {
            throw BusinessRuleViolationException("UniqueSlug", "Product with slug '${slug.value}' already exists")
        }

        val product = Product.create(
            sku = sku,
            name = command.name,
            description = command.description,
            price = Money.of(command.price, command.currency),
            initialStock = command.initialStock,
            categoryId = command.categoryId,
            slug = slug
        )

        val saved = productRepository.save(product)
        eventPublisher?.publish(saved.pullDomainEvents())
        return saved.id
    }
}
