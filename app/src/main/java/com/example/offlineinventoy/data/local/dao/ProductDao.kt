package com.example.offlineinventoy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.offlineinventoy.data.local.entity.ProductEntity
import com.example.offlineinventoy.data.local.entity.ProductWithBatches
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Transaction
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeProductsWithBatches(): Flow<List<ProductWithBatches>>

    @Transaction
    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun getAllProductsWithBatches(): List<ProductWithBatches>

    @Transaction
    @Query(
        """
        SELECT * FROM products
        WHERE name LIKE '%' || :query || '%'
           OR sku LIKE '%' || :query || '%'
           OR category LIKE '%' || :query || '%'
        ORDER BY name ASC
        """
    )
    fun searchProductsWithBatches(query: String): Flow<List<ProductWithBatches>>

    @Transaction
    @Query("SELECT * FROM products WHERE productId = :productId")
    fun observeProductWithBatchesById(productId: Long): Flow<ProductWithBatches?>

    @Transaction
    @Query("SELECT * FROM products WHERE productId = :productId")
    suspend fun getProductWithBatchesById(productId: Long): ProductWithBatches?

    @Query("SELECT * FROM products WHERE sku = :sku LIMIT 1")
    suspend fun getProductBySku(sku: String): ProductEntity?

    @Query("SELECT DISTINCT category FROM products ORDER BY category ASC")
    fun observeCategories(): Flow<List<String>>

    // ABORT prevents silently overwriting an existing product when a duplicate SKU is entered
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE productId = :productId")
    suspend fun deleteProductById(productId: Long)
}
