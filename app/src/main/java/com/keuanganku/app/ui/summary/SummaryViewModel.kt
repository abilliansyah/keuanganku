package com.keuanganku.app.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keuanganku.app.data.CategorySummaryItem
import com.keuanganku.app.data.FinanceRepository
import com.keuanganku.app.data.TransactionType
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class SummaryUiState(
    val selectedMonth: YearMonth,
    val breakdownType: TransactionType = TransactionType.EXPENSE,
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val netAmount: Long = 0L,
    val categoryBreakdown: List<CategorySummaryItem> = emptyList(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class SummaryViewModel(
    private val repository: FinanceRepository,
    private val selectedMonthFlow: MutableStateFlow<YearMonth>
) : ViewModel() {

    private val breakdownTypeFlow = MutableStateFlow(TransactionType.EXPENSE)

    val uiState: StateFlow<SummaryUiState> = combine(selectedMonthFlow, breakdownTypeFlow) { month, type ->
        month to type
    }
        .flatMapLatest { (month, type) ->
            repository.observeMonthlySummary(month, type).map { snapshot ->
                SummaryUiState(
                    selectedMonth = month,
                    breakdownType = type,
                    totalIncome = snapshot.totalIncome,
                    totalExpense = snapshot.totalExpense,
                    netAmount = snapshot.netAmount,
                    categoryBreakdown = snapshot.categoryBreakdown,
                    isLoading = false
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SummaryUiState(selectedMonth = selectedMonthFlow.value)
        )

    fun previousMonth() {
        selectedMonthFlow.update { it.minusMonths(1) }
    }

    fun nextMonth() {
        selectedMonthFlow.update { it.plusMonths(1) }
    }

    fun setBreakdownType(type: TransactionType) {
        breakdownTypeFlow.value = type
    }
}
