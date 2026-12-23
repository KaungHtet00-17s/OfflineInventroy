package com.example.offlineinventoy.domain.model

data class Batch(
    val batchId: Long = 0L,
    val productId: Long = 0L,
    val quantity: Int,
    val expiryDate: Long? = null, // Null for non-perishable items
    val reminderDaysBefore: Int = 7,
    val isReminderSent: Boolean = false
)
