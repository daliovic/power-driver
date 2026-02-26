package com.example.powerdriver.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.powerdriver.domain.model.CarProfile

@Entity(tableName = "car_profiles")
data class CarProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val upshiftRpm: Int = 3200,
    val downshiftRpm: Int = 1500,
    val redlineRpm: Int = 6500,
) {
    fun toDomain(isActive: Boolean = false) = CarProfile(
        id = id,
        name = name,
        upshiftRpm = upshiftRpm,
        downshiftRpm = downshiftRpm,
        redlineRpm = redlineRpm,
        isActive = isActive,
    )

    companion object {
        fun fromDomain(profile: CarProfile) = CarProfileEntity(
            id = profile.id,
            name = profile.name,
            upshiftRpm = profile.upshiftRpm,
            downshiftRpm = profile.downshiftRpm,
            redlineRpm = profile.redlineRpm,
        )
    }
}
