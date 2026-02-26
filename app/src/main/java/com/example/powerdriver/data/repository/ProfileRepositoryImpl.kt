package com.example.powerdriver.data.repository

import com.example.powerdriver.data.database.CarProfileDao
import com.example.powerdriver.data.database.CarProfileEntity
import com.example.powerdriver.data.preferences.UserPreferencesDataStore
import com.example.powerdriver.domain.model.CarProfile
import com.example.powerdriver.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val carProfileDao: CarProfileDao,
    private val preferencesDataStore: UserPreferencesDataStore,
) : ProfileRepository {

    override val profiles: Flow<List<CarProfile>> =
        combine(carProfileDao.getAll(), preferencesDataStore.activeProfileId) { entities, activeId ->
            entities.map { it.toDomain(isActive = it.id == activeId) }
        }

    override val activeProfile: Flow<CarProfile?> =
        combine(carProfileDao.getAll(), preferencesDataStore.activeProfileId) { entities, activeId ->
            entities.find { it.id == activeId }?.toDomain(isActive = true)
        }

    override suspend fun createProfile(name: String): Long {
        return carProfileDao.insert(CarProfileEntity(name = name))
    }

    override suspend fun updateProfile(profile: CarProfile) {
        carProfileDao.update(CarProfileEntity.fromDomain(profile))
    }

    override suspend fun deleteProfile(id: Long) {
        carProfileDao.deleteById(id)
        val activeId = preferencesDataStore.activeProfileId.first()
        if (activeId == id) {
            val remaining = carProfileDao.getAll().first()
            if (remaining.isNotEmpty()) {
                preferencesDataStore.saveActiveProfileId(remaining.first().id)
            } else {
                preferencesDataStore.saveActiveProfileId(-1L)
            }
        }
    }

    override suspend fun setActiveProfileId(id: Long) {
        preferencesDataStore.saveActiveProfileId(id)
    }

    override suspend fun ensureDefaultProfile() {
        val activeId = preferencesDataStore.activeProfileId.first()
        if (activeId == -1L) {
            val existing = carProfileDao.getAll().first()
            if (existing.isEmpty()) {
                val id = carProfileDao.insert(CarProfileEntity(name = "My Car"))
                preferencesDataStore.saveActiveProfileId(id)
            } else {
                preferencesDataStore.saveActiveProfileId(existing.first().id)
            }
        }
    }
}
