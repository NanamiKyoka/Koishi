package com.nanami.koishi.feature.tools.decision_maker.coin

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedVisibility
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.decision_maker.DecisionMakerUiEvent
import com.nanami.koishi.feature.tools.decision_maker.DecisionMakerUiState
import com.nanami.koishi.feature.tools.decision_maker.components.drawStageDotGrid
import com.nanami.koishi.feature.tools.decision_maker.components.performClockTickHaptic
import com.nanami.koishi.feature.tools.decision_maker.components.performConfirmHaptic
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun CoinPanel(
    state: DecisionMakerUiState,
    onEvent: (DecisionMakerUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val view = LocalView.current
    val coinState = state.coinState

    val (headsText, tailsText) = resolveCoinFaceLabels(coinState)
    val hapticsState = rememberUpdatedState(state.hapticsEnabled)
    val chargeTierState = rememberUpdatedState(coinState.chargeTier)

    LaunchedEffect(coinState.isCharging, state.hapticsEnabled) {
        if (!coinState.isCharging) return@LaunchedEffect
        var lastTier = chargeTierState.value
        view.performClockTickHaptic(hapticsState.value)
        while (isActive) {
            val currentTier = chargeTierState.value
            if (currentTier != lastTier) {
                lastTier = currentTier
                view.performConfirmHaptic(hapticsState.value)
            } else {
                view.performClockTickHaptic(hapticsState.value)
            }
            val intervalMs = when (currentTier) {
                CoinPowerTier.LIGHT -> 160L
                CoinPowerTier.MEDIUM -> 105L
                CoinPowerTier.MAX_SKY -> 65L
            }
            delay(intervalMs)
        }
    }

    CoinFacesConfigDialog(
        visible = coinState.showConfigDialog,
        coinState = coinState,
        onDismiss = { onEvent(DecisionMakerUiEvent.OnShowCoinConfigDialog(false)) },
        onSave = { presetId, heads, tails ->
            onEvent(DecisionMakerUiEvent.OnApplyCoinFaces(presetId, heads, tails))
        }
    )

    Column(modifier = modifier.fillMaxSize()) {
        CoinTopControls(
            selectedStyle = coinState.style,
            headsText = headsText,
            tailsText = tailsText,
            enabled = !state.isBusy && !coinState.isCharging,
            onSelectStyle = { onEvent(DecisionMakerUiEvent.OnSelectCoinStyle(it)) },
            onOpenFacesDialog = { onEvent(DecisionMakerUiEvent.OnShowCoinConfigDialog(true)) },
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

                CoinStageCanvas(
                    headsText = headsText,
                    tailsText = tailsText,
                    style = coinState.style,
                    phase = state.phase,
                    activeTier = coinState.activeTier,
                    targetSide = coinState.lastResult,
                    currentFace = coinState.currentFace,
                    flipToken = coinState.flipToken,
                    isCharging = coinState.isCharging,
                    chargeProgress = coinState.chargeProgress,
                    hapticsEnabled = state.hapticsEnabled,
                    onTapFlip = { onEvent(DecisionMakerUiEvent.OnCoinTapFlip) },
                    onStartCharge = { onEvent(DecisionMakerUiEvent.OnStartCoinCharge) },
                    onReleaseCharge = { onEvent(DecisionMakerUiEvent.OnReleaseCoinCharge) },
                    onCancelCharge = { onEvent(DecisionMakerUiEvent.OnCancelCoinCharge) },
                    onFlipFinished = { onEvent(DecisionMakerUiEvent.OnCoinFlipFinished) },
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
                    val resultText = when (coinState.lastResult) {
                        CoinSide.HEADS -> headsText
                        CoinSide.TAILS -> tailsText
                        null -> ""
                    }
                    when {
                        coinState.isCharging -> KlickStatusBadge(
                            text = stringResource(
                                R.string.decision_coin_capsule_charging,
                                coinPowerTierLabel(coinState.chargeTier)
                            ),
                            accent = coinPowerTierAccent(coinState.chargeTier),
                            showDot = true
                        )

                        state.phase == DecisionPhase.FLIPPING -> KlickStatusBadge(
                            text = stringResource(R.string.decision_coin_capsule_flipping),
                            accent = KlickAccent.Yellow,
                            showDot = true
                        )

                        state.hasResult && resultText.isNotEmpty() -> KlickStatusBadge(
                            text = stringResource(R.string.decision_coin_capsule_result, resultText),
                            accent = KlickAccent.Yellow,
                            showDot = true
                        )

                        else -> KlickStatusBadge(
                            text = stringResource(R.string.decision_coin_capsule_hint),
                            backgroundColor = colors.surfaceSubtle,
                            leadingIcon = Icons.Rounded.Vibration
                        )
                    }

                    KlickShadowSafeAnimatedVisibility(
                        visible = coinState.isCharging || state.phase == DecisionPhase.FLIPPING
                    ) {
                        val badgeTier = if (coinState.isCharging) coinState.chargeTier else coinState.activeTier
                        KlickStatusBadge(
                            text = coinPowerTierLabel(badgeTier),
                            accent = coinPowerTierAccent(badgeTier)
                        )
                    }
                }

                KlickShadowSafeAnimatedVisibility(
                    visible = coinState.isCharging,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    CoinPowerBarOverlay(
                        progress = coinState.chargeProgress,
                        tier = coinState.chargeTier,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        CoinStatsBar(
            stats = coinState.stats,
            headsLabel = headsText,
            tailsLabel = tailsText,
            onReset = { onEvent(DecisionMakerUiEvent.OnResetCoinStats) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin)
        )

        Spacer(modifier = Modifier.height(10.dp))

        CoinActionBar(
            isCharging = coinState.isCharging,
            chargeTier = coinState.chargeTier,
            isFlipping = state.phase == DecisionPhase.FLIPPING,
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
private fun CoinTopControls(
    selectedStyle: CoinStyle,
    headsText: String,
    tailsText: String,
    enabled: Boolean,
    onSelectStyle: (CoinStyle) -> Unit,
    onOpenFacesDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val elevation = KlickTheme.elevation
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState)
                .padding(end = elevation.shadowOffset, bottom = elevation.shadowOffset),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoinStyle.entries.forEach { style ->
                val isSelected = style == selectedStyle
                CoinStyleChip(
                    style = style,
                    selected = isSelected,
                    enabled = enabled,
                    onClick = { onSelectStyle(style) }
                )
            }
        }

        Box(modifier = Modifier.padding(bottom = elevation.shadowOffset)) {
            KlickChip(
                label = stringResource(R.string.decision_coin_faces_chip, headsText, tailsText),
                selected = false,
                enabled = enabled,
                leadingIcon = Icons.Rounded.Tune,
                onClick = onOpenFacesDialog
            )
        }
    }
}

@Composable
private fun CoinStyleChip(
    style: CoinStyle,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = KlickTheme.colors
    val swatch = coinStyleSwatchColor(style)
    val label = coinStyleLabel(style)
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
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
private fun CoinPowerBarOverlay(
    progress: Float,
    tier: CoinPowerTier,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KlickProgressBar(
            progress = progress.coerceIn(0f, 1f),
            accent = coinPowerTierAccent(tier),
            segments = 3,
            height = 12.dp,
            modifier = Modifier.weight(1f)
        )
        KlickText(
            text = coinPowerTierLabel(tier),
            style = KlickTextStyle.LabelSmall,
            color = colors.onSurface
        )
    }
}

@Composable
private fun CoinStatsBar(
    stats: CoinSessionStats,
    headsLabel: String,
    tailsLabel: String,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val headsColor = colors.accents.yellow
    val tailsColor = colors.accents.blue
    val animatedRatio by animateFloatAsState(
        targetValue = stats.headsRatio,
        animationSpec = tween(durationMillis = 280),
        label = "coinRatio"
    )

    KlickSurface(
        modifier = modifier,
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(headsColor)
                                    .border(1.dp, colors.outline, CircleShape)
                            )
                            KlickText(
                                text = stringResource(
                                    R.string.decision_coin_stat_side,
                                    headsLabel,
                                    stats.headsCount,
                                    stats.headsPercent
                                ),
                                style = KlickTextStyle.LabelMedium
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            KlickText(
                                text = stringResource(
                                    R.string.decision_coin_stat_side,
                                    tailsLabel,
                                    stats.tailsCount,
                                    stats.tailsPercent
                                ),
                                style = KlickTextStyle.LabelMedium
                            )
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(tailsColor)
                                    .border(1.dp, colors.outline, CircleShape)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val emptyTrackColor = colors.surfaceSubtle
                    val outlineColor = colors.outline
                    val borderWidthDp = KlickTheme.elevation.borderWidth
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    ) {
                        val radius = size.height * 0.5f
                        val corner = CornerRadius(radius, radius)
                        if (stats.totalCount == 0) {
                            drawRoundRect(
                                color = emptyTrackColor,
                                cornerRadius = corner
                            )
                        } else {
                            drawRoundRect(
                                color = tailsColor,
                                cornerRadius = corner
                            )
                            val headsWidth = (size.width * animatedRatio).coerceIn(0f, size.width)
                            if (headsWidth > 1f) {
                                drawRoundRect(
                                    color = headsColor,
                                    size = Size(headsWidth, size.height),
                                    cornerRadius = corner
                                )
                            }
                            if (headsWidth in 2f..(size.width - 2f)) {
                                drawLine(
                                    color = outlineColor,
                                    start = Offset(headsWidth, 0f),
                                    end = Offset(headsWidth, size.height),
                                    strokeWidth = borderWidthDp.toPx()
                                )
                            }
                        }
                        drawRoundRect(
                            color = outlineColor,
                            cornerRadius = corner,
                            style = Stroke(width = borderWidthDp.toPx())
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                KlickIconButton(
                    icon = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(R.string.decision_coin_reset_stats),
                    size = 34.dp,
                    iconSize = 18.dp,
                    enabled = stats.totalCount > 0,
                    backgroundColor = colors.canvas,
                    onClick = onReset
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val streakText = if (stats.currentStreakCount > 0 && stats.currentStreakSide != null) {
                    val sideName = if (stats.currentStreakSide == CoinSide.HEADS) headsLabel else tailsLabel
                    stringResource(
                        R.string.decision_coin_streak_current,
                        stats.currentStreakCount,
                        sideName
                    )
                } else {
                    stringResource(R.string.decision_coin_stats_empty)
                }
                KlickText(
                    text = streakText,
                    style = KlickTextStyle.LabelSmall,
                    color = if (stats.currentStreakCount >= 2) colors.onSurface else colors.onSurfaceMuted
                )
                if (stats.bestStreakCount > 0) {
                    KlickText(
                        text = stringResource(R.string.decision_coin_streak_best, stats.bestStreakCount),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
            }
        }
    }
}

@Composable
private fun CoinActionBar(
    isCharging: Boolean,
    chargeTier: CoinPowerTier,
    isFlipping: Boolean,
    hasResult: Boolean,
    onEvent: (DecisionMakerUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonInteraction = remember { MutableInteractionSource() }
    val longPressFired = remember { mutableStateOf(false) }
    val isFlippingState = rememberUpdatedState(isFlipping)

    LaunchedEffect(buttonInteraction) {
        var holdJob: Job? = null
        buttonInteraction.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    longPressFired.value = false
                    holdJob?.cancel()
                    if (!isFlippingState.value) {
                        holdJob = launch {
                            delay(180L)
                            longPressFired.value = true
                            onEvent(DecisionMakerUiEvent.OnStartCoinCharge)
                        }
                    }
                }

                is PressInteraction.Release,
                is PressInteraction.Cancel -> {
                    holdJob?.cancel()
                    holdJob = null
                    if (longPressFired.value) {
                        onEvent(DecisionMakerUiEvent.OnReleaseCoinCharge)
                    }
                }
            }
        }
    }

    val buttonText = when {
        isCharging -> stringResource(
            R.string.decision_coin_action_release,
            coinPowerTierLabel(chargeTier)
        )
        isFlipping -> stringResource(R.string.decision_coin_action_flipping)
        hasResult -> stringResource(R.string.decision_coin_action_again)
        else -> stringResource(R.string.decision_coin_action_flip)
    }

    Box(modifier = modifier) {
        KlickButton(
            text = buttonText,
            variant = if (isCharging) KlickButtonVariant.Accent else KlickButtonVariant.Primary,
            accent = if (isCharging) coinPowerTierAccent(chargeTier) else KlickAccent.Primary,
            leadingIcon = Icons.Rounded.AutoAwesome,
            loading = isFlipping,
            enabled = !isFlipping,
            interactionSource = buttonInteraction,
            onClick = {
                if (longPressFired.value) {
                    longPressFired.value = false
                } else {
                    onEvent(DecisionMakerUiEvent.OnCoinTapFlip)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoinFacesConfigDialog(
    visible: Boolean,
    coinState: com.nanami.koishi.feature.tools.decision_maker.CoinUiState,
    onDismiss: () -> Unit,
    onSave: (presetId: String?, heads: String, tails: String) -> Unit
) {
    val (resolvedHeads, resolvedTails) = resolveCoinFaceLabels(coinState)
    var selectedPresetId by remember(visible, coinState.presetId) {
        mutableStateOf(coinState.presetId)
    }
    var headsInput by remember(visible, resolvedHeads) { mutableStateOf(resolvedHeads) }
    var tailsInput by remember(visible, resolvedTails) { mutableStateOf(resolvedTails) }

    val presetPairs = CoinPreset.entries.associateWith { presetPair(it) }
    val canSave = headsInput.trim().isNotEmpty() && tailsInput.trim().isNotEmpty()

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.decision_coin_config_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.decision_editor_save),
            confirmEnabled = canSave,
            confirmAccent = KlickAccent.Yellow,
            onConfirm = {
                val matchingPreset = presetPairs.entries.firstOrNull { (_, pair) ->
                    pair.first == headsInput.trim() && pair.second == tailsInput.trim()
                }?.key?.id
                onSave(matchingPreset ?: selectedPresetId, headsInput, tailsInput)
            }
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KlickText(
                text = stringResource(R.string.decision_coin_presets_title),
                style = KlickTextStyle.LabelMedium,
                muted = true
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CoinPreset.entries.forEach { preset ->
                    val (presetHeads, presetTails) = presetPairs.getValue(preset)
                    val isSelected = selectedPresetId == preset.id &&
                        headsInput.trim() == presetHeads &&
                        tailsInput.trim() == presetTails
                    KlickChip(
                        label = stringResource(
                            R.string.decision_coin_faces_chip,
                            presetHeads,
                            presetTails
                        ),
                        selected = isSelected,
                        selectedAccent = KlickAccent.Yellow,
                        onClick = {
                            selectedPresetId = preset.id
                            headsInput = presetHeads
                            tailsInput = presetTails
                        }
                    )
                }
            }

            KlickTextField(
                value = headsInput,
                onValueChange = { raw ->
                    val clipped = raw.take(CoinTextSanitizer.MAX_LENGTH)
                    headsInput = clipped
                    selectedPresetId = null
                },
                label = stringResource(R.string.decision_coin_heads_label),
                placeholder = stringResource(R.string.decision_coin_heads_default),
                supportingText = stringResource(
                    R.string.decision_coin_char_limit,
                    headsInput.length,
                    CoinTextSanitizer.MAX_LENGTH
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            KlickTextField(
                value = tailsInput,
                onValueChange = { raw ->
                    val clipped = raw.take(CoinTextSanitizer.MAX_LENGTH)
                    tailsInput = clipped
                    selectedPresetId = null
                },
                label = stringResource(R.string.decision_coin_tails_label),
                placeholder = stringResource(R.string.decision_coin_tails_default),
                supportingText = stringResource(
                    R.string.decision_coin_char_limit,
                    tailsInput.length,
                    CoinTextSanitizer.MAX_LENGTH
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun resolveCoinFaceLabels(
    coinState: com.nanami.koishi.feature.tools.decision_maker.CoinUiState
): Pair<String, String> {
    val preset = CoinPreset.fromId(coinState.presetId)
    if (preset != null) {
        return presetPair(preset)
    }
    val heads = coinState.customHeadsText.ifBlank {
        stringResource(R.string.decision_coin_heads_default)
    }
    val tails = coinState.customTailsText.ifBlank {
        stringResource(R.string.decision_coin_tails_default)
    }
    return heads to tails
}

@Composable
private fun presetPair(preset: CoinPreset): Pair<String, String> = when (preset) {
    CoinPreset.HEADS_TAILS -> stringResource(R.string.decision_coin_heads_default) to
        stringResource(R.string.decision_coin_tails_default)
    CoinPreset.GO_STAY -> stringResource(R.string.decision_coin_preset_go_heads) to
        stringResource(R.string.decision_coin_preset_go_tails)
    CoinPreset.BUY_SKIP -> stringResource(R.string.decision_coin_preset_buy_heads) to
        stringResource(R.string.decision_coin_preset_buy_tails)
    CoinPreset.EAT_SKIP -> stringResource(R.string.decision_coin_preset_eat_heads) to
        stringResource(R.string.decision_coin_preset_eat_tails)
}

@Composable
private fun coinStyleLabel(style: CoinStyle): String = when (style) {
    CoinStyle.GOLD -> stringResource(R.string.decision_coin_style_gold)
    CoinStyle.SILVER -> stringResource(R.string.decision_coin_style_silver)
    CoinStyle.BRONZE -> stringResource(R.string.decision_coin_style_bronze)
    CoinStyle.OBSIDIAN -> stringResource(R.string.decision_coin_style_obsidian)
}

private fun coinStyleSwatchColor(style: CoinStyle): Color = when (style) {
    CoinStyle.GOLD -> Color(0xFFFCD34D)
    CoinStyle.SILVER -> Color(0xFFD8E2EE)
    CoinStyle.BRONZE -> Color(0xFFDE955B)
    CoinStyle.OBSIDIAN -> Color(0xFF2B2F3E)
}

@Composable
private fun coinPowerTierLabel(tier: CoinPowerTier): String = when (tier) {
    CoinPowerTier.LIGHT -> stringResource(R.string.decision_coin_tier_light)
    CoinPowerTier.MEDIUM -> stringResource(R.string.decision_coin_tier_medium)
    CoinPowerTier.MAX_SKY -> stringResource(R.string.decision_coin_tier_max)
}

private fun coinPowerTierAccent(tier: CoinPowerTier): KlickAccent = when (tier) {
    CoinPowerTier.LIGHT -> KlickAccent.Mint
    CoinPowerTier.MEDIUM -> KlickAccent.Yellow
    CoinPowerTier.MAX_SKY -> KlickAccent.Coral
}
