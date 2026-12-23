package com.example.offlineinventoy.domain.usecase

import com.example.offlineinventoy.domain.model.Batch
import com.example.offlineinventoy.domain.model.Product
import com.example.offlineinventoy.domain.repository.InventoryRepository
import javax.inject.Inject

sealed interface SaveProductResult {
    data class Success(val productId: Long) : SaveProductResult
    data class ValidationError(val message: String) : SaveProductResult
    data class DuplicateSku(val sku: String) : SaveProductResult
}

class SaveProductUseCase @Inject constructor(
    private val repository: InventoryRepository
) {
    suspend operator fun invoke(
        product: Product,
        initialBatch: Batch? = null
    ): SaveProductResult {
        val trimmedSku = product.sku.trim()
        val trimmedName = product.name.trim()
        val trimmedCategory = product.category.trim()

        if (trimmedSku.isEmpty()) {
            return SaveProductResult.ValidationError("SKU is required.")
        }
        if (trimmedName.isEmpty()) {
            return SaveProductResult.ValidationError("Product name is required.")
        }
        if (product.minStockThreshold < 0 || product.targetStockLevel < 0) {
            return SaveProductResult.ValidationError("Stock thresholds cannot be negative.")
        }
        if (product.targetStockLevel < product.minStockThreshold) {
            return SaveProductResult.ValidationError("Target stock level must be at least the minimum threshold.")
        }
        if (product.avgDailyUsage < 0.0) {
            return SaveProductResult.ValidationError("Average daily usage cannot be negative.")
        }
        if (product.leadTimeDays < 0) {
            return SaveProductResult.ValidationError("Lead time days cannot be negative.")
        }
        if (initialBatch != null && initialBatch.quantity < 0) {
            return SaveProductResult.ValidationError("Initial batch quantity cannot be negative.")
        }
        if (initialBatch != null && initialBatch.reminderDaysBefore < 0) {
            return SaveProductResult.ValidationError("Reminder days cannot be negative.")
        }

        val existingBySku = repository.getProductBySku(trimmedSku)
        if (existingBySku != null && existingBySku.productId != product.productId) {
            return SaveProductResult.DuplicateSku(trimmedSku)
        }

        val normalizedProduct = product.copy(
            sku = trimmedSku,
            name = trimmedName,
            category = trimmedCategory.ifEmpty { "General" }
        )

        return if (normalizedProduct.productId == 0L) {
            val newId = repository.createProductWithInitialBatch(normalizedProduct, initialBatch)
            SaveProductResult.Success(newId)
        } else {
            repository.updateProduct(normalizedProduct)
            SaveProductResult.Success(normalizedProduct.productId)
        }
    }
}
