package com.example.powerdriver.domain.usecase

import com.example.powerdriver.domain.repository.ObdRepository
import com.example.powerdriver.domain.repository.SettingsRepository
import javax.inject.Inject

class ConnectToAdapterUseCase @Inject constructor(
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(macAddress: String): Result<Unit> {
        val result = obdRepository.connect(macAddress)
        if (result.isSuccess) {
            settingsRepository.saveLastAdapter(macAddress)
        }
        return result
    }
}
