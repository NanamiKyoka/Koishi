package com.nanami.koishi.feature.tools.metal_detector

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.display.KlickBanner
import com.nanami.klickui.components.display.KlickBannerTone
import com.nanami.klickui.components.display.KlickKeyValueRow
import com.nanami.klickui.components.display.KlickKeyValueTable
import com.nanami.klickui.components.display.KlickStatCard
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.foundation.klickShadowSafeVerticalScroll
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.feature.tools.metal_detector.components.MagneticGauge
import com.nanami.koishi.feature.tools.metal_detector.components.MagneticWaveformChart
import com.nanami.koishi.feature.tools.metal_detector.engine.MetalDetectorSensorError
import java.util.Locale

@Composable
fun MetalDetectorRoute(
    viewModel: MetalDetectorViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val window = remember(context) { context.findActivity()?.window }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onEvent(MetalDetectorUiEvent.OnLifecycleResume)
                Lifecycle.Event.ON_PAUSE -> viewModel.onEvent(MetalDetectorUiEvent.OnLifecyclePause)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.onEvent(MetalDetectorUiEvent.OnLifecycleResume)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onEvent(MetalDetectorUiEvent.OnLifecyclePause)
        }
    }

    DisposableEffect(uiState.isCollecting, window) {
        if (!uiState.isCollecting || window == null) {
            onDispose { }
        } else {
            val hadKeepScreenOn =
                (window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
            if (!hadKeepScreenOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            onDispose {
                if (!hadKeepScreenOn) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }
    }

    LaunchedEffect(viewModel, context) {
        viewModel.vibrationEvents.collect {
            triggerAlertVibration(context)
        }
    }

    MetalDetectorScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun MetalDetectorScreen(
    state: MetalDetectorUiState,
    onEvent: (MetalDetectorUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset
    val unit = stringResource(R.string.metal_detector_unit_ut)

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_metal_detector_name),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back)
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 720.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .klickShadowSafeVerticalScroll(rememberScrollState(), shadowOffset)
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                state.sensorError?.let { error ->
                    SensorErrorBanner(
                        error = error,
                        onRetry = { onEvent(MetalDetectorUiEvent.OnRetry) }
                    )
                }

                MagneticGauge(
                    magnitudeUt = state.snapshot.magnitude,
                    gaugeFraction = state.gaugeFraction,
                    thresholdFraction = state.thresholdFraction,
                    alertThresholdUt = state.alertThresholdUt,
                    level = state.level,
                    hasReading = state.hasReading,
                    isPaused = state.isPaused
                )

                MagneticWaveformChart(
                    history = state.snapshot.history,
                    alertThresholdUt = state.alertThresholdUt,
                    level = state.level
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                ) {
                    KlickStatCard(
                        title = stringResource(R.string.metal_detector_stat_min),
                        value = formatUtValue(state.hasReading, state.snapshot.minMagnitude),
                        unit = unit,
                        icon = Icons.Rounded.ArrowDownward,
                        accent = KlickAccent.Mint,
                        modifier = Modifier.weight(1f)
                    )
                    KlickStatCard(
                        title = stringResource(R.string.metal_detector_stat_avg),
                        value = formatUtValue(state.hasReading, state.snapshot.avgMagnitude),
                        unit = unit,
                        icon = Icons.Rounded.Equalizer,
                        accent = KlickAccent.Blue,
                        modifier = Modifier.weight(1f)
                    )
                }

                KlickStatCard(
                    title = stringResource(R.string.metal_detector_stat_peak),
                    value = formatUtValue(state.hasReading, state.snapshot.peakMagnitude),
                    unit = unit,
                    icon = Icons.Rounded.ArrowUpward,
                    accent = KlickAccent.Coral,
                    modifier = Modifier.fillMaxWidth()
                )

                KlickKeyValueTable(
                    title = stringResource(R.string.metal_detector_axes_title),
                    rows = listOf(
                        KlickKeyValueRow(
                            key = stringResource(R.string.metal_detector_axis_x),
                            value = formatSignedAxis(state.hasReading, state.snapshot.x, unit)
                        ),
                        KlickKeyValueRow(
                            key = stringResource(R.string.metal_detector_axis_y),
                            value = formatSignedAxis(state.hasReading, state.snapshot.y, unit)
                        ),
                        KlickKeyValueRow(
                            key = stringResource(R.string.metal_detector_axis_z),
                            value = formatSignedAxis(state.hasReading, state.snapshot.z, unit)
                        )
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                ) {
                    KlickButton(
                        text = stringResource(
                            if (state.isPaused) R.string.metal_detector_resume else R.string.metal_detector_pause
                        ),
                        variant = if (state.isPaused) KlickButtonVariant.Accent else KlickButtonVariant.Surface,
                        accent = KlickAccent.Purple,
                        leadingIcon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        enabled = state.sensorError != MetalDetectorSensorError.NO_MAGNETOMETER,
                        modifier = Modifier.weight(1f),
                        onClick = { onEvent(MetalDetectorUiEvent.OnTogglePause) }
                    )
                    KlickButton(
                        text = stringResource(R.string.metal_detector_reset_peak),
                        variant = KlickButtonVariant.Surface,
                        leadingIcon = Icons.Rounded.Refresh,
                        enabled = state.hasReading,
                        modifier = Modifier.weight(1f),
                        onClick = { onEvent(MetalDetectorUiEvent.OnResetPeak) }
                    )
                }

                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = colors.surface,
                    contentPadding = PaddingValues(spacing.gutterLg)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                    ) {
                        KlickLabeledSlider(
                            label = stringResource(R.string.metal_detector_threshold_label),
                            value = state.alertThresholdUt,
                            onValueChange = { onEvent(MetalDetectorUiEvent.OnThresholdChange(it)) },
                            valueRange = MetalDetectorUiState.MIN_THRESHOLD_UT..MetalDetectorUiState.MAX_THRESHOLD_UT,
                            steps = 31,
                            valueFormatter = { "${it.toInt()} $unit" },
                            accent = KlickAccent.Coral
                        )

                        KlickDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = spacing.gutterMd),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                KlickText(
                                    text = stringResource(R.string.metal_detector_vibration_title),
                                    style = KlickTextStyle.TitleMedium
                                )
                                KlickText(
                                    text = stringResource(R.string.metal_detector_vibration_desc),
                                    style = KlickTextStyle.LabelSmall,
                                    muted = true
                                )
                            }
                            KlickSwitch(
                                checked = state.vibrationEnabled,
                                onCheckedChange = { onEvent(MetalDetectorUiEvent.OnVibrationToggle(it)) },
                                checkedAccent = KlickAccent.Purple
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.gutterSm))
            }
        }
    }
}

