package com.example.offlineinventoy.domain.model

enum class ReorderUrgency {
    OUT_OF_STOCK,
    CRITICAL,   // Days of supply remaining <= supplier lead time
    LOW_STOCK   // At or below static minStockThreshold
}

enum class ReorderTrigger {
    STATIC_THRESHOLD,
    VELOCITY_FORECAST,
    BOTH
}

data class ReorderRecommendation(
    val productId: Long,
    val sku: String,
    val name: String,
    val category: String,
    val currentStock: Int,
    val minStockThreshold: Int,
    val targetStockLevel: Int,
    val avgDailyUsage: Double,
    val leadTimeDays: Int,
    val daysOfSupplyRemaining: Double?, // Null when avgDailyUsage <= 0
    val suggestedOrderQty: Int,
    val urgency: ReorderUrgency,
    val trigger: ReorderTrigger
)
