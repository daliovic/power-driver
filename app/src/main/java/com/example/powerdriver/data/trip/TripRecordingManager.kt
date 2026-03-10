package com.example.powerdriver.data.trip

import android.util.Log
import com.example.powerdriver.data.location.LocationDataSource
import com.example.powerdriver.data.location.LocationUpdate
import com.example.powerdriver.di.IoDispatcher
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.RecordingState
import com.example.powerdriver.domain.model.Trip
import com.example.powerdriver.domain.model.TripPoint
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import com.example.powerdriver.domain.repository.TripRepository
import com.github.eltonvs.obd.command.ObdCommand
import com.github.eltonvs.obd.command.control.ModuleVoltageCommand
import com.github.eltonvs.obd.command.control.TimingAdvanceCommand
import com.github.eltonvs.obd.command.engine.AbsoluteLoadCommand
import com.github.eltonvs.obd.command.engine.LoadCommand
import com.github.eltonvs.obd.command.engine.MassAirFlowCommand
import com.github.eltonvs.obd.command.engine.RPMCommand
import com.github.eltonvs.obd.command.engine.SpeedCommand
import com.github.eltonvs.obd.command.engine.ThrottlePositionCommand
import com.github.eltonvs.obd.command.fuel.FuelConsumptionRateCommand
import com.github.eltonvs.obd.command.fuel.FuelLevelCommand
import com.github.eltonvs.obd.command.fuel.FuelTrimCommand
import com.github.eltonvs.obd.command.pressure.BarometricPressureCommand
import com.github.eltonvs.obd.command.pressure.FuelPressureCommand
import com.github.eltonvs.obd.command.pressure.IntakeManifoldPressureCommand
import com.github.eltonvs.obd.command.temperature.AirIntakeTemperatureCommand
import com.github.eltonvs.obd.command.temperature.AmbientAirTemperatureCommand
import com.github.eltonvs.obd.command.temperature.EngineCoolantTemperatureCommand
import com.github.eltonvs.obd.command.temperature.OilTemperatureCommand
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

sealed class RecordingEvent {
    data object AutoRecordStarted : RecordingEvent()
    data object AutoRecordStopped : RecordingEvent()
}

