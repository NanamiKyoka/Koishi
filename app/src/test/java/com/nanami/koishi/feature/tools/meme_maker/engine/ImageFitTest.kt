package com.nanami.koishi.feature.tools.meme_maker.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageFitTest {

    @Test
    fun squareSourceInWideTarget_isCenteredHorizontally() {
        val fit = calculateImageFitRect(100, 100, 400, 200)

        assertEquals(100f, fit.left, 0.001f)
        assertEquals(0f, fit.top, 0.001f)
        assertEquals(200f, fit.width, 0.001f)
        assertEquals(200f, fit.height, 0.001f)
    }

    @Test
    fun wideSourceInSquareTarget_isCenteredVertically() {
        val fit = calculateImageFitRect(400, 200, 300, 300)

        assertEquals(0f, fit.left, 0.001f)
        assertEquals(75f, fit.top, 0.001f)
        assertEquals(300f, fit.width, 0.001f)
        assertEquals(150f, fit.height, 0.001f)
    }

    @Test
    fun normalizedCoordinatesRoundTripInsideFitRect() {
        val fit = calculateImageFitRect(400, 200, 300, 300)
        val point = NormalizedPoint(0.25f, 0.75f)

        assertEquals(0.25f, fit.normalizedX(fit.canvasX(point.x)), 0.001f)
        assertEquals(0.75f, fit.normalizedY(fit.canvasY(point.y)), 0.001f)
    }

    @Test
    fun coordinatesOutsideFitRect_areClamped() {
        val fit = ImageFitRect(100f, 50f, 200f, 100f)

        assertEquals(0f, fit.normalizedX(0f), 0.001f)
        assertEquals(1f, fit.normalizedY(1000f), 0.001f)
    }
}
