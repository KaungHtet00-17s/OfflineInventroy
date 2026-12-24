package com.example.offlineinventoy.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.offlineinventoy.R
import com.example.offlineinventoy.domain.model.Batch
import com.example.offlineinventoy.domain.model.Product
import com.example.offlineinventoy.ui.components.BatchEditorDialog
import com.example.offlineinventoy.ui.components.ExpiryDatePickerField
import com.example.offlineinventoy.ui.components.daysUntil
import com.example.offlineinventoy.ui.components.formatDate
import com.example.offlineinventoy.ui.scanner.BarcodeScannerDialog

@Composable
fun InventoryScreen(
    viewModel: InventoryViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateProductDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var deletingProduct by remember { mutableStateOf<Product?>(null) }
    var addingBatchForProduct by remember { mutableStateOf<Product?>(null) }
    var editingBatchPair by remember { mutableStateOf<Pair<Product, Batch>?>(null) }
    var deductingForProduct by remember { mutableStateOf<Product?>(null) }
    var showSearchScanner by remember { mutableStateOf(false) }

    LaunchedEffect(state.message, state.errorMessage) {
        val text = state.errorMessage ?: state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.clearMessages()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateProductDialog = true },
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = "Add product"
                    )
                },
                text = { Text("Add Item") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                label = { Text("Search name, SKU, or category") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showSearchScanner = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_qr_code_scanner),
                            contentDescription = "Scan barcode to search"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )

            if (state.products.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (state.searchQuery.isBlank()) {
                                "No inventory items yet"
                            } else {
                                "No items match \"${state.searchQuery}\""
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (state.searchQuery.isBlank()) {
                            Text(
                                text = "Add your first product to track stock, batches, expiry reminders, and reorder alerts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = { showCreateProductDialog = true }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_add),
                                    contentDescription = null
                                )
                                Text(
                                    text = "Add Item",
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.products, key = { it.productId }) { product ->
                        ProductCard(
                            product = product,
                            onEditProduct = { editingProduct = product },
                            onDeleteProduct = { deletingProduct = product },
                            onAddBatch = { addingBatchForProduct = product },
                            onEditBatch = { batch -> editingBatchPair = product to batch },
                            onDeductStock = { deductingForProduct = product }
                        )
                    }
                }
            }
        }
    }

    if (showCreateProductDialog) {
        ProductEditorDialog(
            title = "Add Product",
            existingProduct = null,
            onDismiss = { showCreateProductDialog = false },
            onSave = { product, initialBatch ->
                viewModel.saveProduct(product, initialBatch)
                showCreateProductDialog = false
            }
        )
    }

    editingProduct?.let { product ->
        ProductEditorDialog(
            title = "Edit Product",
            existingProduct = product,
            onDismiss = { editingProduct = null },
            onSave = { updated, _ ->
                viewModel.saveProduct(updated)
                editingProduct = null
            }
        )
    }

    deletingProduct?.let { product ->
        AlertDialog(
            onDismissRequest = { deletingProduct = null },
            title = { Text("Delete \"${product.name}\"?") },
            text = {
                Text("This permanently deletes the product, all its batches, and its audit logs.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteProduct(product.productId)
                        deletingProduct = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProduct = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    addingBatchForProduct?.let { product ->
        BatchEditorDialog(
            title = "Add Batch - ${product.name}",
            initialQuantity = 1,
            initialExpiryDate = null,
            initialReminderDays = 7,
            onDismiss = { addingBatchForProduct = null },
            onConfirm = { qty, expiry, reminderDays ->
                viewModel.addBatch(
                    Batch(
                        productId = product.productId,
                        quantity = qty,
                        expiryDate = expiry,
                        reminderDaysBefore = reminderDays
                    )
                )
                addingBatchForProduct = null
            }
        )
    }

    editingBatchPair?.let { (product, batch) ->
        BatchEditorDialog(
            title = "Edit Batch - ${product.name}",
            initialQuantity = batch.quantity,
            initialExpiryDate = batch.expiryDate,
            initialReminderDays = batch.reminderDaysBefore,
            allowZeroQuantity = true,
            onDismiss = { editingBatchPair = null },
            onConfirm = { qty, expiry, reminderDays ->
                viewModel.updateBatch(
                    batch.copy(
                        quantity = qty,
                        expiryDate = expiry,
                        reminderDaysBefore = reminderDays
                    )
                )
                editingBatchPair = null
            },
            onDelete = {
                viewModel.deleteBatch(batch)
                editingBatchPair = null
            }
        )
    }

    deductingForProduct?.let { product ->
        DeductStockDialog(
            product = product,
            onDismiss = { deductingForProduct = null },
            onConfirm = { qty ->
                viewModel.deductStock(product.productId, qty)
                deductingForProduct = null
            }
        )
    }

    if (showSearchScanner) {
        BarcodeScannerDialog(
            title = "Scan Barcode to Search",
            onBarcodeScanned = { code ->
                viewModel.onSearchQueryChange(code)
                showSearchScanner = false
            },
            onDismiss = { showSearchScanner = false }
        )
    }
}

@Composable
private fun ProductCard(
    product: Product,
    onEditProduct: () -> Unit,
    onDeleteProduct: () -> Unit,
    onAddBatch: () -> Unit,
    onEditBatch: (Batch) -> Unit,
    onDeductStock: () -> Unit
) {
    var expanded by remember(product.productId) { mutableStateOf(false) }
    val isLowStock = product.totalStock <= product.minStockThreshold
    val stockColor = when {
        product.totalStock == 0 -> MaterialTheme.colorScheme.error
        isLowStock -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "SKU: ${product.sku} • ${product.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEditProduct) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = "Edit ${product.name}"
                        )
                    }
                    IconButton(onClick = onDeleteProduct) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = "Delete ${product.name}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stock: ${product.totalStock}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = stockColor
                )
                Text(
                    text = "(Min ${product.minStockThreshold} / Target ${product.targetStockLevel})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            product.nearestExpiryDate?.let { nearest ->
                val remaining = daysUntil(nearest)
                val expiryLabel = when {
                    remaining < 0 -> "Expired ${-remaining}d ago (${formatDate(nearest)})"
                    remaining == 0L -> "Expires today"
                    remaining == 1L -> "Expires tomorrow"
                    else -> "Next expiry: ${formatDate(nearest)} (${remaining}d)"
                }
                Text(
                    text = expiryLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (remaining <= 3) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onAddBatch) {
                    Text("+ Batch")
                }
                OutlinedButton(
                    onClick = onDeductStock,
                    enabled = product.totalStock > 0
                ) {
                    Text("Deduct")
                }
                Spacer(modifier = Modifier.weight(1f))
                if (product.batches.isNotEmpty()) {
                    AssistChip(
                        onClick = { expanded = !expanded },
                        label = {
                            Text(
                                if (expanded) {
                                    "Hide (${product.batches.size})"
                                } else {
                                    "Batches (${product.batches.size})"
                                }
                            )
                        }
                    )
                }
            }

            if (expanded && product.batches.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    product.batches.forEach { batch ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Qty: ${batch.quantity}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                val expiryText = batch.expiryDate?.let {
                                    "Exp: ${formatDate(it)} • Remind ${batch.reminderDaysBefore}d before"
                                } ?: "Non-perishable"
                                Text(
                                    text = expiryText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onEditBatch(batch) }) {
                                Text("Edit")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductEditorDialog(
    title: String,
    existingProduct: Product?,
    onDismiss: () -> Unit,
    onSave: (Product, Batch?) -> Unit
) {
    val isCreating = existingProduct == null

    var name by remember(existingProduct) { mutableStateOf(existingProduct?.name.orEmpty()) }
    var sku by remember(existingProduct) { mutableStateOf(existingProduct?.sku.orEmpty()) }
    var category by remember(existingProduct) {
        mutableStateOf(existingProduct?.category ?: "General")
    }
    var minStock by remember(existingProduct) {
        mutableStateOf((existingProduct?.minStockThreshold ?: 5).toString())
    }
    var targetStock by remember(existingProduct) {
        mutableStateOf((existingProduct?.targetStockLevel ?: 20).toString())
    }
    var avgDailyUsage by remember(existingProduct) {
        mutableStateOf((existingProduct?.avgDailyUsage ?: 0.0).toString())
    }
    var leadTimeDays by remember(existingProduct) {
        mutableStateOf((existingProduct?.leadTimeDays ?: 2).toString())
    }

    var initialQty by remember { mutableStateOf("0") }
    var initialExpiryDate by remember { mutableStateOf<Long?>(null) }
    var initialReminderDays by remember { mutableStateOf("7") }

    var errorText by remember { mutableStateOf<String?>(null) }
    var showSkuScanner by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Product name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sku,
                    onValueChange = {
                        sku = it
                        errorText = null
                    },
                    label = { Text("SKU / Barcode *") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showSkuScanner = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_qr_code_scanner),
                                contentDescription = "Scan barcode for SKU"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minStock,
                        onValueChange = { minStock = it.filter(Char::isDigit) },
                        label = { Text("Min stock") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetStock,
                        onValueChange = { targetStock = it.filter(Char::isDigit) },
                        label = { Text("Target stock") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = avgDailyUsage,
                        onValueChange = { input ->
                            avgDailyUsage = input.filter { it.isDigit() || it == '.' }
                        },
                        label = { Text("Avg daily use") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = leadTimeDays,
                        onValueChange = { leadTimeDays = it.filter(Char::isDigit) },
                        label = { Text("Lead days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isCreating) {
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider()
                    Text(
                        text = "Initial Stock (Optional)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedTextField(
                        value = initialQty,
                        onValueChange = { initialQty = it.filter(Char::isDigit) },
                        label = { Text("Opening quantity") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExpiryDatePickerField(
                        expiryDate = initialExpiryDate,
                        onExpiryDateChange = { initialExpiryDate = it }
                    )
                    OutlinedTextField(
                        value = initialReminderDays,
                        onValueChange = { initialReminderDays = it.filter(Char::isDigit) },
                        label = { Text("Remind days before expiry") },
                        singleLine = true,
                        enabled = initialExpiryDate != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val min = minStock.toIntOrNull() ?: 0
                    val target = targetStock.toIntOrNull() ?: 0
                    val daily = avgDailyUsage.toDoubleOrNull() ?: 0.0
                    val lead = leadTimeDays.toIntOrNull() ?: 1
                    val openQty = initialQty.toIntOrNull() ?: 0
                    val reminderDays = initialReminderDays.toIntOrNull() ?: 7

                    when {
                        name.isBlank() -> errorText = "Product name is required."
                        sku.isBlank() -> errorText = "SKU is required."
                        target < min -> errorText = "Target stock must be >= min stock."
                        else -> {
                            val product = (existingProduct ?: Product(
                                sku = sku,
                                name = name,
                                category = category,
                                minStockThreshold = min,
                                targetStockLevel = target
                            )).copy(
                                sku = sku.trim(),
                                name = name.trim(),
                                category = category.trim().ifEmpty { "General" },
                                minStockThreshold = min,
                                targetStockLevel = target,
                                avgDailyUsage = daily,
                                leadTimeDays = lead
                            )
                            val initialBatch = if (isCreating && openQty > 0) {
                                Batch(
                                    quantity = openQty,
                                    expiryDate = initialExpiryDate,
                                    reminderDaysBefore = reminderDays
                                )
                            } else {
                                null
                            }
                            onSave(product, initialBatch)
                        }
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showSkuScanner) {
        BarcodeScannerDialog(
            title = "Scan Product Barcode",
            onBarcodeScanned = { code ->
                sku = code
                errorText = null
                showSkuScanner = false
            },
            onDismiss = { showSkuScanner = false }
        )
    }
}

@Composable
private fun DeductStockDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var quantityText by remember { mutableStateOf("1") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Deduct Stock - ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Available: ${product.totalStock} units (deducts earliest expiry first).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = {
                        quantityText = it.filter(Char::isDigit)
                        errorText = null
                    },
                    label = { Text("Quantity to deduct") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val qty = quantityText.toIntOrNull()
                    if (qty == null || qty <= 0) {
                        errorText = "Enter a quantity greater than 0."
                    } else {
                        onConfirm(qty)
                    }
                }
            ) {
                Text("Deduct")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
