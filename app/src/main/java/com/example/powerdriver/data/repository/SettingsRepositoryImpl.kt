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

    override val demoMode: Flow<Boolean> = preferencesDataStore.demoMode

    override val drivingMode: Flow<String> = preferencesDataStore.drivingMode
    override val upshiftRpm: Flow<Int> = preferencesDataStore.upshiftRpm
    override val downshiftRpm: Flow<Int> = preferencesDataStore.downshiftRpm
    override val redlineRpm: Flow<Int> = preferencesDataStore.redlineRpm
    override val audibleAlert: Flow<Boolean> = preferencesDataStore.audibleAlert
    override val alertVolume: Flow<Float> = preferencesDataStore.alertVolume
    override val activeProfileId: Flow<Long> = preferencesDataStore.activeProfileId
    override val autoRecord: Flow<Boolean> = preferencesDataStore.autoRecord
    override val gaugeSplit: Flow<Float> = preferencesDataStore.gaugeSplit

    override suspend fun saveLastAdapter(macAddress: String) {
        preferencesDataStore.saveLastAdapter(macAddress)
    }

    override suspend fun savePollInterval(intervalMs: Long) {
        preferencesDataStore.savePollInterval(intervalMs)
    }

    override suspend fun saveDemoMode(enabled: Boolean) {
        preferencesDataStore.saveDemoMode(enabled)
    }

    override suspend fun saveDrivingMode(mode: String) {
        preferencesDataStore.saveDrivingMode(mode)
    }

    override suspend fun saveUpshiftRpm(rpm: Int) {
        preferencesDataStore.saveUpshiftRpm(rpm)
    }

    override suspend fun saveDownshiftRpm(rpm: Int) {
        preferencesDataStore.saveDownshiftRpm(rpm)
    }

    override suspend fun saveRedlineRpm(rpm: Int) {
        preferencesDataStore.saveRedlineRpm(rpm)
    }

    override suspend fun saveAudibleAlert(enabled: Boolean) {
        preferencesDataStore.saveAudibleAlert(enabled)
    }

    override suspend fun saveAlertVolume(volume: Float) {
        preferencesDataStore.saveAlertVolume(volume)
    }

    override suspend fun saveActiveProfileId(id: Long) {
        preferencesDataStore.saveActiveProfileId(id)
    }

    override suspend fun saveAutoRecord(enabled: Boolean) {
        preferencesDataStore.saveAutoRecord(enabled)
    }

    override suspend fun saveGaugeSplit(ratio: Float) {
        preferencesDataStore.saveGaugeSplit(ratio)
    }
}
