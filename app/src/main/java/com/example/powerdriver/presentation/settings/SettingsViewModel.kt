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
    val suggestedAdapters: List<AdapterInfo> = emptyList(),
    val otherAdapters: List<AdapterInfo> = emptyList(),
    val selectedAdapterAddress: String? = null,
    val connectedAdapterName: String? = null,
    val pollIntervalMs: Long = 250L,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val isDemoMode: Boolean = false,
    val isAdapterListExpanded: Boolean = true,
    val isAutoRecord: Boolean = false,
) {
    val pairedAdapters: List<AdapterInfo> get() = suggestedAdapters + otherAdapters
}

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
        collectAutoRecord()
    }

    private fun loadSettings() {
        val allAdapters = obdRepository.getPairedAdapters()
        val (suggested, other) = allAdapters.partition { it.isSuggestedObdAdapter() }
        _uiState.update {
            it.copy(suggestedAdapters = suggested, otherAdapters = other)
        }
        viewModelScope.launch {
            val lastAdapter = settingsRepository.lastAdapterAddress.first()
            val pollInterval = settingsRepository.pollIntervalMs.first()
            val connectedName = allAdapters.find { it.macAddress == lastAdapter }?.name
            _uiState.update {
                it.copy(
                    selectedAdapterAddress = lastAdapter,
                    connectedAdapterName = connectedName,
                    pollIntervalMs = pollInterval,
                )
            }
        }
    }

    private fun collectConnectionState() {
        viewModelScope.launch {
            obdRepository.connectionState.collect { state ->
                _uiState.update { current ->
                    val shouldCollapse = state is ConnectionState.Connected
                    current.copy(
                        connectionState = state,
                        isAdapterListExpanded = if (shouldCollapse) false else current.isAdapterListExpanded,
                    )
                }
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

    private fun collectAutoRecord() {
        viewModelScope.launch {
            settingsRepository.autoRecord.collect { enabled ->
                _uiState.update { it.copy(isAutoRecord = enabled) }
            }
        }
    }

    fun onAutoRecordToggled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveAutoRecord(enabled)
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
            val name = _uiState.value.pairedAdapters.find { it.macAddress == macAddress }?.name
            _uiState.update {
                it.copy(selectedAdapterAddress = macAddress, connectedAdapterName = name)
            }
            connectToAdapter(macAddress)
        }
    }

    fun onToggleAdapterList() {
        _uiState.update { it.copy(isAdapterListExpanded = !it.isAdapterListExpanded) }
    }

    fun onPollIntervalChanged(intervalMs: Long) {
        viewModelScope.launch {
            settingsRepository.savePollInterval(intervalMs)
            _uiState.update { it.copy(pollIntervalMs = intervalMs) }
        }
    }
}

private val OBD_NAME_PATTERNS = listOf(
    "elm", "obd", "v-link", "veepeak", "bafx", "vgate", "scantool", "lelink", "carista",
)

private fun AdapterInfo.isSuggestedObdAdapter(): Boolean {
    val lower = name.lowercase()
    return OBD_NAME_PATTERNS.any { lower.contains(it) }
}
