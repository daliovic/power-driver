package com.example.powerdriver.data.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TripEntity::class, TripPointEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PowerDriverDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
}
