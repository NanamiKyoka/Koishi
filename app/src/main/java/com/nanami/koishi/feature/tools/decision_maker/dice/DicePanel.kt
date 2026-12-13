package com.nanami.koishi.feature.tools.decision_maker.dice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickStepperInput
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedVisibility
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.foundation.klickShadowSafeVerticalScroll
import com.nanami.klickui.components.overlays.KlickAdaptiveSheet
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.decision_maker.DecisionMakerUiEvent
import com.nanami.koishi.feature.tools.decision_maker.DecisionMakerUiState
import com.nanami.koishi.feature.tools.decision_maker.DiceUiState
import com.nanami.koishi.feature.tools.decision_maker.components.DecisionHoldChargeButton
import com.nanami.koishi.feature.tools.decision_maker.components.drawStageDotGrid
import com.nanami.koishi.feature.tools.decision_maker.components.performClockTickHaptic
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionPhase
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionTopic
import com.nanami.koishi.feature.tools.decision_maker.engine.playableOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun DicePanel(
    state: DecisionMakerUiState,
    onEvent: (DecisionMakerUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val view = LocalView.current
    val diceState = state.diceState
    val defaultCustomFaces = defaultCustomFaceLabels()
    val resolvedCustomFaces = remember(diceState.customFaces, defaultCustomFaces) {
        DiceFaceSanitizer.normalizeFaces(diceState.customFaces, defaultCustomFaces)
    }

    val hapticsState = rememberUpdatedState(state.hapticsEnabled)
    val chargeState = rememberUpdatedState(diceState.chargeProgress)

    LaunchedEffect(diceState.isCharging, state.hapticsEnabled) {
        if (!diceState.isCharging) return@LaunchedEffect
        view.performClockTickHaptic(hapticsState.value)
        while (isActive) {
            val intervalMs = (145L - (chargeState.value * 75f).roundToInt()).coerceAtLeast(65L)
            delay(intervalMs)
            view.performClockTickHaptic(hapticsState.value)
        }
    }

    DiceHistorySheet(
        visible = diceState.showHistorySheet,
        stats = diceState.stats,
        onDismiss = { onEvent(DecisionMakerUiEvent.OnShowDiceHistorySheet(false)) },
        onClear = { onEvent(DecisionMakerUiEvent.OnResetDiceHistory) }
    )

    DiceCustomFacesDialog(
        visible = diceState.showCustomFacesDialog,
        currentFaces = resolvedCustomFaces,
        defaultFaces = defaultCustomFaces,
        currentTopic = state.currentTopic,
        onDismiss = { onEvent(DecisionMakerUiEvent.OnShowDiceCustomFacesDialog(false)) },
        onSave = { faces -> onEvent(DecisionMakerUiEvent.OnApplyDiceCustomFaces(faces)) }
    )

    Column(modifier = modifier.fillMaxSize()) {
        DiceTopControls(
            diceState = diceState,
            enabled = !state.isBusy && !diceState.isCharging,
            onSelectType = { onEvent(DecisionMakerUiEvent.OnSelectDiceType(it)) },
            onSelectCount = { onEvent(DecisionMakerUiEvent.OnSelectDiceCount(it)) },
            onSelectTheme = { onEvent(DecisionMakerUiEvent.OnSelectDiceTheme(it)) },
            onOpenCustomFaces = { onEvent(DecisionMakerUiEvent.OnShowDiceCustomFacesDialog(true)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin)
                .padding(bottom = spacing.gutterXs)
        )

        KlickSurface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin),
            shape = KlickTheme.shapes.large,
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawStageDotGrid(
                        dotColor = colors.onSurface.copy(alpha = if (colors.isDark) 0.08f else 0.07f),
                        spacingPx = 18.dp.toPx(),
                        radiusPx = 1.3.dp.toPx()
                    )
                }

                DiceStageCanvas(
                    type = diceState.type,
                    count = diceState.count,
                    theme = diceState.theme,
                    customFaces = resolvedCustomFaces,
                    phase = state.phase,
                    rollPlan = diceState.currentPlan,
                    rollToken = diceState.rollToken,
                    lockedIndices = diceState.lockedIndices,
                    dicePositions = diceState.dicePositions,
                    diceAngles = diceState.diceAngles,
                    isCharging = diceState.isCharging,
                    chargeProgress = diceState.chargeProgress,
                    hapticsEnabled = state.hapticsEnabled,
                    onTapRoll = { onEvent(DecisionMakerUiEvent.OnDiceTapRoll) },
                    onFlingRoll = { vx, vy, power ->
                        onEvent(DecisionMakerUiEvent.OnDiceFlingRoll(vx, vy, power))
                    },
                    onSubsetRoll = { indices, vx, vy, power ->
                        onEvent(DecisionMakerUiEvent.OnDiceSubsetRoll(indices, vx, vy, power))
                    },
                    onToggleLock = { onEvent(DecisionMakerUiEvent.OnToggleDiceLock(it)) },
                    onUpdateDicePositions = { pos, ang ->
                        onEvent(DecisionMakerUiEvent.OnUpdateDicePositions(pos, ang))
                    },
                    onStageMetricsChanged = { mx, my, sep, ar ->
                        onEvent(DecisionMakerUiEvent.OnUpdateDiceStageMetrics(mx, my, sep, ar))
                    },
                    onStartCharge = { onEvent(DecisionMakerUiEvent.OnStartDiceCharge) },
                    onReleaseCharge = { onEvent(DecisionMakerUiEvent.OnReleaseDiceCharge) },
                    onCancelCharge = { onEvent(DecisionMakerUiEvent.OnCancelDiceCharge) },
                    onRollFinished = { onEvent(DecisionMakerUiEvent.OnDiceRollFinished) },
                    modifier = Modifier.fillMaxSize()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activePlan = diceState.currentPlan
                    val lockedCount = diceState.lockedIndices.count { it in 0 until diceState.count }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when {
                            diceState.isCharging -> KlickStatusBadge(
                                text = stringResource(R.string.decision_dice_capsule_charging),
                                accent = KlickAccent.Yellow,
                                showDot = true
                            )

                            state.phase == DecisionPhase.ROLLING -> KlickStatusBadge(
                                text = stringResource(R.string.decision_dice_capsule_rolling),
                                accent = KlickAccent.Yellow,
                                showDot = true
                            )

                            state.hasResult && activePlan != null -> {
                                val combo = activePlan.combo
                                if (combo != null && activePlan.type.isNumeric) {
                                    KlickStatusBadge(
                                        text = diceComboLabel(combo),
                                        accent = diceComboAccent(combo),
                                        showDot = true
                                    )
                                }
                                if (lockedCount > 0) {
                                    KlickStatusBadge(
                                        text = stringResource(
                                            R.string.decision_dice_capsule_locked,
                                            lockedCount
                                        ),
                                        accent = KlickAccent.Blue,
                                        leadingIcon = Icons.Rounded.Lock
                                    )
                                }
                            }

                            else -> KlickStatusBadge(
                                text = stringResource(R.string.decision_dice_capsule_hint),
                                backgroundColor = colors.surfaceSubtle,
                                leadingIcon = Icons.Rounded.Vibration
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (diceState.type.isCustom) {
                            KlickIconButton(
                                icon = Icons.Rounded.EditNote,
                                contentDescription = stringResource(R.string.decision_dice_custom_edit_chip),
                                size = 32.dp,
                                iconSize = 17.dp,
                                enabled = !state.isBusy && !diceState.isCharging,
                                backgroundColor = colors.surfaceSubtle,
                                onClick = { onEvent(DecisionMakerUiEvent.OnShowDiceCustomFacesDialog(true)) }
                            )
                        }

                        KlickIconButton(
                            icon = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.decision_dice_history_title),
                            size = 32.dp,
                            iconSize = 17.dp,
                            backgroundColor = if (diceState.stats.history.isNotEmpty()) {
                                colors.accents.yellow
                            } else {
                                colors.surfaceSubtle
                            },
                            onClick = { onEvent(DecisionMakerUiEvent.OnShowDiceHistorySheet(true)) }
                        )
                    }
                }

                KlickShadowSafeAnimatedVisibility(
                    visible = diceState.isCharging,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    DiceChargeBarOverlay(
                        progress = diceState.chargeProgress,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        DiceResultSummaryBar(
            diceState = diceState,
            hasResult = state.hasResult,
            isRolling = state.phase == DecisionPhase.ROLLING,
            onEditCustomFaces = { onEvent(DecisionMakerUiEvent.OnShowDiceCustomFacesDialog(true)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin)
        )

        Spacer(modifier = Modifier.height(10.dp))

        DiceActionBar(
            isCharging = diceState.isCharging,
            isRolling = state.phase == DecisionPhase.ROLLING,
            hasResult = state.hasResult,
            onEvent = onEvent,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = spacing.pageMargin)
                .padding(bottom = 12.dp)
        )
    }
}

@Composable
private fun DiceTopControls(
    diceState: DiceUiState,
    enabled: Boolean,
    onSelectType: (DiceType) -> Unit,
    onSelectCount: (Int) -> Unit,
    onSelectTheme: (DiceTheme) -> Unit,
    onOpenCustomFaces: () -> Unit,
    modifier: Modifier = Modifier
) {
    val elevation = KlickTheme.elevation
    val typeScroll = rememberScrollState()
    val themeScroll = rememberScrollState()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(typeScroll)
                .padding(end = elevation.shadowOffset, bottom = elevation.shadowOffset),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DiceType.entries.forEach { type ->
                KlickChip(
                    label = diceTypeLabel(type),
                    selected = type == diceState.type,
                    selectedAccent = KlickAccent.Yellow,
                    enabled = enabled,
                    onClick = { onSelectType(type) }
                )
            }
            if (diceState.type.isCustom) {
                KlickChip(
                    label = stringResource(R.string.decision_dice_custom_edit_chip),
                    selected = false,
                    enabled = enabled,
                    leadingIcon = Icons.Rounded.EditNote,
                    onClick = onOpenCustomFaces
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(themeScroll)
                    .padding(end = elevation.shadowOffset, bottom = elevation.shadowOffset),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiceTheme.entries.forEach { theme ->
                    DiceThemeChip(
                        theme = theme,
                        selected = theme == diceState.theme,
                        enabled = enabled,
                        onClick = { onSelectTheme(theme) }
                    )
                }
            }

            Box(modifier = Modifier.padding(end = elevation.shadowOffset, bottom = elevation.shadowOffset)) {
                KlickStepperInput(
                    value = diceState.count,
                    onValueChange = onSelectCount,
                    valueRange = DicePhysicsEngine.MIN_DICE_COUNT..DicePhysicsEngine.MAX_DICE_COUNT,
                    step = 1,
                    unit = stringResource(R.string.decision_dice_unit),
                    enabled = enabled,
                    modifier = Modifier.width(152.dp)
                )
            }
        }
    }
}

@Composable
private fun DiceThemeChip(
    theme: DiceTheme,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = KlickTheme.colors
    val swatch = diceThemeSwatchColor(theme)
    val label = diceThemeLabel(theme)
    val bg = when {
        !enabled -> colors.disabledContainer
        selected -> colors.accents.yellow
        else -> colors.surface
    }
    val fg = if (!enabled) colors.onSurfaceDisabled else colors.contentColorFor(bg)
    val border = if (!enabled) colors.outlineDisabled else colors.borderColorFor(bg)

    KlickSurface(
        shape = CircleShape,
        backgroundColor = bg,
        contentColor = fg,
        borderColor = border,
        shadowEnabled = enabled,
        enabled = enabled,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(1.dp, colors.outline, CircleShape)
            )
            KlickText(
                text = label,
                style = KlickTextStyle.LabelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DiceChargeBarOverlay(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val clamped = progress.coerceIn(0f, 1f)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KlickProgressBar(
            progress = clamped,
            accent = if (clamped >= 0.72f) KlickAccent.Coral else KlickAccent.Yellow,
            height = 12.dp,
            modifier = Modifier.weight(1f)
        )
        KlickText(
            text = stringResource(R.string.decision_dice_charge_percent, (clamped * 100).roundToInt()),
            style = KlickTextStyle.LabelSmall,
            color = colors.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiceResultSummaryBar(
    diceState: DiceUiState,
    hasResult: Boolean,
    isRolling: Boolean,
    onEditCustomFaces: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val plan = diceState.currentPlan
    val settledPlan = if (hasResult && !isRolling && plan != null) plan else null

    KlickSurface(
        modifier = modifier,
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (diceState.type.isNumeric) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    KlickText(
                        text = stringResource(R.string.decision_dice_total_label),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                    KlickText(
                        text = settledPlan?.total?.toString() ?: "—",
                        style = KlickTextStyle.HeadlineMedium,
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                        color = if (settledPlan != null) colors.onSurface else colors.onSurfaceMuted
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (settledPlan?.combo != null) {
                        KlickStatusBadge(
                            text = diceComboLabel(settledPlan.combo),
                            accent = diceComboAccent(settledPlan.combo),
                            showDot = true
                        )
                    }

                    if (settledPlan != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            settledPlan.dice.forEachIndexed { idx, die ->
                                val isLocked = idx in diceState.lockedIndices
                                KlickStatusBadge(
                                    text = die.value.toString(),
                                    accent = if (isLocked) KlickAccent.Blue else KlickAccent.Primary,
                                    backgroundColor = if (isLocked) null else colors.surfaceSubtle,
                                    leadingIcon = if (isLocked) Icons.Rounded.Lock else null
                                )
                            }
                        }
                    } else {
                        KlickText(
                            text = stringResource(
                                if (isRolling) {
                                    R.string.decision_dice_capsule_rolling
                                } else {
                                    R.string.decision_dice_total_pending
                                }
                            ),
                            style = KlickTextStyle.LabelMedium,
                            muted = true
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KlickText(
                        text = stringResource(R.string.decision_dice_custom_result_label),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                    if (settledPlan != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            settledPlan.dice.forEachIndexed { idx, die ->
                                val isLocked = idx in diceState.lockedIndices
                                KlickStatusBadge(
                                    text = die.customLabel ?: die.value.toString(),
                                    accent = if (isLocked) KlickAccent.Blue else KlickAccent.Mint,
                                    leadingIcon = if (isLocked) Icons.Rounded.Lock else null
                                )
                            }
                        }
                    } else {
                        KlickText(
                            text = stringResource(
                                if (isRolling) {
                                    R.string.decision_dice_capsule_rolling
                                } else {
                                    R.string.decision_dice_total_pending
                                }
                            ),
                            style = KlickTextStyle.TitleMedium,
                            muted = true
                        )
                    }
                }

                KlickIconButton(
                    icon = Icons.Rounded.EditNote,
                    contentDescription = stringResource(R.string.decision_dice_custom_edit_chip),
                    size = 36.dp,
                    iconSize = 18.dp,
                    enabled = !isRolling && !diceState.isCharging,
                    backgroundColor = colors.canvas,
                    onClick = onEditCustomFaces
                )
            }
        }
    }
}

@Composable
private fun DiceActionBar(
    isCharging: Boolean,
    isRolling: Boolean,
    hasResult: Boolean,
    onEvent: (DecisionMakerUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonText = when {
        isCharging -> stringResource(R.string.decision_dice_action_release)
        isRolling -> stringResource(R.string.decision_dice_action_rolling)
        hasResult -> stringResource(R.string.decision_dice_action_again)
        else -> stringResource(R.string.decision_dice_action_roll)
    }

    Box(modifier = modifier) {
        DecisionHoldChargeButton(
            text = buttonText,
            isCharging = isCharging,
            loading = isRolling,
            enabled = !isRolling,
            chargeAccent = KlickAccent.Yellow,
            onTap = { onEvent(DecisionMakerUiEvent.OnDiceTapRoll) },
            onStartCharge = { onEvent(DecisionMakerUiEvent.OnStartDiceCharge) },
            onReleaseCharge = { onEvent(DecisionMakerUiEvent.OnReleaseDiceCharge) },
            onCancelCharge = { onEvent(DecisionMakerUiEvent.OnCancelDiceCharge) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiceHistorySheet(
    visible: Boolean,
    stats: DiceSessionStats,
    onDismiss: () -> Unit,
    onClear: () -> Unit
) {
    val colors = KlickTheme.colors
    val elevation = KlickTheme.elevation
    val timeFormat = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }

    KlickAdaptiveSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.decision_dice_history_title),
        subtitle = if (stats.history.isNotEmpty()) {
            stringResource(
                R.string.decision_dice_history_subtitle,
                stats.history.size,
                stats.totalRolls
            )
        } else {
            null
        },
        scrollableContent = false,
        footer = if (stats.history.isNotEmpty()) {
            {
                KlickButton(
                    text = stringResource(R.string.decision_dice_history_clear),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Coral,
                    leadingIcon = Icons.Rounded.DeleteSweep,
                    onClick = onClear,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            null
        }
    ) {
        if (stats.history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                KlickEmptyState(
                    title = stringResource(R.string.decision_dice_history_empty_title),
                    subtitle = stringResource(R.string.decision_dice_history_empty_desc),
                    icon = Icons.Rounded.Casino,
                    accent = KlickAccent.Yellow
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                contentPadding = PaddingValues(
                    end = elevation.shadowOffset,
                    bottom = elevation.shadowOffset
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(stats.history, key = { it.id }) { record ->
                    KlickSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = KlickTheme.shapes.medium,
                        backgroundColor = colors.surface,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    KlickStatusBadge(
                                        text = stringResource(
                                            R.string.decision_dice_history_spec,
                                            record.values.size,
                                            diceTypeLabel(record.type)
                                        ),
                                        backgroundColor = colors.surfaceSubtle
                                    )
                                    record.combo?.let { combo ->
                                        KlickStatusBadge(
                                            text = diceComboLabel(combo),
                                            accent = diceComboAccent(combo),
                                            showDot = true
                                        )
                                    }
                                }
                                KlickText(
                                    text = timeFormat.format(Date(record.timestampMs)),
                                    style = KlickTextStyle.LabelSmall,
                                    muted = true
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (record.type.isCustom && record.customLabels.isNotEmpty()) {
                                        record.customLabels.forEach { label ->
                                            KlickStatusBadge(
                                                text = label,
                                                accent = KlickAccent.Mint
                                            )
                                        }
                                    } else {
                                        record.values.forEach { v ->
                                            KlickStatusBadge(
                                                text = v.toString(),
                                                backgroundColor = colors.canvas
                                            )
                                        }
                                    }
                                }

                                if (record.type.isNumeric) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    KlickText(
                                        text = stringResource(
                                            R.string.decision_dice_history_total,
                                            record.total
                                        ),
                                        style = KlickTextStyle.TitleMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontFeatureSettings = "tnum"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiceCustomFacesDialog(
    visible: Boolean,
    currentFaces: List<String>,
    defaultFaces: List<String>,
    currentTopic: DecisionTopic?,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val elevation = KlickTheme.elevation
    val inputs = remember(visible, currentFaces) {
        mutableStateListOf<String>().apply {
            addAll(DiceFaceSanitizer.normalizeFaces(currentFaces, defaultFaces))
        }
    }
    val topicOptions = currentTopic?.playableOptions.orEmpty()
    val canImportTopic = currentTopic != null && topicOptions.isNotEmpty()
    val canSave = inputs.all { it.trim().isNotEmpty() }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.decision_dice_custom_dialog_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.decision_editor_save),
            confirmEnabled = canSave,
            confirmAccent = KlickAccent.Yellow,
            onConfirm = { onSave(inputs.toList()) }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .klickShadowSafeVerticalScroll(
                    state = rememberScrollState(),
                    shadowOffset = elevation.shadowOffset
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KlickChip(
                    label = stringResource(R.string.decision_dice_custom_import_topic),
                    selected = false,
                    enabled = canImportTopic,
                    leadingIcon = Icons.Rounded.Download,
                    onClick = {
                        if (currentTopic != null && topicOptions.isNotEmpty()) {
                            val imported = topicOptions.take(DiceFaceSanitizer.CUSTOM_FACE_COUNT)
                            imported.forEachIndexed { idx, opt ->
                                inputs[idx] = DiceFaceSanitizer.sanitize(opt.text)
                            }
                            coroutineScope.launch {
                                toastHost?.showToast(
                                    message = context.getString(
                                        R.string.decision_dice_custom_import_done,
                                        currentTopic.title,
                                        imported.size
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                KlickChip(
                    label = stringResource(R.string.decision_dice_custom_restore_defaults),
                    selected = false,
                    leadingIcon = Icons.Rounded.RestartAlt,
                    onClick = {
                        defaultFaces.forEachIndexed { idx, face ->
                            if (idx < inputs.size) {
                                inputs[idx] = DiceFaceSanitizer.sanitize(face)
                            }
                        }
                    }
                )
            }

            for (i in 0 until DiceFaceSanitizer.CUSTOM_FACE_COUNT) {
                val value = inputs.getOrElse(i) { "" }
                val placeholder = defaultFaces.getOrElse(i) { "${i + 1}" }
                KlickTextField(
                    value = value,
                    onValueChange = { raw ->
                        if (i < inputs.size) {
                            inputs[i] = raw.take(DiceFaceSanitizer.MAX_FACE_LENGTH)
                        }
                    },
                    label = stringResource(R.string.decision_dice_custom_face_label, i + 1),
                    placeholder = placeholder,
                    supportingText = stringResource(
                        R.string.decision_coin_char_limit,
                        value.length,
                        DiceFaceSanitizer.MAX_FACE_LENGTH
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = if (i == DiceFaceSanitizer.CUSTOM_FACE_COUNT - 1) {
                            ImeAction.Done
                        } else {
                            ImeAction.Next
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun defaultCustomFaceLabels(): List<String> = listOf(
    stringResource(R.string.decision_dice_custom_default_1),
    stringResource(R.string.decision_dice_custom_default_2),
    stringResource(R.string.decision_dice_custom_default_3),
    stringResource(R.string.decision_dice_custom_default_4),
    stringResource(R.string.decision_dice_custom_default_5),
    stringResource(R.string.decision_dice_custom_default_6)
)

@Composable
private fun diceTypeLabel(type: DiceType): String = when (type) {
    DiceType.D4 -> stringResource(R.string.decision_dice_type_d4)
    DiceType.D6 -> stringResource(R.string.decision_dice_type_d6)
    DiceType.D8 -> stringResource(R.string.decision_dice_type_d8)
    DiceType.D10 -> stringResource(R.string.decision_dice_type_d10)
    DiceType.D12 -> stringResource(R.string.decision_dice_type_d12)
    DiceType.D20 -> stringResource(R.string.decision_dice_type_d20)
    DiceType.CUSTOM -> stringResource(R.string.decision_dice_type_custom)
}

@Composable
private fun diceThemeLabel(theme: DiceTheme): String = when (theme) {
    DiceTheme.IVORY -> stringResource(R.string.decision_dice_theme_ivory)
    DiceTheme.OBSIDIAN -> stringResource(R.string.decision_dice_theme_obsidian)
    DiceTheme.CELADON -> stringResource(R.string.decision_dice_theme_celadon)
    DiceTheme.CRIMSON -> stringResource(R.string.decision_dice_theme_crimson)
}

private fun diceThemeSwatchColor(theme: DiceTheme): Color = when (theme) {
    DiceTheme.IVORY -> Color(0xFFFFFCF2)
    DiceTheme.OBSIDIAN -> Color(0xFF252A38)
    DiceTheme.CELADON -> Color(0xFFB5E8D0)
    DiceTheme.CRIMSON -> Color(0xFFD94436)
}

@Composable
private fun diceComboLabel(combo: DiceComboKind): String = when (combo) {
    DiceComboKind.NAT_20 -> stringResource(R.string.decision_dice_combo_nat_20)
    DiceComboKind.NAT_1 -> stringResource(R.string.decision_dice_combo_nat_1)
    DiceComboKind.ALL_SAME -> stringResource(R.string.decision_dice_combo_all_same)
    DiceComboKind.STRAIGHT -> stringResource(R.string.decision_dice_combo_straight)
    DiceComboKind.ALL_MAX -> stringResource(R.string.decision_dice_combo_all_max)
}

private fun diceComboAccent(combo: DiceComboKind): KlickAccent = when (combo) {
    DiceComboKind.NAT_20, DiceComboKind.ALL_MAX -> KlickAccent.Yellow
    DiceComboKind.NAT_1 -> KlickAccent.Coral
    DiceComboKind.ALL_SAME -> KlickAccent.Mint
    DiceComboKind.STRAIGHT -> KlickAccent.Blue
}
