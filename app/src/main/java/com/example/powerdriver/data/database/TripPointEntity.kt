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
        )
    }
}
