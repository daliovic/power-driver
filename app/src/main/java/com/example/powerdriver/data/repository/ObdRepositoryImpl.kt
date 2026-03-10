package com.example.powerdriver.data.repository

import com.example.powerdriver.data.bluetooth.BluetoothConnectionManager
import com.example.powerdriver.data.bluetooth.RfcommConnector
import com.example.powerdriver.data.obd.ObdDataSource
import com.example.powerdriver.data.obd.ObdPidPoller
import android.util.Log
import com.example.powerdriver.domain.model.AdapterInfo
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.SensorReading
import com.example.powerdriver.domain.repository.ObdRepository
import com.github.eltonvs.obd.command.ObdCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ObdRepositoryImpl @Inject constructor(
    private val bluetoothConnectionManager: BluetoothConnectionManager,
    private val rfcommConnector: RfcommConnector,
    private val obdDataSource: ObdDataSource,
    private val obdPidPoller: ObdPidPoller,
) : ObdRepository {

    private val scope = CoroutineScope(SupervisorJob())

    override val connectionState: StateFlow<ConnectionState> =
        bluetoothConnectionManager.connectionState

    override fun observeRpm(): Flow<SensorReading> = obdPidPoller.pollRpm()

    override fun observeSpeed(): Flow<SensorReading> = obdPidPoller.pollSpeed()

    override fun observeCoolantTemp(): Flow<SensorReading> = obdPidPoller.pollCoolantTemp()

    override fun observeEngineLoad(): Flow<SensorReading> = obdPidPoller.pollEngineLoad()

    override fun observeSensor(
        command: ObdCommand,
        pid: String,
        intervalMs: Long,
    ): Flow<SensorReading> = obdPidPoller.poll(command, pid, intervalMs)

    override suspend fun readSensorOnce(command: ObdCommand, pid: String): SensorReading {
        return try {
            if (!obdDataSource.isReady) {
                SensorReading(pid = pid, value = Float.NaN, unit = "", timestamp = System.currentTimeMillis())
            } else {
                val response = obdDataSource.runCommand(command)
                SensorReading(
                    pid = pid,
                    value = response.value.toFloatOrNull() ?: Float.NaN,
                    unit = response.unit,
                    timestamp = System.currentTimeMillis(),
                )
            }
        } catch (_: Exception) {
            SensorReading(pid = pid, value = Float.NaN, unit = "", timestamp = System.currentTimeMillis())
        }
    }

    override suspend fun connect(macAddress: String): Result<Unit> {
        val result = bluetoothConnectionManager.connect(macAddress)
        if (result.isSuccess) {
            val inputStream = bluetoothConnectionManager.inputStream
            val outputStream = bluetoothConnectionManager.outputStream
            if (inputStream != null && outputStream != null) {
                obdDataSource.attach(inputStream, outputStream)
                try {
                    obdDataSource.initialize()
                } catch (e: Exception) {
                    // Init failure is non-fatal — adapter may still respond to PIDs
                    Log.w("ObdRepository", "ELM init failed, continuing: ${e.message}")
                }
            }
            bluetoothConnectionManager.enableAutoReconnect(scope)
        }
        return result
    }

    override fun disconnect() {
        obdDataSource.detach()
        bluetoothConnectionManager.disconnect()
    }

    override fun getPairedAdapters(): List<AdapterInfo> {
        return rfcommConnector.getPairedDevices()
    }
}
