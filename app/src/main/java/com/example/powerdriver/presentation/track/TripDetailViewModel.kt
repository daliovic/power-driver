package com.example.powerdriver.presentation.track

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.Trip
import com.example.powerdriver.domain.model.TripPoint
import com.example.powerdriver.domain.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TripDetailUiState(
    val trip: Trip? = null,
    val points: List<TripPoint> = emptyList(),
    val isLoading: Boolean = true,
    val isDeleted: Boolean = false,
)

@HiltViewModel
class TripDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tripRepository: TripRepository,
) : ViewModel() {

    private val tripId: Long = checkNotNull(savedStateHandle["tripId"])

    private val _uiState = MutableStateFlow(TripDetailUiState())
    val uiState: StateFlow<TripDetailUiState> = _uiState.asStateFlow()

    init {
        loadTrip()
    }

    private fun loadTrip() {
        viewModelScope.launch {
            val trip = tripRepository.getTripById(tripId)
            val points = tripRepository.getTripPoints(tripId)
            _uiState.update {
                it.copy(
                    trip = trip,
                    points = points,
                    isLoading = false,
                )
            }
        }
    }

    fun deleteTrip() {
        viewModelScope.launch {
            tripRepository.deleteTrip(tripId)
            _uiState.update { it.copy(isDeleted = true) }
        }
    }
}
