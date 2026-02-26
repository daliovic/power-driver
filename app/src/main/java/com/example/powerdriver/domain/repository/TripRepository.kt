package com.example.powerdriver.domain.repository

import com.example.powerdriver.domain.model.Trip
import com.example.powerdriver.domain.model.TripPoint
import kotlinx.coroutines.flow.Flow

interface TripRepository {
    fun observeAllTrips(): Flow<List<Trip>>
    fun observeTripPoints(tripId: Long): Flow<List<TripPoint>>
    suspend fun startTrip(trip: Trip): Long
    suspend fun endTrip(tripId: Long, endTimeMs: Long, distanceKm: Double, avgSpeedKmh: Double, maxSpeedKmh: Double)
    suspend fun addTripPoint(point: TripPoint)
    suspend fun addTripPoints(points: List<TripPoint>)
    suspend fun getTripById(tripId: Long): Trip?
    suspend fun getTripPoints(tripId: Long): List<TripPoint>
    suspend fun deleteTrip(tripId: Long)
}
