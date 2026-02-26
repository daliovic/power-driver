package com.example.powerdriver.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.AdapterInfo
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.SettingsRepository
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
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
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

    fun onAdapterSelected(macAddress: String) {
        viewModelScope.launch {
            settingsRepository.saveLastAdapter(macAddress)
            _uiState.update { it.copy(selectedAdapterAddress = macAddress) }
        }
    }

    fun onPollIntervalChanged(intervalMs: Long) {
        viewModelScope.launch {
            settingsRepository.savePollInterval(intervalMs)
            _uiState.update { it.copy(pollIntervalMs = intervalMs) }
        }
    }
}
