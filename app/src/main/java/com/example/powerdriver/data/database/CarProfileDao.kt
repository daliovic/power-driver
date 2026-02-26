package com.example.powerdriver.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CarProfileDao {

    @Query("SELECT * FROM car_profiles ORDER BY id ASC")
    fun getAll(): Flow<List<CarProfileEntity>>

    @Query("SELECT * FROM car_profiles WHERE id = :id")
    suspend fun getById(id: Long): CarProfileEntity?

    @Insert
    suspend fun insert(entity: CarProfileEntity): Long

    @Update
    suspend fun update(entity: CarProfileEntity)

    @Query("DELETE FROM car_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}
