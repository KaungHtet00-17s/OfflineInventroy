package com.example.offlineinventoy.domain.model

data class ExpiringBatch(
    val batch: Batch,
    val productName: String,
    val productSku: String
)
