package com.example.powerdriver.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.usecase.ConnectToAdapterUseCase
import com.example.powerdriver.domain.usecase.ObserveSensorDataUseCase
import com.example.powerdriver.domain.repository.ObdRepository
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
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val observeSensorData: ObserveSensorDataUseCase,
    private val connectToAdapter: ConnectToAdapterUseCase,
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var realDataJob: Job? = null
    private var demoJob: Job? = null

    init {
        observeDemoMode()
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
                        it.copy(
                            rpm = if (valid) reading.value.toInt() else null,
                            ecuResponding = valid || it.speed != null,
                        )
                    }
                }
            }
            launch {
                observeSensorData.speed().collect { reading ->
                    val valid = reading.isValid
                    _uiState.update {
                        it.copy(
                            speed = if (valid) reading.value.toInt() else null,
                            ecuResponding = valid || it.rpm != null,
                        )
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
                // Speed: sine wave oscillating 60–160 km/h, ~15s period
                val speedWave = sin(2 * Math.PI * elapsed / 15.0)
                val speed = (110 + 50 * speedWave).toInt()
                // RPM: correlated with speed, ~1500–5500
                val rpm = (3500 + 2000 * speedWave).toInt()
                // Coolant: rises from 70 → 90 over ~30s then stabilizes
                val coolant = (70f + 20f * (1f - Math.exp(-elapsed / 15.0)).toFloat())
                    .coerceAtMost(92f)

                // Engine load: varies with speed, 20–70%
                val load = (45 + 25 * speedWave).toInt()
                // Gear estimation: based on speed ranges
                val gear = when {
                    speed < 20 -> 1
                    speed < 40 -> 2
                    speed < 70 -> 3
                    speed < 100 -> 4
                    else -> 5
                }
                // Suggest upshift when RPM > 3200 and not in top gear
                val suggested = when {
                    rpm > 3200 && gear < 5 -> gear + 1
                    rpm < 1500 && gear > 1 -> gear - 1
                    else -> null
                }

                _uiState.update {
                    it.copy(
                        speed = speed,
                        rpm = rpm,
                        coolantTemp = coolant,
                        coolantWarning = coolant > 100f,
                        engineLoad = load,
                        currentGear = gear,
                        suggestedGear = suggested,
                    )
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
}
