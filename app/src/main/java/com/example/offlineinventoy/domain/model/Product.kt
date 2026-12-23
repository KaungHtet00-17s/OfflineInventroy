package com.example.offlineinventoy.domain.model

data class Product(
    val productId: Long = 0L,
    val sku: String,
    val name: String,
    val category: String,
    val minStockThreshold: Int,
    val targetStockLevel: Int,
    val avgDailyUsage: Double = 0.0,
    val leadTimeDays: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val batches: List<Batch> = emptyList()
) {
    val totalStock: Int
        get() = batches.sumOf { it.quantity }

    val nearestExpiryDate: Long?
        get() = batches
            .filter { it.quantity > 0 }
            .mapNotNull { it.expiryDate }
            .minOrNull()
}
