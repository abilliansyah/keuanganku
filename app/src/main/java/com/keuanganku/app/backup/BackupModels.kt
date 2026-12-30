package com.keuanganku.app.backup

import com.keuanganku.app.data.CategoryEntity
import com.keuanganku.app.data.TransactionEntity
import kotlinx.serialization.Serializable

class BackupValidationException(message: String) : IllegalArgumentException(message)

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val type: String,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0
)

@Serializable
data class BackupTransaction(
    val id: Long,
    val type: String,
    val amount: Long,
    val categoryId: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAtMillis: Long
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long,
    val categories: List<BackupCategory>,
    val transactions: List<BackupTransaction>
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class ValidatedBackup(
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>
)
