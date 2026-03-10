package com.example.powerdriver.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.DrivingMode
import com.example.powerdriver.domain.usecase.ConnectToAdapterUseCase
import com.example.powerdriver.domain.usecase.ObserveSensorDataUseCase
import com.example.powerdriver.data.trip.RecordingEvent
import com.example.powerdriver.data.trip.TripRecordingManager
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.ProfileRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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
    val lastKnownGear: Int? = null,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val ecuResponding: Boolean = false,
    val coolantWarning: Boolean = false,
    val isDemoMode: Boolean = false,
    val drivingMode: DrivingMode = DrivingMode.Normal,
    val upshiftRpm: Int = 3200,
    val downshiftRpm: Int = 1500,
    val gaugeSplit: Float = 0.65f,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val observeSensorData: ObserveSensorDataUseCase,
    private val connectToAdapter: ConnectToAdapterUseCase,
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
    private val profileRepository: ProfileRepository,
    private val tripRecordingManager: TripRecordingManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var realDataJob: Job? = null
    private var demoJob: Job? = null

    init {
        observeDemoMode()
        observeDrivingMode()
        observeActiveProfile()
        observeGaugeSplit()
        observeRecordingEvents()
    }

    private fun observeRecordingEvents() {
        viewModelScope.launch {
            tripRecordingManager.events.collect { event ->
                when (event) {
                    is RecordingEvent.AutoRecordStarted ->
                        _toastEvents.tryEmit("Auto-recording started")
                    is RecordingEvent.AutoRecordStopped ->
                        _toastEvents.tryEmit("Auto-recording stopped")
                }
            }
        }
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

    private fun observeGaugeSplit() {
        viewModelScope.launch {
            settingsRepository.gaugeSplit.collect { ratio ->
                _uiState.update { it.copy(gaugeSplit = ratio) }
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
                        it.copy(
                            engineLoad = if (reading.isValid) reading.value.toInt() else null,
                        ).withGearEstimation()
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
                val speed = (60 + 40 * speedWave).toInt().coerceAtLeast(5)
                // Derive RPM from speed using the gear ratio the car would be in
                val gear = detectGear(2000, speed) ?: 3
                val rpm = (speed * NOMINAL_RATIO[gear - 1]).toInt()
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
                lastKnownGear = null,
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

    fun onGaugeSplitChange(ratio: Float) {
        val clamped = ratio.coerceIn(0.4f, 1.0f)
        _uiState.update { it.copy(gaugeSplit = clamped) }
        viewModelScope.launch { settingsRepository.saveGaugeSplit(clamped) }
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

        // Citroën C1 1.0 C550 gear ratios × final drive (3.944)
        // Overall ratios: 1st=13.981, 2nd=7.545, 3rd=5.167, 4th=3.838, 5th=3.171
        // RPM÷Speed thresholds (midpoints between adjacent gear ratios)
        private val GEAR_RATIO_THRESHOLDS = listOf(
            102.5, // above → 1st (~133)
             60.5, // above → 2nd (~72)
             42.9, // above → 3rd (~49)
             33.4, // above → 4th (~37)
                   // below → 5th (~30)
        )

        // Overall ratios per gear (used to predict RPM after shift)
        // RPM = Speed × overallRatio × 1000 / (tyrCirc_m × 60)
        // With tyrCirc=1.75m: factor = overallRatio × 1000 / (1.75 × 60) = overallRatio × 9.524
        // Simplified: predictedRpm = speed × overallRatio / 0.105
        // Or more directly: ratio ≈ RPM/Speed, so nextGearRpm = speed × nominalRatio[nextGear]
        internal val NOMINAL_RATIO = listOf(
            133.0, // gear 1
             72.0, // gear 2
             49.0, // gear 3
             37.0, // gear 4
             30.0, // gear 5
        )

        internal const val LUGGING_RPM = 1500
        private const val MIN_SPEED_FOR_GEAR = 3
        private const val MIN_RPM_FOR_GEAR = 600

        private const val CLUTCH_LOAD_THRESHOLD = 8
        private const val CLUTCH_RPM_THRESHOLD = 1000
        private const val CLUTCH_MIN_SPEED = 5

        fun detectGear(rpm: Int, speedKmh: Int): Int? {
            if (speedKmh < MIN_SPEED_FOR_GEAR || rpm < MIN_RPM_FOR_GEAR) return null
            val ratio = rpm.toDouble() / speedKmh
            return when {
                ratio > GEAR_RATIO_THRESHOLDS[0] -> 1
                ratio > GEAR_RATIO_THRESHOLDS[1] -> 2
                ratio > GEAR_RATIO_THRESHOLDS[2] -> 3
                ratio > GEAR_RATIO_THRESHOLDS[3] -> 4
                else -> 5
            }
        }

        fun isClutchPressed(engineLoad: Int?, speedKmh: Int?, rpm: Int?): Boolean {
            if (engineLoad == null || speedKmh == null || rpm == null) return false
            return engineLoad < CLUTCH_LOAD_THRESHOLD &&
                speedKmh > CLUTCH_MIN_SPEED &&
                rpm < CLUTCH_RPM_THRESHOLD
        }
    }
}

private fun DashboardUiState.withGearEstimation(): DashboardUiState {
    val spd = speed ?: return copy(currentGear = null, suggestedGear = null, lastKnownGear = null)
    val currentRpm = rpm ?: return copy(currentGear = null, suggestedGear = null, lastKnownGear = null)

    // Clutch pressed: hold last known gear, no shift suggestion
    if (DashboardViewModel.isClutchPressed(engineLoad, spd, currentRpm)) {
        return copy(currentGear = lastKnownGear, suggestedGear = null)
    }

    // Neutral / stopped
    val detected = DashboardViewModel.detectGear(currentRpm, spd)
        ?: return copy(currentGear = null, suggestedGear = null)

    val suggested = when {
        // Upshift: RPM above threshold and not already in top gear
        currentRpm > upshiftRpm && detected < 5 -> {
            val nextGear = detected + 1
            // Predict RPM in next gear; only suggest if we won't lug
            val nextRpm = spd * DashboardViewModel.NOMINAL_RATIO[nextGear - 1]
            if (nextRpm >= DashboardViewModel.LUGGING_RPM) nextGear else null
        }
        // Downshift: RPM below lugging threshold while moving
        currentRpm < downshiftRpm && detected > 1 && spd > 5 -> detected - 1
        else -> null
    }
    return copy(currentGear = detected, suggestedGear = suggested, lastKnownGear = detected)
}
