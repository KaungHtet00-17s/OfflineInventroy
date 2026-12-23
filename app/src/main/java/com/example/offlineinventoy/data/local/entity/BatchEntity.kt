package com.example.offlineinventoy.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "batches",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["productId"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["productId"]),
        Index(value = ["expiryDate"])
    ]
)
data class BatchEntity(
    @PrimaryKey(autoGenerate = true)
    val batchId: Long = 0L,
    val productId: Long,
    val quantity: Int,
    val expiryDate: Long? = null, // Null for non-perishable items
    val reminderDaysBefore: Int = 7,
    val isReminderSent: Boolean = false
)
