package com.keuanganku.app.backup

import com.keuanganku.app.data.FinanceRepository
import java.io.ByteArrayOutputStream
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
        val bytes = readBounded(inputStream, MAX_BACKUP_BYTES)
        val json = String(bytes, StandardCharsets.UTF_8)
        return BackupCodec.decodeAndValidate(json)
    }

    suspend fun restoreValidated(backup: ValidatedBackup) {
        repository.restoreSnapshot(
            categories = backup.categories,
            transactions = backup.transactions
        )
    }

    private fun readBounded(inputStream: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        inputStream.use { stream ->
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    throw BackupValidationException("Ukuran file backup terlalu besar (maksimal 10 MB)")
                }
                out.write(buffer, 0, read)
            }
        }
        return out.toByteArray()
    }

    companion object {
        const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    }
}
