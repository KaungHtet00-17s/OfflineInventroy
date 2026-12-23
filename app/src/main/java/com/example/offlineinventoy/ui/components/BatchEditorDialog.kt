package com.example.offlineinventoy.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpiryDatePickerField(
    expiryDate: Long?,
    onExpiryDateChange: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showPicker = true },
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = expiryDate?.let { "Expires: ${formatDate(it)}" }
                        ?: "Set expiry date (optional)"
                )
            }
            if (expiryDate != null) {
                TextButton(onClick = { onExpiryDateChange(null) }) {
                    Text("Clear")
                }
            }
        }
    }

    if (showPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcPickerMillis(
                expiryDate ?: localStartOfDayOffset(30)
            )
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            onExpiryDateChange(utcPickerMillisToLocalStartOfDay(utcMillis))
                        }
                        showPicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun BatchEditorDialog(
    title: String,
    initialQuantity: Int,
    initialExpiryDate: Long?,
    initialReminderDays: Int,
    showQuantityField: Boolean = true,
    allowZeroQuantity: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (quantity: Int, expiryDate: Long?, reminderDays: Int) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var quantityText by remember(initialQuantity) { mutableStateOf(initialQuantity.toString()) }
    var expiryDate by remember(initialExpiryDate) { mutableStateOf(initialExpiryDate) }
    var reminderDaysText by remember(initialReminderDays) {
        mutableStateOf(initialReminderDays.toString())
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (showQuantityField) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = {
                            quantityText = it.filter(Char::isDigit)
                            errorText = null
                        },
                        label = { Text("Quantity") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                ExpiryDatePickerField(
                    expiryDate = expiryDate,
                    onExpiryDateChange = { expiryDate = it }
                )

                OutlinedTextField(
                    value = reminderDaysText,
                    onValueChange = {
                        reminderDaysText = it.filter(Char::isDigit)
                        errorText = null
                    },
                    label = { Text("Remind days before expiry") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    enabled = expiryDate != null,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val qty = if (showQuantityField) {
                        quantityText.toIntOrNull()
                    } else {
                        initialQuantity
                    }
                    val reminderDays = reminderDaysText.toIntOrNull() ?: 7

                    val minQty = if (allowZeroQuantity) 0 else 1
                    when {
                        showQuantityField && (qty == null || qty < minQty) -> {
                            errorText = if (allowZeroQuantity) {
                                "Quantity must be 0 or greater."
                            } else {
                                "Quantity must be at least 1."
                            }
                        }
                        reminderDays < 0 -> {
                            errorText = "Reminder days cannot be negative."
                        }
                        else -> onConfirm(qty ?: initialQuantity, expiryDate, reminderDays)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = "Delete",
                            color = androidx.compose.material3.MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
