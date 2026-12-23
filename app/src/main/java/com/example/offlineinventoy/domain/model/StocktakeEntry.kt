package com.example.offlineinventoy.domain.model

data class StocktakeEntry(
    val productId: Long,
    val countedQty: Int,
    val notes: String = "",
    val surplusExpiryDate: Long? = null,
    val surplusReminderDaysBefore: Int = 7
)
