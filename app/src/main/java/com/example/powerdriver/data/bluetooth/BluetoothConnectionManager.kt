package com.example.powerdriver.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothSocket
import com.example.powerdriver.di.IoDispatcher
import com.example.powerdriver.domain.model.ConnectionState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BluetoothConnectionManager @Inject constructor(
    private val rfcommConnector: RfcommConnector,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private var socket: BluetoothSocket? = null
    private var reconnectJob: Job? = null
    private var lastAddress: String? = null

    val inputStream: InputStream? get() = socket?.inputStream
    val outputStream: OutputStream? get() = socket?.outputStream

    @SuppressLint("MissingPermission")
    suspend fun connect(macAddress: String): Result<Unit> = withContext(ioDispatcher) {
        _connectionState.value = ConnectionState.Connecting
        lastAddress = macAddress
        runCatching {
            socket?.close()
            val newSocket = rfcommConnector.createSocket(macAddress)
            newSocket.connect()
            socket = newSocket
            _connectionState.value = ConnectionState.Connected(macAddress)
        }.onFailure { e ->
            _connectionState.value = ConnectionState.Error(e.message ?: "Connection failed")
            socket?.runCatching { close() }
            socket = null
        }
    }

    fun disconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        socket?.runCatching { close() }
        socket = null
        _connectionState.value = ConnectionState.Disconnected
    }

    fun reportConnectionLost(reason: String) {
        socket?.runCatching { close() }
        socket = null
        _connectionState.value = ConnectionState.Error(reason)
    }

    fun enableAutoReconnect(scope: CoroutineScope) {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            connectionState.collect { state ->
                if (state is ConnectionState.Error) {
                    val addr = lastAddress ?: return@collect
                    delay(3000)
                    connect(addr)
                }
            }
        }
    }
}