@Singleton
class TripRecordingManager @Inject constructor(
    private val tripRepository: TripRepository,
    private val locationDataSource: LocationDataSource,
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val _recordingState = MutableStateFlow<RecordingState>(RecordingState.Idle)
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _events = MutableSharedFlow<RecordingEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<RecordingEvent> = _events.asSharedFlow()

    private var recordingJob: Job? = null
    private var locationJob: Job? = null
    private var timerJob: Job? = null
    private var recordingStartMs: Long = 0L
    private var lastLocation: LocationUpdate? = null
    private var totalDistanceM: Double = 0.0
    private var maxSpeed: Double = 0.0
    private var speedSum: Double = 0.0
    private var speedCount: Int = 0
    @Volatile private var latestLocationUpdate: LocationUpdate? = null
    private val skippedPids = mutableSetOf<String>()

    init {
        observeAutoRecord()
    }

    private fun observeAutoRecord() {
        scope.launch {
            combine(
                settingsRepository.autoRecord,
                obdRepository.connectionState,
            ) { autoRecord, connState -> autoRecord to connState }
                .distinctUntilChanged()
                .collect { (autoRecord, connState) ->
                    if (!autoRecord) return@collect
                    when {
                        connState is ConnectionState.Connected &&
                            _recordingState.value is RecordingState.Idle -> {
                            waitForEcuThenRecord()
                        }
                        connState !is ConnectionState.Connected &&
                            connState !is ConnectionState.Connecting &&
                            connState !is ConnectionState.Initializing &&
                            _recordingState.value is RecordingState.Recording -> {
                            stopRecording()
                            _events.tryEmit(RecordingEvent.AutoRecordStopped)
                        }
                    }
                }
        }
    }

    private var ecuWaitJob: Job? = null

    private fun waitForEcuThenRecord() {
        ecuWaitJob?.cancel()
        ecuWaitJob = scope.launch {
            try {
                // Block until the RPM flow emits a valid (non-NaN) reading
                try {
                    obdRepository.observeRpm().first { it.isValid }
                } catch (_: NoSuchElementException) {
                    return@launch
                }
                // ECU confirmed responding — start if still idle and still connected
                if (_recordingState.value is RecordingState.Idle &&
                    obdRepository.connectionState.value is ConnectionState.Connected
                ) {
                    startRecording(isDemoMode = false)
                    _events.tryEmit(RecordingEvent.AutoRecordStarted)
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                // Connection dropped before ECU responded — ignore
            }
        }
    }

    fun startRecording(isDemoMode: Boolean) {
        if (_recordingState.value is RecordingState.Recording) return

        resetTrackingState()

        scope.launch {
            val tripId = tripRepository.startTrip(
                Trip(
                    startTimeMs = System.currentTimeMillis(),
                    drivingMode = "Normal",
                ),
            )

            recordingStartMs = System.currentTimeMillis()
            _recordingState.value = RecordingState.Recording(tripId = tripId)

            startTimer(tripId)

            if (isDemoMode) {
                startDemoRecording(tripId)
            } else {
                startLocationCollection()
                startRealRecording(tripId)
            }
        }
    }

    private fun resetTrackingState() {
        lastLocation = null
        latestLocationUpdate = null
        totalDistanceM = 0.0
        maxSpeed = 0.0
        speedSum = 0.0
        speedCount = 0
        skippedPids.clear()
    }

    private fun startTimer(tripId: Long) {
        timerJob = scope.launch {
            while (true) {
                delay(1000L)
                _recordingState.update { current ->
                    if (current is RecordingState.Recording) {
                        current.copy(
                            elapsedMs = System.currentTimeMillis() - recordingStartMs,
                        )
                    } else current
                }
            }
        }
    }

    private fun startLocationCollection() {
        locationJob = scope.launch {
            try {
                locationDataSource.observeLocation(intervalMs = 1000L).collect { loc ->
                    latestLocationUpdate = loc
                }
            } catch (e: SecurityException) {
                Log.e("TripRecording", "Location permission not granted", e)
            }
        }
    }

    private suspend fun readSensor(command: ObdCommand, pid: String): Float {
        if (pid in skippedPids) return 0f
        val v = obdRepository.readSensorOnce(command, pid).value
        if (v.isNaN()) {
            skippedPids.add(pid)
            return 0f
        }
        return v
    }

    private fun startRealRecording(tripId: Long) {
        recordingJob = scope.launch {
            try {
                while (true) {
                    // Read all sensors sequentially — shares OBD bus with dashboard pollers
                    val rpm = readSensor(RPMCommand(), "0C")
                    val speed = readSensor(SpeedCommand(), "0D")
                    val engineLoad = readSensor(LoadCommand(), "04")
                    val coolantTemp = readSensor(EngineCoolantTemperatureCommand(), "05")
                    val throttlePosition = readSensor(ThrottlePositionCommand(), "11")
                    val massAirFlow = readSensor(MassAirFlowCommand(), "10")
                    val absoluteLoad = readSensor(AbsoluteLoadCommand(), "43")
                    val oilTemp = readSensor(OilTemperatureCommand(), "5C")
                    val intakeAirTemp = readSensor(AirIntakeTemperatureCommand(), "0F")
                    val ambientAirTemp = readSensor(AmbientAirTemperatureCommand(), "46")
                    val intakeManifoldPressure = readSensor(IntakeManifoldPressureCommand(), "0B")
                    val barometricPressure = readSensor(BarometricPressureCommand(), "33")
                    val fuelPressure = readSensor(FuelPressureCommand(), "0A")
                    val fuelLevel = readSensor(FuelLevelCommand(), "2F")
                    val fuelRate = readSensor(FuelConsumptionRateCommand(), "5E")
                    val timingAdvance = readSensor(TimingAdvanceCommand(), "0E")
                    val moduleVoltage = readSensor(ModuleVoltageCommand(), "42")
                    val shortTermFuelTrim = readSensor(
                        FuelTrimCommand(FuelTrimCommand.FuelTrimBank.SHORT_TERM_BANK_1), "06",
                    )

                    val loc = latestLocationUpdate
                    val speedKmh = loc?.let { it.speedMps * 3.6f } ?: 0f

                    if (loc != null) {
                        lastLocation?.let { prev ->
                            totalDistanceM += haversineM(
                                prev.latitude, prev.longitude,
                                loc.latitude, loc.longitude,
                            )
                        }
                        lastLocation = loc
                    }

                    maxSpeed = max(maxSpeed, speedKmh.toDouble())
                    speedSum += speedKmh
                    speedCount++

                    val point = TripPoint(
                        tripId = tripId,
                        timestampMs = System.currentTimeMillis(),
                        latitude = loc?.latitude ?: 0.0,
                        longitude = loc?.longitude ?: 0.0,
                        altitudeM = loc?.altitudeM ?: 0.0,
                        speedKmh = speedKmh,
                        rpm = rpm.toInt(),
                        engineLoad = engineLoad.toInt(),
                        coolantTemp = coolantTemp,
                        throttlePosition = throttlePosition,
                        massAirFlow = massAirFlow,
                        absoluteLoad = absoluteLoad,
                        oilTemp = oilTemp,
                        intakeAirTemp = intakeAirTemp,
                        ambientAirTemp = ambientAirTemp,
                        intakeManifoldPressure = intakeManifoldPressure,
                        barometricPressure = barometricPressure,
                        fuelPressure = fuelPressure,
                        fuelLevel = fuelLevel,
                        fuelRate = fuelRate,
                        timingAdvance = timingAdvance,
                        moduleVoltage = moduleVoltage,
                        shortTermFuelTrim = shortTermFuelTrim,
                    )
                    tripRepository.addTripPoint(point)

                    _recordingState.update { current ->
                        if (current is RecordingState.Recording) {
                            current.copy(
                                distanceKm = totalDistanceM / 1000.0,
                                currentSpeedKmh = speedKmh,
                                avgSpeedKmh = if (speedCount > 0) speedSum / speedCount else 0.0,
                                maxSpeedKmh = maxSpeed,
                                pointCount = current.pointCount + 1,
                            )
                        } else current
                    }

                    delay(500L)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TripRecording", "Real recording failed", e)
            }
        }
    }

    private fun startDemoRecording(tripId: Long) {
        recordingJob = scope.launch {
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
                val throttle = (30 + 15 * speedWave).toFloat()
                val maf = (10 + 5 * speedWave).toFloat()
                val absLoad = (50 + 25 * speedWave).toFloat()
                val oilT = (90 + 5 * sin(2 * Math.PI * elapsed / 60.0)).toFloat()
                val intakeT = (35 + 5 * speedWave).toFloat()
                val ambientT = 22f
                val manifold = (35 + 15 * speedWave).toFloat()
                val baro = 101f
                val fuelP = (350 + 50 * speedWave).toFloat()
                val fuelLvl = (75 - elapsed * 0.01).toFloat().coerceAtLeast(0f)
                val fuelR = (6 + 3 * speedWave).toFloat()
                val timing = (14 + 4 * speedWave).toFloat()
                val voltage = 13.8f

                val headingRad = elapsed * 0.05
                val stepM = speedKmh / 3.6f * 1.0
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
                    coolantTemp = oilT,
                    throttlePosition = throttle,
                    massAirFlow = maf,
                    absoluteLoad = absLoad,
                    oilTemp = oilT,
                    intakeAirTemp = intakeT,
                    ambientAirTemp = ambientT,
                    intakeManifoldPressure = manifold,
                    barometricPressure = baro,
                    fuelPressure = fuelP,
                    fuelLevel = fuelLvl,
                    fuelRate = fuelR,
                    timingAdvance = timing,
                    moduleVoltage = voltage,
                )
                tripRepository.addTripPoint(point)

                _recordingState.update { current ->
                    if (current is RecordingState.Recording) {
                        current.copy(
                            distanceKm = totalDistanceM / 1000.0,
                            currentSpeedKmh = speedKmh,
                            avgSpeedKmh = if (speedCount > 0) speedSum / speedCount else 0.0,
                            maxSpeedKmh = maxSpeed,
                            pointCount = pointIdx,
                        )
                    } else current
                }
            }
        }
    }

    fun stopRecording() {
        ecuWaitJob?.cancel()
        ecuWaitJob = null
        recordingJob?.cancel()
        recordingJob = null
        timerJob?.cancel()
        timerJob = null
        locationJob?.cancel()
        locationJob = null

        val current = _recordingState.value
        if (current !is RecordingState.Recording) return

        val tripId = current.tripId
        val endTime = System.currentTimeMillis()
        val distanceKm = current.distanceKm
        val avgSpeedKmh = current.avgSpeedKmh
        val maxSpeedKmh = current.maxSpeedKmh

        _recordingState.value = RecordingState.Idle

        scope.launch {
            tripRepository.endTrip(
                tripId = tripId,
                endTimeMs = endTime,
                distanceKm = distanceKm,
                avgSpeedKmh = avgSpeedKmh,
                maxSpeedKmh = maxSpeedKmh,
            )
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
