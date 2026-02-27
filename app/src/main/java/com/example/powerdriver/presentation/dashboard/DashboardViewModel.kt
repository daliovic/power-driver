package com.example.powerdriver.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.DrivingMode
import com.example.powerdriver.domain.usecase.ConnectToAdapterUseCase
import com.example.powerdriver.domain.usecase.ObserveSensorDataUseCase
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.ProfileRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.sin

data class DashboardUiState(
    val rpm: Int? = null,
    val speed: Int? = null,
    val coolantTemp: Float? = null,
    val engineLoad: Int? = null,
    val currentGear: Int? = null,
    val suggestedGear: Int? = null,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val ecuResponding: Boolean = false,
    val coolantWarning: Boolean = false,
    val isDemoMode: Boolean = false,
    val drivingMode: DrivingMode = DrivingMode.Normal,
    val upshiftRpm: Int = 3200,
    val downshiftRpm: Int = 1500,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val observeSensorData: ObserveSensorDataUseCase,
    private val connectToAdapter: ConnectToAdapterUseCase,
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var realDataJob: Job? = null
    private var demoJob: Job? = null

    init {
        observeDemoMode()
        observeDrivingMode()
        observeActiveProfile()
    }

    private fun observeDemoMode() {
        viewModelScope.launch {
            settingsRepository.demoMode.distinctUntilChanged().collect { enabled ->
                _uiState.update { it.copy(isDemoMode = enabled) }
                if (enabled) {
                    stopRealData()
                    startDemoData()
                } else {
                    stopDemoData()
                    startRealData()
                }
            }
        }
    }

    private fun observeDrivingMode() {
        viewModelScope.launch {
            settingsRepository.drivingMode.collect { modeLabel ->
                val mode = DrivingMode.entries.find { it.label == modeLabel } ?: DrivingMode.Normal
                _uiState.update { it.copy(drivingMode = mode) }
            }
        }
    }

    private fun observeActiveProfile() {
        viewModelScope.launch {
            profileRepository.activeProfile.collect { profile ->
                if (profile != null) {
                    _uiState.update {
                        it.copy(
                            upshiftRpm = profile.upshiftRpm,
                            downshiftRpm = profile.downshiftRpm,
                        )
                    }
                }
            }
        }
    }

    private fun startRealData() {
        realDataJob = viewModelScope.launch {
            launch {
                obdRepository.connectionState.collect { state ->
                    _uiState.update { it.copy(connectionState = state) }
                }
            }
            launch {
                observeSensorData.rpm().collect { reading ->
                    val valid = reading.isValid
                    _uiState.update {
                        val newRpm = if (valid) reading.value.toInt() else null
                        it.copy(
                            rpm = newRpm,
                            ecuResponding = valid || it.speed != null,
                        ).withGearEstimation()
                    }
                }
            }
            launch {
                observeSensorData.speed().collect { reading ->
                    val valid = reading.isValid
                    _uiState.update {
                        val newSpeed = if (valid) reading.value.toInt() else null
                        it.copy(
                            speed = newSpeed,
                            ecuResponding = valid || it.rpm != null,
                        ).withGearEstimation()
                    }
                }
            }
            launch {
                observeSensorData.coolantTemp().collect { reading ->
                    val temp = if (reading.isValid) reading.value else null
                    _uiState.update {
                        it.copy(
                            coolantTemp = temp,
                            coolantWarning = temp != null && temp > 100f,
                        )
                    }
                }
            }
            launch {
                observeSensorData.engineLoad().collect { reading ->
                    _uiState.update {
                        it.copy(engineLoad = if (reading.isValid) reading.value.toInt() else null)
                    }
                }
            }
            // Auto-connect to last adapter (only if not already connected)
            val currentState = obdRepository.connectionState.value
            if (currentState is ConnectionState.Disconnected || currentState is ConnectionState.Error) {
                val lastAdapter = settingsRepository.lastAdapterAddress.first()
                if (lastAdapter != null) {
                    connectToAdapter(lastAdapter)
                }
            }
        }
    }

    private fun stopRealData() {
        realDataJob?.cancel()
        realDataJob = null
    }

    private fun startDemoData() {
        demoJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    connectionState = ConnectionState.Connected("DEMO"),
                    ecuResponding = true,
                )
            }
            val startTime = System.currentTimeMillis()
            while (true) {
                val elapsed = (System.currentTimeMillis() - startTime) / 1000.0
                val speedWave = sin(2 * Math.PI * elapsed / 15.0)
                val speed = (110 + 50 * speedWave).toInt()
                val rpm = (3500 + 2000 * speedWave).toInt()
                val coolant = (70f + 20f * (1f - Math.exp(-elapsed / 15.0)).toFloat())
                    .coerceAtMost(92f)
                val load = (45 + 25 * speedWave).toInt()

                _uiState.update {
                    it.copy(
                        speed = speed,
                        rpm = rpm,
                        coolantTemp = coolant,
                        coolantWarning = coolant > 100f,
                        engineLoad = load,
                    ).withGearEstimation()
                }
                delay(500L)
            }
        }
    }

    private fun stopDemoData() {
        demoJob?.cancel()
        demoJob = null
        _uiState.update {
            it.copy(
                rpm = null,
                speed = null,
                coolantTemp = null,
                connectionState = ConnectionState.Disconnected,
                ecuResponding = false,
                coolantWarning = false,
                currentGear = null,
                suggestedGear = null,
            )
        }
    }

    fun onCycleDrivingMode() {
        val modes = DrivingMode.entries
        val current = _uiState.value.drivingMode
        val next = modes[(current.ordinal + 1) % modes.size]
        viewModelScope.launch {
            settingsRepository.saveDrivingMode(next.label)
            // Apply default thresholds for the new mode
            val (upshift, downshift, redline) = DEFAULT_THRESHOLDS[next]!!
            val profile = profileRepository.activeProfile.first() ?: return@launch
            profileRepository.updateProfile(
                profile.copy(
                    upshiftRpm = upshift,
                    downshiftRpm = downshift,
                    redlineRpm = redline,
                )
            )
        }
    }

    fun onRetryConnection() {
        viewModelScope.launch {
            val lastAdapter = settingsRepository.lastAdapterAddress.first()
            if (lastAdapter != null) {
                connectToAdapter(lastAdapter)
            }
        }
    }

    fun onConnectClick(macAddress: String) {
        viewModelScope.launch { connectToAdapter(macAddress) }
    }

    fun onDisconnectClick() {
        obdRepository.disconnect()
    }

    companion object {
        private val DEFAULT_THRESHOLDS = mapOf(
            DrivingMode.Eco to Triple(2000, 1200, 6500),
            DrivingMode.Normal to Triple(3200, 1500, 6500),
            DrivingMode.Sport to Triple(4000, 2000, 6500),
        )

        fun estimateGear(speedKmh: Int): Int = when {
            speedKmh < 15 -> 1
            speedKmh < 30 -> 2
            speedKmh < 50 -> 3
            speedKmh < 80 -> 4
            speedKmh < 120 -> 5
            else -> 6
        }
    }
}

private fun DashboardUiState.withGearEstimation(): DashboardUiState {
    val spd = speed ?: return copy(currentGear = null, suggestedGear = null)
    val currentRpm = rpm ?: return copy(currentGear = null, suggestedGear = null)
    if (spd < 5) return copy(currentGear = null, suggestedGear = null)

    val gear = DashboardViewModel.estimateGear(spd)
    val suggested = when {
        currentRpm > upshiftRpm && gear < 6 -> gear + 1
        currentRpm < downshiftRpm && gear > 1 -> gear - 1
        else -> null
    }
    return copy(currentGear = gear, suggestedGear = suggested)
}
