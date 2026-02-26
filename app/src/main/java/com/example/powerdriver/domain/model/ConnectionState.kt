package com.example.powerdriver.domain.model

sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data object Connecting : ConnectionState()
    data class Connected(val adapterAddress: String) : ConnectionState()
    data class Initializing(val step: String) : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}