@Composable
private fun SensorErrorBanner(
    error: MetalDetectorSensorError,
    onRetry: () -> Unit
) {
    when (error) {
        MetalDetectorSensorError.NO_MAGNETOMETER -> {
            KlickBanner(
                title = stringResource(R.string.metal_detector_error_no_sensor_title),
                message = stringResource(R.string.metal_detector_error_no_sensor_desc),
                tone = KlickBannerTone.Error,
                icon = Icons.Rounded.SensorsOff
            )
        }

        MetalDetectorSensorError.REGISTRATION_FAILED -> {
            KlickBanner(
                title = stringResource(R.string.metal_detector_error_register_title),
                message = stringResource(R.string.metal_detector_error_register_desc),
                tone = KlickBannerTone.Error,
                icon = Icons.Rounded.Warning,
                actionLabel = stringResource(R.string.metal_detector_retry),
                onAction = onRetry
            )
        }

        MetalDetectorSensorError.TIMEOUT -> {
            KlickBanner(
                title = stringResource(R.string.metal_detector_error_timeout_title),
                message = stringResource(R.string.metal_detector_error_timeout_desc),
                tone = KlickBannerTone.Warning,
                icon = Icons.Rounded.Warning,
                actionLabel = stringResource(R.string.metal_detector_retry),
                onAction = onRetry
            )
        }
    }
}

private fun formatUtValue(hasReading: Boolean, value: Float): String =
    if (hasReading) String.format(Locale.US, "%.1f", value) else "--"

private fun formatSignedAxis(hasReading: Boolean, value: Float, unit: String): String =
    if (hasReading) String.format(Locale.US, "%+.1f %s", value, unit) else "--"

private fun triggerAlertVibration(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator?.vibrate(
                VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(
                VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        }
    } catch (_: Exception) {
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
