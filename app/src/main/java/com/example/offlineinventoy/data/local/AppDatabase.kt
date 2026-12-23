package com.example.offlineinventoy.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.offlineinventoy.data.local.dao.AuditDao
import com.example.offlineinventoy.data.local.dao.BatchDao
import com.example.offlineinventoy.data.local.dao.ProductDao
import com.example.offlineinventoy.data.local.entity.AuditLogEntity
import com.example.offlineinventoy.data.local.entity.BatchEntity
import com.example.offlineinventoy.data.local.entity.ProductEntity

@Database(
    entities = [
        ProductEntity::class,
        BatchEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun batchDao(): BatchDao
    abstract fun auditDao(): AuditDao

    companion object {
        const val DATABASE_NAME = "offline_inventory.db"
    }
}
