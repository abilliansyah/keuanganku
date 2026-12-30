package com.keuanganku.app

import android.content.Context
import com.keuanganku.app.backup.BackupManager
import com.keuanganku.app.data.FinanceRepository
import com.keuanganku.app.data.KeuangankuDatabase
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow

class AppContainer(
    context: Context,
    useInMemoryDb: Boolean = false
) {
    val database: KeuangankuDatabase = if (useInMemoryDb) {
        KeuangankuDatabase.createInMemory(context)
    } else {
        KeuangankuDatabase.create(context)
    }

    val repository: FinanceRepository = FinanceRepository(database)

    val backupManager: BackupManager = BackupManager(repository)

    val selectedMonthFlow: MutableStateFlow<YearMonth> = MutableStateFlow(YearMonth.now())
}
