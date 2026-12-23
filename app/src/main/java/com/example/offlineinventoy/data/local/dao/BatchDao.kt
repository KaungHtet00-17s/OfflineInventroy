package com.example.offlineinventoy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.offlineinventoy.data.local.entity.BatchEntity
import com.example.offlineinventoy.data.local.entity.ExpiringBatchInfo
import kotlinx.coroutines.flow.Flow

@Dao
interface BatchDao {

    @Query(
        """
        SELECT * FROM batches
        WHERE productId = :productId
        ORDER BY (expiryDate IS NULL) ASC, expiryDate ASC, batchId ASC
        """
    )
    fun observeBatchesForProduct(productId: Long): Flow<List<BatchEntity>>

    @Query(
        """
        SELECT * FROM batches
        WHERE productId = :productId AND quantity > 0
        ORDER BY (expiryDate IS NULL) ASC, expiryDate ASC, batchId ASC
        """
    )
    suspend fun getActiveBatchesFefo(productId: Long): List<BatchEntity>

    @Query(
        """
        SELECT * FROM batches
        WHERE productId = :productId
        ORDER BY batchId DESC
        LIMIT 1
        """
    )
    suspend fun getLatestBatch(productId: Long): BatchEntity?

    @Query("SELECT * FROM batches WHERE batchId = :batchId LIMIT 1")
    suspend fun getBatchById(batchId: Long): BatchEntity?

    @Query(
        """
        SELECT b.*, p.name AS productName, p.sku AS productSku
        FROM batches b
        INNER JOIN products p ON p.productId = b.productId
        WHERE b.quantity > 0
          AND b.expiryDate IS NOT NULL
          AND b.isReminderSent = 0
          AND (b.expiryDate - (b.reminderDaysBefore * 86400000)) <= :currentTimeMillis
        ORDER BY b.expiryDate ASC
        """
    )
    suspend fun getPendingExpiringBatches(currentTimeMillis: Long): List<ExpiringBatchInfo>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBatch(batch: BatchEntity): Long

    @Update
    suspend fun updateBatch(batch: BatchEntity)

    @Delete
    suspend fun deleteBatch(batch: BatchEntity)

    @Query("UPDATE batches SET isReminderSent = 1 WHERE batchId IN (:batchIds)")
    suspend fun markRemindersSent(batchIds: List<Long>)
}
