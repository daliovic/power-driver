package com.example.powerdriver.presentation.track

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.data.location.LocationDataSource
import com.example.powerdriver.data.location.LocationUpdate
import com.example.powerdriver.domain.model.Trip
import com.example.powerdriver.domain.model.TripPoint
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import com.example.powerdriver.domain.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

data class TrackUiState(
    val isRecording: Boolean = false,
    val currentTripId: Long? = null,
    val elapsedMs: Long = 0L,
    val distanceKm: Double = 0.0,
    val currentSpeedKmh: Float = 0f,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val pointCount: Int = 0,
    val trips: List<Trip> = emptyList(),
    val isDemoMode: Boolean = false,
    val hasLocationPermission: Boolean = false,
)

@HiltViewModel
class TrackViewModel @Inject constructor(
    private val tripRepository: TripRepository,
    private val locationDataSource: LocationDataSource,
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrackUiState())
    val uiState: StateFlow<TrackUiState> = _uiState.asStateFlow()

    private var recordingJob: Job? = null
    private var timerJob: Job? = null
    private var recordingStartMs: Long = 0L
    private var lastLocation: LocationUpdate? = null
    private var totalDistanceM: Double = 0.0
    private var maxSpeed: Double = 0.0
    private var speedSum: Double = 0.0
    private var speedCount: Int = 0

    init {
        observeTrips()
        observeDemoMode()
    }

    private fun observeTrips() {
        viewModelScope.launch {
            tripRepository.observeAllTrips().collect { trips ->
                _uiState.update { it.copy(trips = trips) }
            }
        }
    }

    private fun observeDemoMode() {
        viewModelScope.launch {
            settingsRepository.demoMode.collect { enabled ->
                _uiState.update { it.copy(isDemoMode = enabled) }
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = granted) }
    }

    fun startRecording() {
        if (_uiState.value.isRecording) return

        val isDemoMode = _uiState.value.isDemoMode
        val drivingMode = "Normal"

        lastLocation = null
        totalDistanceM = 0.0
        maxSpeed = 0.0
        speedSum = 0.0
        speedCount = 0

        viewModelScope.launch {
            val tripId = tripRepository.startTrip(
                Trip(
                    startTimeMs = System.currentTimeMillis(),
                    drivingMode = drivingMode,
                ),
            )

            recordingStartMs = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isRecording = true,
                    currentTripId = tripId,
                    elapsedMs = 0L,
                    distanceKm = 0.0,
                    currentSpeedKmh = 0f,
                    avgSpeedKmh = 0.0,
                    maxSpeedKmh = 0.0,
                    pointCount = 0,
                )
            }

            startTimer()

            if (isDemoMode) {
                startDemoRecording(tripId)
            } else {
                startRealRecording(tripId)
            }
        }
    }

    private fun startTimer() {
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update {
                    it.copy(elapsedMs = System.currentTimeMillis() - recordingStartMs)
                }
            }
        }
    }

    private fun startRealRecording(tripId: Long) {
        recordingJob = viewModelScope.launch {
            locationDataSource.observeLocation(intervalMs = 1000L).collect { loc ->
                val speedKmh = loc.speedMps * 3.6f

                lastLocation?.let { prev ->
                    totalDistanceM += haversineM(
                        prev.latitude, prev.longitude,
                        loc.latitude, loc.longitude,
                    )
                }
                lastLocation = loc

                maxSpeed = max(maxSpeed, speedKmh.toDouble())
                speedSum += speedKmh
                speedCount++

                val point = TripPoint(
                    tripId = tripId,
                    timestampMs = loc.timestampMs,
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    altitudeM = loc.altitudeM,
                    speedKmh = speedKmh,
                )
                tripRepository.addTripPoint(point)

                _uiState.update {
                    it.copy(
                        distanceKm = totalDistanceM / 1000.0,
                        currentSpeedKmh = speedKmh,
                        avgSpeedKmh = if (speedCount > 0) speedSum / speedCount else 0.0,
                        maxSpeedKmh = maxSpeed,
                        pointCount = it.pointCount + 1,
                    )
                }
            }
        }
    }

    private fun startDemoRecording(tripId: Long) {
        recordingJob = viewModelScope.launch {
            var baseLat = 48.8566
            var baseLng = 2.3522
            val startTime = System.currentTimeMillis()
            var pointIdx = 0

            while (true) {
                delay(1000L)
                val elapsed = (System.currentTimeMillis() - startTime) / 1000.0
                val speedWave = sin(2 * Math.PI * elapsed / 20.0)
                val speedKmh = (80 + 40 * speedWave).toFloat()
                val rpm = (3000 + 1500 * speedWave).toInt()
                val load = (40 + 20 * speedWave).toInt()

                // Simulate movement along a gentle curve
                val headingRad = elapsed * 0.05
                val stepM = speedKmh / 3.6f * 1.0 // 1 second of travel
                baseLat += (stepM * cos(headingRad)) / 111320.0
                baseLng += (stepM * sin(headingRad)) / (111320.0 * cos(Math.toRadians(baseLat)))

                lastLocation?.let { prev ->
                    totalDistanceM += haversineM(prev.latitude, prev.longitude, baseLat, baseLng)
                }
                lastLocation = LocationUpdate(baseLat, baseLng, 0.0, speedKmh / 3.6f, System.currentTimeMillis())

                maxSpeed = max(maxSpeed, speedKmh.toDouble())
                speedSum += speedKmh
                speedCount++
                pointIdx++

                val point = TripPoint(
                    tripId = tripId,
                    timestampMs = System.currentTimeMillis(),
                    latitude = baseLat,
                    longitude = baseLng,
                    speedKmh = speedKmh,
                    rpm = rpm,
                    engineLoad = load,
                )
                tripRepository.addTripPoint(point)

                _uiState.update {
                    it.copy(
                        distanceKm = totalDistanceM / 1000.0,
                        currentSpeedKmh = speedKmh,
                        avgSpeedKmh = if (speedCount > 0) speedSum / speedCount else 0.0,
                        maxSpeedKmh = maxSpeed,
                        pointCount = pointIdx,
                    )
                }
            }
        }
    }

    fun stopRecording() {
        recordingJob?.cancel()
        recordingJob = null
        timerJob?.cancel()
        timerJob = null

        val tripId = _uiState.value.currentTripId ?: return
        val endTime = System.currentTimeMillis()

        viewModelScope.launch {
            tripRepository.endTrip(
                tripId = tripId,
                endTimeMs = endTime,
                distanceKm = _uiState.value.distanceKm,
                avgSpeedKmh = _uiState.value.avgSpeedKmh,
                maxSpeedKmh = _uiState.value.maxSpeedKmh,
            )
            _uiState.update {
                it.copy(
                    isRecording = false,
                    currentTripId = null,
                    elapsedMs = 0L,
                    distanceKm = 0.0,
                    currentSpeedKmh = 0f,
                    avgSpeedKmh = 0.0,
                    maxSpeedKmh = 0.0,
                    pointCount = 0,
                )
            }
        }
    }

    fun deleteTrip(tripId: Long) {
        viewModelScope.launch {
            tripRepository.deleteTrip(tripId)
        }
    }

    companion object {
        fun haversineM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            return r * 2 * atan2(sqrt(a), sqrt(1 - a))
        }
    }
}
