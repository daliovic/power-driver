package com.example.powerdriver.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import com.example.powerdriver.domain.model.AdapterInfo
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

@Singleton
class RfcommConnector @Inject constructor(
    private val bluetoothAdapter: BluetoothAdapter,
) {

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<AdapterInfo> {
        return bluetoothAdapter.bondedDevices
            ?.map { AdapterInfo(name = it.name ?: "Unknown", macAddress = it.address) }
            ?: emptyList()
    }

    @SuppressLint("MissingPermission")
    fun createSocket(macAddress: String): BluetoothSocket {
        val device = bluetoothAdapter.getRemoteDevice(macAddress)
        return device.createRfcommSocketToServiceRecord(SPP_UUID)
    }
}
