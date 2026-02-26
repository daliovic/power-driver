package com.example.powerdriver.domain.usecase

import com.example.powerdriver.domain.model.SensorReading
import com.example.powerdriver.domain.repository.ObdRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveSensorDataUseCase @Inject constructor(
    private val obdRepository: ObdRepository,
) {
    fun rpm(): Flow<SensorReading> = obdRepository.observeRpm()
    fun speed(): Flow<SensorReading> = obdRepository.observeSpeed()
    fun coolantTemp(): Flow<SensorReading> = obdRepository.observeCoolantTemp()
    fun engineLoad(): Flow<SensorReading> = obdRepository.observeEngineLoad()
}
