package com.nanami.koishi.feature.tools.screen_test.components

import android.view.Choreographer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.foundation.KlickSectionHeader
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.feature.tools.screen_test.engine.DisplayModeSpec
import com.nanami.koishi.feature.tools.screen_test.engine.FrameMetricsSnapshot
import com.nanami.koishi.feature.tools.screen_test.engine.ScreenDisplayFormatters
import com.nanami.koishi.feature.tools.screen_test.engine.ScreenDisplayInfo
import java.util.Locale
import kotlin.math.abs

private enum class MotionSpeedPreset(val speedDpPerSec: Float) {
    SLOW(180f),
    STANDARD(340f),
    FAST(560f)
}

@Composable
fun RefreshRateTestView(
    displayInfo: ScreenDisplayInfo,
    frameMetrics: FrameMetricsSnapshot,
    onFrameTimestamp: (Long) -> Unit,
    onResetMetrics: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val lifecycleOwner = LocalLifecycleOwner.current

    var frameClockNanos by remember { mutableLongStateOf(0L) }
    var isMotionPaused by remember { mutableStateOf(false) }
    var speedPreset by remember { mutableStateOf(MotionSpeedPreset.STANDARD) }
    val latestOnFrame by rememberUpdatedState(onFrameTimestamp)

    DisposableEffect(lifecycleOwner) {
        val choreographer = Choreographer.getInstance()
        var active = false

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!active) return
                frameClockNanos = frameTimeNanos
                latestOnFrame(frameTimeNanos)
                choreographer.postFrameCallback(this)
            }
        }

        fun startLoop() {
            if (!active) {
                active = true
                choreographer.postFrameCallback(callback)
            }
        }

        fun stopLoop() {
            if (active) {
                active = false
                choreographer.removeFrameCallback(callback)
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> startLoop()
                Lifecycle.Event.ON_STOP -> stopLoop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            startLoop()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopLoop()
        }
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.screen_test_mode_refresh_title),
                onNavigateBack = onExit,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.screen_test_refresh_reset),
                        onClick = onResetMetrics
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 720.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.pageMargin,
                    end = spacing.pageMargin + shadowOffset,
                    top = spacing.gutterMd,
                    bottom = spacing.gutterXl + shadowOffset + navBarsBottom
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                item(key = "fps_summary") {
                    FpsSummaryCard(
                        displayInfo = displayInfo,
                        frameMetrics = frameMetrics
                    )
                }

                item(key = "frame_time_chart") {
                    FrameTimeChartCard(
                        nominalRefreshRateHz = displayInfo.currentRefreshRateHz,
                        frameMetrics = frameMetrics
                    )
                }

                item(key = "motion_track") {
                    MotionSmoothnessCard(
                        frameClockNanos = frameClockNanos,
                        isPaused = isMotionPaused,
                        speedPreset = speedPreset,
                        onTogglePause = { isMotionPaused = !isMotionPaused },
                        onSelectSpeed = { speedPreset = it }
                    )
                }

                item(key = "supported_modes") {
                    SupportedDisplayModesCard(
                        displayInfo = displayInfo
                    )
                }
            }
        }
    }
}

