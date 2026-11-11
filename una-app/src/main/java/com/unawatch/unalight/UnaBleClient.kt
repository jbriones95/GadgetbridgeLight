package com.unawatch.unalight

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UnaBleClient(private val context: Context) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter = bluetoothManager.adapter

    fun bondedUnaWatches(): List<BluetoothDevice> {
        return adapter.bondedDevices?.filter { device ->
            val name = device.name.orEmpty()
            name.contains("UNA", ignoreCase = true)
        }.orEmpty()
    }

    suspend fun connect(device: BluetoothDevice) = withContext(Dispatchers.IO) {
        // Simplified stub - actual implementation would do BLE GATT operations
    }

    var model: String? = null
    var firmware: String? = null
    var battery: Int? = null

    suspend fun readActivityManifest(): List<String> = withContext(Dispatchers.IO) {
        emptyList()
    }

    fun disconnect() {}
}
