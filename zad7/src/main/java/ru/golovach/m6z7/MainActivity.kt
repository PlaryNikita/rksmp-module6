package ru.golovach.m6z7

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private lateinit var ble: BleHeartRateManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ble = BleHeartRateManager(applicationContext)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { HeartRateScreen(ble) } } }
    }

    override fun onDestroy() { ble.release(); super.onDestroy() }
}

val PERMISSIONS = if (Build.VERSION.SDK_INT >= 31)
    arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.ACCESS_FINE_LOCATION)
else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeartRateScreen(ble: BleHeartRateManager) {
    val devices by ble.devices.collectAsState()
    val scanning by ble.scanning.collectAsState()
    val state by ble.state.collectAsState()
    val name by ble.deviceName.collectAsState()
    val hr by ble.heartRate.collectAsState()
    val info by ble.info.collectAsState()
    var granted by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        granted = res.values.all { it }
        if (granted) ble.startScan()
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Монитор сердечного ритма (BLE)") }) }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).fillMaxSize()) {
            if (!ble.bluetoothAvailable) {
                Text("На устройстве нет Bluetooth LE", color = MaterialTheme.colorScheme.error)
            }
            // блок данных подключённого устройства
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Статус: ${state.title}${name?.let { " • $it" } ?: ""}", style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                        Icon(Icons.Default.Favorite, null, tint = Color(0xFFE53935), modifier = Modifier.size(36.dp))
                        Text("  Heart Rate: ${hr?.let { "$it bpm" } ?: "—"}", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    }
                    if (info.isNotEmpty()) Text(info, style = MaterialTheme.typography.bodySmall)
                    if (state != ConnState.Disconnected) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        OutlinedButton(onClick = ble::refresh, enabled = state == ConnState.Connected) { Text("Обновить данные") }
                        Button(onClick = ble::disconnect) { Text("Отключиться") }
                    }
                }
            }
            Button(
                onClick = { if (granted) ble.startScan() else launcher.launch(PERMISSIONS) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                enabled = ble.bluetoothAvailable
            ) { Text(if (scanning) "Перезапустить сканирование" else "Начать сканирование") }
            if (scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("Найдено устройств: ${devices.size}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(vertical = 6.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(devices, key = { it.address }) { d ->
                    Card(Modifier.fillMaxWidth().clickable { ble.connect(d) }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(d.name, fontWeight = FontWeight.Bold)
                                Text(d.address, style = MaterialTheme.typography.bodySmall)
                            }
                            if (d.hasHeartRate) Text("♥ HR", color = Color(0xFFE53935), fontWeight = FontWeight.Bold)
                            Text("  ${d.rssi} dBm", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
