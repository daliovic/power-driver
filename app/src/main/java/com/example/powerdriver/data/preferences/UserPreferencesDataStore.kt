package com.example.powerdriver.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private companion object {
        val LAST_ADAPTER_ADDRESS = stringPreferencesKey("last_adapter_address")
        val POLL_INTERVAL_MS = longPreferencesKey("poll_interval_ms")
    }

    val lastAdapterAddress: Flow<String?> = dataStore.data.map { prefs ->
        prefs[LAST_ADAPTER_ADDRESS]
    }

    val pollIntervalMs: Flow<Long> = dataStore.data.map { prefs ->
        prefs[POLL_INTERVAL_MS] ?: 250L
    }

    suspend fun saveLastAdapter(macAddress: String) {
        dataStore.edit { prefs ->
            prefs[LAST_ADAPTER_ADDRESS] = macAddress
        }
    }

    suspend fun savePollInterval(intervalMs: Long) {
        dataStore.edit { prefs ->
            prefs[POLL_INTERVAL_MS] = intervalMs
        }
    }
}
