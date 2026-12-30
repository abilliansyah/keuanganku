package com.keuanganku.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keuanganku.app.data.CategoryEntity
import com.keuanganku.app.data.CategoryRuleException
import com.keuanganku.app.data.DeleteCategoryResult
import com.keuanganku.app.data.FinanceRepository
import com.keuanganku.app.data.TransactionType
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

data class CategoryManagementUiState(
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val categories: List<CategoryEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class CategoryManagementViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val selectedTypeFlow = MutableStateFlow(TransactionType.EXPENSE)

    private val _uiState = MutableStateFlow(CategoryManagementUiState())
    val uiState: StateFlow<CategoryManagementUiState> = _uiState.asStateFlow()

    private val _feedbackEvents = Channel<String>(Channel.BUFFERED)
    val feedbackEvents: Flow<String> = _feedbackEvents.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            selectedTypeFlow
                .flatMapLatest { type -> repository.observeActiveCategories(type) }
                .collect { list ->
                    _uiState.update { it.copy(categories = list) }
                }
        }
    }

    fun selectType(type: TransactionType) {
        if (_uiState.value.selectedType == type) return
        _uiState.update { it.copy(selectedType = type) }
        selectedTypeFlow.value = type
    }

    fun addCategory(name: String) {
        val type = _uiState.value.selectedType
        viewModelScope.launch {
            try {
                repository.addCategory(name, type)
                _feedbackEvents.send("Kategori \"${name.trim()}\" ditambahkan")
            } catch (e: CategoryRuleException) {
                _feedbackEvents.send(e.message ?: "Gagal menambahkan kategori")
            }
        }
    }

    fun renameCategory(id: Long, newName: String) {
        viewModelScope.launch {
            try {
                repository.renameCategory(id, newName)
                _feedbackEvents.send("Kategori diperbarui")
            } catch (e: CategoryRuleException) {
                _feedbackEvents.send(e.message ?: "Gagal memperbarui kategori")
            }
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch {
            try {
                val message = when (repository.deleteOrArchiveCategory(id)) {
                    DeleteCategoryResult.DELETED -> "Kategori dihapus"
                    DeleteCategoryResult.ARCHIVED -> "Kategori diarsipkan (riwayat transaksi lama tetap aman)"
                }
                _feedbackEvents.send(message)
            } catch (e: CategoryRuleException) {
                _feedbackEvents.send(e.message ?: "Gagal menghapus kategori")
            }
        }
    }
}
