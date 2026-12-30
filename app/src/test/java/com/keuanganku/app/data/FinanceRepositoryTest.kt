package com.keuanganku.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FinanceRepositoryTest {
    private lateinit var db: KeuangankuDatabase
    private lateinit var repository: FinanceRepository

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = KeuangankuDatabase.createInMemory(context)
        repository = FinanceRepository(db)
        repository.ensureSeeded()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun saveTransaction_rejectsZeroNegativeOrMismatchedCategoryType() = runTest {
        val makanId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Makan" }.id
        val gajiId = repository.observeActiveCategories(TransactionType.INCOME).first().first { it.name == "Gaji" }.id
        val today = LocalDate.of(2026, 12, 30).toEpochDay()

        for (badAmount in listOf(0L, -100L)) {
            try {
                repository.saveTransaction(
                    type = TransactionType.EXPENSE,
                    amount = badAmount,
                    categoryId = makanId,
                    note = "",
                    dateEpochDay = today
                )
                fail("Expected InvalidTransactionException for amount $badAmount")
            } catch (_: InvalidTransactionException) {
                // expected
            }
        }

        try {
            repository.saveTransaction(
                type = TransactionType.EXPENSE,
                amount = 50_000L,
                categoryId = gajiId,
                note = "Salah kategori",
                dateEpochDay = today
            )
            fail("Expected InvalidTransactionException for mismatched category type")
        } catch (_: InvalidTransactionException) {
            // expected
        }
    }

    @Test
    fun saveAndEditTransaction_updatesCumulativeBalanceAndGrouping() = runTest {
        val makanId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Makan" }.id
        val gajiId = repository.observeActiveCategories(TransactionType.INCOME).first().first { it.name == "Gaji" }.id
        val day30 = LocalDate.of(2026, 12, 30).toEpochDay()
        val day29 = LocalDate.of(2026, 12, 29).toEpochDay()

        repository.saveTransaction(
            type = TransactionType.INCOME,
            amount = 5_000_000L,
            categoryId = gajiId,
            note = "Gaji",
            dateEpochDay = day29,
            createdAtMillis = 100L
        )
        val firstExpenseId = repository.saveTransaction(
            type = TransactionType.EXPENSE,
            amount = 35_000L,
            categoryId = makanId,
            note = "Nasi padang",
            dateEpochDay = day30,
            createdAtMillis = 200L
        )
        repository.saveTransaction(
            type = TransactionType.EXPENSE,
            amount = 20_000L,
            categoryId = makanId,
            note = "Kopi",
            dateEpochDay = day30,
            createdAtMillis = 300L
        )

        repository.saveTransaction(
            id = firstExpenseId,
            type = TransactionType.EXPENSE,
            amount = 45_000L,
            categoryId = makanId,
            note = "Nasi padang + es teh",
            dateEpochDay = day30
        )

        val snapshot = repository.observeHomeSnapshot(YearMonth.of(2026, 12)).first()
        assertEquals(4_935_000L, snapshot.totalBalance)
        assertEquals(5_000_000L, snapshot.monthlyIncome)
        assertEquals(65_000L, snapshot.monthlyExpense)
        assertEquals(2, snapshot.groupedTransactions.size)
        assertEquals(day30, snapshot.groupedTransactions[0].dateEpochDay)
        assertEquals(2, snapshot.groupedTransactions[0].transactions.size)
        assertEquals(day29, snapshot.groupedTransactions[1].dateEpochDay)
    }

    @Test
    fun deleteOrArchiveCategory_archivesUsedCategoryDeletesUnusedAndBlocksLastActive() = runTest {
        val expenseCategories = repository.observeActiveCategories(TransactionType.EXPENSE).first()
        val hiburan = expenseCategories.first { it.name == "Hiburan" }
        val kesehatan = expenseCategories.first { it.name == "Kesehatan" }
        val today = LocalDate.of(2026, 12, 30).toEpochDay()

        val txId = repository.saveTransaction(
            type = TransactionType.EXPENSE,
            amount = 60_000L,
            categoryId = hiburan.id,
            note = "Bioskop",
            dateEpochDay = today
        )

        assertEquals(DeleteCategoryResult.DELETED, repository.deleteOrArchiveCategory(kesehatan.id))
        assertEquals(null, repository.getCategoryById(kesehatan.id))

        assertEquals(DeleteCategoryResult.ARCHIVED, repository.deleteOrArchiveCategory(hiburan.id))
        val activeAfterArchive = repository.observeActiveCategories(TransactionType.EXPENSE).first()
        assertFalse(activeAfterArchive.any { it.id == hiburan.id })

        val home = repository.observeHomeSnapshot(YearMonth.of(2026, 12)).first()
        assertEquals("Hiburan", home.groupedTransactions.first().transactions.first().categoryName)

        // Editing existing transaction with its archived category must still work
        repository.saveTransaction(
            id = txId,
            type = TransactionType.EXPENSE,
            amount = 75_000L,
            categoryId = hiburan.id,
            note = "Bioskop IMAX",
            dateEpochDay = today
        )
        assertEquals(75_000L, repository.getTransactionById(txId)?.amount)

        // Delete remaining categories down to 1 active
        val remaining = repository.observeActiveCategories(TransactionType.EXPENSE).first()
        for (cat in remaining.drop(1)) {
            repository.deleteOrArchiveCategory(cat.id)
        }
        val lastActive = repository.observeActiveCategories(TransactionType.EXPENSE).first()
        assertEquals(1, lastActive.size)

        try {
            repository.deleteOrArchiveCategory(lastActive.first().id)
            fail("Expected CategoryRuleException when deleting last active category")
        } catch (e: CategoryRuleException) {
            assertEquals("Minimal harus ada 1 kategori aktif", e.message)
        }
    }

    @Test
    fun addAndRenameCategory_rejectsBlankAndCaseInsensitiveDuplicateActiveName() = runTest {
        try {
            repository.addCategory("   ", TransactionType.EXPENSE)
            fail("Expected CategoryRuleException for blank category")
        } catch (_: CategoryRuleException) {
            // expected
        }

        try {
            repository.addCategory("makan", TransactionType.EXPENSE)
            fail("Expected CategoryRuleException for duplicate active expense category")
        } catch (_: CategoryRuleException) {
            // expected
        }

        // Same name under INCOME is allowed
        val incomeMakanId = repository.addCategory("Makan", TransactionType.INCOME)
        assertTrue(incomeMakanId > 0L)

        // Renaming to existing active name of same type is rejected
        val transportId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Transport" }.id
        try {
            repository.renameCategory(transportId, "MAKAN")
            fail("Expected CategoryRuleException when renaming to duplicate active name")
        } catch (_: CategoryRuleException) {
            // expected
        }

        // Archiving a used category allows adding a new active category with the same name
        val hiburanId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Hiburan" }.id
        repository.saveTransaction(
            type = TransactionType.EXPENSE,
            amount = 50_000L,
            categoryId = hiburanId,
            note = "Game",
            dateEpochDay = LocalDate.of(2026, 12, 30).toEpochDay()
        )
        repository.deleteOrArchiveCategory(hiburanId)
        val recreatedId = repository.addCategory("Hiburan", TransactionType.EXPENSE)
        assertTrue(recreatedId > 0L && recreatedId != hiburanId)
    }

    @Test
    fun observeMonthlySummary_calculatesNetAndCategoryPercentages() = runTest {
        val makanId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Makan" }.id
        val transportId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Transport" }.id
        val gajiId = repository.observeActiveCategories(TransactionType.INCOME).first().first { it.name == "Gaji" }.id
        val day = LocalDate.of(2026, 12, 15).toEpochDay()

        val emptySummary = repository.observeMonthlySummary(YearMonth.of(2026, 12), TransactionType.EXPENSE).first()
        assertEquals(0L, emptySummary.netAmount)
        assertTrue(emptySummary.categoryBreakdown.isEmpty())

        repository.saveTransaction(type = TransactionType.INCOME, amount = 1_000_000L, categoryId = gajiId, note = "", dateEpochDay = day)
        repository.saveTransaction(type = TransactionType.EXPENSE, amount = 300_000L, categoryId = makanId, note = "", dateEpochDay = day)
        repository.saveTransaction(type = TransactionType.EXPENSE, amount = 100_000L, categoryId = transportId, note = "", dateEpochDay = day)

        val summary = repository.observeMonthlySummary(YearMonth.of(2026, 12), TransactionType.EXPENSE).first()
        assertEquals(1_000_000L, summary.totalIncome)
        assertEquals(400_000L, summary.totalExpense)
        assertEquals(600_000L, summary.netAmount)
        assertEquals(2, summary.categoryBreakdown.size)
        assertEquals("Makan", summary.categoryBreakdown[0].categoryName)
        assertEquals(0.75f, summary.categoryBreakdown[0].percentage, 0.001f)
        assertEquals("Transport", summary.categoryBreakdown[1].categoryName)
        assertEquals(0.25f, summary.categoryBreakdown[1].percentage, 0.001f)
    }
}
