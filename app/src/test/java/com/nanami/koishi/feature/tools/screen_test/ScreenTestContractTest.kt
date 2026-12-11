package com.nanami.koishi.feature.tools.screen_test

import com.nanami.koishi.core.data.repository.InMemoryToolRepository
import com.nanami.koishi.core.model.ToolCategory
import com.nanami.koishi.feature.tools.screen_test.engine.BorderGridStyle
import com.nanami.koishi.feature.tools.screen_test.engine.DisplayModeSpec
import com.nanami.koishi.feature.tools.screen_test.engine.GrayscalePattern
import com.nanami.koishi.feature.tools.screen_test.engine.ScreenDisplayInfo
import com.nanami.koishi.feature.tools.screen_test.engine.ScreenDisplayInfoProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTestContractTest {

    private class FakeDisplayInfoProvider(
        private var info: ScreenDisplayInfo = ScreenDisplayInfo(
            widthPx = 1080,
            heightPx = 2400,
            densityDpi = 440,
            densityScale = 2.75f,
            currentRefreshRateHz = 120f,
            activeModeId = 2,
            supportedModes = listOf(
                DisplayModeSpec(1, 1080, 2400, 60f),
                DisplayModeSpec(2, 1080, 2400, 120f)
            )
        )
    ) : ScreenDisplayInfoProvider {
        override fun collect(): ScreenDisplayInfo = info
    }

    @Test
    fun `registers screen_test tool in device category`() {
        val tool = InMemoryToolRepository().getToolById("screen_test")

        assertNotNull(tool)
        assertEquals(ToolCategory.DEVICE_APPS, tool?.category)
    }

    @Test
    fun `fullscreen state tracks active mode correctly`() {
        val vm = ScreenTestViewModel(FakeDisplayInfoProvider(), frameEmitIntervalNanos = 0L)
        assertNull(vm.uiState.value.activeMode)
        assertFalse(vm.uiState.value.isImmersiveFullscreen)

        vm.onEvent(ScreenTestUiEvent.OnEnterMode(ScreenTestMode.SOLID_COLOR))
        assertEquals(ScreenTestMode.SOLID_COLOR, vm.uiState.value.activeMode)
        assertTrue(vm.uiState.value.isImmersiveFullscreen)

        vm.onEvent(ScreenTestUiEvent.OnEnterMode(ScreenTestMode.REFRESH_RATE))
        assertEquals(ScreenTestMode.REFRESH_RATE, vm.uiState.value.activeMode)
        assertFalse(vm.uiState.value.isImmersiveFullscreen)

        vm.onEvent(ScreenTestUiEvent.OnExitMode)
        assertNull(vm.uiState.value.activeMode)
        assertFalse(vm.uiState.value.isImmersiveFullscreen)
        assertEquals(2, vm.uiState.value.completedCount)
    }

    @Test
    fun `solid color, pattern, and touch metrics update as expected`() {
        val vm = ScreenTestViewModel(FakeDisplayInfoProvider(), frameEmitIntervalNanos = 0L)

        vm.onEvent(ScreenTestUiEvent.OnEnterMode(ScreenTestMode.SOLID_COLOR))
        assertEquals("red", vm.uiState.value.currentSolidColor.id)
        vm.onEvent(ScreenTestUiEvent.OnNextSolidColor)
        assertEquals("green", vm.uiState.value.currentSolidColor.id)
        vm.onEvent(ScreenTestUiEvent.OnPreviousSolidColor)
        assertEquals("red", vm.uiState.value.currentSolidColor.id)

        vm.onEvent(ScreenTestUiEvent.OnEnterMode(ScreenTestMode.GRAYSCALE_GRADIENT))
        assertEquals(GrayscalePattern.GRAYSCALE_16, vm.uiState.value.grayscalePattern)
        vm.onEvent(ScreenTestUiEvent.OnNextGrayscalePattern)
        assertEquals(GrayscalePattern.GRAYSCALE_32, vm.uiState.value.grayscalePattern)

        vm.onEvent(ScreenTestUiEvent.OnEnterMode(ScreenTestMode.BORDER_GRID))
        assertEquals(BorderGridStyle.FULL_GRID_DIAGONAL, vm.uiState.value.borderGridStyle)
        vm.onEvent(ScreenTestUiEvent.OnNextBorderGridStyle)
        assertEquals(BorderGridStyle.WHITE_GRID_DIAGONAL, vm.uiState.value.borderGridStyle)

        vm.onEvent(ScreenTestUiEvent.OnEnterMode(ScreenTestMode.MULTI_TOUCH))
        vm.onEvent(ScreenTestUiEvent.OnTouchCountChanged(4))
        assertEquals(4, vm.uiState.value.activeTouchCount)
        assertEquals(4, vm.uiState.value.maxTouchCount)
        vm.onEvent(ScreenTestUiEvent.OnTouchCountChanged(2))
        assertEquals(2, vm.uiState.value.activeTouchCount)
        assertEquals(4, vm.uiState.value.maxTouchCount)

        vm.onEvent(ScreenTestUiEvent.OnResetMultiTouch)
        assertEquals(0, vm.uiState.value.activeTouchCount)
        assertEquals(0, vm.uiState.value.maxTouchCount)
    }

    @Test
    fun `refresh rate frames update metrics and reset clears them`() {
        val vm = ScreenTestViewModel(FakeDisplayInfoProvider(), frameEmitIntervalNanos = 0L)
        vm.onEvent(ScreenTestUiEvent.OnEnterMode(ScreenTestMode.REFRESH_RATE))

        vm.onEvent(ScreenTestUiEvent.OnFrameTimestamp(1_000_000_000L))
        vm.onEvent(ScreenTestUiEvent.OnFrameTimestamp(1_008_333_333L))
        vm.onEvent(ScreenTestUiEvent.OnFrameTimestamp(1_016_666_666L))

        val metrics = vm.uiState.value.frameMetrics
        assertEquals(2, metrics.sampleCount)
        assertEquals(120f, metrics.currentFps, 0.5f)

        vm.onEvent(ScreenTestUiEvent.OnResetFrameMetrics)
        assertEquals(0, vm.uiState.value.frameMetrics.sampleCount)
    }
}
