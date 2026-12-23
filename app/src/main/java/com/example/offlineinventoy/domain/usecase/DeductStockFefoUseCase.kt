package com.example.offlineinventoy.domain.usecase

import com.example.offlineinventoy.domain.repository.InventoryRepository
import javax.inject.Inject

data class BatchDeduction(
    val batchId: Long,
    val expiryDate: Long?,
    val deductedQty: Int,
    val remainingQty: Int
)

sealed interface FefoDeductionResult {
    data class Success(
        val productId: Long,
        val deductedTotal: Int,
        val remainingStock: Int,
        val affectedBatches: List<BatchDeduction>
    ) : FefoDeductionResult

    data class InvalidQuantity(val requested: Int) : FefoDeductionResult
    data class InsufficientStock(val available: Int, val requested: Int) : FefoDeductionResult
}

class DeductStockFefoUseCase @Inject constructor(
    private val repository: InventoryRepository
) {
    suspend operator fun invoke(
        productId: Long,
        quantityToDeduct: Int
    ): FefoDeductionResult {
        if (quantityToDeduct <= 0) {
            return FefoDeductionResult.InvalidQuantity(quantityToDeduct)
        }

        return repository.runInTransaction {
            val activeBatches = repository.getActiveBatchesFefo(productId)
            val totalAvailable = activeBatches.sumOf { it.quantity }

            if (totalAvailable < quantityToDeduct) {
                return@runInTransaction FefoDeductionResult.InsufficientStock(
                    available = totalAvailable,
                    requested = quantityToDeduct
                )
            }

            var remainingToDeduct = quantityToDeduct
            val affectedBatches = mutableListOf<BatchDeduction>()

            for (batch in activeBatches) {
                if (remainingToDeduct == 0) break

                val deducted = minOf(batch.quantity, remainingToDeduct)
                val newQty = batch.quantity - deducted
                repository.updateBatch(batch.copy(quantity = newQty))

                affectedBatches += BatchDeduction(
                    batchId = batch.batchId,
                    expiryDate = batch.expiryDate,
                    deductedQty = deducted,
                    remainingQty = newQty
                )
                remainingToDeduct -= deducted
            }

            FefoDeductionResult.Success(
                productId = productId,
                deductedTotal = quantityToDeduct,
                remainingStock = totalAvailable - quantityToDeduct,
                affectedBatches = affectedBatches
            )
        }
    }
}
