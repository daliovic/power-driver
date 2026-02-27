package com.example.powerdriver.data.trip

import android.util.Log
import com.example.powerdriver.data.location.LocationDataSource
import com.example.powerdriver.data.location.LocationUpdate
import com.example.powerdriver.di.IoDispatcher
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.RecordingState
import com.example.powerdriver.domain.model.SensorReading
import com.example.powerdriver.domain.model.Trip
import com.example.powerdriver.domain.model.TripPoint
import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import com.example.powerdriver.domain.repository.TripRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

    private var recordingJob: Job? = null
    private var timerJob: Job? = null
    private var sensorJob: Job? = null
    private var recordingStartMs: Long = 0L
    private var lastLocation: LocationUpdate? = null
    private var totalDistanceM: Double = 0.0
    private var maxSpeed: Double = 0.0
    private var speedSum: Double = 0.0
    private var speedCount: Int = 0

    // Latest sensor snapshots — updated by collecting OBD flows
    @Volatile private var latestRpm: Float = 0f
    @Volatile private var latestSpeed: Float = 0f
    @Volatile private var latestEngineLoad: Float = 0f
    @Volatile private var latestCoolantTemp: Float = 0f
    @Volatile private var latestThrottlePosition: Float = 0f
    @Volatile private var latestMassAirFlow: Float = 0f
    @Volatile private var latestAbsoluteLoad: Float = 0f
    @Volatile private var latestOilTemp: Float = 0f
    @Volatile private var latestIntakeAirTemp: Float = 0f
    @Volatile private var latestAmbientAirTemp: Float = 0f
    @Volatile private var latestIntakeManifoldPressure: Float = 0f
    @Volatile private var latestBarometricPressure: Float = 0f
    @Volatile private var latestFuelPressure: Float = 0f
    @Volatile private var latestFuelLevel: Float = 0f
    @Volatile private var latestFuelRate: Float = 0f
    @Volatile private var latestTimingAdvance: Float = 0f
    @Volatile private var latestModuleVoltage: Float = 0f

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
                            // Wait for ECU to actually respond before recording.
                            // Collect RPM flow and start only after a valid reading.
                            waitForEcuThenRecord()
                        }
                        connState !is ConnectionState.Connected &&
                            connState !is ConnectionState.Connecting &&
                            connState !is ConnectionState.Initializing &&
                            _recordingState.value is RecordingState.Recording -> {
                            stopRecording()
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
                obdRepository.observeRpm().first { it.isValid }
                // ECU confirmed responding — start if still idle and still connected
                if (_recordingState.value is RecordingState.Idle &&
                    obdRepository.connectionState.value is ConnectionState.Connected
                ) {
                    startRecording(isDemoMode = false)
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
                startSensorCollection()
                startRealRecording(tripId)
            }
        }
    }

    private fun resetTrackingState() {
        lastLocation = null
        totalDistanceM = 0.0
        maxSpeed = 0.0
        speedSum = 0.0
        speedCount = 0
        latestRpm = 0f
        latestSpeed = 0f
        latestEngineLoad = 0f
        latestCoolantTemp = 0f
        latestThrottlePosition = 0f
        latestMassAirFlow = 0f
        latestAbsoluteLoad = 0f
        latestOilTemp = 0f
        latestIntakeAirTemp = 0f
        latestAmbientAirTemp = 0f
        latestIntakeManifoldPressure = 0f
        latestBarometricPressure = 0f
        latestFuelPressure = 0f
        latestFuelLevel = 0f
        latestFuelRate = 0f
        latestTimingAdvance = 0f
        latestModuleVoltage = 0f
    }

    private fun startSensorCollection() {
        sensorJob = scope.launch {
            launch { obdRepository.observeRpm().collect { latestRpm = it.value } }
            launch { obdRepository.observeSpeed().collect { latestSpeed = it.value } }
            launch { obdRepository.observeEngineLoad().collect { latestEngineLoad = it.value } }
            launch { obdRepository.observeCoolantTemp().collect { latestCoolantTemp = it.value } }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.engine.ThrottlePositionCommand(), "11", 500L,
                ).collect { latestThrottlePosition = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.engine.MassAirFlowCommand(), "10", 500L,
                ).collect { latestMassAirFlow = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.engine.AbsoluteLoadCommand(), "43", 500L,
                ).collect { latestAbsoluteLoad = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.temperature.OilTemperatureCommand(), "5C", 2000L,
                ).collect { latestOilTemp = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.temperature.AirIntakeTemperatureCommand(), "0F", 2000L,
                ).collect { latestIntakeAirTemp = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.temperature.AmbientAirTemperatureCommand(), "46", 2000L,
                ).collect { latestAmbientAirTemp = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.pressure.IntakeManifoldPressureCommand(), "0B", 500L,
                ).collect { latestIntakeManifoldPressure = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.pressure.BarometricPressureCommand(), "33", 5000L,
                ).collect { latestBarometricPressure = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.pressure.FuelPressureCommand(), "0A", 2000L,
                ).collect { latestFuelPressure = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.fuel.FuelLevelCommand(), "2F", 5000L,
                ).collect { latestFuelLevel = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.fuel.FuelConsumptionRateCommand(), "5E", 1000L,
                ).collect { latestFuelRate = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.control.TimingAdvanceCommand(), "0E", 1000L,
                ).collect { latestTimingAdvance = it.value }
            }
            launch {
                obdRepository.observeSensor(
                    com.github.eltonvs.obd.command.control.ModuleVoltageCommand(), "42", 5000L,
                ).collect { latestModuleVoltage = it.value }
            }
        }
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

    private fun startRealRecording(tripId: Long) {
        recordingJob = scope.launch {
            try {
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
                    rpm = latestRpm.toInt(),
                    engineLoad = latestEngineLoad.toInt(),
                    coolantTemp = latestCoolantTemp,
                    throttlePosition = latestThrottlePosition,
                    massAirFlow = latestMassAirFlow,
                    absoluteLoad = latestAbsoluteLoad,
                    oilTemp = latestOilTemp,
                    intakeAirTemp = latestIntakeAirTemp,
                    ambientAirTemp = latestAmbientAirTemp,
                    intakeManifoldPressure = latestIntakeManifoldPressure,
                    barometricPressure = latestBarometricPressure,
                    fuelPressure = latestFuelPressure,
                    fuelLevel = latestFuelLevel,
                    fuelRate = latestFuelRate,
                    timingAdvance = latestTimingAdvance,
                    moduleVoltage = latestModuleVoltage,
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
            }
            } catch (e: SecurityException) {
                Log.e("TripRecording", "Location permission not granted", e)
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
        sensorJob?.cancel()
        sensorJob = null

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
