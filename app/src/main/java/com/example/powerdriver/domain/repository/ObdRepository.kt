package com.example.powerdriver.domain.repository

import com.example.powerdriver.domain.model.AdapterInfo
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.SensorReading
import com.github.eltonvs.obd.command.ObdCommand
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ObdRepository {
    val connectionState: StateFlow<ConnectionState>
    fun observeRpm(): Flow<SensorReading>
    fun observeSpeed(): Flow<SensorReading>
    fun observeCoolantTemp(): Flow<SensorReading>
    fun observeEngineLoad(): Flow<SensorReading>
    fun observeSensor(command: ObdCommand, pid: String, intervalMs: Long): Flow<SensorReading>
    suspend fun readSensorOnce(command: ObdCommand, pid: String): SensorReading
    suspend fun connect(macAddress: String): Result<Unit>
    fun disconnect()
    fun getPairedAdapters(): List<AdapterInfo>
}
