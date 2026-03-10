package com.example.powerdriver.domain.repository

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val lastAdapterAddress: Flow<String?>
    val pollIntervalMs: Flow<Long>
    val demoMode: Flow<Boolean>
    val drivingMode: Flow<String>
    val upshiftRpm: Flow<Int>
    val downshiftRpm: Flow<Int>
    val redlineRpm: Flow<Int>
    val audibleAlert: Flow<Boolean>
    val alertVolume: Flow<Float>
    val activeProfileId: Flow<Long>
    val autoRecord: Flow<Boolean>
    val gaugeSplit: Flow<Float>
    suspend fun saveLastAdapter(macAddress: String)
    suspend fun savePollInterval(intervalMs: Long)
    suspend fun saveDemoMode(enabled: Boolean)
    suspend fun saveDrivingMode(mode: String)
    suspend fun saveUpshiftRpm(rpm: Int)
    suspend fun saveDownshiftRpm(rpm: Int)
    suspend fun saveRedlineRpm(rpm: Int)
    suspend fun saveAudibleAlert(enabled: Boolean)
    suspend fun saveAlertVolume(volume: Float)
    suspend fun saveActiveProfileId(id: Long)
    suspend fun saveAutoRecord(enabled: Boolean)
    suspend fun saveGaugeSplit(ratio: Float)
}
