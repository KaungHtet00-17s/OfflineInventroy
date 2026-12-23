package com.example.offlineinventoy.domain.repository

import com.example.offlineinventoy.domain.model.AuditLog
import com.example.offlineinventoy.domain.model.Batch
import com.example.offlineinventoy.domain.model.ExpiringBatch
import com.example.offlineinventoy.domain.model.Product
import kotlinx.coroutines.flow.Flow

interface InventoryRepository {

    // Products
    fun observeProducts(): Flow<List<Product>>
    fun searchProducts(query: String): Flow<List<Product>>
    fun observeProductById(productId: Long): Flow<Product?>
    fun observeCategories(): Flow<List<String>>
    suspend fun getAllProducts(): List<Product>
    suspend fun getProductById(productId: Long): Product?
    suspend fun getProductBySku(sku: String): Product?
    suspend fun createProductWithInitialBatch(product: Product, initialBatch: Batch?): Long
    suspend fun updateProduct(product: Product)
    suspend fun deleteProductById(productId: Long)

    // Batches
    suspend fun getActiveBatchesFefo(productId: Long): List<Batch>
    suspend fun getLatestBatch(productId: Long): Batch?
    suspend fun getBatchById(batchId: Long): Batch?
    suspend fun getPendingExpiringBatches(currentTimeMillis: Long): List<ExpiringBatch>
    suspend fun addBatch(batch: Batch): Long
    suspend fun updateBatch(batch: Batch)
    suspend fun deleteBatch(batch: Batch)
    suspend fun markRemindersSent(batchIds: List<Long>)

    // Audit Logs
    fun observeAllAuditLogs(): Flow<List<AuditLog>>
    fun observeAuditLogsForProduct(productId: Long): Flow<List<AuditLog>>
    suspend fun insertAuditLog(auditLog: AuditLog): Long

    // Transaction boundary
    suspend fun <T> runInTransaction(block: suspend () -> T): T
}
