package com.example.offlineinventoy.worker

import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpiryWorkScheduler @Inject constructor(
    private val workManager: WorkManager
) {
    fun scheduleDailyExpiryCheck(targetHourOfDay: Int = DEFAULT_ALERT_HOUR) {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val initialDelayMillis = computeInitialDelayMillis(targetHourOfDay)

        val request = PeriodicWorkRequestBuilder<ExpiryCheckWorker>(
            repeatInterval = 24L,
            repeatIntervalTimeUnit = TimeUnit.HOURS
        )
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            ExpiryCheckWorker.PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun runImmediateCheck() {
        val request = OneTimeWorkRequestBuilder<ExpiryCheckWorker>().build()
        workManager.enqueueUniqueWork(
            ExpiryCheckWorker.IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelExpiryChecks() {
        workManager.cancelUniqueWork(ExpiryCheckWorker.PERIODIC_WORK_NAME)
    }

    private fun computeInitialDelayMillis(targetHourOfDay: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, targetHourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (!target.after(now)) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
    }

    companion object {
        private const val DEFAULT_ALERT_HOUR = 9 // 9:00 AM local time
    }
}
