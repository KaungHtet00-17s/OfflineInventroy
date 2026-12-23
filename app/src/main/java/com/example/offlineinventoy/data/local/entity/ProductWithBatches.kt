package com.example.offlineinventoy.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class ProductWithBatches(
    @Embedded val product: ProductEntity,
    @Relation(
        parentColumn = "productId",
        entityColumn = "productId"
    )
    val batches: List<BatchEntity>
) {
    val totalStock: Int
        get() = batches.sumOf { it.quantity }

    val nearestExpiryDate: Long?
        get() = batches
            .filter { it.quantity > 0 }
            .mapNotNull { it.expiryDate }
            .minOrNull()
}
