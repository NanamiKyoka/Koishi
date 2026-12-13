package com.nanami.koishi.feature.tools.decision_maker.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FortuneTubePhysicsTest {

    @Test
    fun resolveTubeDragBounds_allowsFreeXYMovementWithinCardPadding() {
        val density = 3f
        val stageW = 360f * density
        val stageH = 420f * density
        val geometry = buildFlatTubeGeometry(
            stageWidthPx = stageW,
            stageHeightPx = stageH,
            density = density
        )
        val shadowOffsetPx = 4f * density * geometry.scale
        val bounds = resolveTubeDragBounds(
            geometry = geometry,
            stageWidthPx = stageW,
            stageHeightPx = stageH,
            density = density,
            shadowOffsetPx = shadowOffsetPx
        )

        assertTrue(bounds.minX < 0f)
        assertTrue(bounds.maxX > 0f)
        assertTrue(bounds.minY < 0f)
        assertTrue(bounds.maxY >= 0f)

        val clampedLeft = bounds.clampX(-9999f)
        val clampedRight = bounds.clampX(9999f)
        assertTrue(geometry.rimLeft + clampedLeft >= 13.9f * density)
        assertTrue(geometry.rimLeft + geometry.rimWidth + shadowOffsetPx + clampedRight <= stageW - 13.9f * density)
    }

    @Test
    fun resolveDragTiltDegrees_followsVelocityAndClampsToMaxTilt() {
        val rightTilt = resolveDragTiltDegrees(velocityXdpPerSec = 600f, velocityYdpPerSec = 0f, offsetXdp = 10f)
        val leftTilt = resolveDragTiltDegrees(velocityXdpPerSec = -600f, velocityYdpPerSec = 0f, offsetXdp = -10f)
        val extremeTilt = resolveDragTiltDegrees(velocityXdpPerSec = 5000f, velocityYdpPerSec = 2000f, offsetXdp = 100f)

        assertTrue(rightTilt > 0f)
        assertTrue(leftTilt < 0f)
        assertEquals(18f, extremeTilt, 0.001f)
    }

    @Test
    fun shouldFlingDraw_requiresBothFlingSpeedAndDragDistance() {
        assertTrue(shouldFlingDraw(speedDpPerSec = 900f, dragDistanceDp = 24f))
        assertFalse(shouldFlingDraw(speedDpPerSec = 320f, dragDistanceDp = 80f))
        assertFalse(shouldFlingDraw(speedDpPerSec = 950f, dragDistanceDp = 6f))
    }

    @Test
    fun resolveFlingEjectAngleDeg_biasesAlongStrongHorizontalFling() {
        val rightEject = resolveFlingEjectAngleDeg(baseEjectAngleDeg = -9f, flingVxDpPerSec = 1200f)
        val leftEject = resolveFlingEjectAngleDeg(baseEjectAngleDeg = 9f, flingVxDpPerSec = -1200f)
        val verticalFallback = resolveFlingEjectAngleDeg(baseEjectAngleDeg = -10.5f, flingVxDpPerSec = 80f)

        assertTrue(rightEject in 8.5f..16f)
        assertTrue(leftEject in -16f..-8.5f)
        assertEquals(-10.5f, verticalFallback, 0.001f)
    }
}
