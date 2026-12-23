package com.example.offlineinventoy.ui.navigation

enum class InventoryDestination(
    val route: String,
    val label: String
) {
    INVENTORY(route = "inventory", label = "Inventory"),
    EXPIRY(route = "expiry", label = "Expiry"),
    STOCKTAKE(route = "stocktake", label = "Count"),
    REORDER(route = "reorder", label = "Reorder")
}
