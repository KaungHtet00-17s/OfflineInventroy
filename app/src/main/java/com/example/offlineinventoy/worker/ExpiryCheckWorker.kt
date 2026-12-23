package com.example.offlineinventoy.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.offlineinventoy.domain.repository.InventoryRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException

@HiltWorker
class ExpiryCheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: InventoryRepository,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val now = System.currentTimeMillis()
            val pendingBatches = repository.getPendingExpiringBatches(now)

            if (pendingBatches.isEmpty()) {
                return Result.success()
            }

            val posted = notificationHelper.showExpiryNotifications(
                expiringBatches = pendingBatches,
                nowMillis = now
            )

            if (posted) {
                repository.markRemindersSent(pendingBatches.map { it.batch.batchId })
            }

            Result.success()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }

    companion object {
        const val PERIODIC_WORK_NAME = "daily_expiry_check"
        const val IMMEDIATE_WORK_NAME = "immediate_expiry_check"
        private const val MAX_RETRY_ATTEMPTS = 3
    }
}
