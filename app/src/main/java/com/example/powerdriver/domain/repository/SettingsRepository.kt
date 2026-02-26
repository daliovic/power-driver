package com.example.powerdriver.domain.repository

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val lastAdapterAddress: Flow<String?>
    val pollIntervalMs: Flow<Long>
    suspend fun saveLastAdapter(macAddress: String)
    suspend fun savePollInterval(intervalMs: Long)
}
