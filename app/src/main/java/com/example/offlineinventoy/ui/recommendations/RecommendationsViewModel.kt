package com.example.offlineinventoy.ui.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offlineinventoy.domain.model.Batch
import com.example.offlineinventoy.domain.model.ReorderRecommendation
import com.example.offlineinventoy.domain.model.ReorderUrgency
import com.example.offlineinventoy.domain.repository.InventoryRepository
import com.example.offlineinventoy.domain.usecase.GetReorderRecommendationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecommendationsUiState(
    val recommendations: List<ReorderRecommendation> = emptyList(),
    val outOfStockCount: Int = 0,
    val criticalCount: Int = 0,
    val lowStockCount: Int = 0
)

@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    getReorderRecommendationsUseCase: GetReorderRecommendationsUseCase,
    private val repository: InventoryRepository
) : ViewModel() {

    val uiState: StateFlow<RecommendationsUiState> = getReorderRecommendationsUseCase()
        .map { items ->
            RecommendationsUiState(
                recommendations = items,
                outOfStockCount = items.count { it.urgency == ReorderUrgency.OUT_OF_STOCK },
                criticalCount = items.count { it.urgency == ReorderUrgency.CRITICAL },
                lowStockCount = items.count { it.urgency == ReorderUrgency.LOW_STOCK }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RecommendationsUiState()
        )

    fun receiveOrder(productId: Long, quantity: Int, expiryDate: Long?, reminderDays: Int) {
        if (quantity <= 0) return
        viewModelScope.launch {
            repository.addBatch(
                Batch(
                    productId = productId,
                    quantity = quantity,
                    expiryDate = expiryDate,
                    reminderDaysBefore = reminderDays
                )
            )
        }
    }
}
