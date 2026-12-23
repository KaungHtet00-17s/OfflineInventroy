package com.example.offlineinventoy.worker

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.offlineinventoy.domain.model.ExpiringBatch
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

enum class ExpiryUrgency {
    EXPIRED,
    URGENT,   // Today through 3 days out
    UPCOMING  // Greater than 3 days, within custom reminder window
}

@Singleton
class NotificationHelper @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val notificationManager = NotificationManagerCompat.from(context)

    fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val systemManager = context.getSystemService(NotificationManager::class.java)

        val urgentChannel = NotificationChannel(
            CHANNEL_ID_URGENT,
            "Urgent Expiry Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts for expired inventory and batches expiring within 3 days."
        }

        val upcomingChannel = NotificationChannel(
            CHANNEL_ID_UPCOMING,
            "Upcoming Expiry Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Custom advance reminders for approaching batch expiry dates."
        }

        systemManager.createNotificationChannels(listOf(urgentChannel, upcomingChannel))
    }

    fun canPostNotifications(): Boolean {
        val hasRuntimePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return hasRuntimePermission && notificationManager.areNotificationsEnabled()
    }

    /**
     * Posts grouped notifications for expiring batches.
     * Returns true if at least one notification was dispatched, or false if blocked
     * by missing permissions / disabled channels so callers do not mark alerts as sent.
     */
    @SuppressLint("MissingPermission")
    fun showExpiryNotifications(
        expiringBatches: List<ExpiringBatch>,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (expiringBatches.isEmpty()) return false
        createNotificationChannels()
        if (!canPostNotifications()) return false

        val grouped = expiringBatches.groupBy { item ->
            val expiry = item.batch.expiryDate ?: nowMillis
            classifyUrgency(daysUntilExpiry(expiry, nowMillis))
        }

        val expired = grouped[ExpiryUrgency.EXPIRED].orEmpty()
        val urgent = grouped[ExpiryUrgency.URGENT].orEmpty()
        val upcoming = grouped[ExpiryUrgency.UPCOMING].orEmpty()

        val postedBuckets = mutableListOf<Pair<ExpiryUrgency, Int>>()

        if (expired.isNotEmpty()) {
            val notification = buildBucketNotification(
                channelId = CHANNEL_ID_URGENT,
                title = "${expired.size} ${pluralize(expired.size, "batch", "batches")} expired",
                items = expired,
                priority = NotificationCompat.PRIORITY_HIGH,
                nowMillis = nowMillis
            )
            notificationManager.notify(NOTIFICATION_ID_EXPIRED, notification)
            postedBuckets += ExpiryUrgency.EXPIRED to expired.size
        }

        if (urgent.isNotEmpty()) {
            val notification = buildBucketNotification(
                channelId = CHANNEL_ID_URGENT,
                title = "${urgent.size} ${pluralize(urgent.size, "batch", "batches")} expiring soon",
                items = urgent,
                priority = NotificationCompat.PRIORITY_HIGH,
                nowMillis = nowMillis
            )
            notificationManager.notify(NOTIFICATION_ID_URGENT, notification)
            postedBuckets += ExpiryUrgency.URGENT to urgent.size
        }

        if (upcoming.isNotEmpty()) {
            val notification = buildBucketNotification(
                channelId = CHANNEL_ID_UPCOMING,
                title = "${upcoming.size} upcoming expiry ${pluralize(upcoming.size, "reminder", "reminders")}",
                items = upcoming,
                priority = NotificationCompat.PRIORITY_DEFAULT,
                nowMillis = nowMillis
            )
            notificationManager.notify(NOTIFICATION_ID_UPCOMING, notification)
            postedBuckets += ExpiryUrgency.UPCOMING to upcoming.size
        }

        if (postedBuckets.size > 1) {
            val summary = buildSummaryNotification(postedBuckets)
            notificationManager.notify(NOTIFICATION_ID_SUMMARY, summary)
        }

        return postedBuckets.isNotEmpty()
    }

    private fun buildBucketNotification(
        channelId: String,
        title: String,
        items: List<ExpiringBatch>,
        priority: Int,
        nowMillis: Long
    ): Notification {
        val style = NotificationCompat.InboxStyle().setBigContentTitle(title)
        items.take(MAX_LINES_PER_NOTIFICATION).forEach { item ->
            style.addLine(formatBatchLine(item, nowMillis))
        }
        if (items.size > MAX_LINES_PER_NOTIFICATION) {
            style.setSummaryText("+${items.size - MAX_LINES_PER_NOTIFICATION} more")
        }

        val compactText = if (items.size == 1) {
            formatBatchLine(items.first(), nowMillis)
        } else {
            items.take(2).joinToString(", ") { it.productName } +
                    if (items.size > 2) " +${items.size - 2} more" else ""
        }

        return NotificationCompat.Builder(context, channelId)
            // Swap with a monochrome vector drawable (e.g., R.drawable.ic_stat_inventory) for release
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(compactText)
            .setStyle(style)
            .setPriority(priority)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setGroup(GROUP_KEY_EXPIRY)
            .setContentIntent(buildLaunchPendingIntent())
            .setAutoCancel(true)
            .build()
    }

    private fun buildSummaryNotification(
        postedBuckets: List<Pair<ExpiryUrgency, Int>>
    ): Notification {
        val totalCount = postedBuckets.sumOf { it.second }
        val hasHighPriority = postedBuckets.any {
            it.first == ExpiryUrgency.EXPIRED || it.first == ExpiryUrgency.URGENT
        }
        val channelId = if (hasHighPriority) CHANNEL_ID_URGENT else CHANNEL_ID_UPCOMING

        val style = NotificationCompat.InboxStyle()
            .setBigContentTitle("Inventory expiry alerts ($totalCount)")
        postedBuckets.forEach { (urgency, count) ->
            val label = when (urgency) {
                ExpiryUrgency.EXPIRED -> "$count expired"
                ExpiryUrgency.URGENT -> "$count expiring within 3 days"
                ExpiryUrgency.UPCOMING -> "$count in custom reminder window"
            }
            style.addLine(label)
        }

        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Inventory expiry alerts")
            .setContentText("$totalCount ${pluralize(totalCount, "batch", "batches")} need attention")
            .setStyle(style)
            .setGroup(GROUP_KEY_EXPIRY)
            .setGroupSummary(true)
            .setContentIntent(buildLaunchPendingIntent())
            .setAutoCancel(true)
            .build()
    }

    private fun buildLaunchPendingIntent(): PendingIntent? {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return null
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE_LAUNCH,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun formatBatchLine(item: ExpiringBatch, nowMillis: Long): String {
        val expiryMillis = item.batch.expiryDate
            ?: return "${item.productName} (${item.batch.quantity} units)"
        val days = daysUntilExpiry(expiryMillis, nowMillis)
        val timing = when {
            days < 0 -> "expired ${-days}d ago"
            days == 0L -> "expires today"
            days == 1L -> "expires tomorrow"
            else -> {
                val dateText = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(expiryMillis))
                "in ${days}d ($dateText)"
            }
        }
        return "${item.productName} (${item.batch.quantity} left) - $timing"
    }

    private fun classifyUrgency(daysUntilExpiry: Long): ExpiryUrgency = when {
        daysUntilExpiry < 0L -> ExpiryUrgency.EXPIRED
        daysUntilExpiry <= URGENT_WINDOW_DAYS -> ExpiryUrgency.URGENT
        else -> ExpiryUrgency.UPCOMING
    }

    private fun daysUntilExpiry(expiryMillis: Long, nowMillis: Long): Long {
        val startOfToday = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val startOfExpiry = Calendar.getInstance().apply {
            timeInMillis = expiryMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Rounding absorbs 23h/25h DST transition days
        return ((startOfExpiry - startOfToday) / MILLIS_PER_DAY.toDouble()).roundToLong()
    }

    private fun pluralize(count: Int, singular: String, plural: String): String =
        if (count == 1) singular else plural

    companion object {
        const val CHANNEL_ID_URGENT = "expiry_alerts_urgent"
        const val CHANNEL_ID_UPCOMING = "expiry_alerts_upcoming"

        private const val GROUP_KEY_EXPIRY = "com.example.offlineinventoy.EXPIRY_ALERTS"
        private const val NOTIFICATION_ID_SUMMARY = 1000
        private const val NOTIFICATION_ID_EXPIRED = 1001
        private const val NOTIFICATION_ID_URGENT = 1002
        private const val NOTIFICATION_ID_UPCOMING = 1003
        private const val REQUEST_CODE_LAUNCH = 2001

        private const val URGENT_WINDOW_DAYS = 3L
        private const val MAX_LINES_PER_NOTIFICATION = 5
        private const val MILLIS_PER_DAY = 86_400_000L
    }
}
