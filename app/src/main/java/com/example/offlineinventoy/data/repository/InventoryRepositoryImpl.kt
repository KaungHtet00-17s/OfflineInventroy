package com.example.offlineinventoy.data.repository

import androidx.room.withTransaction
import com.example.offlineinventoy.data.local.AppDatabase
import com.example.offlineinventoy.data.local.dao.AuditDao
import com.example.offlineinventoy.data.local.dao.BatchDao
import com.example.offlineinventoy.data.local.dao.ProductDao
import com.example.offlineinventoy.data.mapper.toDomain
import com.example.offlineinventoy.data.mapper.toEntity
import com.example.offlineinventoy.domain.model.AuditLog
import com.example.offlineinventoy.domain.model.Batch
import com.example.offlineinventoy.domain.model.ExpiringBatch
import com.example.offlineinventoy.domain.model.Product
import com.example.offlineinventoy.domain.repository.InventoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InventoryRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val productDao: ProductDao,
    private val batchDao: BatchDao,
    private val auditDao: AuditDao
) : InventoryRepository {

    override fun observeProducts(): Flow<List<Product>> =
        productDao.observeProductsWithBatches()
            .map { list -> list.map { it.toDomain() } }

    override fun searchProducts(query: String): Flow<List<Product>> =
        productDao.searchProductsWithBatches(query.trim())
            .map { list -> list.map { it.toDomain() } }

    override fun observeProductById(productId: Long): Flow<Product?> =
        productDao.observeProductWithBatchesById(productId)
            .map { it?.toDomain() }

    override fun observeCategories(): Flow<List<String>> =
        productDao.observeCategories()

    override suspend fun getAllProducts(): List<Product> =
        productDao.getAllProductsWithBatches().map { it.toDomain() }

    override suspend fun getProductById(productId: Long): Product? =
        productDao.getProductWithBatchesById(productId)?.toDomain()

    override suspend fun getProductBySku(sku: String): Product? =
        productDao.getProductBySku(sku.trim())?.let { entity ->
            productDao.getProductWithBatchesById(entity.productId)?.toDomain()
        }

    override suspend fun createProductWithInitialBatch(
        product: Product,
        initialBatch: Batch?
    ): Long = database.withTransaction {
        val newProductId = productDao.insertProduct(
            product.copy(updatedAt = System.currentTimeMillis()).toEntity()
        )
        if (initialBatch != null) {
            batchDao.insertBatch(
                initialBatch.copy(
                    batchId = 0L,
                    productId = newProductId,
                    isReminderSent = false
                ).toEntity()
            )
        }
        newProductId
    }

    override suspend fun updateProduct(product: Product) {
        productDao.updateProduct(
            product.copy(updatedAt = System.currentTimeMillis()).toEntity()
        )
    }

    override suspend fun deleteProductById(productId: Long) {
        productDao.deleteProductById(productId)
    }

    override suspend fun getActiveBatchesFefo(productId: Long): List<Batch> =
        batchDao.getActiveBatchesFefo(productId).map { it.toDomain() }

    override suspend fun getLatestBatch(productId: Long): Batch? =
        batchDao.getLatestBatch(productId)?.toDomain()

    override suspend fun getBatchById(batchId: Long): Batch? =
        batchDao.getBatchById(batchId)?.toDomain()

    override suspend fun getPendingExpiringBatches(
        currentTimeMillis: Long
    ): List<ExpiringBatch> =
        batchDao.getPendingExpiringBatches(currentTimeMillis).map { it.toDomain() }

    override suspend fun addBatch(batch: Batch): Long =
        batchDao.insertBatch(batch.copy(batchId = 0L, isReminderSent = false).toEntity())

    override suspend fun updateBatch(batch: Batch) {
        val existing = batchDao.getBatchById(batch.batchId)
        val shouldResetReminder = existing != null && (
                existing.expiryDate != batch.expiryDate ||
                        existing.reminderDaysBefore != batch.reminderDaysBefore
                )
        val updated = if (shouldResetReminder) {
            batch.copy(isReminderSent = false)
        } else {
            batch
        }
        batchDao.updateBatch(updated.toEntity())
    }

    override suspend fun deleteBatch(batch: Batch) {
        batchDao.deleteBatch(batch.toEntity())
    }

    override suspend fun markRemindersSent(batchIds: List<Long>) {
        if (batchIds.isNotEmpty()) {
            batchDao.markRemindersSent(batchIds)
        }
    }

    override fun observeAllAuditLogs(): Flow<List<AuditLog>> =
        auditDao.observeAllAuditLogs().map { list -> list.map { it.toDomain() } }

    override fun observeAuditLogsForProduct(productId: Long): Flow<List<AuditLog>> =
        auditDao.observeAuditLogsForProduct(productId).map { list -> list.map { it.toDomain() } }

    override suspend fun insertAuditLog(auditLog: AuditLog): Long =
        auditDao.insertAuditLog(auditLog.toEntity())

    override suspend fun <T> runInTransaction(block: suspend () -> T): T =
        database.withTransaction { block() }
}
