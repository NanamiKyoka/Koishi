package com.nanami.koishi.feature.tools.screen_test.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SolidColorSequenceTest {

    @Test
    fun `solid color sequence matches expected 9 color order`() {
        assertEquals(9, SolidColorSequence.totalCount)
        assertEquals(
            listOf("red", "green", "blue", "white", "black", "gray_50", "cyan", "magenta", "yellow"),
            SolidColorSequence.colors.map { it.id }
        )
        assertEquals(0xFFFF0000L, SolidColorSequence.colorAt(0).argb)
        assertEquals(0xFF00FF00L, SolidColorSequence.colorAt(1).argb)
        assertEquals(0xFF0000FFL, SolidColorSequence.colorAt(2).argb)
        assertEquals(0xFFFFFFFFL, SolidColorSequence.colorAt(3).argb)
        assertEquals(0xFF000000L, SolidColorSequence.colorAt(4).argb)
        assertEquals(0xFF808080L, SolidColorSequence.colorAt(5).argb)
        assertEquals(0xFF00FFFFL, SolidColorSequence.colorAt(6).argb)
        assertEquals(0xFFFF00FFL, SolidColorSequence.colorAt(7).argb)
        assertEquals(0xFFFFFF00L, SolidColorSequence.colorAt(8).argb)
    }

    @Test
    fun `nextIndex and previousIndex wrap safely including out of bounds`() {
        assertEquals(1, SolidColorSequence.nextIndex(0))
        assertEquals(0, SolidColorSequence.nextIndex(8))
        assertEquals(8, SolidColorSequence.previousIndex(0))
        assertEquals(7, SolidColorSequence.previousIndex(8))
        assertEquals(0, SolidColorSequence.nextIndex(0, totalCount = 0))
        assertEquals("red", SolidColorSequence.colorAt(9).id)
        assertEquals("yellow", SolidColorSequence.colorAt(-1).id)
        assertEquals(1f, SolidColorSequence.progressFraction(8), 1e-4f)
        assertEquals(1f / 9f, SolidColorSequence.progressFraction(0), 1e-4f)
    }

    @Test
    fun `grayscale generator produces monotonic ramp with pure black and white endpoints`() {
        val steps16 = ColorPatternGenerator.generateGrayscaleSteps(16)
        assertEquals(16, steps16.size)
        assertEquals(0xFF000000L, steps16.first())
        assertEquals(0xFFFFFFFFL, steps16.last())
        assertTrue(steps16.zipWithNext().all { (a, b) -> (a and 0xFFL) < (b and 0xFFL) })

        val steps32 = ColorPatternGenerator.generateGrayscaleSteps(32)
        assertEquals(32, steps32.size)
        assertEquals(0xFF000000L, steps32.first())
        assertEquals(0xFFFFFFFFL, steps32.last())
        assertTrue(steps32.zipWithNext().all { (a, b) -> (a and 0xFFL) < (b and 0xFFL) })

        assertEquals(listOf(0xFF000000L), ColorPatternGenerator.generateGrayscaleSteps(1))
    }

    @Test
    fun `pattern cycling and checkerboard polarity behave deterministically`() {
        var pattern = GrayscalePattern.GRAYSCALE_16
        pattern = ColorPatternGenerator.nextPattern(pattern)
        assertEquals(GrayscalePattern.GRAYSCALE_32, pattern)
        pattern = ColorPatternGenerator.nextPattern(pattern)
        assertEquals(GrayscalePattern.RGB_GRADIENT, pattern)
        pattern = ColorPatternGenerator.nextPattern(pattern)
        assertEquals(GrayscalePattern.CHECKERBOARD, pattern)
        pattern = ColorPatternGenerator.nextPattern(pattern)
        assertEquals(GrayscalePattern.GRAYSCALE_16, pattern)

        assertEquals(0xFFFFFFFFL, ColorPatternGenerator.checkerboardCellColor(0, 0))
        assertEquals(0xFF000000L, ColorPatternGenerator.checkerboardCellColor(0, 1))
        assertEquals(0xFF000000L, ColorPatternGenerator.checkerboardCellColor(1, 0))
        assertEquals(0xFFFFFFFFL, ColorPatternGenerator.checkerboardCellColor(1, 1))
    }
}
