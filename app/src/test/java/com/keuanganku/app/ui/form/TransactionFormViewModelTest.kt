package com.keuanganku.app.ui.form

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.keuanganku.app.data.FinanceRepository
import com.keuanganku.app.data.KeuangankuDatabase
import com.keuanganku.app.data.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TransactionFormViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: KeuangankuDatabase
    private lateinit var repository: FinanceRepository
    private val today = LocalDate.of(2026, 12, 30).toEpochDay()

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
    fun newForm_defaultsToExpenseAndDisablesSaveWhenAmountZero() = runTest {
        val vm = TransactionFormViewModel(repository, editingTransactionId = null, todayEpochDay = today)
        val ready = vm.uiState.first { it.categories.isNotEmpty() }

        assertEquals(TransactionType.EXPENSE, ready.type)
        assertFalse(ready.isEditMode)
        assertFalse(ready.canSave)
        assertNotNull(ready.selectedCategoryId)

        vm.onAmountChange("000")
        assertFalse(vm.uiState.value.canSave)

        vm.onAmountChange("Rp 35.000")
        assertEquals("35000", vm.uiState.value.amountDigits)
        assertTrue(vm.uiState.value.canSave)
    }

    @Test
    fun switchingType_reloadsCategoriesAndUpdatesSelectedCategory() = runTest {
        val vm = TransactionFormViewModel(repository, editingTransactionId = null, todayEpochDay = today)
        vm.uiState.first { it.categories.isNotEmpty() }

        vm.onTypeChange(TransactionType.INCOME)
        val incomeState = vm.uiState.first {
            it.type == TransactionType.INCOME &&
                it.categories.isNotEmpty() &&
                it.categories.all { cat -> cat.type == TransactionType.INCOME }
        }
        assertTrue(incomeState.categories.any { it.id == incomeState.selectedCategoryId })

        vm.onAmountChange("5000000")
        vm.onNoteChange("Gaji bulanan")
        vm.save()

        val completed = vm.uiState.first { it.isCompleted }
        assertNull(completed.errorMessage)

        val home = repository.observeHomeSnapshot(YearMonth.of(2026, 12)).first()
        assertEquals(5_000_000L, home.totalBalance)
        assertEquals(5_000_000L, home.monthlyIncome)
    }

    @Test
    fun editForm_preservesArchivedCategoryAndAllowsSaveOrDelete() = runTest {
        val hiburanId = repository.observeActiveCategories(TransactionType.EXPENSE).first().first { it.name == "Hiburan" }.id
        val txId = repository.saveTransaction(
            type = TransactionType.EXPENSE,
            amount = 30_000L,
            categoryId = hiburanId,
            note = "Tiket",
            dateEpochDay = today
        )
        repository.deleteOrArchiveCategory(hiburanId)

        val vm = TransactionFormViewModel(repository, editingTransactionId = txId, todayEpochDay = today)
        val loaded = vm.uiState.first { it.editingId == txId && it.selectedCategoryId == hiburanId && it.categories.isNotEmpty() }

        assertTrue(loaded.isEditMode)
        assertEquals("30000", loaded.amountDigits)
        assertTrue(loaded.categories.any { it.id == hiburanId && it.name == "Hiburan" })

        vm.onAmountChange("45000")
        vm.save()
        vm.uiState.first { it.isCompleted }
        assertEquals(45_000L, repository.getTransactionById(txId)?.amount)

        val vmDelete = TransactionFormViewModel(repository, editingTransactionId = txId, todayEpochDay = today)
        vmDelete.uiState.first { it.editingId == txId }
        vmDelete.delete()
        assertEquals(TransactionFormEvent.NavigateBack, vmDelete.events.first())
        assertNull(repository.getTransactionById(txId))
    }

    @Test
    fun onTypeChange_clearsStaleCategoriesImmediatelyAndMissingEditNavigatesBack() = runTest {
        val vm = TransactionFormViewModel(repository, editingTransactionId = null, todayEpochDay = today)
        val ready = vm.uiState.first { it.categories.isNotEmpty() }
        assertTrue(ready.categories.all { it.type == TransactionType.EXPENSE })

        vm.onTypeChange(TransactionType.INCOME)
        // Must never contain EXPENSE categories after switching to INCOME
        assertTrue(vm.uiState.value.categories.all { it.type == TransactionType.INCOME })

        val missingVm = TransactionFormViewModel(repository, editingTransactionId = 99999L, todayEpochDay = today)
        assertEquals(TransactionFormEvent.NavigateBack, missingVm.events.first())
    }
}
