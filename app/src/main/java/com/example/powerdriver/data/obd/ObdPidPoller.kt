package com.example.powerdriver.data.obd

import com.example.powerdriver.domain.model.SensorReading
import com.github.eltonvs.obd.command.ObdCommand
import com.github.eltonvs.obd.command.engine.RPMCommand
import com.github.eltonvs.obd.command.engine.SpeedCommand
import com.github.eltonvs.obd.command.temperature.EngineCoolantTemperatureCommand
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ObdPidPoller @Inject constructor(
    private val obdDataSource: ObdDataSource,
) {

    fun pollRpm(intervalMs: Long = 250L): Flow<SensorReading> =
        pollSensor(RPMCommand(), "0C", intervalMs)

    fun pollSpeed(intervalMs: Long = 250L): Flow<SensorReading> =
        pollSensor(SpeedCommand(), "0D", intervalMs)

    fun pollCoolantTemp(intervalMs: Long = 1000L): Flow<SensorReading> =
        pollSensor(EngineCoolantTemperatureCommand(), "05", intervalMs)

    private fun pollSensor(
        command: ObdCommand,
        pid: String,
        intervalMs: Long,
    ): Flow<SensorReading> = flow {
        while (currentCoroutineContext().isActive) {
            val reading = try {
                if (!obdDataSource.isAttached) {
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
            } catch (e: Exception) {
                SensorReading(pid = pid, value = Float.NaN, unit = "", timestamp = System.currentTimeMillis())
            }
            emit(reading)
            delay(intervalMs)
        }
    }
}
