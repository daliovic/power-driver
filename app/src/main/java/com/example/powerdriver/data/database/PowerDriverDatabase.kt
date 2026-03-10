package com.example.powerdriver.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TripEntity::class, TripPointEntity::class, CarProfileEntity::class],
    version = 4,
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = listOf(
                    "throttlePosition" to "REAL NOT NULL DEFAULT 0",
                    "massAirFlow" to "REAL NOT NULL DEFAULT 0",
                    "absoluteLoad" to "REAL NOT NULL DEFAULT 0",
                    "oilTemp" to "REAL NOT NULL DEFAULT 0",
                    "intakeAirTemp" to "REAL NOT NULL DEFAULT 0",
                    "ambientAirTemp" to "REAL NOT NULL DEFAULT 0",
                    "intakeManifoldPressure" to "REAL NOT NULL DEFAULT 0",
                    "barometricPressure" to "REAL NOT NULL DEFAULT 0",
                    "fuelPressure" to "REAL NOT NULL DEFAULT 0",
                    "fuelLevel" to "REAL NOT NULL DEFAULT 0",
                    "fuelRate" to "REAL NOT NULL DEFAULT 0",
                    "timingAdvance" to "REAL NOT NULL DEFAULT 0",
                    "moduleVoltage" to "REAL NOT NULL DEFAULT 0",
                )
                for ((name, type) in columns) {
                    db.execSQL("ALTER TABLE trip_points ADD COLUMN $name $type")
                }
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trip_points ADD COLUMN shortTermFuelTrim REAL NOT NULL DEFAULT 0")
            }
        }
    }
}
