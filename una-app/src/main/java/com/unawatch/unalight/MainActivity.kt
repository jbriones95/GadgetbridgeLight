package com.unawatch.unalight

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var client: UnaBleClient
    private var watches by mutableStateOf(emptyList<android.bluetooth.BluetoothDevice>())
    private var selected by mutableStateOf<android.bluetooth.BluetoothDevice?>(null)
    private var state by mutableStateOf("Pair your UNA Watch in LightOS Bluetooth settings first.")
    private var activities by mutableStateOf(emptyList<String>())
    private var model by mutableStateOf<String?>(null)
    private var firmware by mutableStateOf<String?>(null)
    private var battery by mutableStateOf<Int?>(null)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshWatches() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        client = UnaBleClient(this)
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            permissionLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT))
        } else {
            refreshWatches()
        }
        setContent {
            MaterialTheme {
                UnaScreen()
            }
        }
    }

    private fun refreshWatches() {
        watches = client.bondedUnaWatches()
        if (watches.isEmpty()) {
            state = "No bonded UNA Watch found. Pair it in LightOS Bluetooth settings, then return here."
        } else {
            state = "Select your bonded UNA Watch."
        }
    }

    private fun connect(device: android.bluetooth.BluetoothDevice) {
        selected = device
        state = "Connecting to ${device.name ?: "UNA Watch"}…"
        lifecycleScope.launch {
            try {
                client.connect(device)
                model = client.model
                firmware = client.firmware
                battery = client.battery
                activities = client.readActivityManifest()
                state = "Connected. ${activities.size} recorded activities found."
            } catch (error: Exception) {
                state = error.message ?: "Could not connect to the UNA Watch."
            }
        }
    }

    @Composable
    private fun UnaScreen() {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                Text("UNA LIGHT", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Your UNA Watch, without the cloud.", color = Color.LightGray, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(28.dp))
                Text(state, color = Color.LightGray)
                Spacer(Modifier.height(16.dp))
                if (watches.isEmpty()) {
                    Button(onClick = ::refreshWatches) { Text("CHECK BONDED WATCHES") }
                } else {
                    watches.forEach { device ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { connect(device) }.padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(device.name ?: "UNA Watch", fontWeight = FontWeight.Bold)
                                Text(device.address, color = Color.Gray)
                            }
                            Text(if (selected == device) "CONNECTED" else "SELECT", color = Color.White)
                        }
                    }
                }
                if (selected != null) {
                    Spacer(Modifier.height(18.dp))
                    Text("WATCH", color = Color.Gray, fontWeight = FontWeight.Bold)
                    Text(model ?: "UNA Watch")
                    Text("Firmware ${firmware ?: "—"}  ·  Battery ${battery?.let { "$it%" } ?: "—"}", color = Color.LightGray)
                    Spacer(Modifier.height(18.dp))
                    Text("ACTIVITIES", color = Color.Gray, fontWeight = FontWeight.Bold)
                    LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        items(activities) { path -> Text(path.substringAfterLast('/'), modifier = Modifier.padding(vertical = 8.dp)) }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::client.isInitialized) {
            client.disconnect()
        }
    }
}
