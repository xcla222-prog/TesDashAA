package com.example.tesdashaa

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate

class DashboardScreen(carContext: CarContext) : Screen(carContext), SurfaceCallback {

    private var surface: Surface? = null
    private var width = 0
    private var height = 0

    private var speedKmh = 0
    private var batteryPercent = 0
    private var statusText = "BLE 대기 중"
    private var gear = "D"
    private var tirePsi = floatArrayOf(42.0f, 42.5f, 41.8f, 42.2f)

    private val handler = Handler(Looper.getMainLooper())

    private val updateRunnable = object : Runnable {
        override fun run() {
            val telemetry = TelemetryStore.state.value
            speedKmh = telemetry.speedKmh
            batteryPercent = telemetry.batteryPercent
            statusText = telemetry.statusText

            drawDashboard()
            handler.postDelayed(this, 100)
        }
    }

    init {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(this)
    }

    override fun onGetTemplate(): Template {
        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle("종료")
                    .setOnClickListener { carContext.finishCarApp() }
                    .build()
            )
            .build()

        return NavigationTemplate.Builder()
            .setActionStrip(actionStrip)
            .build()
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        surface = surfaceContainer.surface
        width = surfaceContainer.width
        height = surfaceContainer.height
        handler.post(updateRunnable)
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        drawDashboard()
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        handler.removeCallbacks(updateRunnable)
        surface = null
    }

    private fun drawDashboard() {
        val currentSurface = surface ?: return
        if (!currentSurface.isValid || width == 0 || height == 0) return

        val canvas: Canvas = try {
            currentSurface.lockCanvas(null)
        } catch (e: Exception) {
            return
        }

        try {
            canvas.drawColor(Color.parseColor("#0D1117"))

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val cx = width / 2f
            val cy = height / 2f

            paint.color = Color.parseColor("#58A6FF")
            paint.textSize = height * 0.11f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(gear, cx, height * 0.18f, paint)

            paint.color = Color.WHITE
            paint.textSize = height * 0.42f
            canvas.drawText("$speedKmh", cx, cy + (height * 0.12f), paint)

            paint.color = Color.parseColor("#8B949E")
            paint.textSize = height * 0.08f
            paint.typeface = Typeface.DEFAULT
            canvas.drawText("km/h", cx, cy + (height * 0.24f), paint)

            paint.textAlign = Paint.Align.LEFT
            paint.color = if (batteryPercent > 20) Color.parseColor("#3FB950") else Color.parseColor("#F85149")
            paint.textSize = height * 0.12f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("$batteryPercent%", width * 0.06f, cy - 10f, paint)

            paint.color = Color.parseColor("#8B949E")
            paint.textSize = height * 0.055f
            paint.typeface = Typeface.DEFAULT
            canvas.drawText(statusText, width * 0.06f, height * 0.90f, paint)

            paint.textAlign = Paint.Align.RIGHT
            paint.color = Color.parseColor("#C9D1D9")
            paint.textSize = height * 0.065f
            paint.typeface = Typeface.MONOSPACE
            val rx = width * 0.94f
            canvas.drawText("FL ${tirePsi[0]}  FR ${tirePsi[1]}", rx, cy - 15f, paint)
            canvas.drawText("RL ${tirePsi[2]}  RR ${tirePsi[3]}", rx, cy + (height * 0.09f), paint)

        } finally {
            currentSurface.unlockCanvasAndPost(canvas)
        }
    }
}
