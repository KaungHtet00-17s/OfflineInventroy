package com.example.offlineinventoy.ui.expiry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offlineinventoy.domain.model.ExpiringBatch
import com.example.offlineinventoy.domain.usecase.ObserveExpiringBatchesUseCase
import com.example.offlineinventoy.domain.usecase.UpdateBatchReminderUseCase
import com.example.offlineinventoy.worker.ExpiryWorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExpiryRemindersUiState(
    val expiringBatches: List<ExpiringBatch> = emptyList(),
    val message: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class ExpiryRemindersViewModel @Inject constructor(
    observeExpiringBatchesUseCase: ObserveExpiringBatchesUseCase,
    private val updateBatchReminderUseCase: UpdateBatchReminderUseCase,
    private val expiryWorkScheduler: ExpiryWorkScheduler
) : ViewModel() {

    private val status = MutableStateFlow(Pair<String?, String?>(null, null))

    val uiState: StateFlow<ExpiryRemindersUiState> = combine(
        observeExpiringBatchesUseCase(),
        status
    ) { expiring, (message, error) ->
        ExpiryRemindersUiState(
            expiringBatches = expiring,
            message = message,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpiryRemindersUiState()
    )

    fun updateBatchReminder(
        batchId: Long,
        expiryDate: Long?,
        reminderDaysBefore: Int
    ) {
        viewModelScope.launch {
            updateBatchReminderUseCase(batchId, expiryDate, reminderDaysBefore)
                .onSuccess {
                    status.value = "Expiry reminder updated." to null
                }
                .onFailure { error ->
                    status.value = null to (error.message ?: "Failed to update reminder.")
                }
        }
    }

    fun triggerImmediateCheck() {
        expiryWorkScheduler.runImmediateCheck()
        status.value = "Expiry check scheduled." to null
    }

    fun clearMessages() {
        status.value = null to null
    }
}
