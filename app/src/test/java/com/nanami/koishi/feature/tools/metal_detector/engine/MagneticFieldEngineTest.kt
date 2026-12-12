package com.nanami.koishi.feature.tools.metal_detector.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MagneticFieldEngineTest {

    @Test
    fun calculateMagnitudeComputesEuclideanNorm() {
        assertEquals(5f, MagneticFieldProcessor.calculateMagnitude(3f, 4f, 0f), 0.001f)
        assertEquals(13f, MagneticFieldProcessor.calculateMagnitude(3f, 4f, 12f), 0.001f)
        assertEquals(0f, MagneticFieldProcessor.calculateMagnitude(0f, 0f, 0f), 0.001f)
    }

    @Test
    fun lowPassSmoothsSubsequentReadings() {
        val first = MagneticFieldProcessor.lowPass(null, 40f, 0.25f)
        assertEquals(40f, first, 0.001f)

        val second = MagneticFieldProcessor.lowPass(first, 80f, 0.25f)
        assertEquals(50f, second, 0.001f)
    }

    @Test
    fun processorAggregatesMinAvgPeakAndCapsHistory() {
        val processor = MagneticFieldProcessor(alpha = 1f, maxHistorySize = 60)

        processor.onReading(30f, 0f, 0f)
        processor.onReading(90f, 0f, 0f)
        val snap = processor.onReading(60f, 0f, 0f)

        assertEquals(3, snap.sampleCount)
        assertEquals(30f, snap.minMagnitude, 0.001f)
        assertEquals(60f, snap.avgMagnitude, 0.001f)
        assertEquals(90f, snap.peakMagnitude, 0.001f)
        assertEquals(listOf(30f, 90f, 60f), snap.history)

        val afterPeakReset = processor.resetPeak()
        assertEquals(60f, afterPeakReset.peakMagnitude, 0.001f)
        assertEquals(30f, afterPeakReset.minMagnitude, 0.001f)

        repeat(70) { index ->
            processor.onReading((index + 1).toFloat(), 0f, 0f)
        }
        val capped = processor.onReading(100f, 0f, 0f)
        assertEquals(60, capped.history.size)
        assertEquals(100f, capped.history.last(), 0.001f)

        val resetSnap = processor.reset()
        assertEquals(0, resetSnap.sampleCount)
        assertTrue(resetSnap.history.isEmpty())
    }

    @Test
    fun classifyLevelFollowsThresholdAndElevatedRatio() {
        val threshold = 80f
        assertEquals(MagneticFieldLevel.NORMAL, MagneticFieldProcessor.classifyLevel(45f, threshold))
        assertEquals(MagneticFieldLevel.ELEVATED, MagneticFieldProcessor.classifyLevel(60f, threshold))
        assertEquals(MagneticFieldLevel.ELEVATED, MagneticFieldProcessor.classifyLevel(79.9f, threshold))
        assertEquals(MagneticFieldLevel.ALERT, MagneticFieldProcessor.classifyLevel(80f, threshold))
        assertEquals(MagneticFieldLevel.ALERT, MagneticFieldProcessor.classifyLevel(160f, threshold))
    }

    @Test
    fun shouldTriggerAlertVibrationThrottlesRepeatedAlerts() {
        assertFalse(
            MagneticFieldProcessor.shouldTriggerAlertVibration(
                level = MagneticFieldLevel.ELEVATED,
                vibrationEnabled = true,
                nowMs = 1000L,
                lastTriggeredMs = -1L
            )
        )
        assertFalse(
            MagneticFieldProcessor.shouldTriggerAlertVibration(
                level = MagneticFieldLevel.ALERT,
                vibrationEnabled = false,
                nowMs = 1000L,
                lastTriggeredMs = -1L
            )
        )
        assertTrue(
            MagneticFieldProcessor.shouldTriggerAlertVibration(
                level = MagneticFieldLevel.ALERT,
                vibrationEnabled = true,
                nowMs = 1000L,
                lastTriggeredMs = -1L
            )
        )
        assertFalse(
            MagneticFieldProcessor.shouldTriggerAlertVibration(
                level = MagneticFieldLevel.ALERT,
                vibrationEnabled = true,
                nowMs = 1300L,
                lastTriggeredMs = 1000L,
                minIntervalMs = 650L
            )
        )
        assertTrue(
            MagneticFieldProcessor.shouldTriggerAlertVibration(
                level = MagneticFieldLevel.ALERT,
                vibrationEnabled = true,
                nowMs = 1700L,
                lastTriggeredMs = 1000L,
                minIntervalMs = 650L
            )
        )
    }
}
