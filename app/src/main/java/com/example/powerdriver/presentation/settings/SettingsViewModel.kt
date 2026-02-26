package com.example.powerdriver.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.AdapterInfo
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import com.example.powerdriver.domain.usecase.ConnectToAdapterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val pairedAdapters: List<AdapterInfo> = emptyList(),
    val selectedAdapterAddress: String? = null,
    val pollIntervalMs: Long = 250L,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val isDemoMode: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
    private val connectToAdapter: ConnectToAdapterUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
        collectConnectionState()
        collectDemoMode()
    }

    private fun loadSettings() {
        _uiState.update {
            it.copy(pairedAdapters = obdRepository.getPairedAdapters())
        }
        viewModelScope.launch {
            val lastAdapter = settingsRepository.lastAdapterAddress.first()
            val pollInterval = settingsRepository.pollIntervalMs.first()
            _uiState.update {
                it.copy(
                    selectedAdapterAddress = lastAdapter,
                    pollIntervalMs = pollInterval,
                )
            }
        }
    }

    private fun collectConnectionState() {
        viewModelScope.launch {
            obdRepository.connectionState.collect { state ->
                _uiState.update { it.copy(connectionState = state) }
            }
        }
    }

    private fun collectDemoMode() {
        viewModelScope.launch {
            settingsRepository.demoMode.collect { enabled ->
                _uiState.update { it.copy(isDemoMode = enabled) }
            }
        }
    }

    fun onDemoModeToggled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveDemoMode(enabled)
        }
    }

    fun onAdapterSelected(macAddress: String) {
        viewModelScope.launch {
            settingsRepository.saveLastAdapter(macAddress)
            _uiState.update { it.copy(selectedAdapterAddress = macAddress) }
            // Immediately connect to the selected adapter
            connectToAdapter(macAddress)
        }
    }

    fun onPollIntervalChanged(intervalMs: Long) {
        viewModelScope.launch {
            settingsRepository.savePollInterval(intervalMs)
            _uiState.update { it.copy(pollIntervalMs = intervalMs) }
        }
    }
}
