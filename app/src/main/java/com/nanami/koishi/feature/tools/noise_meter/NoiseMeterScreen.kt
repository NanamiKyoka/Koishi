package com.nanami.koishi.feature.tools.noise_meter

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.KlickButton
import com.nanami.klickui.components.KlickButtonVariant
import com.nanami.klickui.components.KlickEmptyState
import com.nanami.klickui.components.KlickScaffold
import com.nanami.klickui.components.KlickSurface
import com.nanami.klickui.components.KlickText
import com.nanami.klickui.components.KlickTextStyle
import com.nanami.klickui.components.KlickToastTone
import com.nanami.klickui.components.KlickTopBar
import com.nanami.klickui.components.composite.KlickLabeledSlider
import com.nanami.klickui.components.composite.KlickSegmentedControl
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.noise_meter.components.NoiseGauge
import com.nanami.koishi.feature.tools.noise_meter.components.NoiseStatCard
import com.nanami.koishi.feature.tools.noise_meter.components.color
import com.nanami.koishi.feature.tools.noise_meter.components.descriptionRes
import com.nanami.koishi.feature.tools.noise_meter.components.labelRes
import com.nanami.koishi.feature.tools.noise_meter.engine.FrequencyWeighting
import com.nanami.koishi.feature.tools.noise_meter.engine.NoiseConfig
import com.nanami.koishi.feature.tools.noise_meter.engine.TimeWeighting
import kotlinx.coroutines.launch

@Composable
fun NoiseMeterRoute(
    viewModel: NoiseMeterViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onEvent(NoiseMeterUiEvent.OnPermissionResult(granted))
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onEvent(NoiseMeterUiEvent.OnPermissionResult(granted))
    }

    val errorMessage = uiState.errorRes?.let { stringResource(it) }
    LaunchedEffect(uiState.errorRes, errorMessage) {
        if (errorMessage != null) {
            viewModel.onEvent(NoiseMeterUiEvent.OnDismissError)
            coroutineScope.launch {
                toastHost?.showToast(message = errorMessage, tone = KlickToastTone.Error)
            }
        }
    }

    NoiseMeterScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onRequestPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun NoiseMeterScreen(
    state: NoiseMeterUiState,
    onEvent: (NoiseMeterUiEvent) -> Unit,
    onRequestPermission: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val unit = "dB(${state.frequencyWeighting.name})"
    val levelColor = state.level.color()

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_noise_meter_name),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back)
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 720.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                if (state.hasPermission) {
                    MeasurementContent(
                        state = state,
                        unit = unit,
                        levelColor = levelColor,
                        onEvent = onEvent
                    )
                } else {
                    KlickEmptyState(
                        title = stringResource(R.string.noise_meter_permission_title),
                        subtitle = stringResource(R.string.noise_meter_permission_desc),
                        icon = Icons.Rounded.MicOff,
                        accent = KlickAccent.Coral,
                        actionText = stringResource(R.string.noise_meter_grant_permission),
                        actionVariant = KlickButtonVariant.Accent,
                        actionAccent = KlickAccent.Yellow,
                        onAction = onRequestPermission
                    )
                }

                SettingsCard(
                    calibrationOffsetDb = state.calibrationOffsetDb,
                    frequencyWeighting = state.frequencyWeighting,
                    timeWeighting = state.timeWeighting,
                    onEvent = onEvent
                )

                KlickText(
                    text = stringResource(R.string.noise_meter_reading_note),
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )

                Spacer(modifier = Modifier.height(spacing.gutterSm))
            }
        }
    }
}

