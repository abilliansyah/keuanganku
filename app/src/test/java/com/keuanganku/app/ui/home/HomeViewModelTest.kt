package com.keuanganku.app.ui.home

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
class HomeViewModelTest {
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
    fun homeState_updatesWhenChangingMonthsAndKeepsCumulativeBalance() = runTest {
        val makanId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Makan" }.id
        val gajiId = repository.observeActiveCategories(TransactionType.INCOME).first().first { it.name == "Gaji" }.id

        repository.saveTransaction(
            type = TransactionType.INCOME,
            amount = 2_000_000L,
            categoryId = gajiId,
            note = "Gaji Nov",
            dateEpochDay = LocalDate.of(2026, 11, 25).toEpochDay()
        )
        repository.saveTransaction(
            type = TransactionType.EXPENSE,
            amount = 150_000L,
            categoryId = makanId,
            note = "Makan Des",
            dateEpochDay = LocalDate.of(2026, 12, 10).toEpochDay()
        )

        val monthFlow = MutableStateFlow(YearMonth.of(2026, 12))
        val vm = HomeViewModel(repository, monthFlow)
        val collectorJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        val decState = vm.uiState.first { !it.isLoading && it.selectedMonth == YearMonth.of(2026, 12) }
        assertEquals(1_850_000L, decState.totalBalance)
        assertEquals(0L, decState.monthlyIncome)
        assertEquals(150_000L, decState.monthlyExpense)
        assertEquals(1, decState.groupedTransactions.size)

        vm.previousMonth()
        val novState = vm.uiState.first { !it.isLoading && it.selectedMonth == YearMonth.of(2026, 11) }
        assertEquals(1_850_000L, novState.totalBalance)
        assertEquals(2_000_000L, novState.monthlyIncome)
        assertEquals(0L, novState.monthlyExpense)
        assertEquals(1, novState.groupedTransactions.size)

        collectorJob.cancel()
    }
}
