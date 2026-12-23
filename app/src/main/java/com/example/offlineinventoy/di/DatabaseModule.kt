package com.example.offlineinventoy.di

import android.content.Context
import androidx.room.Room
import com.example.offlineinventoy.data.local.AppDatabase
import com.example.offlineinventoy.data.local.dao.AuditDao
import com.example.offlineinventoy.data.local.dao.BatchDao
import com.example.offlineinventoy.data.local.dao.ProductDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase = Room.databaseBuilder(
        context,
        AppDatabase::class.java,
        AppDatabase.DATABASE_NAME
    ).build()

    @Provides
    fun provideProductDao(db: AppDatabase): ProductDao = db.productDao()

    @Provides
    fun provideBatchDao(db: AppDatabase): BatchDao = db.batchDao()

    @Provides
    fun provideAuditDao(db: AppDatabase): AuditDao = db.auditDao()
}
