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
    fun categoryManagement_addsRenamesArchivesAndReportsLastActiveError() = runTest {
        val vm = CategoryManagementViewModel(repository)
        vm.uiState.first { it.categories.isNotEmpty() }

        vm.addCategory("Kopi")
        val afterAdd = vm.uiState.first { it.categories.any { c -> c.name == "Kopi" } && it.feedbackMessage != null }
        val kopiId = afterAdd.categories.first { it.name == "Kopi" }.id
        vm.clearFeedback()

        vm.renameCategory(kopiId, "Ngopi")
        vm.uiState.first { it.categories.any { c -> c.id == kopiId && c.name == "Ngopi" } && it.feedbackMessage != null }
        vm.clearFeedback()

        vm.deleteCategory(kopiId)
        val afterDelete = vm.uiState.first { it.categories.none { c -> c.id == kopiId } && it.feedbackMessage != null }
        assertTrue(afterDelete.feedbackMessage!!.contains("dihapus", ignoreCase = true))
        vm.clearFeedback()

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
        val afterArchive = vm.uiState.first { it.categories.none { c -> c.id == makanId } && it.feedbackMessage != null }
        assertTrue(afterArchive.feedbackMessage!!.contains("diarsipkan", ignoreCase = true))
        vm.clearFeedback()

        // Delete down to 1 active category
        val remaining = vm.uiState.value.categories.drop(1)
        for (cat in remaining) {
            vm.deleteCategory(cat.id)
            vm.uiState.first { it.categories.none { c -> c.id == cat.id } }
            vm.clearFeedback()
        }

        val lastCat = vm.uiState.value.categories.single()
        vm.deleteCategory(lastCat.id)
        val errorState = vm.uiState.first { it.feedbackMessage != null }
        assertEquals("Minimal harus ada 1 kategori aktif", errorState.feedbackMessage)
        assertFalse(vm.uiState.value.categories.isEmpty())
    }
}
