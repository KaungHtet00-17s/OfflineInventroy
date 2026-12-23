package com.example.offlineinventoy.domain.usecase

import com.example.offlineinventoy.domain.model.ExpiringBatch
import com.example.offlineinventoy.domain.repository.InventoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Emits all in-stock perishable batches that have reached their custom
 * expiry reminder window (or have already expired).
 */
class ObserveExpiringBatchesUseCase @Inject constructor(
    private val repository: InventoryRepository
) {
    operator fun invoke(
        nowMillis: () -> Long = System::currentTimeMillis
    ): Flow<List<ExpiringBatch>> =
        repository.observeProducts().map { products ->
            val currentTime = nowMillis()
            products
                .flatMap { product ->
                    product.batches
                        .filter { batch ->
                            val expiry = batch.expiryDate
                            batch.quantity > 0 &&
                                expiry != null &&
                                (expiry - batch.reminderDaysBefore * MILLIS_PER_DAY) <= currentTime
                        }
                        .map { batch ->
                            ExpiringBatch(
                                batch = batch,
                                productName = product.name,
                                productSku = product.sku
                            )
                        }
                }
                .sortedWith(
                    compareBy<ExpiringBatch>(
                        { it.batch.expiryDate ?: Long.MAX_VALUE },
                        { it.productName.lowercase() }
                    )
                )
        }

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L
    }
}
