package com.example.powerdriver.domain.repository

import com.example.powerdriver.domain.model.CarProfile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    val profiles: Flow<List<CarProfile>>
    val activeProfile: Flow<CarProfile?>
    suspend fun createProfile(name: String): Long
    suspend fun updateProfile(profile: CarProfile)
    suspend fun deleteProfile(id: Long)
    suspend fun setActiveProfileId(id: Long)
    suspend fun ensureDefaultProfile()
}
