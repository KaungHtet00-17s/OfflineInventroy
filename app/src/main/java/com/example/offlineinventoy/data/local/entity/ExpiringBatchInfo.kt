package com.example.offlineinventoy.data.local.entity

import androidx.room.Embedded

data class ExpiringBatchInfo(
    @Embedded val batch: BatchEntity,
    val productName: String,
    val productSku: String
)
