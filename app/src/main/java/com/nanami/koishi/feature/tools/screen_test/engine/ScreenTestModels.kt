package com.nanami.koishi.feature.tools.screen_test.engine

data class DisplayModeSpec(
    val modeId: Int,
    val widthPx: Int,
    val heightPx: Int,
    val refreshRateHz: Float
)

data class ScreenDisplayInfo(
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val densityDpi: Int = 0,
    val densityScale: Float = 0f,
    val xdpi: Float = 0f,
    val ydpi: Float = 0f,
    val currentRefreshRateHz: Float = 0f,
    val activeModeId: Int? = null,
    val supportedModes: List<DisplayModeSpec> = emptyList()
)

data class SolidColorItem(
    val id: String,
    val argb: Long,
    val isDarkBackground: Boolean
)

enum class GrayscalePattern {
    GRAYSCALE_16,
    GRAYSCALE_32,
    RGB_GRADIENT,
    CHECKERBOARD
}

enum class BorderGridStyle {
    FULL_GRID_DIAGONAL,
    WHITE_GRID_DIAGONAL,
    EDGE_RULER_ONLY
}

enum class RgbChannel {
    RED,
    GREEN,
    BLUE
}

data class FrameMetricsSnapshot(
    val currentFps: Float = 0f,
    val averageFps: Float = 0f,
    val minFps: Float = 0f,
    val maxFps: Float = 0f,
    val lastFrameTimeMs: Float = 0f,
    val averageFrameTimeMs: Float = 0f,
    val frameTimesMs: List<Float> = emptyList(),
    val droppedFrameCount: Int = 0,
    val sampleCount: Int = 0
)
