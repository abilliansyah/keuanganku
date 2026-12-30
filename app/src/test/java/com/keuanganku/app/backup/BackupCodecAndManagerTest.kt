package com.keuanganku.app.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.keuanganku.app.data.CategoryEntity
import com.keuanganku.app.data.FinanceRepository
import com.keuanganku.app.data.KeuangankuDatabase
import com.keuanganku.app.data.TransactionEntity
import com.keuanganku.app.data.TransactionType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupCodecAndManagerTest {
    private lateinit var db: KeuangankuDatabase
    private lateinit var repository: FinanceRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = KeuangankuDatabase.createInMemory(context)
        repository = FinanceRepository(db)
        repository.ensureSeeded()
        backupManager = BackupManager(repository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun defaultFileName_formatsYyyyMmDd() {
        assertEquals(
            "backup-keuangan-20261230.json",
            BackupCodec.defaultFileName(LocalDate.of(2026, 12, 30))
        )
    }

    @Test
    fun exportAndRestore_roundTripsTransactionsArchivedCategoriesAndSpecialChars() = runTest {
        val hiburanId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Hiburan" }.id
        val gajiId = repository.observeActiveCategories(TransactionType.INCOME).first().first { it.name == "Gaji" }.id
        val day = LocalDate.of(2026, 12, 30).toEpochDay()

        repository.saveTransaction(
            type = TransactionType.INCOME,
            amount = 4_000_000L,
            categoryId = gajiId,
            note = "Gaji \"Desember\"\nBonus",
            dateEpochDay = day,
            createdAtMillis = 100L
        )
        repository.saveTransaction(
            type = TransactionType.EXPENSE,
            amount = 125_000L,
            categoryId = hiburanId,
            note = "Konser & makan",
            dateEpochDay = day,
            createdAtMillis = 200L
        )
        repository.deleteOrArchiveCategory(hiburanId)

        val out = ByteArrayOutputStream()
        backupManager.exportToStream(out)
        val exportedBytes = out.toByteArray()

        // Mutate DB drastically before restoring
        repository.restoreSnapshot(
            categories = listOf(
                CategoryEntity(id = 99L, name = "Sementara", type = TransactionType.EXPENSE),
                CategoryEntity(id = 100L, name = "Sementara Masuk", type = TransactionType.INCOME)
            ),
            transactions = emptyList()
        )
        assertEquals(0L, repository.observeHomeSnapshot(YearMonth.of(2026, 12)).first().totalBalance)

        val validated = backupManager.parseAndValidateFromStream(ByteArrayInputStream(exportedBytes))
        backupManager.restoreValidated(validated)

        val home = repository.observeHomeSnapshot(YearMonth.of(2026, 12)).first()
        assertEquals(3_875_000L, home.totalBalance)
        assertEquals(4_000_000L, home.monthlyIncome)
        assertEquals(125_000L, home.monthlyExpense)

        val restoredHiburan = repository.getCategoryById(hiburanId)
        assertTrue(restoredHiburan != null && restoredHiburan.isArchived)
        val notes = home.groupedTransactions.flatMap { it.transactions }.map { it.note }
        assertTrue(notes.contains("Gaji \"Desember\"\nBonus"))
    }

    @Test
    fun decodeAndValidate_rejectsInvalidPayloads() {
        val invalidSamples = listOf(
            "",
            "{broken",
            """{"schemaVersion":99,"exportedAtMillis":1,"categories":[],"transactions":[]}""",
            // Missing active INCOME category
            """{"schemaVersion":1,"exportedAtMillis":1,"categories":[{"id":1,"name":"Makan","type":"EXPENSE","isArchived":false,"sortOrder":0}],"transactions":[]}""",
            // Duplicate category IDs
            """{"schemaVersion":1,"exportedAtMillis":1,"categories":[{"id":1,"name":"Makan","type":"EXPENSE","isArchived":false,"sortOrder":0},{"id":1,"name":"Gaji","type":"INCOME","isArchived":false,"sortOrder":0}],"transactions":[]}""",
            // Blank category name
            """{"schemaVersion":1,"exportedAtMillis":1,"categories":[{"id":1,"name":"   ","type":"EXPENSE","isArchived":false,"sortOrder":0},{"id":2,"name":"Gaji","type":"INCOME","isArchived":false,"sortOrder":0}],"transactions":[]}""",
            // Orphan categoryId
            """{"schemaVersion":1,"exportedAtMillis":1,"categories":[{"id":1,"name":"Makan","type":"EXPENSE","isArchived":false,"sortOrder":0},{"id":2,"name":"Gaji","type":"INCOME","isArchived":false,"sortOrder":0}],"transactions":[{"id":1,"type":"EXPENSE","amount":10000,"categoryId":999,"note":"","dateEpochDay":20000,"createdAtMillis":1}]}""",
            // Zero amount
            """{"schemaVersion":1,"exportedAtMillis":1,"categories":[{"id":1,"name":"Makan","type":"EXPENSE","isArchived":false,"sortOrder":0},{"id":2,"name":"Gaji","type":"INCOME","isArchived":false,"sortOrder":0}],"transactions":[{"id":1,"type":"EXPENSE","amount":0,"categoryId":1,"note":"","dateEpochDay":20000,"createdAtMillis":1}]}""",
            // Mismatched transaction vs category type
            """{"schemaVersion":1,"exportedAtMillis":1,"categories":[{"id":1,"name":"Makan","type":"EXPENSE","isArchived":false,"sortOrder":0},{"id":2,"name":"Gaji","type":"INCOME","isArchived":false,"sortOrder":0}],"transactions":[{"id":1,"type":"EXPENSE","amount":10000,"categoryId":2,"note":"","dateEpochDay":20000,"createdAtMillis":1}]}"""
        )

        for (sample in invalidSamples) {
            try {
                BackupCodec.decodeAndValidate(sample)
                fail("Expected BackupValidationException for payload: $sample")
            } catch (e: BackupValidationException) {
                assertTrue(e.message?.isNotBlank() == true)
            }
        }
    }

    @Test
    fun restoreFailure_leavesExistingDatabaseUntouched() = runTest {
        val gajiId = repository.observeActiveCategories(TransactionType.INCOME).first().first { it.name == "Gaji" }.id
        repository.saveTransaction(
            type = TransactionType.INCOME,
            amount = 2_500_000L,
            categoryId = gajiId,
            note = "Saldo aman",
            dateEpochDay = LocalDate.of(2026, 12, 30).toEpochDay()
        )

        try {
            backupManager.parseAndValidateFromStream(ByteArrayInputStream("{not valid json".toByteArray()))
            fail("Expected BackupValidationException")
        } catch (_: BackupValidationException) {
            // expected
        }

        val home = repository.observeHomeSnapshot(YearMonth.of(2026, 12)).first()
        assertEquals(2_500_000L, home.totalBalance)
    }

    @Test
    fun decodeAndValidate_rejectsMissingSchemaVersionOutOfBoundsDateAndExcessiveAmount() {
        val cases = listOf(
            // Missing schemaVersion
            """{"exportedAtMillis":1,"categories":[{"id":1,"name":"Makan","type":"EXPENSE","isArchived":false,"sortOrder":0},{"id":2,"name":"Gaji","type":"INCOME","isArchived":false,"sortOrder":0}],"transactions":[]}""",
            // Out-of-bounds dateEpochDay that would crash LocalDate.ofEpochDay
            """{"schemaVersion":1,"exportedAtMillis":1,"categories":[{"id":1,"name":"Makan","type":"EXPENSE","isArchived":false,"sortOrder":0},{"id":2,"name":"Gaji","type":"INCOME","isArchived":false,"sortOrder":0}],"transactions":[{"id":1,"type":"EXPENSE","amount":10000,"categoryId":1,"note":"","dateEpochDay":99999999999999,"createdAtMillis":1}]}""",
            // Excessive amount > 15 digits
            """{"schemaVersion":1,"exportedAtMillis":1,"categories":[{"id":1,"name":"Makan","type":"EXPENSE","isArchived":false,"sortOrder":0},{"id":2,"name":"Gaji","type":"INCOME","isArchived":false,"sortOrder":0}],"transactions":[{"id":1,"type":"EXPENSE","amount":1000000000000000,"categoryId":1,"note":"","dateEpochDay":20000,"createdAtMillis":1}]}"""
        )

        for (sample in cases) {
            try {
                BackupCodec.decodeAndValidate(sample)
                fail("Expected BackupValidationException for payload: $sample")
            } catch (e: BackupValidationException) {
                assertTrue(e.message?.isNotBlank() == true)
            }
        }
    }

    @Test
    fun parseAndValidateFromStream_rejectsOversizedBackupFile() {
        val oversized = ByteArray(10 * 1024 * 1024 + 64) { 'a'.code.toByte() }
        try {
            backupManager.parseAndValidateFromStream(ByteArrayInputStream(oversized))
            fail("Expected BackupValidationException for oversized stream")
        } catch (e: BackupValidationException) {
            assertTrue(e.message?.contains("besar", ignoreCase = true) == true)
        }
    }
}
