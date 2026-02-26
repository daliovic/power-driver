package com.example.powerdriver.data.repository

import com.example.powerdriver.data.database.TripDao
import com.example.powerdriver.data.database.TripEntity
import com.example.powerdriver.data.database.TripPointEntity
import com.example.powerdriver.domain.model.Trip
import com.example.powerdriver.domain.model.TripPoint
import com.example.powerdriver.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TripRepositoryImpl @Inject constructor(
    private val tripDao: TripDao,
) : TripRepository {

    override fun observeAllTrips(): Flow<List<Trip>> =
        tripDao.getAllTrips().map { entities -> entities.map { it.toDomain() } }

    override fun observeTripPoints(tripId: Long): Flow<List<TripPoint>> =
        tripDao.observeTripPoints(tripId).map { entities -> entities.map { it.toDomain() } }

    override suspend fun startTrip(trip: Trip): Long =
        tripDao.insertTrip(TripEntity.fromDomain(trip))

    override suspend fun endTrip(
        tripId: Long,
        endTimeMs: Long,
        distanceKm: Double,
        avgSpeedKmh: Double,
        maxSpeedKmh: Double,
    ) {
        val entity = tripDao.getTripById(tripId) ?: return
        tripDao.updateTrip(
            entity.copy(
                endTimeMs = endTimeMs,
                distanceKm = distanceKm,
                avgSpeedKmh = avgSpeedKmh,
                maxSpeedKmh = maxSpeedKmh,
            ),
        )
    }

    override suspend fun addTripPoint(point: TripPoint) =
        tripDao.insertTripPoint(TripPointEntity.fromDomain(point))

    override suspend fun addTripPoints(points: List<TripPoint>) =
        tripDao.insertTripPoints(points.map { TripPointEntity.fromDomain(it) })

    override suspend fun getTripById(tripId: Long): Trip? =
        tripDao.getTripById(tripId)?.toDomain()

    override suspend fun getTripPoints(tripId: Long): List<TripPoint> =
        tripDao.getTripPoints(tripId).map { it.toDomain() }

    override suspend fun deleteTrip(tripId: Long) =
        tripDao.deleteTrip(tripId)
}
