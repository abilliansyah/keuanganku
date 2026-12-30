package com.keuanganku.app.ui.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.keuanganku.app.backup.BackupManager
import com.keuanganku.app.data.FinanceRepository
import com.keuanganku.app.data.KeuangankuDatabase
import com.keuanganku.app.data.TransactionType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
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
class SettingsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: KeuangankuDatabase
    private lateinit var repository: FinanceRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = KeuangankuDatabase.createInMemory(context)
        repository = FinanceRepository(db)
        repository.ensureSeeded()
        backupManager = BackupManager(repository)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun exportStageAndConfirmRestore_updatesStateAndEmitsOneShotFeedback() = runTest {
        val gajiId = repository.observeActiveCategories(TransactionType.INCOME).first().first { it.name == "Gaji" }.id
        repository.saveTransaction(
            type = TransactionType.INCOME,
            amount = 1_500_000L,
            categoryId = gajiId,
            note = "Gaji",
            dateEpochDay = LocalDate.of(2026, 12, 30).toEpochDay()
        )

        val vm = SettingsViewModel(backupManager, ioDispatcher = testDispatcher)
        val out = ByteArrayOutputStream()
        vm.exportBackup { out }
        val exportFeedback = vm.feedbackEvents.first()
        assertTrue(exportFeedback.contains("berhasil", ignoreCase = true))

        // Mutate DB then stage import
        val txId = repository.observeHomeSnapshot(YearMonth.of(2026, 12)).first()
            .groupedTransactions.first().transactions.first().id
        repository.deleteTransaction(txId)
        assertEquals(0L, repository.observeHomeSnapshot(YearMonth.of(2026, 12)).first().totalBalance)

        vm.prepareImport { ByteArrayInputStream(out.toByteArray()) }
        val staged = vm.uiState.first { it.pendingRestore != null }
        assertNotNull(staged.pendingRestore)
        assertEquals(1, staged.pendingRestore!!.transactions.size)

        vm.confirmRestore()
        val restoreFeedback = vm.feedbackEvents.first()
        assertTrue(restoreFeedback.contains("dipulihkan", ignoreCase = true))
        assertNull(vm.uiState.value.pendingRestore)
        assertEquals(1_500_000L, repository.observeHomeSnapshot(YearMonth.of(2026, 12)).first().totalBalance)
    }
}
