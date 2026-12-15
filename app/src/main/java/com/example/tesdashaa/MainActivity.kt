package com.example.tesdashaa

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private lateinit var statusView: TextView

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val allGranted = result.values.all { it }
        if (allGranted) {
            startTelemetryService()
        } else {
            statusView.text = "BLE 권한이 거부되어 스캔할 수 없습니다.\n설정 > 앱 > TesDash AA > 권한에서 허용해 주세요."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        statusView = TextView(this).apply {
            text = "TesDash AA BLE 서비스 준비 중..."
            textSize = 16f
            setPadding(48, 64, 48, 48)
        }
        setContentView(statusView)

        checkPermissionsAndStart()
    }

    private fun checkPermissionsAndStart() {
        val neededPermissions = mutableListOf<String>().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }

        val missing = neededPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isEmpty()) {
            startTelemetryService()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun startTelemetryService() {
        try {
            val intent = Intent(this, BleTelemetryService::class.java)
            ContextCompat.startForegroundService(this, intent)
            statusView.text = "BLE 텔레메트리 서비스 실행 중.\n\n1. Android Auto 개발자 설정에서 '알 수 없는 출처' 활성화\n2. 안드로이드 오토 모니터에서 TesDash AA 실행"
        } catch (e: Exception) {
            statusView.text = "서비스 시작 오류: ${e.message}"
        }
    }
}
