package com.nanami.koishi.feature.tools.screen_test.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameRateTrackerTest {

    @Test
    fun `first frame sets baseline without emitting sample`() {
        val tracker = FrameRateTracker(nominalRefreshRateHz = 60f)

        val snapshot = tracker.onFrame(1_000_000_000L)

        assertEquals(0, snapshot.sampleCount)
        assertEquals(0f, snapshot.currentFps, 1e-4f)
        assertTrue(snapshot.frameTimesMs.isEmpty())
    }

    @Test
    fun `computes steady 60hz and 120hz frame metrics accurately`() {
        val tracker60 = FrameRateTracker(nominalRefreshRateHz = 60f)
        var ts = 1_000_000_000L
        val step60Nanos = 16_666_667L
        tracker60.onFrame(ts)
        repeat(10) {
            ts += step60Nanos
            tracker60.onFrame(ts)
        }
        val snap60 = tracker60.snapshot()
        assertEquals(10, snap60.sampleCount)
        assertEquals(60f, snap60.currentFps, 0.2f)
        assertEquals(60f, snap60.averageFps, 0.2f)
        assertEquals(16.666f, snap60.averageFrameTimeMs, 0.05f)
        assertEquals(0, snap60.droppedFrameCount)

        val tracker120 = FrameRateTracker(nominalRefreshRateHz = 120f)
        var ts120 = 2_000_000_000L
        val step120Nanos = 8_333_333L
        tracker120.onFrame(ts120)
        repeat(12) {
            ts120 += step120Nanos
            tracker120.onFrame(ts120)
        }
        val snap120 = tracker120.snapshot()
        assertEquals(12, snap120.sampleCount)
        assertEquals(120f, snap120.currentFps, 0.3f)
        assertEquals(8.333f, snap120.averageFrameTimeMs, 0.05f)
        assertEquals(0, snap120.droppedFrameCount)
    }

    @Test
    fun `counts dropped frames when frame interval exceeds threshold`() {
        val tracker = FrameRateTracker(nominalRefreshRateHz = 60f)
        tracker.onFrame(0L)
        tracker.onFrame(16_666_667L)
        tracker.onFrame(16_666_667L + 35_000_000L)
        tracker.onFrame(16_666_667L + 35_000_000L + 16_666_667L)

        val snap = tracker.snapshot()
        assertEquals(3, snap.sampleCount)
        assertEquals(1, snap.droppedFrameCount)
        assertTrue(snap.minFps < snap.maxFps)
    }

    @Test
    fun `ignores non-increasing timestamps and long pause gaps`() {
        val tracker = FrameRateTracker(nominalRefreshRateHz = 60f)
        tracker.onFrame(1_000_000_000L)
        tracker.onFrame(1_016_000_000L)
        tracker.onFrame(1_016_000_000L)
        tracker.onFrame(1_010_000_000L)
        tracker.onFrame(3_500_000_000L)
        tracker.onFrame(3_516_000_000L)

        val snap = tracker.snapshot()
        assertEquals(2, snap.sampleCount)
        assertEquals(16.0f, snap.averageFrameTimeMs, 0.05f)
        assertEquals(0, snap.droppedFrameCount)
    }

    @Test
    fun `caps frame samples and resets cleanly`() {
        val tracker = FrameRateTracker(maxFrameSamples = 5, nominalRefreshRateHz = 60f)
        var ts = 0L
        tracker.onFrame(ts)
        repeat(8) {
            ts += 16_000_000L
            tracker.onFrame(ts)
        }
        assertEquals(8, tracker.snapshot().sampleCount)
        assertEquals(5, tracker.snapshot().frameTimesMs.size)

        tracker.reset(120f)
        val resetSnap = tracker.snapshot()
        assertEquals(0, resetSnap.sampleCount)
        assertEquals(0f, resetSnap.currentFps, 1e-4f)
        assertTrue(resetSnap.frameTimesMs.isEmpty())
    }

    @Test
    fun `display formatters produce expected output`() {
        assertEquals("1080 × 2400", ScreenDisplayFormatters.formatResolution(1080, 2400))
        assertEquals("--", ScreenDisplayFormatters.formatResolution(0, 2400))
        assertEquals("20:9", ScreenDisplayFormatters.formatAspectRatio(1080, 2400))
        assertEquals("120 Hz", ScreenDisplayFormatters.formatRefreshRateHz(120.02f))
        assertEquals("59.5 Hz", ScreenDisplayFormatters.formatRefreshRateHz(59.5f))
        assertEquals("440 dpi (2.75x)", ScreenDisplayFormatters.formatDensity(440, 2.75f))

        val rates = ScreenDisplayFormatters.distinctRefreshRates(
            listOf(
                DisplayModeSpec(1, 1080, 2400, 120f),
                DisplayModeSpec(2, 1440, 3200, 120f),
                DisplayModeSpec(3, 1080, 2400, 60f)
            )
        )
        assertEquals(listOf(60f, 120f), rates)
    }
}
