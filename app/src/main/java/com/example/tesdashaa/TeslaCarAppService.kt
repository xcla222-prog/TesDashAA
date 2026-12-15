package com.example.tesdashaa

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

class TeslaCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator {
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    }

    override fun onCreateSession(): Session {
        return DashboardSession()
    }
}

class DashboardSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        return DashboardScreen(carContext)
    }
}
