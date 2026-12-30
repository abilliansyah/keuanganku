package com.keuanganku.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keuanganku.app.backup.BackupManager
import com.keuanganku.app.backup.BackupValidationException
import com.keuanganku.app.backup.ValidatedBackup
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val isBusy: Boolean = false,
    val pendingRestore: ValidatedBackup? = null
)

class SettingsViewModel(
    private val backupManager: BackupManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _feedbackEvents = Channel<String>(Channel.BUFFERED)
    val feedbackEvents: Flow<String> = _feedbackEvents.receiveAsFlow()

    fun exportBackup(openStream: () -> OutputStream?) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = withContext(ioDispatcher) {
                runCatching {
                    val stream = openStream() ?: error("Tidak bisa membuka lokasi file tujuan")
                    stream.use { backupManager.exportToStream(it) }
                }
            }
            _uiState.update { it.copy(isBusy = false) }
            if (result.isSuccess) {
                _feedbackEvents.send("Backup berhasil disimpan")
            } else {
                _feedbackEvents.send("Gagal menyimpan backup: ${result.exceptionOrNull()?.message ?: "error"}")
            }
        }
    }

    fun prepareImport(openStream: () -> InputStream?) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = withContext(ioDispatcher) {
                runCatching {
                    val stream = openStream() ?: error("Tidak bisa membaca file backup")
                    stream.use { backupManager.parseAndValidateFromStream(it) }
                }
            }
            result.onSuccess { validated ->
                _uiState.update { it.copy(isBusy = false, pendingRestore = validated) }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false) }
                val message = when (err) {
                    is BackupValidationException -> err.message ?: "File backup tidak valid"
                    else -> "Gagal membaca file backup"
                }
                _feedbackEvents.send(message)
            }
        }
    }

    fun dismissRestoreDialog() {
        _uiState.update { it.copy(pendingRestore = null) }
    }

    fun confirmRestore() {
        val validated = _uiState.value.pendingRestore ?: return
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, pendingRestore = null) }
            val result = withContext(ioDispatcher) {
                runCatching { backupManager.restoreValidated(validated) }
            }
            _uiState.update { it.copy(isBusy = false) }
            if (result.isSuccess) {
                _feedbackEvents.send("Data berhasil dipulihkan dari backup")
            } else {
                _feedbackEvents.send("Gagal memulihkan data")
            }
        }
    }
}
