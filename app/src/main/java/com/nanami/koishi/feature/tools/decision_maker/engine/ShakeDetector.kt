package com.nanami.koishi.feature.tools.decision_maker.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.sqrt

/**
 * 线性加速度摇一摇检测（含方向向量与力度），需与页面生命周期成对启停以避免后台持续耗电
 */
class ShakeDetector(
    private val thresholdG: Float = 2.4f,
    private val minIntervalMs: Long = 110L,
    private val onShakeTick: () -> Unit = {},
    private val onShakeImpulse: ((dirX: Float, dirY: Float, power: Float) -> Unit)? = null
) : SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var lastTickAt = 0L
    private val gravity = FloatArray(3)
    private var gravityInitialized = false
    private val linearThreshold =
        ((thresholdG - 1.15f).coerceAtLeast(0.85f) * SensorManager.GRAVITY_EARTH)

    val isRunning: Boolean
        get() = sensorManager != null

    fun start(context: Context) {
        if (sensorManager != null) return
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        if (manager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)) {
            sensorManager = manager
            lastTickAt = 0L
            gravityInitialized = false
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        sensorManager = null
        gravityInitialized = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        if (!gravityInitialized) {
            gravity[0] = x
            gravity[1] = y
            gravity[2] = z
            gravityInitialized = true
            return
        }

        val alpha = 0.8f
        gravity[0] = alpha * gravity[0] + (1f - alpha) * x
        gravity[1] = alpha * gravity[1] + (1f - alpha) * y
        gravity[2] = alpha * gravity[2] + (1f - alpha) * z

        val lx = x - gravity[0]
        val ly = y - gravity[1]
        val lz = z - gravity[2]
        val linearMag = sqrt(lx * lx + ly * ly + lz * lz)
        if (linearMag < linearThreshold) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastTickAt < minIntervalMs) return
        lastTickAt = now
        onShakeTick()
        onShakeImpulse?.let { callback ->
            val dirX = (-lx / linearMag).coerceIn(-1f, 1f)
            val dirY = (ly / linearMag).coerceIn(-1f, 1f)
            val power = ((linearMag - 10f) / 14f).coerceIn(0.45f, 1f)
            callback(dirX, dirY, power)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
