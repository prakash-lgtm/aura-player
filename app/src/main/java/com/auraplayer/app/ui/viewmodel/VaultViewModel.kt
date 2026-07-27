package com.auraplayer.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auraplayer.app.data.vault.VaultItem
import com.auraplayer.app.data.vault.VaultKeyManager
import com.auraplayer.app.data.vault.VaultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VaultUiState(
    val isUnlocked: Boolean = false,
    val isBusy: Boolean = false,
    val items: List<VaultItem> = emptyList(),
    val message: String? = null
)

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val repository: VaultRepository,
    private val keyManager: VaultKeyManager
) : ViewModel() {
    private val _state = MutableStateFlow(VaultUiState())
    val state: StateFlow<VaultUiState> = _state.asStateFlow()
    private var observeJob: Job? = null

    val isDeviceProtectionAvailable: Boolean
        get() = keyManager.isDeviceProtectionAvailable()

    fun prepareKey(onReady: () -> Unit) {
        viewModelScope.launch {
            runCatching { keyManager.getOrCreateKey() }
                .onSuccess { onReady() }
                .onFailure {
                    _state.update {
                        it.copy(
                            message = "Configure a secure device screen lock before using the vault."
                        )
                    }
                }
        }
    }

    fun unlockAfterAuthentication() {
        _state.update { it.copy(isUnlocked = true, message = null) }
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repository.observeItems()
                .catch {
                    _state.update { state ->
                        state.copy(
                            isUnlocked = false,
                            items = emptyList(),
                            message = "Vault authorization expired or encrypted metadata is invalid."
                        )
                    }
                }
                .collect { items ->
                    _state.update { it.copy(items = items, isBusy = false) }
                }
        }
    }

    fun lock() {
        observeJob?.cancel()
        observeJob = null
        _state.value = VaultUiState()
    }

    fun import(uris: List<Uri>) {
        if (!_state.value.isUnlocked || uris.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, message = null) }
            var imported = 0
            try {
                for (uri in uris) {
                    repository.import(uri)
                    imported++
                }
                _state.update {
                    it.copy(
                        isBusy = false,
                        message = "$imported encrypted item${if (imported == 1) "" else "s"} imported. Original files were left unchanged."
                    )
                }
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isBusy = false,
                        message = "Import stopped after $imported item(s). Re-authenticate and verify the selected file."
                    )
                }
            }
        }
    }

    fun export(item: VaultItem, destination: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, message = null) }
            runCatching { repository.export(item.id, destination) }
                .onSuccess {
                    _state.update {
                        it.copy(isBusy = false, message = "${item.title} was exported.")
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = "Export failed. Re-authenticate and try a different destination."
                        )
                    }
                }
        }
    }

    fun delete(item: VaultItem) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, message = null) }
            runCatching { repository.delete(item.id) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = "Encrypted vault copy deleted."
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(isBusy = false, message = "The encrypted copy could not be deleted.")
                    }
                }
        }
    }

    fun dismissMessage() {
        _state.update { it.copy(message = null) }
    }

    fun reportMessage(message: String) {
        _state.update { it.copy(message = message) }
    }

    fun loadItem(id: String, onLoaded: (VaultItem?) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.get(id) }
                .onSuccess(onLoaded)
                .onFailure { onLoaded(null) }
        }
    }
}
