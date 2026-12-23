package com.example.offlineinventoy.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "products",
    indices = [
        Index(value = ["sku"], unique = true),
        Index(value = ["category"])
    ]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val productId: Long = 0L,
    val sku: String,
    val name: String,
    val category: String,
    val minStockThreshold: Int,
    val targetStockLevel: Int,
    val avgDailyUsage: Double = 0.0,
    val leadTimeDays: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)
