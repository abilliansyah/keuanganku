package com.keuanganku.app.ui.summary

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.keuanganku.app.data.FinanceRepository
import com.keuanganku.app.data.KeuangankuDatabase
import com.keuanganku.app.data.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SummaryViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: KeuangankuDatabase
    private lateinit var repository: FinanceRepository

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = KeuangankuDatabase.createInMemory(context)
        repository = FinanceRepository(db)
        repository.ensureSeeded()
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun summaryState_showsNetAndSortedBreakdownAndSupportsSwitchingType() = runTest {
        val makanId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Makan" }.id
        val transportId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Transport" }.id
        val gajiId = repository.observeActiveCategories(TransactionType.INCOME).first().first { it.name == "Gaji" }.id
        val day = LocalDate.of(2026, 12, 15).toEpochDay()

        repository.saveTransaction(type = TransactionType.INCOME, amount = 5_000_000L, categoryId = gajiId, note = "", dateEpochDay = day)
        repository.saveTransaction(type = TransactionType.EXPENSE, amount = 120_000L, categoryId = transportId, note = "", dateEpochDay = day)
        repository.saveTransaction(type = TransactionType.EXPENSE, amount = 480_000L, categoryId = makanId, note = "", dateEpochDay = day)

        val monthFlow = MutableStateFlow(YearMonth.of(2026, 12))
        val vm = SummaryViewModel(repository, monthFlow)
        val job = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        val expenseState = vm.uiState.first { !it.isLoading && it.categoryBreakdown.size == 2 }
        assertEquals(5_000_000L, expenseState.totalIncome)
        assertEquals(600_000L, expenseState.totalExpense)
        assertEquals(4_400_000L, expenseState.netAmount)
        assertEquals(listOf("Makan", "Transport"), expenseState.categoryBreakdown.map { it.categoryName })

        vm.setBreakdownType(TransactionType.INCOME)
        val incomeState = vm.uiState.first {
            !it.isLoading && it.breakdownType == TransactionType.INCOME && it.categoryBreakdown.size == 1
        }
        assertEquals("Gaji", incomeState.categoryBreakdown.first().categoryName)
        assertEquals(5_000_000L, incomeState.categoryBreakdown.first().totalAmount)

        job.cancel()
    }
}
