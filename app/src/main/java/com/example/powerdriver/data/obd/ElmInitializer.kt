package com.example.powerdriver.data.obd

import com.github.eltonvs.obd.command.ObdCommand
import com.github.eltonvs.obd.command.Switcher
import com.github.eltonvs.obd.command.at.ResetAdapterCommand
import com.github.eltonvs.obd.command.at.SetEchoCommand
import com.github.eltonvs.obd.connection.ObdDeviceConnection
import javax.inject.Inject

class ElmInitializer @Inject constructor() {

    private val initCommands: List<Pair<String, ObdCommand>> = listOf(
        "ATZ" to ResetAdapterCommand(),
        "ATE0" to SetEchoCommand(Switcher.OFF),
    )

    suspend fun initialize(connection: ObdDeviceConnection) {
        for ((step, command) in initCommands) {
            connection.run(command, delayTime = 500L)
        }
    }
}
