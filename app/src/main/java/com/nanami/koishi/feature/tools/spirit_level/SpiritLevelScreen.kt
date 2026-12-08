package com.nanami.koishi.feature.tools.spirit_level

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.KlickButton
import com.nanami.klickui.components.KlickButtonVariant
import com.nanami.klickui.components.KlickIconBadge
import com.nanami.klickui.components.KlickScaffold
import com.nanami.klickui.components.KlickSurface
import com.nanami.klickui.components.KlickText
import com.nanami.klickui.components.KlickTextStyle
import com.nanami.klickui.components.KlickTopBar
import com.nanami.klickui.components.composite.KlickKeyValueRow
import com.nanami.klickui.components.composite.KlickKeyValueTable
import com.nanami.klickui.components.composite.KlickSegmentedControl
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.feature.tools.spirit_level.components.BubbleLevel
import com.nanami.koishi.feature.tools.spirit_level.components.InclineGauge
import com.nanami.koishi.feature.tools.spirit_level.engine.LevelMode

@Composable
fun SpiritLevelRoute(
    viewModel: SpiritLevelViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current

    DisposableEffect(viewModel, view) {
        val previousKeepScreenOn = view.keepScreenOn
        view.keepScreenOn = true
        viewModel.onEvent(SpiritLevelUiEvent.OnStart)
        onDispose {
            viewModel.onEvent(SpiritLevelUiEvent.OnStop)
            view.keepScreenOn = previousKeepScreenOn
        }
    }

    SpiritLevelScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun SpiritLevelScreen(
    state: SpiritLevelUiState,
    onEvent: (SpiritLevelUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val surfaceModeLabel = stringResource(R.string.spirit_level_mode_surface)
    val inclineModeLabel = stringResource(R.string.spirit_level_mode_incline)

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_spirit_level_name),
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                if (!state.isSupported) {
                    SpiritLevelStatusCard(
                        state = state.copy(errorRes = R.string.spirit_level_sensor_unavailable)
                    )
                } else {
                    KlickSegmentedControl(
                        options = LevelMode.entries,
                        selectedOption = state.mode,
                        onOptionSelected = { onEvent(SpiritLevelUiEvent.OnModeChange(it)) },
                        optionLabel = { mode ->
                            when (mode) {
                                LevelMode.SURFACE -> surfaceModeLabel
                                LevelMode.INCLINE -> inclineModeLabel
                            }
                        },
                        accent = KlickAccent.Purple
                    )

                    when (state.mode) {
                        LevelMode.SURFACE -> BubbleLevel(state = state)
                        LevelMode.INCLINE -> InclineGauge(state = state)
                    }

                    SpiritLevelStatusCard(state = state)

                    KlickKeyValueTable(
                        title = stringResource(R.string.spirit_level_reading_title),
                        rows = listOf(
                            KlickKeyValueRow(
                                key = stringResource(R.string.spirit_level_pitch),
                                value = stringResource(
                                    R.string.spirit_level_angle_format,
                                    state.frame.pitchDeg
                                )
                            ),
                            KlickKeyValueRow(
                                key = stringResource(R.string.spirit_level_roll),
                                value = stringResource(
                                    R.string.spirit_level_angle_format,
                                    state.frame.rollDeg
                                )
                            ),
                            KlickKeyValueRow(
                                key = stringResource(R.string.spirit_level_tilt_angle),
                                value = stringResource(
                                    R.string.spirit_level_angle_format,
                                    state.frame.tiltDeg
                                )
                            ),
                            KlickKeyValueRow(
                                key = stringResource(R.string.spirit_level_calibration_state),
                                value = stringResource(
                                    if (state.hasCalibration) {
                                        R.string.spirit_level_calibrated
                                    } else {
                                        R.string.spirit_level_not_calibrated
                                    }
                                ),
                                monospaceValue = false
                            )
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                    ) {
                        KlickButton(
                            text = stringResource(R.string.spirit_level_calibrate),
                            variant = KlickButtonVariant.Accent,
                            accent = KlickAccent.Purple,
                            leadingIcon = Icons.Rounded.Straighten,
                            modifier = Modifier.weight(1f),
                            onClick = { onEvent(SpiritLevelUiEvent.OnCalibrate) }
                        )
                        KlickButton(
                            text = stringResource(R.string.spirit_level_reset),
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.Refresh,
                            modifier = Modifier.weight(1f),
                            onClick = { onEvent(SpiritLevelUiEvent.OnResetCalibration) }
                        )
                    }

                    KlickButton(
                        text = stringResource(
                            if (state.isHeld) {
                                R.string.spirit_level_resume
                            } else {
                                R.string.spirit_level_hold
                            }
                        ),
                        variant = if (state.isHeld) KlickButtonVariant.Accent else KlickButtonVariant.Surface,
                        accent = KlickAccent.Yellow,
                        leadingIcon = if (state.isHeld) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onEvent(SpiritLevelUiEvent.OnToggleHold) }
                    )

                    KlickText(
                        text = stringResource(R.string.spirit_level_note),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
            }
        }
    }
}

@Composable
private fun SpiritLevelStatusCard(
    state: SpiritLevelUiState,
    modifier: Modifier = Modifier
) {
    val isIncline = state.mode == LevelMode.INCLINE
    val icon = when {
        state.errorRes != null -> Icons.Rounded.ErrorOutline
        isIncline -> Icons.Rounded.Straighten
        state.status == LevelStatus.LEVEL -> Icons.Rounded.CheckCircle
        state.status == LevelStatus.NEAR -> Icons.Rounded.Straighten
        else -> Icons.Rounded.WarningAmber
    }
    val accent = when {
        state.errorRes != null -> KlickAccent.Coral
        isIncline -> KlickAccent.Purple
        state.status == LevelStatus.LEVEL -> KlickAccent.Mint
        state.status == LevelStatus.NEAR -> KlickAccent.Yellow
        else -> KlickAccent.Coral
    }
    val titleRes = when {
        state.errorRes != null -> R.string.spirit_level_status_error
        isIncline -> R.string.spirit_level_status_incline
        else -> state.status.labelRes
    }
    val messageRes = state.errorRes ?: when {
        isIncline -> R.string.spirit_level_status_incline_desc
        state.status == LevelStatus.LEVEL -> R.string.spirit_level_status_level_desc
        state.status == LevelStatus.NEAR -> R.string.spirit_level_status_near_desc
        else -> R.string.spirit_level_status_off_desc
    }

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = KlickTheme.colors.surface,
        contentPadding = PaddingValues(KlickTheme.spacing.gutterLg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd),
            verticalAlignment = Alignment.Top
        ) {
            KlickIconBadge(
                icon = icon,
                accent = accent,
                size = 38.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KlickText(
                    text = stringResource(titleRes),
                    style = KlickTextStyle.TitleMedium
                )
                KlickText(
                    text = stringResource(messageRes),
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
            }
        }
    }
}
