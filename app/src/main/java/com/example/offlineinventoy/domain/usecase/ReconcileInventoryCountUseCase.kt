package com.example.offlineinventoy.domain.usecase

import com.example.offlineinventoy.domain.model.AuditLog
import com.example.offlineinventoy.domain.model.Batch
import com.example.offlineinventoy.domain.model.StocktakeEntry
import com.example.offlineinventoy.domain.repository.InventoryRepository
import javax.inject.Inject

class ReconcileInventoryCountUseCase @Inject constructor(
    private val repository: InventoryRepository
) {
    suspend operator fun invoke(
        entries: List<StocktakeEntry>,
        timestamp: Long = System.currentTimeMillis()
    ): List<AuditLog> {
        if (entries.isEmpty()) return emptyList()

        require(entries.all { it.countedQty >= 0 }) {
            "Counted quantity cannot be negative."
        }
        require(entries.map { it.productId }.distinct().size == entries.size) {
            "Stocktake entries contain duplicate product IDs."
        }

        return repository.runInTransaction {
            val recordedLogs = mutableListOf<AuditLog>()

            for (entry in entries) {
                val product = repository.getProductById(entry.productId) ?: continue
                val expectedQty = product.totalStock
                val variance = entry.countedQty - expectedQty

                val log = AuditLog(
                    productId = entry.productId,
                    expectedQty = expectedQty,
                    countedQty = entry.countedQty,
                    variance = variance,
                    notes = entry.notes,
                    timestamp = timestamp
                )
                val insertedId = repository.insertAuditLog(log)
                recordedLogs += log.copy(auditId = insertedId)

                when {
                    variance < 0 -> deductDeficitFefo(
                        productId = entry.productId,
                        deficit = -variance
                    )
                    variance > 0 -> addSurplusStock(
                        entry = entry,
                        surplus = variance
                    )
                }
            }

            recordedLogs
        }
    }

    private suspend fun deductDeficitFefo(productId: Long, deficit: Int) {
        val activeBatches = repository.getActiveBatchesFefo(productId)
        var remaining = deficit

        for (batch in activeBatches) {
            if (remaining == 0) break
            val deducted = minOf(batch.quantity, remaining)
            repository.updateBatch(batch.copy(quantity = batch.quantity - deducted))
            remaining -= deducted
        }
        check(remaining == 0) {
            "Failed to reconcile full deficit for productId=$productId (remaining=$remaining)."
        }
    }

    private suspend fun addSurplusStock(entry: StocktakeEntry, surplus: Int) {
        if (entry.surplusExpiryDate != null) {
            repository.addBatch(
                Batch(
                    productId = entry.productId,
                    quantity = surplus,
                    expiryDate = entry.surplusExpiryDate,
                    reminderDaysBefore = entry.surplusReminderDaysBefore,
                    isReminderSent = false
                )
            )
            return
        }

        val latestBatch = repository.getLatestBatch(entry.productId)
        if (latestBatch != null) {
            repository.updateBatch(
                latestBatch.copy(quantity = latestBatch.quantity + surplus)
            )
        } else {
            repository.addBatch(
                Batch(
                    productId = entry.productId,
                    quantity = surplus,
                    expiryDate = null,
                    reminderDaysBefore = entry.surplusReminderDaysBefore,
                    isReminderSent = false
                )
            )
        }
    }
}
