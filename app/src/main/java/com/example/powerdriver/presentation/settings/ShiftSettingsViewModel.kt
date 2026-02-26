package com.example.powerdriver.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.ConnectionState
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

enum class DrivingMode(val label: String) {
    Eco("Eco"),
    Normal("Normal"),
    Sport("Sport"),
}

data class ShiftSettingsUiState(
    val drivingMode: DrivingMode = DrivingMode.Normal,
    val upshiftRpm: Int = 3200,
    val downshiftRpm: Int = 1500,
    val redlineRpm: Int = 6500,
    val audibleAlert: Boolean = true,
    val alertVolume: Float = 0.75f,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
)

// Default RPM thresholds per driving mode
private val defaultThresholds = mapOf(
    DrivingMode.Eco to Triple(2000, 1200, 6500),
    DrivingMode.Normal to Triple(3200, 1500, 6500),
    DrivingMode.Sport to Triple(4000, 2000, 6500),
)

@HiltViewModel
class ShiftSettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val obdRepository: ObdRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftSettingsUiState())
    val uiState: StateFlow<ShiftSettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
        collectConnectionState()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val mode = DrivingMode.entries.find {
                it.label == settingsRepository.drivingMode.first()
            } ?: DrivingMode.Normal
            val upshift = settingsRepository.upshiftRpm.first()
            val downshift = settingsRepository.downshiftRpm.first()
            val redline = settingsRepository.redlineRpm.first()
            val audible = settingsRepository.audibleAlert.first()
            val volume = settingsRepository.alertVolume.first()

            _uiState.update {
                it.copy(
                    drivingMode = mode,
                    upshiftRpm = upshift,
                    downshiftRpm = downshift,
                    redlineRpm = redline,
                    audibleAlert = audible,
                    alertVolume = volume,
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

    fun onDrivingModeSelected(mode: DrivingMode) {
        val (upshift, downshift, redline) = defaultThresholds[mode]!!
        _uiState.update {
            it.copy(
                drivingMode = mode,
                upshiftRpm = upshift,
                downshiftRpm = downshift,
                redlineRpm = redline,
            )
        }
        viewModelScope.launch {
            settingsRepository.saveDrivingMode(mode.label)
            settingsRepository.saveUpshiftRpm(upshift)
            settingsRepository.saveDownshiftRpm(downshift)
            settingsRepository.saveRedlineRpm(redline)
        }
    }

    fun onUpshiftRpmChanged(rpm: Int) {
        _uiState.update { it.copy(upshiftRpm = rpm) }
        viewModelScope.launch { settingsRepository.saveUpshiftRpm(rpm) }
    }

    fun onDownshiftRpmChanged(rpm: Int) {
        _uiState.update { it.copy(downshiftRpm = rpm) }
        viewModelScope.launch { settingsRepository.saveDownshiftRpm(rpm) }
    }

    fun onRedlineRpmChanged(rpm: Int) {
        _uiState.update { it.copy(redlineRpm = rpm) }
        viewModelScope.launch { settingsRepository.saveRedlineRpm(rpm) }
    }

    fun onAudibleAlertToggled(enabled: Boolean) {
        _uiState.update { it.copy(audibleAlert = enabled) }
        viewModelScope.launch { settingsRepository.saveAudibleAlert(enabled) }
    }

    fun onAlertVolumeChanged(volume: Float) {
        _uiState.update { it.copy(alertVolume = volume) }
        viewModelScope.launch { settingsRepository.saveAlertVolume(volume) }
    }

    fun onResetToDefaults() {
        val mode = _uiState.value.drivingMode
        val (upshift, downshift, redline) = defaultThresholds[mode]!!
        _uiState.update {
            it.copy(upshiftRpm = upshift, downshiftRpm = downshift, redlineRpm = redline)
        }
        viewModelScope.launch {
            settingsRepository.saveUpshiftRpm(upshift)
            settingsRepository.saveDownshiftRpm(downshift)
            settingsRepository.saveRedlineRpm(redline)
        }
    }
}