@Composable
private fun FpsSummaryCard(
    displayInfo: ScreenDisplayInfo,
    frameMetrics: FrameMetricsSnapshot
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val reportedHz = ScreenDisplayFormatters.formatRefreshRateHz(displayInfo.currentRefreshRateHz)

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        shadowEnabled = true,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickIconBadge(
                        icon = Icons.Rounded.Speed,
                        accent = KlickAccent.Mint,
                        size = 42.dp,
                        iconSize = 22.dp,
                        bordered = true
                    )
                    Spacer(modifier = Modifier.width(spacing.gutterMd))
                    Column {
                        KlickText(
                            text = stringResource(R.string.screen_test_refresh_live_fps),
                            style = KlickTextStyle.LabelMedium,
                            muted = true
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            KlickText(
                                text = ScreenDisplayFormatters.formatFpsValue(frameMetrics.currentFps),
                                style = KlickTextStyle.HeadlineLarge,
                                color = colors.onSurface,
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum"
                            )
                            Spacer(modifier = Modifier.width(spacing.gutterXs))
                            KlickText(
                                text = "FPS",
                                style = KlickTextStyle.LabelMedium,
                                muted = true,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                }
                KlickStatusBadge(
                    text = stringResource(R.string.screen_test_refresh_system_badge, reportedHz),
                    accent = KlickAccent.Purple
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                RefreshMetricPill(
                    label = stringResource(R.string.screen_test_refresh_avg_frame_time),
                    value = ScreenDisplayFormatters.formatFrameTimeMs(frameMetrics.averageFrameTimeMs),
                    modifier = Modifier.weight(1f)
                )
                RefreshMetricPill(
                    label = stringResource(R.string.screen_test_refresh_min_max_fps),
                    value = if (frameMetrics.sampleCount > 0) {
                        String.format(Locale.US, "%.0f / %.0f", frameMetrics.minFps, frameMetrics.maxFps)
                    } else {
                        "--"
                    },
                    modifier = Modifier.weight(1f)
                )
                RefreshMetricPill(
                    label = stringResource(R.string.screen_test_refresh_dropped),
                    value = frameMetrics.droppedFrameCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RefreshMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier,
        shape = KlickTheme.shapes.small,
        backgroundColor = colors.surfaceSubtle,
        borderColor = colors.divider,
        shadowEnabled = false,
        contentPadding = PaddingValues(horizontal = spacing.gutterSm, vertical = spacing.gutterSm)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            KlickText(
                text = label,
                style = KlickTextStyle.LabelSmall,
                muted = true,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            KlickText(
                text = value,
                style = KlickTextStyle.LabelLarge,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FrameTimeChartCard(
    nominalRefreshRateHz: Float,
    frameMetrics: FrameMetricsSnapshot
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val safeNominalHz = if (nominalRefreshRateHz >= 15f) nominalRefreshRateHz else 60f
    val targetFrameMs = 1000f / safeNominalHz
    val chartMaxMs = (targetFrameMs * 2.5f).coerceAtLeast(33.3f)
    val normalBarColor = KlickAccent.Mint.resolve(colors)
    val droppedBarColor = KlickAccent.Coral.resolve(colors)
    val guideColor = colors.onSurfaceMuted.copy(alpha = 0.5f)

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        shadowEnabled = true,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KlickText(
                    text = stringResource(R.string.screen_test_refresh_frame_time_title),
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface
                )
                KlickText(
                    text = stringResource(R.string.screen_test_refresh_target_ms, targetFrameMs),
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(KlickTheme.shapes.small)
                    .background(colors.surfaceSubtle)
                    .border(
                        width = KlickTheme.elevation.borderWidth,
                        color = colors.divider,
                        shape = KlickTheme.shapes.small
                    )
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val targetY = (1f - (targetFrameMs / chartMaxMs).coerceIn(0f, 1f)) * size.height
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, targetY),
                        end = Offset(size.width, targetY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )

                    val samples = frameMetrics.frameTimesMs
                    if (samples.isNotEmpty()) {
                        val slotCount = 90
                        val barSlotWidth = size.width / slotCount
                        val barWidth = (barSlotWidth * 0.72f).coerceAtLeast(1.5f)
                        val startOffset = (slotCount - samples.size).coerceAtLeast(0)

                        samples.forEachIndexed { idx, ms ->
                            val x = (startOffset + idx) * barSlotWidth
                            val heightFraction = (ms / chartMaxMs).coerceIn(0.04f, 1f)
                            val barHeight = heightFraction * size.height
                            val isDropped = ms > targetFrameMs * 1.5f
                            drawRoundRect(
                                color = if (isDropped) droppedBarColor else normalBarColor,
                                topLeft = Offset(x, size.height - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KlickText(
                    text = stringResource(
                        R.string.screen_test_refresh_last_frame,
                        ScreenDisplayFormatters.formatFrameTimeMs(frameMetrics.lastFrameTimeMs)
                    ),
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
                KlickText(
                    text = stringResource(R.string.screen_test_refresh_sample_count, frameMetrics.sampleCount),
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
            }
        }
    }
}

@Composable
private fun MotionSmoothnessCard(
    frameClockNanos: Long,
    isPaused: Boolean,
    speedPreset: MotionSpeedPreset,
    onTogglePause: () -> Unit,
    onSelectSpeed: (MotionSpeedPreset) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val fullRateColor = KlickAccent.Mint.resolve(colors)
    val halfRateColor = KlickAccent.Yellow.resolve(colors)
    val speedOptions = remember { MotionSpeedPreset.entries.toList() }

    val slowLabel = stringResource(R.string.screen_test_speed_slow)
    val standardLabel = stringResource(R.string.screen_test_speed_standard)
    val fastLabel = stringResource(R.string.screen_test_speed_fast)

    var frozenClockNanos by remember { mutableLongStateOf(0L) }
    var lastHalfRateNanos by remember { mutableLongStateOf(0L) }
    var halfRateToggle by remember { mutableStateOf(true) }

    val activeNanos = if (isPaused) {
        frozenClockNanos
    } else {
        frozenClockNanos = frameClockNanos
        frameClockNanos
    }

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        shadowEnabled = true,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    KlickText(
                        text = stringResource(R.string.screen_test_refresh_motion_title),
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    KlickText(
                        text = stringResource(R.string.screen_test_refresh_motion_desc),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickButton(
                    text = stringResource(
                        if (isPaused) R.string.screen_test_refresh_resume else R.string.screen_test_refresh_pause
                    ),
                    variant = KlickButtonVariant.Surface,
                    leadingIcon = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = onTogglePause
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(KlickTheme.shapes.small)
                    .background(Color(0xFF0D1017))
                    .border(
                        width = KlickTheme.elevation.borderWidth,
                        color = colors.outline,
                        shape = KlickTheme.shapes.small
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val blockWidth = 42.dp.toPx()
                    val blockHeight = 28.dp.toPx()
                    val travelRange = (size.width - blockWidth - 24.dp.toPx()).coerceAtLeast(1f)
                    val speedPxPerSec = speedPreset.speedDpPerSec.dp.toPx()
                    val startX = 12.dp.toPx()

                    val tickCount = 12
                    for (i in 1 until tickCount) {
                        val tickX = size.width * (i.toFloat() / tickCount)
                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
                            start = Offset(tickX, 0f),
                            end = Offset(tickX, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val rawSeconds = if (activeNanos > 0L) activeNanos / 1_000_000_000.0 else 0.0
                    val fullPos = pingPongOffset(rawSeconds * speedPxPerSec, travelRange)

                    if (!isPaused && activeNanos > 0L) {
                        if (abs(activeNanos - lastHalfRateNanos) >= 1L) {
                            halfRateToggle = !halfRateToggle
                            if (halfRateToggle) {
                                lastHalfRateNanos = activeNanos
                            }
                        }
                    } else if (lastHalfRateNanos == 0L) {
                        lastHalfRateNanos = activeNanos
                    }

                    val halfSeconds = if (lastHalfRateNanos > 0L) lastHalfRateNanos / 1_000_000_000.0 else rawSeconds
                    val halfPos = pingPongOffset(halfSeconds * speedPxPerSec, travelRange)

                    val lane1Y = (size.height * 0.28f) - blockHeight / 2f
                    val lane2Y = (size.height * 0.72f) - blockHeight / 2f

                    drawRoundRect(
                        color = fullRateColor,
                        topLeft = Offset(startX + fullPos, lane1Y),
                        size = Size(blockWidth, blockHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = halfRateColor,
                        topLeft = Offset(startX + halfPos, lane2Y),
                        size = Size(blockWidth, blockHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                LegendChip(color = fullRateColor, label = stringResource(R.string.screen_test_refresh_lane_full))
                LegendChip(color = halfRateColor, label = stringResource(R.string.screen_test_refresh_lane_half))
            }

            KlickSegmentedControl(
                options = speedOptions,
                selectedOption = speedPreset,
                onOptionSelected = onSelectSpeed,
                optionLabel = { preset ->
                    when (preset) {
                        MotionSpeedPreset.SLOW -> slowLabel
                        MotionSpeedPreset.STANDARD -> standardLabel
                        MotionSpeedPreset.FAST -> fastLabel
                    }
                },
                accent = KlickAccent.Purple
            )
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(KlickTheme.shapes.pill)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        KlickText(
            text = label,
            style = KlickTextStyle.LabelSmall,
            muted = true
        )
    }
}

@Composable
private fun SupportedDisplayModesCard(displayInfo: ScreenDisplayInfo) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val modes = displayInfo.supportedModes

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        KlickSectionHeader(
            title = stringResource(R.string.screen_test_refresh_modes_title)
        )

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.medium,
            backgroundColor = colors.surface,
            borderColor = colors.outline,
            shadowEnabled = true,
            contentPadding = PaddingValues(0.dp)
        ) {
            if (modes.isEmpty()) {
                KlickText(
                    text = stringResource(R.string.screen_test_refresh_modes_empty),
                    style = KlickTextStyle.BodyMedium,
                    muted = true,
                    modifier = Modifier.padding(spacing.gutterLg)
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { index, mode ->
                        DisplayModeRow(
                            mode = mode,
                            isActive = mode.modeId == displayInfo.activeModeId
                        )
                        if (index < modes.lastIndex) {
                            KlickDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DisplayModeRow(
    mode: DisplayModeSpec,
    isActive: Boolean
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val resolutionText = ScreenDisplayFormatters.formatResolution(mode.widthPx, mode.heightPx)
    val rateText = ScreenDisplayFormatters.formatRefreshRateHz(mode.refreshRateHz)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.gutterLg, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            KlickText(
                text = "$resolutionText @ $rateText",
                style = KlickTextStyle.BodyMedium,
                color = colors.onSurface,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum"
            )
            KlickText(
                text = stringResource(R.string.screen_test_refresh_mode_id, mode.modeId),
                style = KlickTextStyle.LabelSmall,
                muted = true
            )
        }
        if (isActive) {
            Spacer(modifier = Modifier.width(spacing.gutterSm))
            KlickStatusBadge(
                text = stringResource(R.string.screen_test_refresh_mode_active),
                accent = KlickAccent.Mint
            )
        }
    }
}

private fun pingPongOffset(distance: Double, range: Float): Float {
    if (range <= 0f) return 0f
    val period = range.toDouble() * 2.0
    val mod = distance % period
    val normalized = if (mod < 0.0) mod + period else mod
    return if (normalized <= range) normalized.toFloat() else (period - normalized).toFloat()
}
