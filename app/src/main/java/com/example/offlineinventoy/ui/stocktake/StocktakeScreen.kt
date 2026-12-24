package com.example.offlineinventoy.ui.stocktake

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.offlineinventoy.R
import com.example.offlineinventoy.ui.components.formatDateTime
import com.example.offlineinventoy.ui.scanner.BarcodeScannerDialog
import kotlinx.coroutines.launch

@Composable
fun StocktakeScreen(
    viewModel: StocktakeViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var notes by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }

    val productNamesById = remember(state.products) {
        state.products.associate { it.productId to it.name }
    }

    LaunchedEffect(state.message, state.errorMessage) {
        val text = state.errorMessage ?: state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        if (state.message != null) notes = ""
        viewModel.clearMessages()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (state.products.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Add products in the Inventory tab before starting a stock count.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Audit notes (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.submitStocktake(notes) },
                                enabled = state.draftCounts.isNotEmpty() && !state.isSubmitting
                            ) {
                                Text("Reconcile (${state.draftCounts.size})")
                            }
                            OutlinedButton(
                                onClick = { showScanner = true }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_qr_code_scanner),
                                    contentDescription = null
                                )
                                Text(
                                    text = "Scan",
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.clearDraft()
                                    notes = ""
                                },
                                enabled = state.draftCounts.isNotEmpty()
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                }

                items(state.products, key = { "product_${it.productId}" }) { product ->
                    val counted = state.draftCounts[product.productId]
                    val variance = counted?.let { it - product.totalStock }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Expected: ${product.totalStock}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (variance != null) {
                                    val prefix = if (variance > 0) "+" else ""
                                    Text(
                                        text = "Variance: $prefix$variance",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (variance == 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = counted?.toString().orEmpty(),
                                onValueChange = { raw ->
                                    val digits = raw.filter(Char::isDigit)
                                    if (digits.isEmpty()) {
                                        viewModel.clearCountedQuantity(product.productId)
                                    } else {
                                        digits.toIntOrNull()?.let { value ->
                                            viewModel.setCountedQuantity(product.productId, value)
                                        }
                                    }
                                },
                                label = { Text("Count") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(104.dp)
                            )
                        }
                    }
                }

                if (state.auditLogs.isNotEmpty()) {
                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text(
                            text = "Recent Audit Logs",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(state.auditLogs.take(20), key = { "audit_${it.auditId}" }) { log ->
                        val productName = productNamesById[log.productId] ?: "Product #${log.productId}"
                        val prefix = if (log.variance > 0) "+" else ""
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "$productName ($prefix${log.variance})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Expected ${log.expectedQty} -> Counted ${log.countedQty} • ${formatDateTime(log.timestamp)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (log.notes.isNotBlank()) {
                                    Text(
                                        text = log.notes,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            title = "Scan Item to Count",
            onBarcodeScanned = { code ->
                showScanner = false
                val product = state.products.firstOrNull {
                    it.sku.equals(code, ignoreCase = true)
                }
                if (product != null) {
                    val nextCount = (state.draftCounts[product.productId] ?: 0) + 1
                    viewModel.setCountedQuantity(product.productId, nextCount)
                    scope.launch {
                        snackbarHostState.showSnackbar("Counted ${product.name}: $nextCount")
                    }
                } else {
                    scope.launch {
                        snackbarHostState.showSnackbar("No product found with SKU \"$code\"")
                    }
                }
            },
            onDismiss = { showScanner = false }
        )
    }
}
