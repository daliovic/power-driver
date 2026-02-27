package com.example.powerdriver.domain.model

sealed class RecordingState {
    data object Idle : RecordingState()
    data class Recording(
        val tripId: Long,
        val elapsedMs: Long = 0,
        val distanceKm: Double = 0.0,
        val currentSpeedKmh: Float = 0f,
        val avgSpeedKmh: Double = 0.0,
        val maxSpeedKmh: Double = 0.0,
        val pointCount: Int = 0,
    ) : RecordingState()
}
