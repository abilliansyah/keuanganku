package com.keuanganku.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.keuanganku.app.formatting.IndonesianDateFormatter
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KeuangankuDatabaseTest {
    private lateinit var db: KeuangankuDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = KeuangankuDatabase.createInMemory(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seedDefaultCategoriesIfEmpty_populatesExactSpecCategoriesOnce() = runTest {
        db.seedDefaultCategoriesIfEmpty()
        db.seedDefaultCategoriesIfEmpty()

        val expenseNames = db.categoryDao().observeActiveByType(TransactionType.EXPENSE).first().map { it.name }
        val incomeNames = db.categoryDao().observeActiveByType(TransactionType.INCOME).first().map { it.name }

        assertEquals(
            listOf("Makan", "Transport", "Belanja", "Tagihan", "Hiburan", "Kesehatan", "Lainnya"),
            expenseNames
        )
        assertEquals(
            listOf("Gaji", "Tambahan", "Saldo Awal", "Lainnya"),
            incomeNames
        )
    }

    @Test
    fun observeTotalBalance_isCumulativeAcrossMonthsAndAllowsNegative() = runTest {
        db.seedDefaultCategoriesIfEmpty()
        val makanId = db.categoryDao().observeActiveByType(TransactionType.EXPENSE).first().first { it.name == "Makan" }.id
        val gajiId = db.categoryDao().observeActiveByType(TransactionType.INCOME).first().first { it.name == "Gaji" }.id

        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 100_000L,
                categoryId = makanId,
                note = "Makan Jan",
                dateEpochDay = LocalDate.of(2026, 1, 15).toEpochDay(),
                createdAtMillis = 1000L
            )
        )
        assertEquals(-100_000L, db.transactionDao().observeTotalBalance().first())

        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.INCOME,
                amount = 500_000L,
                categoryId = gajiId,
                note = "Gaji Des",
                dateEpochDay = LocalDate.of(2026, 12, 1).toEpochDay(),
                createdAtMillis = 2000L
            )
        )
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 35_000L,
                categoryId = makanId,
                note = "Makan Des",
                dateEpochDay = LocalDate.of(2026, 12, 5).toEpochDay(),
                createdAtMillis = 3000L
            )
        )

        assertEquals(365_000L, db.transactionDao().observeTotalBalance().first())

        val decRange = IndonesianDateFormatter.monthEpochDayRange(YearMonth.of(2026, 12))
        val decTotals = db.transactionDao().observeMonthlyTotals(decRange.first, decRange.last).first()
        assertEquals(MonthlyTotalsRow(totalIncome = 500_000L, totalExpense = 35_000L), decTotals)

        val janRange = IndonesianDateFormatter.monthEpochDayRange(YearMonth.of(2026, 1))
        val janTotals = db.transactionDao().observeMonthlyTotals(janRange.first, janRange.last).first()
        assertEquals(MonthlyTotalsRow(totalIncome = 0L, totalExpense = 100_000L), janTotals)
    }

    @Test
    fun observeMonthlyTransactions_respectsExactBoundariesAndArchivedCategoryNames() = runTest {
        db.seedDefaultCategoriesIfEmpty()
        val hiburanId = db.categoryDao().observeActiveByType(TransactionType.EXPENSE).first().first { it.name == "Hiburan" }.id
        val makanId = db.categoryDao().observeActiveByType(TransactionType.EXPENSE).first().first { it.name == "Makan" }.id

        val feb29 = LocalDate.of(2024, 2, 29).toEpochDay()
        val mar1 = LocalDate.of(2024, 3, 1).toEpochDay()

        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 75_000L,
                categoryId = hiburanId,
                note = "Bioskop",
                dateEpochDay = feb29,
                createdAtMillis = 1000L
            )
        )
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 25_000L,
                categoryId = makanId,
                note = "Sarapan",
                dateEpochDay = mar1,
                createdAtMillis = 2000L
            )
        )

        db.categoryDao().setArchived(hiburanId, true)

        val febRange = IndonesianDateFormatter.monthEpochDayRange(YearMonth.of(2024, 2))
        val febList = db.transactionDao().observeMonthlyTransactions(febRange.first, febRange.last).first()
        assertEquals(1, febList.size)
        assertEquals(feb29, febList.first().dateEpochDay)
        assertEquals("Hiburan", febList.first().categoryName)
        assertTrue(febList.first().categoryArchived)
    }

    @Test
    fun observeCategoryTotals_groupsAndSortsDescending() = runTest {
        db.seedDefaultCategoriesIfEmpty()
        val makanId = db.categoryDao().observeActiveByType(TransactionType.EXPENSE).first().first { it.name == "Makan" }.id
        val transportId = db.categoryDao().observeActiveByType(TransactionType.EXPENSE).first().first { it.name == "Transport" }.id
        val day = LocalDate.of(2026, 12, 10).toEpochDay()

        db.transactionDao().insertAll(
            listOf(
                TransactionEntity(type = TransactionType.EXPENSE, amount = 20_000L, categoryId = makanId, dateEpochDay = day, createdAtMillis = 1L),
                TransactionEntity(type = TransactionType.EXPENSE, amount = 80_000L, categoryId = transportId, dateEpochDay = day, createdAtMillis = 2L),
                TransactionEntity(type = TransactionType.EXPENSE, amount = 30_000L, categoryId = makanId, dateEpochDay = day, createdAtMillis = 3L)
            )
        )

        val range = IndonesianDateFormatter.monthEpochDayRange(YearMonth.of(2026, 12))
        val totals = db.transactionDao().observeCategoryTotals(TransactionType.EXPENSE, range.first, range.last).first()
        assertEquals(listOf("Transport", "Makan"), totals.map { it.categoryName })
        assertEquals(listOf(80_000L, 50_000L), totals.map { it.totalAmount })
    }

    @Test
    fun replaceAllData_atomicallyReplacesDatabaseContents() = runTest {
        db.seedDefaultCategoriesIfEmpty()
        val oldMakanId = db.categoryDao().observeActiveByType(TransactionType.EXPENSE).first().first().id
        db.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 10_000L,
                categoryId = oldMakanId,
                dateEpochDay = LocalDate.of(2026, 12, 1).toEpochDay(),
                createdAtMillis = 1L
            )
        )

        val newCategories = listOf(
            CategoryEntity(id = 101L, name = "Belanja Baru", type = TransactionType.EXPENSE, isArchived = false, sortOrder = 0),
            CategoryEntity(id = 201L, name = "Bonus", type = TransactionType.INCOME, isArchived = false, sortOrder = 0)
        )
        val newTransactions = listOf(
            TransactionEntity(id = 501L, type = TransactionType.INCOME, amount = 900_000L, categoryId = 201L, note = "Bonus akhir tahun", dateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(), createdAtMillis = 99L)
        )

        db.replaceAllData(newCategories, newTransactions)

        assertEquals(2, db.categoryDao().getAllOnce().size)
        assertEquals(1, db.transactionDao().getAllOnce().size)
        assertEquals(900_000L, db.transactionDao().observeTotalBalance().first())
    }
}
