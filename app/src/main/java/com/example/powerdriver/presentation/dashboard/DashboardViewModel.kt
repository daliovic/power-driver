package com.example.powerdriver.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.usecase.ConnectToAdapterUseCase
import com.example.powerdriver.domain.usecase.ObserveSensorDataUseCase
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

data class DashboardUiState(
    val rpm: Int? = null,
    val speed: Int? = null,
    val coolantTemp: Float? = null,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val coolantWarning: Boolean = false,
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

    init {
        collectConnectionState()
        collectSensorData()
        autoConnect()
    }

    private fun collectConnectionState() {
        viewModelScope.launch {
            obdRepository.connectionState.collect { state ->
                _uiState.update { it.copy(connectionState = state) }
            }
        }
    }

    private fun collectSensorData() {
        viewModelScope.launch {
            observeSensorData.rpm().collect { reading ->
                _uiState.update {
                    it.copy(rpm = if (reading.isValid) reading.value.toInt() else null)
                }
            }
        }
        viewModelScope.launch {
            observeSensorData.speed().collect { reading ->
                _uiState.update {
                    it.copy(speed = if (reading.isValid) reading.value.toInt() else null)
                }
            }
        }
        viewModelScope.launch {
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
    }

    private fun autoConnect() {
        viewModelScope.launch {
            val lastAdapter = settingsRepository.lastAdapterAddress.first()
            if (lastAdapter != null) {
                connectToAdapter(lastAdapter)
            }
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
