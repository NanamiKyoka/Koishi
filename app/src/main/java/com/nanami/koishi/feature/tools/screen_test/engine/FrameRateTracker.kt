package com.nanami.koishi.feature.tools.screen_test.engine

class FrameRateTracker(
    private val maxFrameSamples: Int = 90,
    private val fpsWindowMs: Float = 500f,
    nominalRefreshRateHz: Float = 60f
) {
    private var lastTimestampNanos: Long = -1L
    private var nominalRefreshHz: Float = sanitizeNominalHz(nominalRefreshRateHz)
    private val recentFrameTimesMs = ArrayDeque<Float>()
    private var totalFrameCount: Int = 0
    private var totalFrameTimeMs: Double = 0.0
    private var droppedFrames: Int = 0
    private var minFpsObserved: Float = Float.MAX_VALUE
    private var maxFpsObserved: Float = 0f
    private var latestFps: Float = 0f
    private var lastFrameMs: Float = 0f

    fun reset(nominalRefreshRateHz: Float = this.nominalRefreshHz) {
        lastTimestampNanos = -1L
        nominalRefreshHz = sanitizeNominalHz(nominalRefreshRateHz)
        recentFrameTimesMs.clear()
        totalFrameCount = 0
        totalFrameTimeMs = 0.0
        droppedFrames = 0
        minFpsObserved = Float.MAX_VALUE
        maxFpsObserved = 0f
        latestFps = 0f
        lastFrameMs = 0f
    }

    fun onFrame(frameTimeNanos: Long): FrameMetricsSnapshot {
        if (lastTimestampNanos < 0L) {
            lastTimestampNanos = frameTimeNanos
            return snapshot()
        }

        val deltaNanos = frameTimeNanos - lastTimestampNanos
        if (deltaNanos <= 0L) {
            return snapshot()
        }

        lastTimestampNanos = frameTimeNanos
        if (deltaNanos > MAX_VALID_DELTA_NANOS) {
            return snapshot()
        }

        val frameTimeMs = deltaNanos / 1_000_000f
        lastFrameMs = frameTimeMs
        totalFrameCount += 1
        totalFrameTimeMs += frameTimeMs

        val expectedFrameMs = 1000f / nominalRefreshHz
        if (frameTimeMs > expectedFrameMs * DROPPED_FRAME_MULTIPLIER) {
            droppedFrames += 1
        }

        if (recentFrameTimesMs.size >= maxFrameSamples.coerceAtLeast(1)) {
            recentFrameTimesMs.removeFirst()
        }
        recentFrameTimesMs.addLast(frameTimeMs)

        latestFps = computeWindowFps()
        if (latestFps > 0f) {
            if (latestFps < minFpsObserved) minFpsObserved = latestFps
            if (latestFps > maxFpsObserved) maxFpsObserved = latestFps
        }

        return snapshot()
    }

    fun snapshot(): FrameMetricsSnapshot {
        if (totalFrameCount == 0) {
            return FrameMetricsSnapshot()
        }
        val avgFrameTimeMs = (totalFrameTimeMs / totalFrameCount).toFloat()
        val avgFps = if (avgFrameTimeMs > 0f) 1000f / avgFrameTimeMs else 0f
        return FrameMetricsSnapshot(
            currentFps = latestFps,
            averageFps = avgFps,
            minFps = if (minFpsObserved == Float.MAX_VALUE) 0f else minFpsObserved,
            maxFps = maxFpsObserved,
            lastFrameTimeMs = lastFrameMs,
            averageFrameTimeMs = avgFrameTimeMs,
            frameTimesMs = recentFrameTimesMs.toList(),
            droppedFrameCount = droppedFrames,
            sampleCount = totalFrameCount
        )
    }

    private fun computeWindowFps(): Float {
        if (recentFrameTimesMs.isEmpty()) return 0f
        var accumulatedMs = 0f
        var count = 0
        for (index in recentFrameTimesMs.size - 1 downTo 0) {
            val sample = recentFrameTimesMs[index]
            if (count > 0 && accumulatedMs + sample > fpsWindowMs) {
                break
            }
            accumulatedMs += sample
            count += 1
        }
        return if (accumulatedMs > 0f && count > 0) {
            (count * 1000f) / accumulatedMs
        } else {
            0f
        }
    }

    private fun sanitizeNominalHz(hz: Float): Float {
        return if (hz.isFinite() && hz >= 15f) hz else 60f
    }

    private companion object {
        const val MAX_VALID_DELTA_NANOS = 1_000_000_000L
        const val DROPPED_FRAME_MULTIPLIER = 1.5f
    }
}
