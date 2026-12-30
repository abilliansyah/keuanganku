package com.keuanganku.app.ui.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.keuanganku.app.data.FinanceRepository
import com.keuanganku.app.data.KeuangankuDatabase
import com.keuanganku.app.data.TransactionType
import java.time.LocalDate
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CategoryManagementViewModelTest {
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
    fun categoryManagement_addsRenamesArchivesAndEmitsOneShotFeedbackEvents() = runTest {
        val vm = CategoryManagementViewModel(repository)
        vm.uiState.first { it.categories.isNotEmpty() }

        vm.addCategory("Kopi")
        assertTrue(vm.feedbackEvents.first().contains("ditambahkan", ignoreCase = true))
        val afterAdd = vm.uiState.first { it.categories.any { c -> c.name == "Kopi" } }
        val kopiId = afterAdd.categories.first { it.name == "Kopi" }.id

        vm.renameCategory(kopiId, "Ngopi")
        assertTrue(vm.feedbackEvents.first().contains("diperbarui", ignoreCase = true))
        vm.uiState.first { it.categories.any { c -> c.id == kopiId && c.name == "Ngopi" } }

        vm.deleteCategory(kopiId)
        assertTrue(vm.feedbackEvents.first().contains("dihapus", ignoreCase = true))
        vm.uiState.first { it.categories.none { c -> c.id == kopiId } }

        // Used category gets archived
        val makanId = vm.uiState.value.categories.first { it.name == "Makan" }.id
        repository.saveTransaction(
            type = TransactionType.EXPENSE,
            amount = 25_000L,
            categoryId = makanId,
            note = "Sarapan",
            dateEpochDay = LocalDate.of(2026, 12, 30).toEpochDay()
        )
        vm.deleteCategory(makanId)
        assertTrue(vm.feedbackEvents.first().contains("diarsipkan", ignoreCase = true))
        vm.uiState.first { it.categories.none { c -> c.id == makanId } }

        // Delete down to 1 active category
        val remaining = vm.uiState.value.categories.drop(1)
        for (cat in remaining) {
            vm.deleteCategory(cat.id)
            vm.feedbackEvents.first()
            vm.uiState.first { it.categories.none { c -> c.id == cat.id } }
        }

        val lastCat = vm.uiState.value.categories.single()
        vm.deleteCategory(lastCat.id)
        assertEquals("Minimal harus ada 1 kategori aktif", vm.feedbackEvents.first())
        assertFalse(vm.uiState.value.categories.isEmpty())
    }
}
