package com.example.offlineinventoy.domain.model

data class AuditLog(
    val auditId: Long = 0L,
    val productId: Long,
    val expectedQty: Int,
    val countedQty: Int,
    val variance: Int,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
