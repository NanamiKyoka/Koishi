package com.nanami.koishi.feature.tools.screen_test

import androidx.lifecycle.ViewModel
import com.nanami.koishi.feature.tools.screen_test.engine.BorderGridStyle
import com.nanami.koishi.feature.tools.screen_test.engine.ColorPatternGenerator
import com.nanami.koishi.feature.tools.screen_test.engine.FrameMetricsSnapshot
import com.nanami.koishi.feature.tools.screen_test.engine.FrameRateTracker
import com.nanami.koishi.feature.tools.screen_test.engine.GrayscalePattern
import com.nanami.koishi.feature.tools.screen_test.engine.ScreenDisplayInfoProvider
import com.nanami.koishi.feature.tools.screen_test.engine.SolidColorSequence
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ScreenTestViewModel(
    private val displayInfoProvider: ScreenDisplayInfoProvider,
    private val frameEmitIntervalNanos: Long = DEFAULT_FRAME_EMIT_INTERVAL_NANOS
) : ViewModel() {

    private val frameRateTracker = FrameRateTracker()
    private var lastFrameEmitNanos: Long = Long.MIN_VALUE

    private val _uiState = MutableStateFlow(
        ScreenTestUiState(displayInfo = displayInfoProvider.collect())
    )
    val uiState: StateFlow<ScreenTestUiState> = _uiState.asStateFlow()

    fun onEvent(event: ScreenTestUiEvent) {
        when (event) {
            ScreenTestUiEvent.OnRefreshDisplayInfo -> {
                _uiState.update { it.copy(displayInfo = displayInfoProvider.collect()) }
            }

            is ScreenTestUiEvent.OnToggleAutoMaxBrightness -> {
                _uiState.update { it.copy(autoMaxBrightness = event.enabled) }
            }

            is ScreenTestUiEvent.OnEnterMode -> enterMode(event.mode)

            ScreenTestUiEvent.OnExitMode -> {
                _uiState.update {
                    it.copy(
                        activeMode = null,
                        activeTouchCount = 0
                    )
                }
            }

            ScreenTestUiEvent.OnNextSolidColor -> {
                _uiState.update { state ->
                    state.copy(
                        solidColorIndex = SolidColorSequence.nextIndex(
                            currentIndex = state.solidColorIndex,
                            totalCount = state.solidColorTotal
                        )
                    )
                }
            }

            ScreenTestUiEvent.OnPreviousSolidColor -> {
                _uiState.update { state ->
                    state.copy(
                        solidColorIndex = SolidColorSequence.previousIndex(
                            currentIndex = state.solidColorIndex,
                            totalCount = state.solidColorTotal
                        )
                    )
                }
            }

            ScreenTestUiEvent.OnNextGrayscalePattern -> {
                _uiState.update { state ->
                    state.copy(
                        grayscalePattern = ColorPatternGenerator.nextPattern(state.grayscalePattern)
                    )
                }
            }

            ScreenTestUiEvent.OnNextBorderGridStyle -> {
                _uiState.update { state ->
                    state.copy(
                        borderGridStyle = ColorPatternGenerator.nextBorderGridStyle(state.borderGridStyle)
                    )
                }
            }

            is ScreenTestUiEvent.OnTouchCountChanged -> {
                val safeCount = event.currentCount.coerceAtLeast(0)
                _uiState.update { state ->
                    state.copy(
                        activeTouchCount = safeCount,
                        maxTouchCount = maxOf(state.maxTouchCount, safeCount)
                    )
                }
            }

            ScreenTestUiEvent.OnResetMultiTouch -> {
                _uiState.update { state ->
                    state.copy(
                        activeTouchCount = 0,
                        maxTouchCount = 0
                    )
                }
            }

            is ScreenTestUiEvent.OnFrameTimestamp -> handleFrameTimestamp(event.frameTimeNanos)

            ScreenTestUiEvent.OnResetFrameMetrics -> {
                val nominalHz = _uiState.value.displayInfo.currentRefreshRateHz
                frameRateTracker.reset(nominalHz)
                lastFrameEmitNanos = Long.MIN_VALUE
                _uiState.update { it.copy(frameMetrics = FrameMetricsSnapshot()) }
            }
        }
    }

    private fun enterMode(mode: ScreenTestMode) {
        val latestDisplayInfo = displayInfoProvider.collect()
        if (mode == ScreenTestMode.REFRESH_RATE) {
            frameRateTracker.reset(latestDisplayInfo.currentRefreshRateHz)
            lastFrameEmitNanos = Long.MIN_VALUE
        }
        _uiState.update { state ->
            state.copy(
                displayInfo = latestDisplayInfo,
                activeMode = mode,
                completedModes = state.completedModes + mode,
                solidColorIndex = if (mode == ScreenTestMode.SOLID_COLOR) 0 else state.solidColorIndex,
                grayscalePattern = if (mode == ScreenTestMode.GRAYSCALE_GRADIENT) {
                    GrayscalePattern.GRAYSCALE_16
                } else {
                    state.grayscalePattern
                },
                borderGridStyle = if (mode == ScreenTestMode.BORDER_GRID) {
                    BorderGridStyle.FULL_GRID_DIAGONAL
                } else {
                    state.borderGridStyle
                },
                activeTouchCount = if (mode == ScreenTestMode.MULTI_TOUCH) 0 else state.activeTouchCount,
                frameMetrics = if (mode == ScreenTestMode.REFRESH_RATE) {
                    FrameMetricsSnapshot()
                } else {
                    state.frameMetrics
                }
            )
        }
    }

    private fun handleFrameTimestamp(frameTimeNanos: Long) {
        val snapshot = frameRateTracker.onFrame(frameTimeNanos)
        if (snapshot.sampleCount == 0) return
        val shouldEmit = frameEmitIntervalNanos <= 0L ||
            lastFrameEmitNanos == Long.MIN_VALUE ||
            (frameTimeNanos - lastFrameEmitNanos) >= frameEmitIntervalNanos
        if (shouldEmit) {
            lastFrameEmitNanos = frameTimeNanos
            _uiState.update { it.copy(frameMetrics = snapshot) }
        }
    }

    companion object {
        const val DEFAULT_FRAME_EMIT_INTERVAL_NANOS = 80_000_000L
    }
}
