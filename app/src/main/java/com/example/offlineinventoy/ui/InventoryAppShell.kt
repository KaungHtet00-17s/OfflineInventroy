package com.example.offlineinventoy.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.offlineinventoy.ui.expiry.ExpiryRemindersScreen
import com.example.offlineinventoy.ui.expiry.ExpiryRemindersViewModel
import com.example.offlineinventoy.ui.inventory.InventoryScreen
import com.example.offlineinventoy.ui.inventory.InventoryViewModel
import com.example.offlineinventoy.ui.navigation.InventoryDestination
import com.example.offlineinventoy.ui.recommendations.RecommendationsScreen
import com.example.offlineinventoy.ui.recommendations.RecommendationsViewModel
import com.example.offlineinventoy.ui.stocktake.StocktakeScreen
import com.example.offlineinventoy.ui.stocktake.StocktakeViewModel

@Composable
fun InventoryAppShell(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                InventoryDestination.entries.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any {
                        it.route == destination.route
                    } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(text = destination.label.take(1)) },
                        label = { Text(text = destination.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = InventoryDestination.INVENTORY.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(InventoryDestination.INVENTORY.route) {
                val viewModel: InventoryViewModel = hiltViewModel()
                InventoryScreen(viewModel = viewModel)
            }
            composable(InventoryDestination.EXPIRY.route) {
                val viewModel: ExpiryRemindersViewModel = hiltViewModel()
                ExpiryRemindersScreen(viewModel = viewModel)
            }
            composable(InventoryDestination.STOCKTAKE.route) {
                val viewModel: StocktakeViewModel = hiltViewModel()
                StocktakeScreen(viewModel = viewModel)
            }
            composable(InventoryDestination.REORDER.route) {
                val viewModel: RecommendationsViewModel = hiltViewModel()
                RecommendationsScreen(viewModel = viewModel)
            }
        }
    }
}
