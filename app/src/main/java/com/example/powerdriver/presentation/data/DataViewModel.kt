package com.example.powerdriver.presentation.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import com.example.powerdriver.domain.usecase.ObserveSensorDataUseCase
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

data class ChartPoint(val timestampMs: Long, val value: Float)

enum class TimeWindow(val label: String, val durationMs: Long) {
    THIRTY_SECONDS("30s", 30_000L),
    ONE_MINUTE("1m", 60_000L),
    FIVE_MINUTES("5m", 300_000L),
}

data class DataUiState(
    val currentRpm: Int? = null,
    val currentSpeed: Int? = null,
    val coolantTemp: Float? = null,
    val rpmHistory: List<ChartPoint> = emptyList(),
    val speedHistory: List<ChartPoint> = emptyList(),
    val timeWindow: TimeWindow = TimeWindow.THIRTY_SECONDS,
    val isPaused: Boolean = false,
    val maxRpm: Int = 0,
    val avgSpeed: Int = 0,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val isDemoMode: Boolean = false,
)

@HiltViewModel
class DataViewModel @Inject constructor(
    private val observeSensorData: ObserveSensorDataUseCase,
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DataUiState())
    val uiState: StateFlow<DataUiState> = _uiState.asStateFlow()

    private var dataJob: Job? = null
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
        dataJob = viewModelScope.launch {
            launch {
                obdRepository.connectionState.collect { state ->
                    _uiState.update { it.copy(connectionState = state) }
                }
            }
            launch {
                observeSensorData.rpm().collect { reading ->
                    if (_uiState.value.isPaused) return@collect
                    val value = if (reading.isValid) reading.value.toInt() else null
                    _uiState.update { state ->
                        val now = System.currentTimeMillis()
                        val newHistory = if (value != null) {
                            (state.rpmHistory + ChartPoint(now, value.toFloat()))
                                .pruneOld(now, state.timeWindow)
                        } else state.rpmHistory
                        state.copy(
                            currentRpm = value,
                            rpmHistory = newHistory,
                            maxRpm = maxOf(state.maxRpm, value ?: 0),
                        )
                    }
                }
            }
            launch {
                observeSensorData.speed().collect { reading ->
                    if (_uiState.value.isPaused) return@collect
                    val value = if (reading.isValid) reading.value.toInt() else null
                    _uiState.update { state ->
                        val now = System.currentTimeMillis()
                        val newHistory = if (value != null) {
                            (state.speedHistory + ChartPoint(now, value.toFloat()))
                                .pruneOld(now, state.timeWindow)
                        } else state.speedHistory
                        val avgSpd = if (newHistory.isNotEmpty()) {
                            (newHistory.sumOf { it.value.toDouble() } / newHistory.size).toInt()
                        } else 0
                        state.copy(
                            currentSpeed = value,
                            speedHistory = newHistory,
                            avgSpeed = avgSpd,
                        )
                    }
                }
            }
            launch {
                observeSensorData.coolantTemp().collect { reading ->
                    val temp = if (reading.isValid) reading.value else null
                    _uiState.update { it.copy(coolantTemp = temp) }
                }
            }
        }
    }

    private fun stopRealData() {
        dataJob?.cancel()
        dataJob = null
    }

    private fun startDemoData() {
        demoJob = viewModelScope.launch {
            _uiState.update {
                it.copy(connectionState = ConnectionState.Connected("DEMO"))
            }
            val startTime = System.currentTimeMillis()
            val rpmHistory = ArrayList<ChartPoint>(600)
            val spdHistory = ArrayList<ChartPoint>(600)
            while (true) {
                if (!_uiState.value.isPaused) {
                    val now = System.currentTimeMillis()
                    val elapsed = (now - startTime) / 1000.0
                    val speedWave = sin(2 * Math.PI * elapsed / 15.0)
                    val speed = (110 + 50 * speedWave).toInt()
                    val rpm = (3500 + 2000 * speedWave).toInt()
                    val coolant = (70f + 20f * (1f - Math.exp(-elapsed / 15.0)).toFloat())
                        .coerceAtMost(92f)

                    val window = _uiState.value.timeWindow
                    rpmHistory.pruneAndAdd(ChartPoint(now, rpm.toFloat()), now, window)
                    spdHistory.pruneAndAdd(ChartPoint(now, speed.toFloat()), now, window)
                    val avgSpd = if (spdHistory.isNotEmpty()) {
                        (spdHistory.sumOf { it.value.toDouble() } / spdHistory.size).toInt()
                    } else 0

                    _uiState.update { state ->
                        state.copy(
                            currentRpm = rpm,
                            currentSpeed = speed,
                            coolantTemp = coolant,
                            rpmHistory = ArrayList(rpmHistory),
                            speedHistory = ArrayList(spdHistory),
                            maxRpm = maxOf(state.maxRpm, rpm),
                            avgSpeed = avgSpd,
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopDemoData() {
        demoJob?.cancel()
        demoJob = null
        _uiState.update {
            DataUiState() // Reset
        }
    }

    fun onTimeWindowSelected(window: TimeWindow) {
        _uiState.update { state ->
            val now = System.currentTimeMillis()
            state.copy(
                timeWindow = window,
                rpmHistory = state.rpmHistory.pruneOld(now, window),
                speedHistory = state.speedHistory.pruneOld(now, window),
            )
        }
    }

    fun onTogglePause() {
        _uiState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun onReset() {
        _uiState.update {
            it.copy(
                rpmHistory = emptyList(),
                speedHistory = emptyList(),
                maxRpm = 0,
                avgSpeed = 0,
            )
        }
    }

    private fun MutableList<ChartPoint>.pruneAndAdd(point: ChartPoint, now: Long, window: TimeWindow): MutableList<ChartPoint> {
        add(point)
        val cutoff = now - window.durationMs
        removeAll { it.timestampMs < cutoff }
        return this
    }

    private fun List<ChartPoint>.pruneOld(now: Long, window: TimeWindow): List<ChartPoint> {
        val cutoff = now - window.durationMs
        return filterTo(ArrayList(size)) { it.timestampMs >= cutoff }
    }
}