@Composable
private fun MeasurementContent(
    state: NoiseMeterUiState,
    unit: String,
    levelColor: Color,
    onEvent: (NoiseMeterUiEvent) -> Unit
) {
    val spacing = KlickTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
    ) {
        KlickText(
            text = stringResource(R.string.noise_meter_approx_unit, unit),
            style = KlickTextStyle.LabelLarge,
            muted = true
        )

        Box(modifier = Modifier.widthIn(max = 300.dp)) {
            NoiseGauge(
                value = state.levelDb,
                fraction = if (state.hasReading) state.gaugeFraction else 0f,
                unit = unit,
                color = levelColor,
                isActive = state.hasReading,
                levelLabel = if (state.hasReading) stringResource(state.level.labelRes()) else ""
            )
        }

        KlickText(
            text = if (state.hasReading) {
                stringResource(state.level.descriptionRes())
            } else {
                stringResource(R.string.noise_meter_hint_idle)
            },
            style = KlickTextStyle.BodyMedium,
            muted = true
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            NoiseStatCard(
                label = stringResource(R.string.noise_meter_peak),
                value = formatValue(state, state.peakDb),
                unit = unit,
                icon = Icons.Rounded.ArrowUpward,
                accent = KlickAccent.Coral,
                modifier = Modifier.weight(1f)
            )
            NoiseStatCard(
                label = stringResource(R.string.noise_meter_minimum),
                value = formatValue(state, state.minimumDb),
                unit = unit,
                icon = Icons.Rounded.ArrowDownward,
                accent = KlickAccent.Mint,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            NoiseStatCard(
                label = stringResource(R.string.noise_meter_leq),
                value = formatValue(state, state.leqDb),
                unit = unit,
                icon = Icons.Rounded.Equalizer,
                accent = KlickAccent.Yellow,
                modifier = Modifier.weight(1f)
            )
            NoiseStatCard(
                label = stringResource(R.string.noise_meter_elapsed),
                value = formatDuration(state.elapsedMs),
                unit = "",
                icon = Icons.Rounded.Timer,
                accent = KlickAccent.Blue,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickButton(
                text = stringResource(
                    if (state.isMeasuring) R.string.noise_meter_stop else R.string.noise_meter_start
                ),
                variant = if (state.isMeasuring) KlickButtonVariant.Destructive else KlickButtonVariant.Accent,
                accent = KlickAccent.Mint,
                leadingIcon = if (state.isMeasuring) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                modifier = Modifier.weight(1f),
                onClick = {
                    if (state.isMeasuring) {
                        onEvent(NoiseMeterUiEvent.OnStop)
                    } else {
                        onEvent(NoiseMeterUiEvent.OnStart)
                    }
                }
            )
            KlickButton(
                text = stringResource(R.string.noise_meter_reset),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.Refresh,
                modifier = Modifier.weight(1f),
                onClick = { onEvent(NoiseMeterUiEvent.OnReset) }
            )
        }
    }
}

@Composable
private fun SettingsCard(
    calibrationOffsetDb: Double,
    frequencyWeighting: FrequencyWeighting,
    timeWeighting: TimeWeighting,
    onEvent: (NoiseMeterUiEvent) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val fastLabel = stringResource(R.string.noise_meter_time_fast)
    val slowLabel = stringResource(R.string.noise_meter_time_slow)

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)) {
                KlickLabeledSlider(
                    label = stringResource(R.string.noise_meter_calibration),
                    value = calibrationOffsetDb.toFloat(),
                    onValueChange = { onEvent(NoiseMeterUiEvent.OnCalibrationChange(it.toDouble())) },
                    valueRange = NoiseConfig.MIN_CALIBRATION_OFFSET_DB.toFloat()..
                        NoiseConfig.MAX_CALIBRATION_OFFSET_DB.toFloat(),
                    valueFormatter = { "%.1f dB".format(it) },
                    accent = KlickAccent.Mint
                )
                KlickText(
                    text = stringResource(R.string.noise_meter_calibration_hint),
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                KlickText(
                    text = stringResource(R.string.noise_meter_weighting),
                    style = KlickTextStyle.TitleMedium
                )
                KlickSegmentedControl(
                    options = FrequencyWeighting.entries,
                    selectedOption = frequencyWeighting,
                    onOptionSelected = { onEvent(NoiseMeterUiEvent.OnFrequencyWeightingChange(it)) },
                    optionLabel = { it.name },
                    accent = KlickAccent.Yellow
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                KlickText(
                    text = stringResource(R.string.noise_meter_time_weighting),
                    style = KlickTextStyle.TitleMedium
                )
                KlickSegmentedControl(
                    options = TimeWeighting.entries,
                    selectedOption = timeWeighting,
                    onOptionSelected = { onEvent(NoiseMeterUiEvent.OnTimeWeightingChange(it)) },
                    optionLabel = { weighting ->
                        when (weighting) {
                            TimeWeighting.FAST -> fastLabel
                            TimeWeighting.SLOW -> slowLabel
                        }
                    },
                    accent = KlickAccent.Mint
                )
            }
        }
    }
}

private fun formatValue(state: NoiseMeterUiState, value: Double): String =
    if (state.hasReading) value.toInt().toString() else "--"

private fun formatDuration(elapsedMs: Long): String {
    val totalSeconds = elapsedMs / 1000
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
