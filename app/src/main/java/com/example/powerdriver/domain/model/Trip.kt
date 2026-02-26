package com.example.powerdriver.domain.model

data class Trip(
    val id: Long = 0,
    val startTimeMs: Long,
    val endTimeMs: Long? = null,
    val distanceKm: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val drivingMode: String = DrivingMode.Normal.label,
) {
    val isActive: Boolean get() = endTimeMs == null

    val durationMs: Long get() = (endTimeMs ?: System.currentTimeMillis()) - startTimeMs
}
