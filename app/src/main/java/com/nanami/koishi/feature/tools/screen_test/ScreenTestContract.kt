package com.nanami.koishi.feature.tools.screen_test

import androidx.annotation.StringRes
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.screen_test.engine.BorderGridStyle
import com.nanami.koishi.feature.tools.screen_test.engine.FrameMetricsSnapshot
import com.nanami.koishi.feature.tools.screen_test.engine.GrayscalePattern
import com.nanami.koishi.feature.tools.screen_test.engine.ScreenDisplayInfo
import com.nanami.koishi.feature.tools.screen_test.engine.SolidColorItem
import com.nanami.koishi.feature.tools.screen_test.engine.SolidColorSequence

enum class ScreenTestMode(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val isImmersiveFullscreen: Boolean
) {
    SOLID_COLOR(
        titleRes = R.string.screen_test_mode_solid_title,
        descriptionRes = R.string.screen_test_mode_solid_desc,
        isImmersiveFullscreen = true
    ),
    GRAYSCALE_GRADIENT(
        titleRes = R.string.screen_test_mode_grayscale_title,
        descriptionRes = R.string.screen_test_mode_grayscale_desc,
        isImmersiveFullscreen = true
    ),
    MULTI_TOUCH(
        titleRes = R.string.screen_test_mode_touch_title,
        descriptionRes = R.string.screen_test_mode_touch_desc,
        isImmersiveFullscreen = true
    ),
    REFRESH_RATE(
        titleRes = R.string.screen_test_mode_refresh_title,
        descriptionRes = R.string.screen_test_mode_refresh_desc,
        isImmersiveFullscreen = false
    ),
    BORDER_GRID(
        titleRes = R.string.screen_test_mode_grid_title,
        descriptionRes = R.string.screen_test_mode_grid_desc,
        isImmersiveFullscreen = true
    )
}

data class ScreenTestUiState(
    val displayInfo: ScreenDisplayInfo = ScreenDisplayInfo(),
    val activeMode: ScreenTestMode? = null,
    val autoMaxBrightness: Boolean = true,
    val solidColorIndex: Int = 0,
    val solidColorTotal: Int = SolidColorSequence.totalCount,
    val grayscalePattern: GrayscalePattern = GrayscalePattern.GRAYSCALE_16,
    val borderGridStyle: BorderGridStyle = BorderGridStyle.FULL_GRID_DIAGONAL,
    val activeTouchCount: Int = 0,
    val maxTouchCount: Int = 0,
    val frameMetrics: FrameMetricsSnapshot = FrameMetricsSnapshot(),
    val completedModes: Set<ScreenTestMode> = emptySet()
) {
    val isImmersiveFullscreen: Boolean
        get() = activeMode?.isImmersiveFullscreen == true

    val currentSolidColor: SolidColorItem
        get() = SolidColorSequence.colorAt(solidColorIndex)

    val solidColorProgress: Float
        get() = SolidColorSequence.progressFraction(solidColorIndex, solidColorTotal)

    val completedCount: Int
        get() = completedModes.size
}

sealed interface ScreenTestUiEvent {
    data object OnRefreshDisplayInfo : ScreenTestUiEvent
    data class OnToggleAutoMaxBrightness(val enabled: Boolean) : ScreenTestUiEvent
    data class OnEnterMode(val mode: ScreenTestMode) : ScreenTestUiEvent
    data object OnExitMode : ScreenTestUiEvent
    data object OnNextSolidColor : ScreenTestUiEvent
    data object OnPreviousSolidColor : ScreenTestUiEvent
    data object OnNextGrayscalePattern : ScreenTestUiEvent
    data object OnNextBorderGridStyle : ScreenTestUiEvent
    data class OnTouchCountChanged(val currentCount: Int) : ScreenTestUiEvent
    data object OnResetMultiTouch : ScreenTestUiEvent
    data class OnFrameTimestamp(val frameTimeNanos: Long) : ScreenTestUiEvent
    data object OnResetFrameMetrics : ScreenTestUiEvent
}
