package com.nanami.koishi.feature.tools.screen_test.engine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object ScreenDisplayFormatters {

    fun formatResolution(widthPx: Int, heightPx: Int): String {
        if (widthPx <= 0 || heightPx <= 0) return "--"
        return "$widthPx × $heightPx"
    }

    fun formatAspectRatio(widthPx: Int, heightPx: Int): String {
        if (widthPx <= 0 || heightPx <= 0) return "--"
        val divisor = gcd(widthPx, heightPx)
        val w = widthPx / divisor
        val h = heightPx / divisor
        return if (w < h) "$h:$w" else "$w:$h"
    }

    fun formatRefreshRateHz(hz: Float): String {
        if (!hz.isFinite() || hz <= 0f) return "--"
        val rounded = hz.roundToInt()
        return if (abs(hz - rounded) < 0.15f) {
            "$rounded Hz"
        } else {
            String.format(Locale.US, "%.1f Hz", hz)
        }
    }

    fun formatDensity(densityDpi: Int, densityScale: Float): String {
        if (densityDpi <= 0) return "--"
        return if (densityScale > 0f) {
            String.format(Locale.US, "%d dpi (%.2fx)", densityDpi, densityScale)
        } else {
            "$densityDpi dpi"
        }
    }

    fun distinctRefreshRates(modes: List<DisplayModeSpec>): List<Float> {
        return modes
            .map { it.refreshRateHz }
            .filter { it.isFinite() && it > 0f }
            .distinctBy { (it * 10f).roundToInt() }
            .sorted()
    }

    fun formatFpsValue(fps: Float): String {
        if (!fps.isFinite() || fps <= 0f) return "--"
        return String.format(Locale.US, "%.1f", fps)
    }

    fun formatFrameTimeMs(ms: Float): String {
        if (!ms.isFinite() || ms <= 0f) return "--"
        return String.format(Locale.US, "%.2f ms", ms)
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = a
        var y = b
        while (y != 0) {
            val t = x % y
            x = y
            y = t
        }
        return x.coerceAtLeast(1)
    }
}
