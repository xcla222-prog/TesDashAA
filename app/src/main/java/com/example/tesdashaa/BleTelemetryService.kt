package com.example.tesdashaa

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.UUID

object BleConfig {
    const val TARGET_DEVICE_NAME_CONTAINS = "OBD"
    val TARGET_DEVICE_MAC: String? = null

    val SERVICE_UUID: UUID = UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb")
    val TELEMETRY_CHAR_UUID: UUID = UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb")
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
}

@SuppressLint("MissingPermission")
class BleTelemetryService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothGatt: BluetoothGatt? = null
    private var isScanning = false
    private var isConnecting = false

    companion object {
        private const val CHANNEL_ID = "ble_telemetry_channel"
        private const val NOTIFICATION_ID = 1001
        private const val SCAN_TIMEOUT_MS = 15_000L
        private const val RECONNECT_DELAY_MS = 3_000L
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("BLE 텔레메트리 서비스 시작됨"))

        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = manager.adapter
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!hasBlePermissions()) {
            TelemetryStore.updateStatus("BLE 권한이 필요합니다", isConnected = false)
            return START_STICKY
        }

        if (bluetoothAdapter?.isEnabled != true) {
            TelemetryStore.updateStatus("스마트폰 블루투스가 꺼져 있습니다", isConnected = false)
            scheduleReconnect()
            return START_STICKY
        }

        if (!TelemetryStore.state.value.isConnected && !isConnecting) {
            startBleScan()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopBleScan()
        closeGatt()
        super.onDestroy()
    }

    private fun hasBlePermissions(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scanOk = ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED
            val connectOk = ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
            return scanOk && connectOk
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun startBleScan() {
        val scanner = bluetoothAdapter?.bluetoothLeScanner ?: run {
            TelemetryStore.updateStatus("BLE 스캐너를 열 수 없습니다", isConnected = false)
            scheduleReconnect()
            return
        }
        if (isScanning) return

        isScanning = true
        TelemetryStore.updateStatus("BLE 장치 스캔 중...", isConnected = false)

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        scanner.startScan(null, settings, scanCallback)
        handler.removeCallbacks(scanTimeoutRunnable)
        handler.postDelayed(scanTimeoutRunnable, SCAN_TIMEOUT_MS)
    }

    private val scanTimeoutRunnable = Runnable {
        if (isScanning) {
            stopBleScan()
            TelemetryStore.updateStatus("대상 장치를 못 찾음 — 재시도 예정", isConnected = false)
            scheduleReconnect()
        }
    }

    private fun stopBleScan() {
        if (!isScanning) return
        isScanning = false
        handler.removeCallbacks(scanTimeoutRunnable)
        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        } catch (_: Exception) {
        }
    }

    private fun scheduleReconnect() {
        handler.removeCallbacks(reconnectRunnable)
        handler.postDelayed(reconnectRunnable, RECONNECT_DELAY_MS)
    }

    private val reconnectRunnable = Runnable {
        if (!TelemetryStore.state.value.isConnected && !isConnecting) {
            startBleScan()
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device: BluetoothDevice = result.device
            val name = device.name ?: result.scanRecord?.deviceName.orEmpty()
            val address = device.address.orEmpty()

            val macMatched = BleConfig.TARGET_DEVICE_MAC?.let {
                address.equals(it, ignoreCase = true)
            } ?: false

            val nameMatched = BleConfig.TARGET_DEVICE_NAME_CONTAINS.isNotBlank() &&
                name.contains(BleConfig.TARGET_DEVICE_NAME_CONTAINS, ignoreCase = true)

            if (macMatched || nameMatched) {
                stopBleScan()
                connectToDevice(device)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            isScanning = false
            TelemetryStore.updateStatus("BLE 스캔 실패 (코드: $errorCode)", isConnected = false)
            scheduleReconnect()
        }
    }

    private fun connectToDevice(device: BluetoothDevice) {
        if (isConnecting) return
        isConnecting = true
        closeGatt()

        TelemetryStore.updateStatus("${device.name ?: device.address} 연결 중...", isConnected = false)
        bluetoothGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(this, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(this, false, gattCallback)
        }
    }

    private fun closeGatt() {
        isConnecting = false
        try {
            bluetoothGatt?.disconnect()
            bluetoothGatt?.close()
        } catch (_: Exception) {
        }
        bluetoothGatt = null
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) {
                isConnecting = false
                TelemetryStore.updateStatus("GATT 연결됨 — 서비스 탐색 중", isConnected = true)
                gatt.discoverServices()
            } else {
                closeGatt()
                TelemetryStore.updateStatus("BLE 연결 끊김 — 재연결 대기", isConnected = false)
                scheduleReconnect()
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return

            val service = gatt.getService(BleConfig.SERVICE_UUID)
            val characteristic = service?.getCharacteristic(BleConfig.TELEMETRY_CHAR_UUID)

            if (characteristic == null) {
                TelemetryStore.updateStatus("대상 GATT Characteristic을 찾지 못함", isConnected = true)
                return
            }

            gatt.readCharacteristic(characteristic)

            val hasNotify = (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0
            if (hasNotify) {
                gatt.setCharacteristicNotification(characteristic, true)
                val descriptor = characteristic.getDescriptor(BleConfig.CCCD_UUID)
                if (descriptor != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        gatt.writeDescriptor(descriptor)
                    }
                }
            }
            TelemetryStore.updateStatus("실시간 데이터 수신 중", isConnected = true)
        }

        @Deprecated("Deprecated in Android 13")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                @Suppress("DEPRECATION")
                parseTelemetryPayload(characteristic.value)
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                parseTelemetryPayload(value)
            }
        }

        @Deprecated("Deprecated in Android 13")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            @Suppress("DEPRECATION")
            parseTelemetryPayload(characteristic.value)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            parseTelemetryPayload(value)
        }
    }

    private fun parseTelemetryPayload(raw: ByteArray?) {
        if (raw == null || raw.isEmpty()) return

        if (raw.size >= 2) {
            val speed = raw[0].toInt() and 0xFF
            val battery = (raw[1].toInt() and 0xFF).coerceIn(0, 100)
            TelemetryStore.updateValues(speedKmh = speed, batteryPercent = battery)
            return
        }

        val text = raw.toString(Charsets.UTF_8).trim()
        val speedMatch = Regex("SPD[:=]?(\\d+)").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val batMatch = Regex("BAT[:=]?(\\d+)").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()

        if (speedMatch != null || batMatch != null) {
            TelemetryStore.updateValues(
                speedKmh = speedMatch,
                batteryPercent = batMatch?.coerceIn(0, 100)
            )
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "차량 BLE 텔레메트리",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(content: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("TesDash AA")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setOngoing(true)
            .build()
    }
}
