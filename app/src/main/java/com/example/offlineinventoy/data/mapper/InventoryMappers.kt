package com.example.offlineinventoy.data.mapper

import com.example.offlineinventoy.data.local.entity.AuditLogEntity
import com.example.offlineinventoy.data.local.entity.BatchEntity
import com.example.offlineinventoy.data.local.entity.ExpiringBatchInfo
import com.example.offlineinventoy.data.local.entity.ProductEntity
import com.example.offlineinventoy.data.local.entity.ProductWithBatches
import com.example.offlineinventoy.domain.model.AuditLog
import com.example.offlineinventoy.domain.model.Batch
import com.example.offlineinventoy.domain.model.ExpiringBatch
import com.example.offlineinventoy.domain.model.Product

fun BatchEntity.toDomain(): Batch = Batch(
    batchId = batchId,
    productId = productId,
    quantity = quantity,
    expiryDate = expiryDate,
    reminderDaysBefore = reminderDaysBefore,
    isReminderSent = isReminderSent
)

fun Batch.toEntity(): BatchEntity = BatchEntity(
    batchId = batchId,
    productId = productId,
    quantity = quantity,
    expiryDate = expiryDate,
    reminderDaysBefore = reminderDaysBefore,
    isReminderSent = isReminderSent
)

fun ProductWithBatches.toDomain(): Product = Product(
    productId = product.productId,
    sku = product.sku,
    name = product.name,
    category = product.category,
    minStockThreshold = product.minStockThreshold,
    targetStockLevel = product.targetStockLevel,
    avgDailyUsage = product.avgDailyUsage,
    leadTimeDays = product.leadTimeDays,
    updatedAt = product.updatedAt,
    batches = batches
        .map { it.toDomain() }
        .sortedWith(
            compareBy<Batch>(
                { it.expiryDate == null },
                { it.expiryDate ?: Long.MAX_VALUE },
                { it.batchId }
            )
        )
)

fun Product.toEntity(): ProductEntity = ProductEntity(
    productId = productId,
    sku = sku.trim(),
    name = name.trim(),
    category = category.trim(),
    minStockThreshold = minStockThreshold,
    targetStockLevel = targetStockLevel,
    avgDailyUsage = avgDailyUsage,
    leadTimeDays = leadTimeDays,
    updatedAt = updatedAt
)

fun AuditLogEntity.toDomain(): AuditLog = AuditLog(
    auditId = auditId,
    productId = productId,
    expectedQty = expectedQty,
    countedQty = countedQty,
    variance = variance,
    notes = notes,
    timestamp = timestamp
)

fun AuditLog.toEntity(): AuditLogEntity = AuditLogEntity(
    auditId = auditId,
    productId = productId,
    expectedQty = expectedQty,
    countedQty = countedQty,
    variance = variance,
    notes = notes.trim(),
    timestamp = timestamp
)

fun ExpiringBatchInfo.toDomain(): ExpiringBatch = ExpiringBatch(
    batch = batch.toDomain(),
    productName = productName,
    productSku = productSku
)
