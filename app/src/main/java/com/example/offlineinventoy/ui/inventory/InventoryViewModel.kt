package com.example.offlineinventoy.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offlineinventoy.domain.model.Batch
import com.example.offlineinventoy.domain.model.Product
import com.example.offlineinventoy.domain.repository.InventoryRepository
import com.example.offlineinventoy.domain.usecase.DeductStockFefoUseCase
import com.example.offlineinventoy.domain.usecase.FefoDeductionResult
import com.example.offlineinventoy.domain.usecase.SaveProductResult
import com.example.offlineinventoy.domain.usecase.SaveProductUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InventoryUiState(
    val searchQuery: String = "",
    val products: List<Product> = emptyList(),
    val categories: List<String> = emptyList(),
    val message: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class InventoryViewModel @Inject constructor(
    private val repository: InventoryRepository,
    private val saveProductUseCase: SaveProductUseCase,
    private val deductStockFefoUseCase: DeductStockFefoUseCase
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val status = MutableStateFlow(Pair<String?, String?>(null, null))

    @OptIn(ExperimentalCoroutinesApi::class)
    private val productsFlow = searchQuery.flatMapLatest { query ->
        if (query.isBlank()) {
            repository.observeProducts()
        } else {
            repository.searchProducts(query)
        }
    }

    val uiState: StateFlow<InventoryUiState> = combine(
        searchQuery,
        productsFlow,
        repository.observeCategories(),
        status
    ) { query, products, categories, (message, error) ->
        InventoryUiState(
            searchQuery = query,
            products = products,
            categories = categories,
            message = message,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InventoryUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun saveProduct(product: Product, initialBatch: Batch? = null) {
        viewModelScope.launch {
            when (val result = saveProductUseCase(product, initialBatch)) {
                is SaveProductResult.Success -> status.value = "Product saved." to null
                is SaveProductResult.ValidationError -> status.value = null to result.message
                is SaveProductResult.DuplicateSku -> status.value =
                    null to "SKU '${result.sku}' already exists."
            }
        }
    }

    fun deleteProduct(productId: Long) {
        viewModelScope.launch {
            repository.deleteProductById(productId)
            status.value = "Product deleted." to null
        }
    }

    fun addBatch(batch: Batch) {
        viewModelScope.launch {
            if (batch.quantity <= 0) {
                status.value = null to "Batch quantity must be greater than zero."
                return@launch
            }
            if (batch.reminderDaysBefore < 0) {
                status.value = null to "Reminder days cannot be negative."
                return@launch
            }
            repository.addBatch(batch)
            status.value = "Batch added." to null
        }
    }

    fun updateBatch(batch: Batch) {
        viewModelScope.launch {
            if (batch.quantity < 0) {
                status.value = null to "Batch quantity cannot be negative."
                return@launch
            }
            if (batch.reminderDaysBefore < 0) {
                status.value = null to "Reminder days cannot be negative."
                return@launch
            }
            repository.updateBatch(batch)
            status.value = "Batch updated." to null
        }
    }

    fun deleteBatch(batch: Batch) {
        viewModelScope.launch {
            repository.deleteBatch(batch)
            status.value = "Batch deleted." to null
        }
    }

    fun deductStock(productId: Long, quantity: Int) {
        viewModelScope.launch {
            when (val result = deductStockFefoUseCase(productId, quantity)) {
                is FefoDeductionResult.Success -> status.value =
                    "Deducted ${result.deductedTotal} units (FEFO)." to null
                is FefoDeductionResult.InvalidQuantity -> status.value =
                    null to "Quantity must be greater than zero."
                is FefoDeductionResult.InsufficientStock -> status.value =
                    null to "Only ${result.available} available (requested ${result.requested})."
            }
        }
    }

    fun clearMessages() {
        status.update { null to null }
    }
}
