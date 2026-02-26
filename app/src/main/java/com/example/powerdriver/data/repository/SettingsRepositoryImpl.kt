package com.example.powerdriver.data.repository

import com.example.powerdriver.data.preferences.UserPreferencesDataStore
import com.example.powerdriver.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val preferencesDataStore: UserPreferencesDataStore,
) : SettingsRepository {

    override val lastAdapterAddress: Flow<String?> = preferencesDataStore.lastAdapterAddress

    override val pollIntervalMs: Flow<Long> = preferencesDataStore.pollIntervalMs

    override suspend fun saveLastAdapter(macAddress: String) {
        preferencesDataStore.saveLastAdapter(macAddress)
    }

    override suspend fun savePollInterval(intervalMs: Long) {
        preferencesDataStore.savePollInterval(intervalMs)
    }
}
