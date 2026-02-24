package com.shopnow.catalog.domain.specification

import com.shopnow.catalog.domain.model.Product
import com.shopnow.catalog.domain.model.ProductStatus
import java.math.BigDecimal

/**
 * Especificación: producto debe estar ACTIVE
 */
class ActiveProductSpecification : Specification<Product> {
    override fun isSatisfiedBy(candidate: Product): Boolean =
        candidate.getStatus() == ProductStatus.ACTIVE
}

/**
 * Especificación: precio mínimo
 */
class MinPriceSpecification(private val minPrice: BigDecimal) : Specification<Product> {
    override fun isSatisfiedBy(candidate: Product): Boolean =
        candidate.getPrice().amount >= minPrice
}

/**
 * Especificación: precio máximo
 */
class MaxPriceSpecification(private val maxPrice: BigDecimal) : Specification<Product> {
    override fun isSatisfiedBy(candidate: Product): Boolean =
        candidate.getPrice().amount <= maxPrice
}

/**
 * Especificación: producto con stock disponible
 */
class InStockSpecification : Specification<Product> {
    override fun isSatisfiedBy(candidate: Product): Boolean =
        candidate.getStock() > 0
}

/**
 * Especificación: producto destacado (featured)
 */
class FeaturedProductSpecification : Specification<Product> {
    override fun isSatisfiedBy(candidate: Product): Boolean =
        candidate.isFeatured()
}
