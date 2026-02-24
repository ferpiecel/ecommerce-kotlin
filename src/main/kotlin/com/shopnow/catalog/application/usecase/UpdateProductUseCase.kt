package com.shopnow.catalog.application.usecase

import com.shopnow.catalog.application.command.UpdateProductCommand
import com.shopnow.catalog.application.dto.ProductDTO
import com.shopnow.catalog.application.dto.toDTO
import com.shopnow.catalog.domain.repository.ProductRepository
import com.shopnow.shared.kernel.domain.EntityNotFoundException
import com.shopnow.shared.kernel.domain.valueobject.Money
import org.springframework.stereotype.Service
import java.util.*

@Service
class UpdateProductUseCase(
    private val productRepository: ProductRepository
) {
    suspend fun execute(command: UpdateProductCommand): ProductDTO {
        val product = productRepository.findById(command.productId)
            ?: throw EntityNotFoundException("Product", command.productId)

        if (command.name != null || command.description != null) {
            product.updateInfo(
                newName = command.name ?: product.getName(),
                newDescription = command.description ?: product.getDescription()
            )
        }

        if (command.price != null) {
            val currency = command.currency ?: product.getPrice().currency.currencyCode
            product.changePrice(Money.of(command.price, currency))
        }

        val saved = productRepository.save(product)
        return saved.toDTO()
    }
}
