package com.example.powerdriver.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TripEntity::class, TripPointEntity::class, CarProfileEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class PowerDriverDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun carProfileDao(): CarProfileDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS car_profiles (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        upshiftRpm INTEGER NOT NULL DEFAULT 3200,
                        downshiftRpm INTEGER NOT NULL DEFAULT 1500,
                        redlineRpm INTEGER NOT NULL DEFAULT 6500
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
