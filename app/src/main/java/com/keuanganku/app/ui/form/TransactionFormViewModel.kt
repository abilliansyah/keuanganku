package com.keuanganku.app.ui.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keuanganku.app.data.CategoryEntity
import com.keuanganku.app.data.FinanceRepository
import com.keuanganku.app.data.InvalidTransactionException
import com.keuanganku.app.data.TransactionType
import com.keuanganku.app.formatting.RupiahFormatter
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TransactionFormEvent {
    data object NavigateBack : TransactionFormEvent
}

data class TransactionFormUiState(
    val editingId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountDigits: String = "",
    val categories: List<CategoryEntity> = emptyList(),
    val selectedCategoryId: Long? = null,
    val note: String = "",
    val dateEpochDay: Long = LocalDate.now().toEpochDay(),
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val isCompleted: Boolean = false
) {
    val isEditMode: Boolean get() = editingId != null
    val canSave: Boolean
        get() = !isSaving &&
            RupiahFormatter.parseDigitsToAmount(amountDigits) > 0L &&
            selectedCategoryId != null
}

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionFormViewModel(
    private val repository: FinanceRepository,
    private val editingTransactionId: Long?,
    private val todayEpochDay: Long = LocalDate.now().toEpochDay()
) : ViewModel() {

    private val selectedTypeFlow = MutableStateFlow(TransactionType.EXPENSE)
    private var preservedArchivedCategory: CategoryEntity? = null

    private val _uiState = MutableStateFlow(
        TransactionFormUiState(
            editingId = editingTransactionId,
            dateEpochDay = todayEpochDay
        )
    )
    val uiState: StateFlow<TransactionFormUiState> = _uiState.asStateFlow()

    private val _events = Channel<TransactionFormEvent>(Channel.BUFFERED)
    val events: Flow<TransactionFormEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            if (editingTransactionId != null) {
                val tx = repository.getTransactionById(editingTransactionId)
                if (tx == null) {
                    _uiState.update { it.copy(editingId = null, errorMessage = "Catatan tidak ditemukan") }
                    _events.send(TransactionFormEvent.NavigateBack)
                    return@launch
                }
                val cat = repository.getCategoryById(tx.categoryId)
                if (cat != null && cat.isArchived) {
                    preservedArchivedCategory = cat
                }
                _uiState.update {
                    it.copy(
                        editingId = tx.id,
                        type = tx.type,
                        amountDigits = tx.amount.toString(),
                        selectedCategoryId = tx.categoryId,
                        note = tx.note,
                        dateEpochDay = tx.dateEpochDay
                    )
                }
                selectedTypeFlow.value = tx.type
            }

            selectedTypeFlow
                .flatMapLatest { type -> repository.observeActiveCategories(type) }
                .collect { activeCategories ->
                    _uiState.update { current ->
                        val archived = preservedArchivedCategory
                            ?.takeIf { it.type == current.type && activeCategories.none { active -> active.id == it.id } }
                        val combined = if (archived != null) {
                            listOf(archived) + activeCategories
                        } else {
                            activeCategories
                        }
                        val validSelection = current.selectedCategoryId
                            ?.takeIf { id -> combined.any { it.id == id } }
                            ?: combined.firstOrNull()?.id
                        current.copy(
                            categories = combined,
                            selectedCategoryId = validSelection
                        )
                    }
                }
        }
    }

    fun onTypeChange(type: TransactionType) {
        if (_uiState.value.type == type) return
        _uiState.update {
            it.copy(
                type = type,
                categories = emptyList(),
                selectedCategoryId = null,
                errorMessage = null
            )
        }
        selectedTypeFlow.value = type
    }

    fun onAmountChange(rawInput: String) {
        val sanitized = RupiahFormatter.sanitizeDigits(rawInput)
        _uiState.update { it.copy(amountDigits = sanitized, errorMessage = null) }
    }

    fun onCategorySelect(categoryId: Long) {
        _uiState.update { it.copy(selectedCategoryId = categoryId, errorMessage = null) }
    }

    fun onNoteChange(note: String) {
        _uiState.update { it.copy(note = note.take(120), errorMessage = null) }
    }

    fun onDateSelect(epochDay: Long) {
        _uiState.update { it.copy(dateEpochDay = epochDay, errorMessage = null) }
    }

    fun save() {
        val state = _uiState.value
        val amount = RupiahFormatter.parseDigitsToAmount(state.amountDigits)
        val categoryId = state.selectedCategoryId
        if (amount <= 0L || categoryId == null || state.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                repository.saveTransaction(
                    id = state.editingId ?: 0L,
                    type = state.type,
                    amount = amount,
                    categoryId = categoryId,
                    note = state.note,
                    dateEpochDay = state.dateEpochDay
                )
                _uiState.update { it.copy(isSaving = false, isCompleted = true) }
                _events.send(TransactionFormEvent.NavigateBack)
            } catch (e: InvalidTransactionException) {
                _uiState.update { it.copy(isSaving = false, errorMessage = e.message) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, errorMessage = "Gagal menyimpan catatan") }
            }
        }
    }

    fun delete() {
        val id = _uiState.value.editingId ?: return
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                repository.deleteTransaction(id)
                _uiState.update { it.copy(isSaving = false, isCompleted = true) }
                _events.send(TransactionFormEvent.NavigateBack)
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, errorMessage = "Gagal menghapus catatan") }
            }
        }
    }
}
