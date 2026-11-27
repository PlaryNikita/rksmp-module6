package ru.golovach.m6z7

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class BleDevice(val name: String, val address: String, val rssi: Int, val hasHeartRate: Boolean, val device: BluetoothDevice)

enum class ConnState(val title: String) { Disconnected("Disconnected"), Connecting("Connecting"), Connected("Connected") }

// Стандартные UUID Bluetooth SIG
val HEART_RATE_SERVICE: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
val HEART_RATE_MEASUREMENT: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
val CCC_DESCRIPTOR: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

/** Разбор характеристики Heart Rate Measurement (0x2A37):
 *  байт 0 — флаги; бит 0 = 0 -> пульс uint8 в байте 1, бит 0 = 1 -> пульс uint16 (little-endian) в байтах 1–2 */
fun parseHeartRate(value: ByteArray): Int? {
    if (value.size < 2) return null
    val flags = value[0].toInt()
    return if (flags and 0x01 == 0) value[1].toInt() and 0xFF
    else if (value.size >= 3) (value[1].toInt() and 0xFF) or ((value[2].toInt() and 0xFF) shl 8)
    else null
}

@SuppressLint("MissingPermission")   // разрешения запрашиваются в MainActivity до вызова методов
class BleHeartRateManager(private val ctx: Context) {
    private val adapter: BluetoothAdapter? = ctx.getSystemService(BluetoothManager::class.java)?.adapter
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var gatt: BluetoothGatt? = null
    private var pollJob: Job? = null

    private val _devices = MutableStateFlow<List<BleDevice>>(emptyList())
    val devices: StateFlow<List<BleDevice>> = _devices.asStateFlow()
    private val _scanning = MutableStateFlow(false)
    val scanning = _scanning.asStateFlow()
    private val _state = MutableStateFlow(ConnState.Disconnected)
    val state = _state.asStateFlow()
    private val _deviceName = MutableStateFlow<String?>(null)
    val deviceName = _deviceName.asStateFlow()
    private val _heartRate = MutableStateFlow<Int?>(null)
    val heartRate = _heartRate.asStateFlow()
    private val _info = MutableStateFlow("")
    val info = _info.asStateFlow()

    val bluetoothAvailable get() = adapter != null
    val bluetoothEnabled get() = adapter?.isEnabled == true

    // ---------- сканирование ----------
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val d = result.device
            val hr = result.scanRecord?.serviceUuids?.any { it.uuid == HEART_RATE_SERVICE } == true
            val item = BleDevice(result.scanRecord?.deviceName ?: d.name ?: "Без имени", d.address, result.rssi, hr, d)
            // список обновляется в реальном времени (обновляем RSSI, если устройство уже есть)
            _devices.value = (_devices.value.filterNot { it.address == d.address } + item)
                .sortedWith(compareByDescending<BleDevice> { it.hasHeartRate }.thenByDescending { it.rssi })
        }
        override fun onScanFailed(errorCode: Int) { _info.value = "Ошибка сканирования: $errorCode"; _scanning.value = false }
    }

    fun startScan() {
        val scanner = adapter?.bluetoothLeScanner ?: run { _info.value = "Bluetooth выключен"; return }
        stopScan()
        _devices.value = emptyList()                 // повторный запуск — список очищается
        scanner.startScan(null, ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), scanCallback)
        _scanning.value = true
        _info.value = "Сканирование…"
        scope.launch { delay(20_000); if (_scanning.value) stopScan() }
    }

    fun stopScan() {
        if (_scanning.value) adapter?.bluetoothLeScanner?.stopScan(scanCallback)
        _scanning.value = false
    }

    // ---------- подключение ----------
    fun connect(d: BleDevice) {
        stopScan()
        disconnect()
        _deviceName.value = d.name
        _state.value = ConnState.Connecting
        _info.value = "Подключение к ${d.address}…"
        gatt = d.device.connectGatt(ctx, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    fun disconnect() {
        pollJob?.cancel()
        gatt?.disconnect(); gatt?.close(); gatt = null
        _state.value = ConnState.Disconnected
        _heartRate.value = null
    }

    // «Обновить данные» — явное чтение характеристики
    fun refresh() {
        val c = gatt?.getService(HEART_RATE_SERVICE)?.getCharacteristic(HEART_RATE_MEASUREMENT) ?: return
        gatt?.readCharacteristic(c)
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                _state.value = ConnState.Connected
                _info.value = "Поиск сервисов…"
                g.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                _state.value = ConnState.Disconnected
                _heartRate.value = null
                _info.value = "Соединение разорвано"
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val ch = g.getService(HEART_RATE_SERVICE)?.getCharacteristic(HEART_RATE_MEASUREMENT)
            if (ch == null) { _info.value = "У устройства нет Heart Rate Service (0x180D)"; return }
            // включаем уведомления: локально + запись 0x0001 в дескриптор CCC (0x2902)
            g.setCharacteristicNotification(ch, true)
            val desc = ch.getDescriptor(CCC_DESCRIPTOR)
            if (desc != null) {
                if (Build.VERSION.SDK_INT >= 33) g.writeDescriptor(desc, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                else writeDescriptorLegacy(g, desc)
            }
            _info.value = "Уведомления о пульсе включены"
            // дополнительно читаем значение каждые 5 секунд (как в примере)
            pollJob?.cancel()
            pollJob = scope.launch { while (isActive) { delay(5000); refresh() } }
        }

        // Android 13+
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) = onValue(c, value)
        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray, status: Int) = onValue(c, value)

        // Android 12 и ниже
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT < 33) @Suppress("DEPRECATION") onValue(c, c.value ?: return)
        }
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
            if (Build.VERSION.SDK_INT < 33) @Suppress("DEPRECATION") onValue(c, c.value ?: return)
        }
    }

    @Suppress("DEPRECATION")
    private fun writeDescriptorLegacy(g: BluetoothGatt, desc: BluetoothGattDescriptor) {
        desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        g.writeDescriptor(desc)
    }

    private fun onValue(c: BluetoothGattCharacteristic, value: ByteArray) {
        if (c.uuid != HEART_RATE_MEASUREMENT) return
        val bpm = parseHeartRate(value)
        Log.d("BLE", "HR bytes=${value.joinToString(" ") { "%02X".format(it) }} -> $bpm bpm")
        _heartRate.value = bpm
    }

    fun release() { stopScan(); disconnect(); scope.cancel() }
}
