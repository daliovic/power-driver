package com.example.powerdriver.data.obd

import com.github.eltonvs.obd.command.ObdCommand
import com.github.eltonvs.obd.command.ObdResponse
import com.github.eltonvs.obd.connection.ObdDeviceConnection
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ObdDataSource @Inject constructor(
    private val elmInitializer: ElmInitializer,
) {

    private var connection: ObdDeviceConnection? = null
    private val commandMutex = Mutex()

    @Volatile
    var isReady: Boolean = false
        private set

    fun attach(inputStream: InputStream, outputStream: OutputStream) {
        connection = ObdDeviceConnection(inputStream, outputStream)
        isReady = false
    }

    fun detach() {
        isReady = false
        connection = null
    }

    suspend fun initialize() {
        commandMutex.withLock {
            val conn = connection ?: throw IllegalStateException("Not attached to any stream")
            elmInitializer.initialize(conn)
            isReady = true
        }
    }

    suspend fun runCommand(command: ObdCommand): ObdResponse {
        return commandMutex.withLock {
            val conn = connection ?: throw IllegalStateException("Not attached to any stream")
            conn.run(command)
        }
    }
}
