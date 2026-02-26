package com.example.powerdriver.data.obd

import android.util.Log
import com.github.eltonvs.obd.command.ObdCommand
import com.github.eltonvs.obd.command.ObdProtocols
import com.github.eltonvs.obd.command.Switcher
import com.github.eltonvs.obd.command.at.SelectProtocolCommand
import com.github.eltonvs.obd.command.at.SetEchoCommand
import com.github.eltonvs.obd.command.at.SetHeadersCommand
import com.github.eltonvs.obd.command.at.SetLineFeedCommand
import com.github.eltonvs.obd.command.at.SetSpacesCommand
import com.github.eltonvs.obd.connection.ObdDeviceConnection
import javax.inject.Inject

private const val TAG = "ElmInitializer"

class ElmInitializer @Inject constructor() {

    suspend fun initialize(connection: ObdDeviceConnection) {
        // Skip ATZ — adapter is freshly connected, reset is redundant
        // and causes "Broken pipe" on many ELM327 clones.

        // ATE0 — disable echo
        runAt(connection, "ATE0", SetEchoCommand(Switcher.OFF))

        // ATL0 — disable line feeds
        runAt(connection, "ATL0", SetLineFeedCommand(Switcher.OFF))

        // ATS0 — disable spaces in responses
        runAt(connection, "ATS0", SetSpacesCommand(Switcher.OFF))

        // ATH0 — disable headers
        runAt(connection, "ATH0", SetHeadersCommand(Switcher.OFF))

        // ATSP0 — auto-detect OBD protocol
        runAt(connection, "ATSP0", SelectProtocolCommand(ObdProtocols.AUTO), delayMs = 500L)
    }

    private suspend fun runAt(
        connection: ObdDeviceConnection,
        label: String,
        command: ObdCommand,
        delayMs: Long = 200L,
    ) {
        try {
            val response = connection.run(command, delayTime = delayMs)
            Log.d(TAG, "$label OK (raw=${response.rawResponse})")
        } catch (e: Exception) {
            Log.w(TAG, "$label failed: ${e.message}")
        }
    }
}
