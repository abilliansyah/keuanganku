package com.keuanganku.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class KeuangankuAppFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        container = AppContainer(context, useInMemoryDb = true)
    }

    @After
    fun tearDown() {
        container.database.close()
    }

    @Test
    fun addExpenseFlow_updatesHomeBalanceAndAppearsInSummary() {
        composeRule.setContent {
            KeuangankuApp(container = container)
        }

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Sisa Uang").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Sisa Uang").assertIsDisplayed()
        composeRule.onNodeWithText("Rp 0").assertIsDisplayed()

        // Open quick add transaction form
        composeRule.onNodeWithContentDescription("Tambah transaksi").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Makan").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nominal_input").performTextInput("35000")
        composeRule.onNodeWithText("Makan").performClick()
        composeRule.onNodeWithTag("note_input").performTextInput("Nasi padang")
        composeRule.onNodeWithText("Simpan").performClick()

        // Verify back on Beranda with updated balance and transaction row
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Sisa Uang").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("-Rp 35.000").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Nasi padang").assertIsDisplayed()
        composeRule.onAllNodesWithText("-Rp 35.000").onFirst().assertIsDisplayed()

        // Switch to Ringkasan bottom navigation tab
        composeRule.onNodeWithText("Ringkasan").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Rincian Pengeluaran per Kategori").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Makan").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Makan").assertIsDisplayed()
        composeRule.onAllNodesWithText("Rp 35.000").onFirst().assertIsDisplayed()
    }

    @Test
    fun manifest_disablesCloudAutoBackup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val allowBackup = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        org.junit.Assert.assertFalse("Offline finance app must disable Android Auto Backup", allowBackup)
    }
}
