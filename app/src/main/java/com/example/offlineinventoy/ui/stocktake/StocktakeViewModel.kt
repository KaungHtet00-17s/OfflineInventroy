package com.example.offlineinventoy.ui.stocktake

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offlineinventoy.domain.model.AuditLog
import com.example.offlineinventoy.domain.model.Product
import com.example.offlineinventoy.domain.model.StocktakeEntry
import com.example.offlineinventoy.domain.repository.InventoryRepository
import com.example.offlineinventoy.domain.usecase.ReconcileInventoryCountUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StocktakeUiState(
    val products: List<Product> = emptyList(),
    val draftCounts: Map<Long, Int> = emptyMap(),
    val auditLogs: List<AuditLog> = emptyList(),
    val isSubmitting: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class StocktakeViewModel @Inject constructor(
    repository: InventoryRepository,
    private val reconcileInventoryCountUseCase: ReconcileInventoryCountUseCase
) : ViewModel() {

    private val draftCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    private val isSubmitting = MutableStateFlow(false)
    private val status = MutableStateFlow(Pair<String?, String?>(null, null))

    val uiState: StateFlow<StocktakeUiState> = combine(
        repository.observeProducts(),
        draftCounts,
        repository.observeAllAuditLogs(),
        isSubmitting,
        status
    ) { products, drafts, logs, submitting, (message, error) ->
        StocktakeUiState(
            products = products,
            draftCounts = drafts,
            auditLogs = logs,
            isSubmitting = submitting,
            message = message,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StocktakeUiState()
    )

    fun setCountedQuantity(productId: Long, quantity: Int) {
        if (quantity < 0) return
        draftCounts.update { it + (productId to quantity) }
    }

    fun clearCountedQuantity(productId: Long) {
        draftCounts.update { it - productId }
    }

    fun clearDraft() {
        draftCounts.value = emptyMap()
    }

    fun submitStocktake(notes: String = "") {
        val entries = draftCounts.value.map { (productId, countedQty) ->
            StocktakeEntry(
                productId = productId,
                countedQty = countedQty,
                notes = notes
            )
        }
        if (entries.isEmpty()) {
            status.value = null to "Enter at least one counted quantity."
            return
        }

        viewModelScope.launch {
            isSubmitting.value = true
            try {
                val logs = reconcileInventoryCountUseCase(entries)
                draftCounts.value = emptyMap()
                status.value = "Reconciled ${logs.size} item(s)." to null
            } catch (e: Exception) {
                status.value = null to (e.message ?: "Failed to reconcile count.")
            } finally {
                isSubmitting.value = false
            }
        }
    }

    fun clearMessages() {
        status.value = null to null
    }
}
