package com.example.powerdriver.presentation.track

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.data.trip.TripRecordingManager
import com.example.powerdriver.domain.model.RecordingState
import com.example.powerdriver.domain.model.Trip
import com.example.powerdriver.domain.repository.SettingsRepository
import com.example.powerdriver.domain.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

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
    private val settingsRepository: SettingsRepository,
    private val recordingManager: TripRecordingManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrackUiState())
    val uiState: StateFlow<TrackUiState> = _uiState.asStateFlow()

    init {
        observeTrips()
        observeDemoMode()
        observeRecordingState()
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

    private fun observeRecordingState() {
        viewModelScope.launch {
            recordingManager.recordingState.collect { state ->
                _uiState.update { current ->
                    when (state) {
                        is RecordingState.Idle -> current.copy(
                            isRecording = false,
                            currentTripId = null,
                            elapsedMs = 0L,
                            distanceKm = 0.0,
                            currentSpeedKmh = 0f,
                            avgSpeedKmh = 0.0,
                            maxSpeedKmh = 0.0,
                            pointCount = 0,
                        )
                        is RecordingState.Recording -> current.copy(
                            isRecording = true,
                            currentTripId = state.tripId,
                            elapsedMs = state.elapsedMs,
                            distanceKm = state.distanceKm,
                            currentSpeedKmh = state.currentSpeedKmh,
                            avgSpeedKmh = state.avgSpeedKmh,
                            maxSpeedKmh = state.maxSpeedKmh,
                            pointCount = state.pointCount,
                        )
                    }
                }
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = granted) }
    }

    fun startRecording() {
        recordingManager.startRecording(isDemoMode = _uiState.value.isDemoMode)
    }

    fun stopRecording() {
        recordingManager.stopRecording()
    }

    fun deleteTrip(tripId: Long) {
        viewModelScope.launch {
            tripRepository.deleteTrip(tripId)
        }
    }
}
