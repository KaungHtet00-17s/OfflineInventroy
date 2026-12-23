package com.example.offlineinventoy.domain.usecase

import com.example.offlineinventoy.domain.model.Batch
import com.example.offlineinventoy.domain.repository.InventoryRepository
import javax.inject.Inject

class UpdateBatchReminderUseCase @Inject constructor(
    private val repository: InventoryRepository
) {
    suspend operator fun invoke(
        batchId: Long,
        expiryDate: Long?,
        reminderDaysBefore: Int
    ): Result<Batch> {
        if (reminderDaysBefore < 0) {
            return Result.failure(IllegalArgumentException("Reminder days cannot be negative."))
        }

        val existing = repository.getBatchById(batchId)
            ?: return Result.failure(NoSuchElementException("Batch not found (id=$batchId)."))

        val updated = existing.copy(
            expiryDate = expiryDate,
            reminderDaysBefore = reminderDaysBefore,
            // InventoryRepositoryImpl also resets isReminderSent when expiryDate or reminderDaysBefore changes
            isReminderSent = false
        )
        repository.updateBatch(updated)
        return Result.success(updated)
    }
}
