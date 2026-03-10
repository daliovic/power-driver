package com.example.powerdriver.data.obd

import android.util.Log
import com.example.powerdriver.data.bluetooth.BluetoothConnectionManager
import com.example.powerdriver.di.IoDispatcher
import com.example.powerdriver.domain.model.SensorReading
import com.github.eltonvs.obd.command.ObdCommand
import com.github.eltonvs.obd.command.engine.LoadCommand
import com.github.eltonvs.obd.command.engine.RPMCommand
import com.github.eltonvs.obd.command.engine.SpeedCommand
import com.github.eltonvs.obd.command.temperature.EngineCoolantTemperatureCommand
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "ObdPidPoller"

@Singleton
class ObdPidPoller @Inject constructor(
    private val obdDataSource: ObdDataSource,
    private val bluetoothConnectionManager: BluetoothConnectionManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    fun pollRpm(intervalMs: Long = 250L): Flow<SensorReading> =
        poll(RPMCommand(), "0C", intervalMs)

    fun pollSpeed(intervalMs: Long = 250L): Flow<SensorReading> =
        poll(SpeedCommand(), "0D", intervalMs)

    fun pollCoolantTemp(intervalMs: Long = 2000L): Flow<SensorReading> =
        poll(EngineCoolantTemperatureCommand(), "05", intervalMs)

    fun pollEngineLoad(intervalMs: Long = 500L): Flow<SensorReading> =
        poll(LoadCommand(), "04", intervalMs)

    fun poll(
        command: ObdCommand,
        pid: String,
        intervalMs: Long,
    ): Flow<SensorReading> = flow {
        while (currentCoroutineContext().isActive) {
            val reading = try {
                if (!obdDataSource.isReady) {
                    SensorReading(pid = pid, value = Float.NaN, unit = "", timestamp = System.currentTimeMillis())
                } else {
                    val response = obdDataSource.runCommand(command)
                    Log.d(TAG, "PID $pid raw='${response.rawResponse}' value='${response.value}' unit='${response.unit}'")
                    SensorReading(
                        pid = pid,
                        value = response.value.toFloatOrNull() ?: Float.NaN,
                        unit = response.unit,
                        timestamp = System.currentTimeMillis(),
                    )
                }
            } catch (e: IOException) {
                Log.e(TAG, "PID $pid IO error — connection lost: ${e.message}")
                obdDataSource.detach()
                bluetoothConnectionManager.reportConnectionLost(e.message ?: "Connection lost")
                break
            } catch (e: Exception) {
                Log.e(TAG, "PID $pid error: ${e.javaClass.simpleName}: ${e.message}")
                SensorReading(pid = pid, value = Float.NaN, unit = "", timestamp = System.currentTimeMillis())
            }
            emit(reading)
            delay(intervalMs)
        }
    }.flowOn(ioDispatcher)
}
