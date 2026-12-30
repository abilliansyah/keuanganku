package com.keuanganku.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keuanganku.app.data.DayTransactionsGroup
import com.keuanganku.app.data.FinanceRepository
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class HomeUiState(
    val selectedMonth: YearMonth,
    val totalBalance: Long = 0L,
    val monthlyIncome: Long = 0L,
    val monthlyExpense: Long = 0L,
    val groupedTransactions: List<DayTransactionsGroup> = emptyList(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: FinanceRepository,
    private val selectedMonthFlow: MutableStateFlow<YearMonth>
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = selectedMonthFlow
        .flatMapLatest { month ->
            repository.observeHomeSnapshot(month).map { snapshot ->
                HomeUiState(
                    selectedMonth = month,
                    totalBalance = snapshot.totalBalance,
                    monthlyIncome = snapshot.monthlyIncome,
                    monthlyExpense = snapshot.monthlyExpense,
                    groupedTransactions = snapshot.groupedTransactions,
                    isLoading = false
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HomeUiState(selectedMonth = selectedMonthFlow.value)
        )

    fun previousMonth() {
        selectedMonthFlow.update { it.minusMonths(1) }
    }

    fun nextMonth() {
        selectedMonthFlow.update { it.plusMonths(1) }
    }
}
