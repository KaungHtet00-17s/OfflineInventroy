package com.example.offlineinventoy.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "audit_logs",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["productId"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["productId"])]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true)
    val auditId: Long = 0L,
    val productId: Long,
    val expectedQty: Int,
    val countedQty: Int,
    val variance: Int, // countedQty - expectedQty
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
