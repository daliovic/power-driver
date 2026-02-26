package com.example.powerdriver.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.DrivingMode
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.ProfileRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShiftSettingsUiState(
    val drivingMode: DrivingMode = DrivingMode.Normal,
    val upshiftRpm: Int = 3200,
    val downshiftRpm: Int = 1500,
    val redlineRpm: Int = 6500,
    val audibleAlert: Boolean = true,
    val alertVolume: Float = 0.75f,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val activeProfileName: String? = null,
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
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftSettingsUiState())
    val uiState: StateFlow<ShiftSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { profileRepository.ensureDefaultProfile() }
        loadSettings()
        collectConnectionState()
        collectActiveProfile()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val mode = DrivingMode.entries.find {
                it.label == settingsRepository.drivingMode.first()
            } ?: DrivingMode.Normal
            val audible = settingsRepository.audibleAlert.first()
            val volume = settingsRepository.alertVolume.first()

            _uiState.update {
                it.copy(
                    drivingMode = mode,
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

    private fun collectActiveProfile() {
        viewModelScope.launch {
            profileRepository.activeProfile.collect { profile ->
                if (profile != null) {
                    _uiState.update {
                        it.copy(
                            activeProfileName = profile.name,
                            upshiftRpm = profile.upshiftRpm,
                            downshiftRpm = profile.downshiftRpm,
                            redlineRpm = profile.redlineRpm,
                        )
                    }
                } else {
                    _uiState.update { it.copy(activeProfileName = null) }
                }
            }
        }
    }

    private fun saveThresholdsToProfile() {
        viewModelScope.launch {
            val profile = profileRepository.activeProfile.first() ?: return@launch
            profileRepository.updateProfile(
                profile.copy(
                    upshiftRpm = _uiState.value.upshiftRpm,
                    downshiftRpm = _uiState.value.downshiftRpm,
                    redlineRpm = _uiState.value.redlineRpm,
                )
            )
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
        }
        saveThresholdsToProfile()
    }

    fun onUpshiftRpmChanged(rpm: Int) {
        _uiState.update { it.copy(upshiftRpm = rpm) }
        saveThresholdsToProfile()
    }

    fun onDownshiftRpmChanged(rpm: Int) {
        _uiState.update { it.copy(downshiftRpm = rpm) }
        saveThresholdsToProfile()
    }

    fun onRedlineRpmChanged(rpm: Int) {
        _uiState.update { it.copy(redlineRpm = rpm) }
        saveThresholdsToProfile()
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
        saveThresholdsToProfile()
    }
}
