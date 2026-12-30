package com.keuanganku.app.backup

import com.keuanganku.app.data.CategoryEntity
import com.keuanganku.app.data.TransactionEntity
import com.keuanganku.app.data.TransactionType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    private val fileDateFormatter = DateTimeFormatter.BASIC_ISO_DATE

    fun defaultFileName(date: LocalDate = LocalDate.now()): String {
        return "backup-keuangan-${date.format(fileDateFormatter)}.json"
    }

    fun encode(
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val payload = BackupPayload(
            schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = exportedAtMillis,
            categories = categories.map {
                BackupCategory(
                    id = it.id,
                    name = it.name,
                    type = it.type.name,
                    isArchived = it.isArchived,
                    sortOrder = it.sortOrder
                )
            },
            transactions = transactions.map {
                BackupTransaction(
                    id = it.id,
                    type = it.type.name,
                    amount = it.amount,
                    categoryId = it.categoryId,
                    note = it.note,
                    dateEpochDay = it.dateEpochDay,
                    createdAtMillis = it.createdAtMillis
                )
            }
        )
        return json.encodeToString(payload)
    }

    fun decodeAndValidate(jsonString: String): ValidatedBackup {
        if (jsonString.isBlank()) {
            throw BackupValidationException("File backup kosong atau tidak dapat dibaca")
        }
        val payload = try {
            json.decodeFromString<BackupPayload>(jsonString)
        } catch (e: SerializationException) {
            throw BackupValidationException("Format file backup tidak valid")
        } catch (e: IllegalArgumentException) {
            throw BackupValidationException("Format file backup tidak valid")
        }

        if (payload.schemaVersion != BackupPayload.CURRENT_SCHEMA_VERSION) {
            throw BackupValidationException("Versi file backup (${payload.schemaVersion}) tidak didukung")
        }

        val categoryById = LinkedHashMap<Long, CategoryEntity>(payload.categories.size)
        for (raw in payload.categories) {
            if (raw.id <= 0L) {
                throw BackupValidationException("ID kategori pada file backup tidak valid")
            }
            if (categoryById.containsKey(raw.id)) {
                throw BackupValidationException("Terdapat ID kategori duplikat di file backup")
            }
            val trimmedName = raw.name.trim()
            if (trimmedName.isEmpty()) {
                throw BackupValidationException("Terdapat nama kategori kosong di file backup")
            }
            val type = parseType(raw.type)
            categoryById[raw.id] = CategoryEntity(
                id = raw.id,
                name = trimmedName,
                type = type,
                isArchived = raw.isArchived,
                sortOrder = raw.sortOrder
            )
        }

        val activeExpenseCount = categoryById.values.count { it.type == TransactionType.EXPENSE && !it.isArchived }
        val activeIncomeCount = categoryById.values.count { it.type == TransactionType.INCOME && !it.isArchived }
        if (activeExpenseCount == 0 || activeIncomeCount == 0) {
            throw BackupValidationException("File backup harus memiliki minimal 1 kategori aktif untuk Pengeluaran dan Pemasukan")
        }

        val maxAmount = 999_999_999_999_999L
        val seenTxIds = HashSet<Long>(payload.transactions.size)
        val transactions = payload.transactions.map { raw ->
            if (raw.id <= 0L || !seenTxIds.add(raw.id)) {
                throw BackupValidationException("Terdapat ID transaksi tidak valid atau duplikat di file backup")
            }
            if (raw.amount <= 0L || raw.amount > maxAmount) {
                throw BackupValidationException("Terdapat transaksi dengan nominal tidak valid di file backup")
            }
            if (runCatching { LocalDate.ofEpochDay(raw.dateEpochDay) }.isFailure) {
                throw BackupValidationException("Terdapat transaksi dengan tanggal tidak valid di file backup")
            }
            val type = parseType(raw.type)
            val category = categoryById[raw.categoryId]
                ?: throw BackupValidationException("Terdapat transaksi dengan kategori yang tidak ditemukan di file backup")
            if (category.type != type) {
                throw BackupValidationException("Terdapat transaksi yang jenisnya tidak cocok dengan kategorinya di file backup")
            }
            TransactionEntity(
                id = raw.id,
                type = type,
                amount = raw.amount,
                categoryId = raw.categoryId,
                note = raw.note,
                dateEpochDay = raw.dateEpochDay,
                createdAtMillis = raw.createdAtMillis
            )
        }

        return ValidatedBackup(
            categories = categoryById.values.toList(),
            transactions = transactions
        )
    }

    private fun parseType(raw: String): TransactionType {
        return try {
            TransactionType.valueOf(raw)
        } catch (_: IllegalArgumentException) {
            throw BackupValidationException("Jenis transaksi tidak dikenali: $raw")
        }
    }
}
