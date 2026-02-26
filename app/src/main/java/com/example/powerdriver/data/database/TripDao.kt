package com.example.powerdriver.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {

    @Insert
    suspend fun insertTrip(trip: TripEntity): Long

    @Update
    suspend fun updateTrip(trip: TripEntity)

    @Insert
    suspend fun insertTripPoint(point: TripPointEntity)

    @Insert
    suspend fun insertTripPoints(points: List<TripPointEntity>)

    @Query("SELECT * FROM trips ORDER BY startTimeMs DESC")
    fun getAllTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE id = :tripId")
    suspend fun getTripById(tripId: Long): TripEntity?

    @Query("SELECT * FROM trip_points WHERE tripId = :tripId ORDER BY timestampMs ASC")
    suspend fun getTripPoints(tripId: Long): List<TripPointEntity>

    @Query("SELECT * FROM trip_points WHERE tripId = :tripId ORDER BY timestampMs ASC")
    fun observeTripPoints(tripId: Long): Flow<List<TripPointEntity>>

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTrip(tripId: Long)

    @Query("SELECT COUNT(*) FROM trip_points WHERE tripId = :tripId")
    suspend fun getTripPointCount(tripId: Long): Int
}
