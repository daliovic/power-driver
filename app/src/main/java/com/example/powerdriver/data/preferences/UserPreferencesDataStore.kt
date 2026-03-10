package com.example.powerdriver.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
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
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val DRIVING_MODE = stringPreferencesKey("driving_mode")
        val UPSHIFT_RPM = intPreferencesKey("upshift_rpm")
        val DOWNSHIFT_RPM = intPreferencesKey("downshift_rpm")
        val REDLINE_RPM = intPreferencesKey("redline_rpm")
        val AUDIBLE_ALERT = booleanPreferencesKey("audible_shift_alert")
        val ALERT_VOLUME = floatPreferencesKey("alert_volume")
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val AUTO_RECORD = booleanPreferencesKey("auto_record")
        val GAUGE_SPLIT = floatPreferencesKey("gauge_split")
    }

    val lastAdapterAddress: Flow<String?> = dataStore.data.map { prefs ->
        prefs[LAST_ADAPTER_ADDRESS]
    }

    val pollIntervalMs: Flow<Long> = dataStore.data.map { prefs ->
        prefs[POLL_INTERVAL_MS] ?: 250L
    }

    val demoMode: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[DEMO_MODE] ?: false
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

    suspend fun saveDemoMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[DEMO_MODE] = enabled
        }
    }

    val drivingMode: Flow<String> = dataStore.data.map { prefs ->
        prefs[DRIVING_MODE] ?: "Normal"
    }

    val upshiftRpm: Flow<Int> = dataStore.data.map { prefs ->
        prefs[UPSHIFT_RPM] ?: 3200
    }

    val downshiftRpm: Flow<Int> = dataStore.data.map { prefs ->
        prefs[DOWNSHIFT_RPM] ?: 1500
    }

    val redlineRpm: Flow<Int> = dataStore.data.map { prefs ->
        prefs[REDLINE_RPM] ?: 6500
    }

    val audibleAlert: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[AUDIBLE_ALERT] ?: true
    }

    val alertVolume: Flow<Float> = dataStore.data.map { prefs ->
        prefs[ALERT_VOLUME] ?: 0.75f
    }

    suspend fun saveDrivingMode(mode: String) {
        dataStore.edit { prefs -> prefs[DRIVING_MODE] = mode }
    }

    suspend fun saveUpshiftRpm(rpm: Int) {
        dataStore.edit { prefs -> prefs[UPSHIFT_RPM] = rpm }
    }

    suspend fun saveDownshiftRpm(rpm: Int) {
        dataStore.edit { prefs -> prefs[DOWNSHIFT_RPM] = rpm }
    }

    suspend fun saveRedlineRpm(rpm: Int) {
        dataStore.edit { prefs -> prefs[REDLINE_RPM] = rpm }
    }

    suspend fun saveAudibleAlert(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[AUDIBLE_ALERT] = enabled }
    }

    suspend fun saveAlertVolume(volume: Float) {
        dataStore.edit { prefs -> prefs[ALERT_VOLUME] = volume }
    }

    val activeProfileId: Flow<Long> = dataStore.data.map { prefs ->
        prefs[ACTIVE_PROFILE_ID] ?: -1L
    }

    suspend fun saveActiveProfileId(id: Long) {
        dataStore.edit { prefs -> prefs[ACTIVE_PROFILE_ID] = id }
    }

    val autoRecord: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[AUTO_RECORD] ?: false
    }

    suspend fun saveAutoRecord(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[AUTO_RECORD] = enabled }
    }

    val gaugeSplit: Flow<Float> = dataStore.data.map { prefs ->
        prefs[GAUGE_SPLIT] ?: 0.65f
    }

    suspend fun saveGaugeSplit(ratio: Float) {
        dataStore.edit { prefs -> prefs[GAUGE_SPLIT] = ratio }
    }
}
