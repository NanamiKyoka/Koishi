package com.nanami.koishi.feature.tools.metal_detector

import androidx.compose.runtime.Immutable
import com.nanami.koishi.feature.tools.metal_detector.engine.MagneticFieldLevel
import com.nanami.koishi.feature.tools.metal_detector.engine.MagneticFieldSnapshot
import com.nanami.koishi.feature.tools.metal_detector.engine.MetalDetectorSensorError

@Immutable
data class MetalDetectorUiState(
    val hasReading: Boolean = false,
    val isPaused: Boolean = false,
    val isCollecting: Boolean = false,
    val snapshot: MagneticFieldSnapshot = MagneticFieldSnapshot(),
    val alertThresholdUt: Float = DEFAULT_THRESHOLD_UT,
    val vibrationEnabled: Boolean = true,
    val level: MagneticFieldLevel = MagneticFieldLevel.NORMAL,
    val sensorError: MetalDetectorSensorError? = null
) {
    val gaugeFraction: Float
        get() = (snapshot.magnitude / MAX_GAUGE_UT).coerceIn(0f, 1f)

    val thresholdFraction: Float
        get() = (alertThresholdUt / MAX_GAUGE_UT).coerceIn(0f, 1f)

    companion object {
        const val DEFAULT_THRESHOLD_UT = 80f
        const val MIN_THRESHOLD_UT = 40f
        const val MAX_THRESHOLD_UT = 200f
        const val MAX_GAUGE_UT = 250f
        const val SENSOR_TIMEOUT_MS = 3_000L
    }
}

sealed interface MetalDetectorUiEvent {
    data object OnLifecycleResume : MetalDetectorUiEvent
    data object OnLifecyclePause : MetalDetectorUiEvent
    data object OnTogglePause : MetalDetectorUiEvent
    data object OnResetPeak : MetalDetectorUiEvent
    data class OnThresholdChange(val thresholdUt: Float) : MetalDetectorUiEvent
    data class OnVibrationToggle(val enabled: Boolean) : MetalDetectorUiEvent
    data object OnRetry : MetalDetectorUiEvent
}
