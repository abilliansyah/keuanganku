package com.keuanganku.app.backup

import com.keuanganku.app.data.FinanceRepository
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets

class BackupManager(private val repository: FinanceRepository) {
    suspend fun exportToStream(outputStream: OutputStream) {
        val (categories, transactions) = repository.exportSnapshot()
        val json = BackupCodec.encode(categories = categories, transactions = transactions)
        outputStream.writer(StandardCharsets.UTF_8).use { writer ->
            writer.write(json)
            writer.flush()
        }
    }

    fun parseAndValidateFromStream(inputStream: InputStream): ValidatedBackup {
        val json = inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        return BackupCodec.decodeAndValidate(json)
    }

    suspend fun restoreValidated(backup: ValidatedBackup) {
        repository.restoreSnapshot(
            categories = backup.categories,
            transactions = backup.transactions
        )
    }
}
