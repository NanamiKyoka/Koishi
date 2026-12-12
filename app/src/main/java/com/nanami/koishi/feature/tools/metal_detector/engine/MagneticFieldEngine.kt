package com.nanami.koishi.feature.tools.metal_detector.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlin.math.sqrt

enum class MagneticFieldLevel {
    NORMAL,
    ELEVATED,
    ALERT
}

enum class MetalDetectorSensorError {
    NO_MAGNETOMETER,
    REGISTRATION_FAILED,
    TIMEOUT
}

@Immutable
data class MagneticFieldSnapshot(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val magnitude: Float = 0f,
    val minMagnitude: Float = 0f,
    val avgMagnitude: Float = 0f,
    val peakMagnitude: Float = 0f,
    val sampleCount: Int = 0,
    val history: List<Float> = emptyList()
)

sealed interface MagneticSensorSignal {
    data class Reading(val x: Float, val y: Float, val z: Float) : MagneticSensorSignal
    data class Error(val error: MetalDetectorSensorError) : MagneticSensorSignal
}

class MagneticFieldProcessor(
    private val alpha: Float = DEFAULT_ALPHA,
    private val maxHistorySize: Int = DEFAULT_HISTORY_SIZE
) {
    private var filteredX: Float? = null
    private var filteredY: Float? = null
    private var filteredZ: Float? = null
    private var sampleCount = 0
    private var sumMagnitude = 0.0
    private var minMagnitude = Float.MAX_VALUE
    private var peakMagnitude = 0f
    private val history = ArrayDeque<Float>()
    private var currentSnapshot = MagneticFieldSnapshot()

    fun onReading(rawX: Float, rawY: Float, rawZ: Float): MagneticFieldSnapshot {
        val sx = lowPass(filteredX, rawX, alpha)
        val sy = lowPass(filteredY, rawY, alpha)
        val sz = lowPass(filteredZ, rawZ, alpha)
        filteredX = sx
        filteredY = sy
        filteredZ = sz

        val magnitude = calculateMagnitude(sx, sy, sz)
        sampleCount += 1
        sumMagnitude += magnitude
        if (magnitude < minMagnitude) minMagnitude = magnitude
        if (magnitude > peakMagnitude) peakMagnitude = magnitude

        if (maxHistorySize > 0) {
            if (history.size >= maxHistorySize) {
                history.removeFirst()
            }
            history.addLast(magnitude)
        }

        currentSnapshot = MagneticFieldSnapshot(
            x = sx,
            y = sy,
            z = sz,
            magnitude = magnitude,
            minMagnitude = minMagnitude,
            avgMagnitude = (sumMagnitude / sampleCount).toFloat(),
            peakMagnitude = peakMagnitude,
            sampleCount = sampleCount,
            history = history.toList()
        )
        return currentSnapshot
    }

    fun resetPeak(): MagneticFieldSnapshot {
        if (sampleCount == 0) {
            currentSnapshot = MagneticFieldSnapshot()
            return currentSnapshot
        }
        peakMagnitude = currentSnapshot.magnitude
        currentSnapshot = currentSnapshot.copy(peakMagnitude = peakMagnitude)
        return currentSnapshot
    }

    fun reset(): MagneticFieldSnapshot {
        filteredX = null
        filteredY = null
        filteredZ = null
        sampleCount = 0
        sumMagnitude = 0.0
        minMagnitude = Float.MAX_VALUE
        peakMagnitude = 0f
        history.clear()
        currentSnapshot = MagneticFieldSnapshot()
        return currentSnapshot
    }

    companion object {
        const val DEFAULT_ALPHA = 0.25f
        const val DEFAULT_HISTORY_SIZE = 60
        const val DEFAULT_VIBRATION_INTERVAL_MS = 650L
        private const val ELEVATED_RATIO = 0.75f

        fun calculateMagnitude(x: Float, y: Float, z: Float): Float {
            val dx = x.toDouble()
            val dy = y.toDouble()
            val dz = z.toDouble()
            return sqrt(dx * dx + dy * dy + dz * dz).toFloat()
        }

        fun lowPass(previous: Float?, current: Float, alpha: Float = DEFAULT_ALPHA): Float {
            if (previous == null) return current
            val clampedAlpha = alpha.coerceIn(0f, 1f)
            return previous + clampedAlpha * (current - previous)
        }

        fun classifyLevel(magnitude: Float, alertThreshold: Float): MagneticFieldLevel {
            val safeThreshold = alertThreshold.coerceAtLeast(1f)
            return when {
                magnitude >= safeThreshold -> MagneticFieldLevel.ALERT
                magnitude >= safeThreshold * ELEVATED_RATIO -> MagneticFieldLevel.ELEVATED
                else -> MagneticFieldLevel.NORMAL
            }
        }

        fun shouldTriggerAlertVibration(
            level: MagneticFieldLevel,
            vibrationEnabled: Boolean,
            nowMs: Long,
            lastTriggeredMs: Long,
            minIntervalMs: Long = DEFAULT_VIBRATION_INTERVAL_MS
        ): Boolean {
            if (!vibrationEnabled || level != MagneticFieldLevel.ALERT) return false
            if (lastTriggeredMs < 0L) return true
            return (nowMs - lastTriggeredMs) >= minIntervalMs
        }
    }
}

class MagneticFieldEngine {

    fun hasMagnetometer(context: Context): Boolean {
        val manager = context.getSystemService(SensorManager::class.java) ?: return false
        return manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
    }

    fun observe(context: Context): Flow<MagneticSensorSignal> = callbackFlow {
        val manager = context.getSystemService(SensorManager::class.java)
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (manager == null || sensor == null) {
            trySend(MagneticSensorSignal.Error(MetalDetectorSensorError.NO_MAGNETOMETER))
            close()
            return@callbackFlow
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.values.size < 3) return
                trySend(
                    MagneticSensorSignal.Reading(
                        x = event.values[0],
                        y = event.values[1],
                        z = event.values[2]
                    )
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        if (!registered) {
            trySend(MagneticSensorSignal.Error(MetalDetectorSensorError.REGISTRATION_FAILED))
            close()
            return@callbackFlow
        }

        awaitClose {
            manager.unregisterListener(listener)
        }
    }.conflate()
}
