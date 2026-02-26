package com.example.powerdriver.domain.model

data class TripPoint(
    val id: Long = 0,
    val tripId: Long,
    val timestampMs: Long,
    val latitude: Double,
    val longitude: Double,
    val altitudeM: Double = 0.0,
    val speedKmh: Float = 0f,
    val rpm: Int = 0,
    val engineLoad: Int = 0,
    val coolantTemp: Float = 0f,
)
