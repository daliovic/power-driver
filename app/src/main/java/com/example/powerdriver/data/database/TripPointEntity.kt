package com.example.powerdriver.data.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.powerdriver.domain.model.TripPoint

@Entity(
    tableName = "trip_points",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("tripId")],
)
data class TripPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val timestampMs: Long,
    val latitude: Double,
    val longitude: Double,
    val altitudeM: Double = 0.0,
    val speedKmh: Float = 0f,
    val rpm: Int = 0,
    val engineLoad: Int = 0,
    val coolantTemp: Float = 0f,
    val throttlePosition: Float = 0f,
    val massAirFlow: Float = 0f,
    val absoluteLoad: Float = 0f,
    val oilTemp: Float = 0f,
    val intakeAirTemp: Float = 0f,
    val ambientAirTemp: Float = 0f,
    val intakeManifoldPressure: Float = 0f,
    val barometricPressure: Float = 0f,
    val fuelPressure: Float = 0f,
    val fuelLevel: Float = 0f,
    val fuelRate: Float = 0f,
    val timingAdvance: Float = 0f,
    val moduleVoltage: Float = 0f,
    val shortTermFuelTrim: Float = 0f,
) {
    fun toDomain() = TripPoint(
        id = id,
        tripId = tripId,
        timestampMs = timestampMs,
        latitude = latitude,
        longitude = longitude,
        altitudeM = altitudeM,
        speedKmh = speedKmh,
        rpm = rpm,
        engineLoad = engineLoad,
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

    companion object {
        fun fromDomain(point: TripPoint) = TripPointEntity(
            id = point.id,
            tripId = point.tripId,
            timestampMs = point.timestampMs,
            latitude = point.latitude,
            longitude = point.longitude,
            altitudeM = point.altitudeM,
            speedKmh = point.speedKmh,
            rpm = point.rpm,
            engineLoad = point.engineLoad,
            coolantTemp = point.coolantTemp,
            throttlePosition = point.throttlePosition,
            massAirFlow = point.massAirFlow,
            absoluteLoad = point.absoluteLoad,
            oilTemp = point.oilTemp,
            intakeAirTemp = point.intakeAirTemp,
            ambientAirTemp = point.ambientAirTemp,
            intakeManifoldPressure = point.intakeManifoldPressure,
            barometricPressure = point.barometricPressure,
            fuelPressure = point.fuelPressure,
            fuelLevel = point.fuelLevel,
            fuelRate = point.fuelRate,
            timingAdvance = point.timingAdvance,
            moduleVoltage = point.moduleVoltage,
            shortTermFuelTrim = point.shortTermFuelTrim,
        )
    }
}
