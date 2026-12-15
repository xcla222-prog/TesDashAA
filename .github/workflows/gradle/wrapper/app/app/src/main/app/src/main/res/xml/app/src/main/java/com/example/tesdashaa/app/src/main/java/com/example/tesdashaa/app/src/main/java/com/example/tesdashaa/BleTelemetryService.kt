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
 발 CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
}

@SuppressLint("MissingPermission")
클래스 BleTelemetryService: Service() {

 개인 밸브 핸들러 = 핸들러(Looper.getMainLooper())
 개인용 var BluetoothAdaptor: BluetoothAdaptor? = 널
 개인 var BluetoothGatt: BluetoothGatt? = 널
 개인 varisScanning = false
 개인 varisConnecting = false

 동반 객체 {
 사설 컨스펙트 채널_ID = "ble_telemetry_channel"
 사설 constval notification_ID = 1001
 사설 제약 SCAN_TIMEOUT_MS = 15_000L
 개인 컨스펙트 RECONNECT_DELLAY_MS = 3_000L
 }

 Create() {에서 재미 재정의하기
 super.onCreate()
 알림 채널 생성()
 startForground(NOTIFY_ID, 빌드알림("BLE 텔레메트리 서비스 시작됨"))

 val 매니저 = getSystemService(컨텍스트).Bluetooth_Service), Bluetooth 관리자
 Bluetooth 어댑터 = 관리자.adapter
 }

 StartCommand에서 재미를 무시합니다(의도: 의도?, 깃발: Int, startId: Int): Int {
 만약 (!hasBlePermissions() {
 TelemetryStore.updateStatus("BLE 권한이 필요합니다", isConnected = false)
 START_STICKY 반환
 }

 만약 (블루투스어댑터?)활성화됨!= true) {
 TelemetryStore.updateStatus("스마트폰 블루투스가 꺼져 있습니다", isConnected = false)
 일정 재연결()
 START_STICKY 반환
 }

 만약 (!TelemetryStore.state.value.isConnected & &!isConnecting) {
 startBleScan()
 }
 START_STICKY 반환
 }

 Bind에서 재미를 무시합니다(의도: 의도?): 아이빈더? = 널

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
 스톱블스캔()
 클로즈 갓()
 슈퍼.온데스트로이()
 }

 프라이빗 펀 hasBlePermissions(): Boolean {
 만약 (구축).버전.SDK_INT >= 빌드.버전_CODES.S) {
 val scanOk = ContextCompat.SelfPermission(이것, Manifest.permission)을 확인합니다.블루투스_SCAN) ==
 패키지 관리자.허가_부여됨
 val connectOk = ContextCompat.SelfPermission(이것, Manifest.permission)을 확인합니다.블루투스_커넥트) ==
 패키지 관리자.허가_부여됨
 scanOk & & connectOk 반환
 }
 컨텍스트컴뱃 반환.SelfPermission(이것, Manifest.permission)을 확인합니다.액세스_파인_위치) ==
 패키지 관리자.허가_부여됨
 }

 프라이빗 펀 스타트BleScan() {
 val 스캐너 = bluetoothAdaptor ?BluetoothLeScanner ?: 실행 {
 TelemetryStore.updateStatus("BLE 스캐너를 열 수 없습니다", isConnected = false)
 일정 재연결()
 돌아가다
 }
 (isScanning) 반환되는 경우

 isScanning = true
 TelemetryStore.updateStatus("BLE 장치 스캔 중...", isConnected = false)

 val 설정 = 스캔 설정.빌더()
 .setScanMode(ScanSettings).SCAN_MODE_LOW_지연
 .build ()

 scanner.startScan(null, 설정, scanCallback)
 handler.removeCallbacks(scanTimeoutRunnable)
 handler.postDelayed(scanTimeoutRunnable, SCAN_TIMEOUT_MS)
 }

 개인 val scanTimeoutRunnable = Runnable {
 만약 (isScanning) {
 스톱블스캔()
 TelemetryStore.updateStatus("대상 장치를 못 찾음 - 재시도 예정", isConnected = false)
 일정 재연결()
 }
 }

 프라이빗 펀 스톱 블레스캔() {
 만약 (!isScanning)이 돌아온다면
 isScanning = false
 handler.removeCallbacks(scanTimeoutRunnable)
 시도해보기 {
 블루투스 어댑터?블루투스 스캐너?stopScan(스캔콜백)
 } 캐치 (_: 예외) {
 }
 }

 개인적인 재미있는 일정Reconnect() {
 handler.removeCallbacks(reconnectRunnable)
 handler.postDelayed(재연결실행 가능, RECONNECT_DELLAY_MS)
 }

 비공개 val reconnectRunnable = Runnable {
 만약 (!TelemetryStore.state.value.isConnected & &!isConnecting) {
 startBleScan()
 }
 }

 개인 발 scanCallback = 객체: ScanCallback() {
 ScanResult에서 재미를 무시합니다(콜백)유형: 입력, 결과: 스캔 결과) {
 밸브 장치: BluetoothDevice = 결과.장치
 val name = device.name ?: result.scanRecord ?deviceName. 또는 Empty()
 val 주소 = device.address.또는 Empty()

 val macMatched = BleConfig.TARGET_DEVICE_MAC?{알겠습니다}
 address.equals(it, ignoreCase = true)
 } ?: 거짓

 val nameMatched = BleConfig.TARGET_DEVICE_NAME_CONTINN.IsNotBlank() & & &
 name.contains(BleConfig.TARGET_DEVICE_NAME_CONTINT, ignoreCase = true)

 만약 (macMatched || nameMatched) {
 스톱블스캔()
 ConnectToDevice(기기)
 }
 }

 ScanFailed(errorCode: Int) {ScanFailed}에서 fun을 재정의합니다
 isScanning = false
 TelemetryStore.updateStatus("BLE 스캔 실패(코드: $errorCode))", isConnected = false)
 일정 재연결()
 }
 }

 개인적인 재미있는 connectToDevice(기기: 블루투스 장치) {
 (isConnecting) 반환되는 경우
 isConnecting = true
 클로즈 갓()

 TelemetryStore.updateStatus("${device.name ?: device.address} 연결 중...", isConnected = false)
 Bluetoothgat = if (빌드).버전.SDK_INT >= 빌드.버전_CODES.M) {
 device.connectGatt(이것은 거짓, gattCallback, BluetoothDevice).운송_LE)
 } 그 외 {
 device.connectGatt(이것, 거짓, gattCallback)
 }
 }

 프라이빗 재미 클로즈 개트() {
 isConnecting = false
 시도해보기 {
 블루투스 가트?() 연결 끊기
 블루투스 가트?클로즈 ()
 } 캐치 (_: 예외) {
 }
 Bluetoothgat = null
 }

 개인 val gattCallback = 객체: BluetoothGattCallback() {
 ConnectionStateChange(Gatt: BluetoothGatt, 상태: Int, newState: Int) {
 만약 (상태 == BluetoothGatt).GATT_SUCCESS & newState == BluetoothProfile.상태_연결됨) {
 isConnecting = false
 TelemetryStore.updateStatus("GATT 연결됨 - 서비스 탐색 중", isConnected = true)
 gatt.discoverServices()
 } 그 외 {
 클로즈 갓()
 TelemetryStore.updateStatus("BLE 연결 끊김 - 재연결 대기", isConnected = false)
 일정 재연결()
 }
 }

 서비스에서 발견된 기능을 재정의합니다(gatt: BluetoothGatt, 상태: Int) {
 만약 (상태!= BluetoothGatt.GATT_SUCCESS) 반품

 val 서비스 = gatt.getService(BleConfig).서비스_UUID)
 val 특성 = 서비스?특성(BleConfig)을 가져옵니다.원격 측정_CHAR_UID)

 만약 (특성 == null) {
 TelemetryStore.updateStatus("대상 GATT 특성 을 찾지 못함", isConnected = true)
 돌아가다
 }

 gatt.read특성(특성)

 val hasNotify = (특성.properties 및 BluetoothGatt 특성).속성_알림)!= 0
 (알림이 없음) {
 gatt.set 특성 알림(특성, 참)
 val descriptor = 특성.getDescriptor(BleConfig).CCCD_UUID)
 만약 (descript 또는 != null) {
 만약 (구축).버전.SDK_INT >= 빌드.버전_코드.티라미수) {
 gatt.writeDescriptor(설명자, BluetoothGattDescriptor).ENVALE_NOTIFY_VALUE)
 } 그 외 {
 @Suppress("Deprecretation")
 descriptor.value = BluetoothGattDescriptor.ENVALE_NOTIFY_VALUE
 @Suppress("Deprecretation")
 gatt.writeDescriptor(설명자)
 }
 }
 }
 TelemetryStore.updateStatus("실시간 데이터 수신 중", isConnected = true)
 }

 @Deprecated("안드로이드 13에서 Deprecated")
 CharacteristicRead의 재미를 무시합니다(
 Gatt: 블루투스Gatt,
 특징: BluetoothGatt 특성,
 상태: Int
 ) {
 만약 (상태 == BluetoothGatt).GATT_SUCCESS) {
 @Suppress("Deprecretation")
 parseTelemetryPayload(특성.값)
 }
 }

 CharacteristicRead의 재미를 무시합니다(
 Gatt: 블루투스Gatt,
 특징: BluetoothGatt 특성,
 가치: 바이트어레이,
 상태: Int
 ) {
 만약 (상태 == BluetoothGatt).GATT_SUCCESS) {
 parseTelemetryPayload(값)
 }
 }

 @Deprecated("안드로이드 13에서 Deprecated")
 특성 변경 시 재미를 무시합니다(
 Gatt: 블루투스Gatt,
 특징: BluetoothGatt 특성
 ) {
 @Suppress("Deprecretation")
 parseTelemetryPayload(특성.값)
 }

 특성 변경 시 재미를 무시합니다(
 Gatt: 블루투스Gatt,
 특징: BluetoothGatt 특성,
 가치: 바이트어레이
 ) {
 parseTelemetryPayload(값)
 }
 }

 개인적인 재미로 parseTelemetryPayload(원시: ByteArray?) {
 만약 (raw == null || raw.isEmpty() 반환

 만약 (raw.size >= 2) {
 밸브 속도 = 원시 [0].toInt() and 0xFF
 밸브 배터리 = (원시 [1]).toInt() and 0xFF).coerceIn(0, 100)
 TelemetryStore.updateValues(속도 Kmh = 속도, 배터리 비율 = 배터리)
 돌아가다
 }

 val text = raw.toString(문자 집합).UTF_8.trim()
 val speedMatch = Regex("SPD[:=]?(\\d+)".찾기(텍스트)?groupValues?getOrNull(1)?.toIntOrNull()
 val batMatch = Regex("B")AT[:=]?(\\d+)".찾기(텍스트)?groupValues?getOrNull(1)?.toIntOrNull()

 만약 (speedMatch!= null || batMatch!= null) {
 TelemetryStore.updateValues(
 speedKmh = speedMatch,
 배터리 비율 = batMatch?corceIn(0, 100)
 )
 }
 }

 개인적인 재미로 알림 채널 만들기() {
 만약 (구축).버전.SDK_INT >= 빌드.버전_CODES.O) {
 val 채널 = 알림 채널(
 CHANNEL_ID,
 "차량 BLE 텔레메트리",
 알림 관리자.중요도_낮음
 )
 val nm = getSystemService(Notification Manager::class.java)
 nm.createNotificationChannel(채널)
 }
 }

 개인적인 재미있는 빌드 알림(콘텐츠: 문자열): 알림 {
 알림 경쟁 반환.빌더(이것, 채널)_ID)
 .setContentTitle("TesDash AA")
 .setContentText(콘텐츠)
 .setSmallIcon(안드로이드).R.drawable.stat_sys_data_bluetooth)
 .setOngoing(참)
 .build ()
 }
}
