package com.example.offlineinventoy.ui.recommendations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.offlineinventoy.domain.model.ReorderRecommendation
import com.example.offlineinventoy.domain.model.ReorderTrigger
import com.example.offlineinventoy.domain.model.ReorderUrgency
import com.example.offlineinventoy.ui.components.BatchEditorDialog
import java.util.Locale

@Composable
fun RecommendationsScreen(
    viewModel: RecommendationsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var receivingItem by remember { mutableStateOf<ReorderRecommendation?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryCard(
                label = "Out",
                count = state.outOfStockCount,
                modifier = Modifier.weight(1f)
            )
            SummaryCard(
                label = "Critical",
                count = state.criticalCount,
                modifier = Modifier.weight(1f)
            )
            SummaryCard(
                label = "Low",
                count = state.lowStockCount,
                modifier = Modifier.weight(1f)
            )
        }

        if (state.recommendations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "All stocked items are above their reorder thresholds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.recommendations, key = { it.productId }) { item ->
                    val urgencyLabel = when (item.urgency) {
                        ReorderUrgency.OUT_OF_STOCK -> "OUT OF STOCK"
                        ReorderUrgency.CRITICAL -> "CRITICAL"
                        ReorderUrgency.LOW_STOCK -> "LOW STOCK"
                    }
                    val triggerLabel = when (item.trigger) {
                        ReorderTrigger.STATIC_THRESHOLD -> "Below min threshold"
                        ReorderTrigger.VELOCITY_FORECAST -> "Within lead time"
                        ReorderTrigger.BOTH -> "Threshold & lead time"
                    }
                    val daysSupplyText = item.daysOfSupplyRemaining?.let {
                        String.format(Locale.getDefault(), "%.1f days supply", it)
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "SKU: ${item.sku} • ${item.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = urgencyLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Text(
                                text = "Stock: ${item.currentStock} / Target: ${item.targetStockLevel} (Min: ${item.minStockThreshold})",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = listOfNotNull(triggerLabel, daysSupplyText).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Order: ${item.suggestedOrderQty} units",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Button(onClick = { receivingItem = item }) {
                                    Text("Receive")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    receivingItem?.let { item ->
        BatchEditorDialog(
            title = "Receive Order - ${item.name}",
            initialQuantity = item.suggestedOrderQty,
            initialExpiryDate = null,
            initialReminderDays = 7,
            onDismiss = { receivingItem = null },
            onConfirm = { qty, expiryDate, reminderDays ->
                viewModel.receiveOrder(
                    productId = item.productId,
                    quantity = qty,
                    expiryDate = expiryDate,
                    reminderDays = reminderDays
                )
                receivingItem = null
            }
        )
    }
}

@Composable
private fun SummaryCard(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
