package com.example.powerdriver.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.powerdriver.domain.model.Trip

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTimeMs: Long,
    val endTimeMs: Long? = null,
    val distanceKm: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val drivingMode: String = "Normal",
) {
    fun toDomain() = Trip(
        id = id,
        startTimeMs = startTimeMs,
        endTimeMs = endTimeMs,
        distanceKm = distanceKm,
        avgSpeedKmh = avgSpeedKmh,
        maxSpeedKmh = maxSpeedKmh,
        drivingMode = drivingMode,
    )

    companion object {
        fun fromDomain(trip: Trip) = TripEntity(
            id = trip.id,
            startTimeMs = trip.startTimeMs,
            endTimeMs = trip.endTimeMs,
            distanceKm = trip.distanceKm,
            avgSpeedKmh = trip.avgSpeedKmh,
            maxSpeedKmh = trip.maxSpeedKmh,
            drivingMode = trip.drivingMode,
        )
    }
}
