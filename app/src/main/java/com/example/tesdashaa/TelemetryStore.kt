package com.example.tesdashaa

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TelemetryState(
    val isConnected: Boolean = false,
    val statusText: String = "BLE 대기 중",
    val speedKmh: Int = 0,
    val batteryPercent: Int = 0
)

object TelemetryStore {
    private val _state = MutableStateFlow(TelemetryState())
    val state: StateFlow<TelemetryState> = _state.asStateFlow()

    fun updateStatus(statusText: String, isConnected: Boolean = _state.value.isConnected) {
        _state.value = _state.value.copy(
            isConnected = isConnected,
            statusText = statusText
        )
    }

    fun updateValues(speedKmh: Int? = null, batteryPercent: Int? = null) {
        val current = _state.value
        _state.value = current.copy(
            speedKmh = speedKmh ?: current.speedKmh,
            batteryPercent = batteryPercent ?: current.batteryPercent
        )
    }
}
