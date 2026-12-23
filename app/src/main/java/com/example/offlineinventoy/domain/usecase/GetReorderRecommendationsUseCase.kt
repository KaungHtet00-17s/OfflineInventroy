package com.example.offlineinventoy.domain.usecase

import com.example.offlineinventoy.domain.model.Product
import com.example.offlineinventoy.domain.model.ReorderRecommendation
import com.example.offlineinventoy.domain.model.ReorderTrigger
import com.example.offlineinventoy.domain.model.ReorderUrgency
import com.example.offlineinventoy.domain.repository.InventoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.math.ceil

class GetReorderRecommendationsUseCase @Inject constructor(
    private val repository: InventoryRepository
) {
    operator fun invoke(): Flow<List<ReorderRecommendation>> =
        repository.observeProducts().map(::evaluate)

    fun evaluate(products: List<Product>): List<ReorderRecommendation> =
        products
            .mapNotNull(::evaluateProduct)
            .sortedWith(
                compareBy<ReorderRecommendation>(
                    { it.currentStock > 0 },
                    { it.daysOfSupplyRemaining ?: Double.POSITIVE_INFINITY },
                    { it.currentStock - it.minStockThreshold },
                    { it.name.lowercase() }
                )
            )

    private fun evaluateProduct(product: Product): ReorderRecommendation? {
        val currentStock = product.totalStock
        val daysOfSupply = if (product.avgDailyUsage > 0.0) {
            currentStock / product.avgDailyUsage
        } else {
            null
        }

        val hitStaticRule = currentStock <= product.minStockThreshold
        val hitVelocityRule = daysOfSupply != null && daysOfSupply <= product.leadTimeDays

        if (!hitStaticRule && !hitVelocityRule) return null

        val targetGap = (product.targetStockLevel - currentStock).coerceAtLeast(0)
        val leadTimeDemand = if (product.avgDailyUsage > 0.0) {
            ceil(product.avgDailyUsage * product.leadTimeDays).toInt()
        } else {
            0
        }
        val suggestedOrderQty = maxOf(targetGap, leadTimeDemand)
        if (suggestedOrderQty <= 0) return null

        val trigger = when {
            hitStaticRule && hitVelocityRule -> ReorderTrigger.BOTH
            hitVelocityRule -> ReorderTrigger.VELOCITY_FORECAST
            else -> ReorderTrigger.STATIC_THRESHOLD
        }

        val urgency = when {
            currentStock == 0 -> ReorderUrgency.OUT_OF_STOCK
            hitVelocityRule -> ReorderUrgency.CRITICAL
            else -> ReorderUrgency.LOW_STOCK
        }

        return ReorderRecommendation(
            productId = product.productId,
            sku = product.sku,
            name = product.name,
            category = product.category,
            currentStock = currentStock,
            minStockThreshold = product.minStockThreshold,
            targetStockLevel = product.targetStockLevel,
            avgDailyUsage = product.avgDailyUsage,
            leadTimeDays = product.leadTimeDays,
            daysOfSupplyRemaining = daysOfSupply,
            suggestedOrderQty = suggestedOrderQty,
            urgency = urgency,
            trigger = trigger
        )
    }
}
