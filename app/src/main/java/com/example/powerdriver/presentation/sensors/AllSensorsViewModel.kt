package com.example.powerdriver.presentation.sensors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.ALL_SENSORS
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.SensorCategory
import com.example.powerdriver.domain.model.SensorDef
import com.example.powerdriver.domain.model.SensorReading
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.sin

data class SensorItem(
    val def: SensorDef,
    val reading: SensorReading? = null,
)

data class AllSensorsUiState(
    val sensorsByCategory: Map<SensorCategory, List<SensorItem>> = emptyMap(),
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val isDemoMode: Boolean = false,
)

@HiltViewModel
class AllSensorsViewModel @Inject constructor(
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AllSensorsUiState())
    val uiState: StateFlow<AllSensorsUiState> = _uiState.asStateFlow()

    private val readings = mutableMapOf<String, SensorReading>()

    private var realDataJob: Job? = null
    private var demoJob: Job? = null

    init {
        // Initialize with empty readings grouped by category
        rebuildSensorMap()
        observeDemoMode()
    }

    private fun rebuildSensorMap() {
        val grouped = ALL_SENSORS
            .map { def -> SensorItem(def, readings[def.pid]) }
            .groupBy { it.def.category }
        _uiState.update { it.copy(sensorsByCategory = grouped) }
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
            ALL_SENSORS.forEach { def ->
                launch {
                    obdRepository.observeSensor(def.command, def.pid, 2000L).collect { reading ->
                        readings[def.pid] = reading
                        rebuildSensorMap()
                    }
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
            _uiState.update { it.copy(connectionState = ConnectionState.Connected("DEMO")) }
            val startTime = System.currentTimeMillis()
            while (true) {
                val elapsed = (System.currentTimeMillis() - startTime) / 1000.0
                val wave = sin(2 * Math.PI * elapsed / 15.0)

                ALL_SENSORS.forEach { def ->
                    val value = demoValueFor(def, wave, elapsed)
                    readings[def.pid] = SensorReading(
                        pid = def.pid,
                        value = value,
                        unit = def.unit,
                        timestamp = System.currentTimeMillis(),
                    )
                }
                rebuildSensorMap()
                delay(500L)
            }
        }
    }

    private fun stopDemoData() {
        demoJob?.cancel()
        demoJob = null
        readings.clear()
        rebuildSensorMap()
        _uiState.update { it.copy(connectionState = ConnectionState.Disconnected) }
    }

    private fun demoValueFor(def: SensorDef, wave: Double, elapsed: Double): Float = when (def.pid) {
        "0C" -> (3500 + 2000 * wave).toFloat()           // RPM
        "0D" -> (110 + 50 * wave).toFloat()               // Speed
        "04" -> (45 + 25 * wave).toFloat()                 // Engine Load %
        "11" -> (25 + 15 * wave).toFloat()                 // Throttle %
        "10" -> (8.5 + 4.0 * wave).toFloat()               // MAF g/s
        "43" -> (55 + 30 * wave).toFloat()                 // Absolute Load %
        "05" -> (70f + 20f * (1f - Math.exp(-elapsed / 15.0)).toFloat()).coerceAtMost(92f) // Coolant
        "5C" -> (80f + 15f * (1f - Math.exp(-elapsed / 20.0)).toFloat()).coerceAtMost(105f) // Oil
        "0F" -> (30 + 5 * wave).toFloat()                  // Intake Air
        "46" -> (22 + 3 * wave).toFloat()                  // Ambient Air
        "0B" -> (35 + 15 * wave).toFloat()                 // Intake Manifold kPa
        "33" -> (101 + 1 * wave).toFloat()                 // Barometric kPa
        "0A" -> (250 + 50 * wave).toFloat()                // Fuel Pressure kPa
        "2F" -> (72 - 0.01 * elapsed).toFloat().coerceAtLeast(45f) // Fuel Level %
        "5E" -> (3.5 + 2.0 * wave).toFloat()               // Fuel Rate L/h
        "0E" -> (12 + 5 * wave).toFloat()                  // Timing Advance °
        "42" -> (13.8 + 0.4 * wave).toFloat()              // Module Voltage V
        else -> (50 + 25 * wave).toFloat()
    }
}
