package com.nanami.koishi.feature.tools.screen_test.engine

import kotlin.math.roundToInt

object ColorPatternGenerator {

    fun generateGrayscaleSteps(steps: Int): List<Long> {
        if (steps <= 1) return listOf(0xFF000000L)
        return List(steps) { index ->
            val channel = ((index * 255.0) / (steps - 1)).roundToInt().coerceIn(0, 255)
            (0xFFL shl 24) or
                (channel.toLong() shl 16) or
                (channel.toLong() shl 8) or
                channel.toLong()
        }
    }

    fun generateChannelGradientStops(channel: RgbChannel): Pair<Long, Long> {
        val endColor = when (channel) {
            RgbChannel.RED -> 0xFFFF0000L
            RgbChannel.GREEN -> 0xFF00FF00L
            RgbChannel.BLUE -> 0xFF0000FFL
        }
        return 0xFF000000L to endColor
    }

    fun nextPattern(current: GrayscalePattern): GrayscalePattern {
        val entries = GrayscalePattern.entries
        val nextOrdinal = (current.ordinal + 1) % entries.size
        return entries[nextOrdinal]
    }

    fun nextBorderGridStyle(current: BorderGridStyle): BorderGridStyle {
        val entries = BorderGridStyle.entries
        val nextOrdinal = (current.ordinal + 1) % entries.size
        return entries[nextOrdinal]
    }

    fun checkerboardCellColor(row: Int, col: Int): Long {
        return if ((row + col) % 2 == 0) 0xFFFFFFFFL else 0xFF000000L
    }
}
