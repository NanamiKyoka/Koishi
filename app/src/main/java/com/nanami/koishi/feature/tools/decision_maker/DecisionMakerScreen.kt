package com.nanami.koishi.feature.tools.decision_maker

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickIcon
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedVisibility
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.overlays.KlickPopupMenu
import com.nanami.klickui.components.overlays.KlickPopupMenuEntry
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.icons.KlickIcons
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinPanel
import com.nanami.koishi.feature.tools.decision_maker.dice.DicePanel
import com.nanami.koishi.feature.tools.decision_maker.components.DecisionResultPlate
import com.nanami.koishi.feature.tools.decision_maker.components.DecisionWheel
import com.nanami.koishi.feature.tools.decision_maker.components.FortuneStickTube
import com.nanami.koishi.feature.tools.decision_maker.components.OptionEditorSheet
import com.nanami.koishi.feature.tools.decision_maker.components.TopicManagerSheet
import com.nanami.koishi.feature.tools.decision_maker.components.drawStageDotGrid
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionMode
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionOption
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionPhase
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionTopic
import com.nanami.koishi.feature.tools.decision_maker.engine.ShakeDetector
import com.nanami.koishi.feature.tools.decision_maker.engine.playableOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val WHEEL_SPIN_DURATION_MS = 3400
private const val STICK_HOLD_CHARGE_DELAY_MS = 180L
private const val EXPORT_FILE_NAME = "koishi_decisions.json"
private val RESULT_PLATE_MIN_HEIGHT = 118.dp

@Composable
fun DecisionMakerRoute(
    viewModel: DecisionMakerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val userMessage = uiState.userMessageRes?.let { res ->
        uiState.userMessageArg?.let { stringResource(res, it) } ?: stringResource(res)
    }

    LaunchedEffect(uiState.userMessageRes, userMessage) {
        if (userMessage != null) {
            viewModel.onEvent(DecisionMakerUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage)
            }
        }
    }

    val copyResult: (String) -> Unit = { text ->
        if (text.isNotBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Koishi Decision", text))
            coroutineScope.launch {
                toastHost?.showToast(
                    message = context.getString(R.string.decision_result_copied),
                    tone = KlickToastTone.Success
                )
            }
        }
    }

    DecisionMakerScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onCopyResult = copyResult,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun DecisionMakerScreen(
    state: DecisionMakerUiState,
    onEvent: (DecisionMakerUiEvent) -> Unit,
    onCopyResult: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var menuExpanded by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onEvent(DecisionMakerUiEvent.OnImportFrom(it)) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { onEvent(DecisionMakerUiEvent.OnExportTo(it)) }
    }

    ShakeSensorEffect(
        enabled = !state.isBusy && (
            (state.mode == DecisionMode.FORTUNE_STICK && state.canPlay && !state.isHoldCharging) ||
                (state.mode == DecisionMode.COIN && !state.coinState.isCharging) ||
                (state.mode == DecisionMode.DICE && !state.diceState.isCharging)
            ),
        onShake = {
            when (state.mode) {
                DecisionMode.COIN -> onEvent(DecisionMakerUiEvent.OnCoinShakeFlip)
                DecisionMode.DICE -> Unit
                else -> onEvent(DecisionMakerUiEvent.OnShakeImpulse)
            }
        },
        onShakeImpulse = { dirX, dirY, power ->
            if (state.mode == DecisionMode.DICE) {
                onEvent(DecisionMakerUiEvent.OnDiceShakeRoll(dirX, dirY, power))
            }
        }
    )

    val currentTopic = state.currentTopic
    var cachedTopic by remember { mutableStateOf<DecisionTopic?>(null) }
    LaunchedEffect(currentTopic, state.showOptionEditor) {
        if (currentTopic != null && state.showOptionEditor) {
            cachedTopic = currentTopic
        }
    }

    TopicManagerSheet(
        visible = state.showTopicManager,
        topics = state.topics,
        currentTopicId = state.currentTopic?.id,
        onDismiss = { onEvent(DecisionMakerUiEvent.OnShowTopicManager(false)) },
        onSelect = { onEvent(DecisionMakerUiEvent.OnSelectTopic(it)) },
        onEdit = { topic ->
            onEvent(DecisionMakerUiEvent.OnSelectTopic(topic.id))
            onEvent(DecisionMakerUiEvent.OnShowTopicManager(false))
            onEvent(DecisionMakerUiEvent.OnShowOptionEditor(true))
        },
        onDelete = { onEvent(DecisionMakerUiEvent.OnDeleteTopic(it.id)) },
        onCreate = { onEvent(DecisionMakerUiEvent.OnCreateTopic) },
        onImport = { importLauncher.launch(arrayOf("*/*")) },
        onExport = { exportLauncher.launch(EXPORT_FILE_NAME) },
        onRestoreBuiltIns = { onEvent(DecisionMakerUiEvent.OnRestoreBuiltInPresets) }
    )

    OptionEditorSheet(
        visible = state.showOptionEditor && currentTopic != null,
        topic = currentTopic ?: cachedTopic,
        onDismiss = { onEvent(DecisionMakerUiEvent.OnShowOptionEditor(false)) },
        onSave = { onEvent(DecisionMakerUiEvent.OnSaveTopic(it)) }
    )

    DecisionHelpDialog(
        visible = state.showHelpDialog,
        onDismiss = { onEvent(DecisionMakerUiEvent.OnShowHelpDialog(false)) }
    )

    val hapticsLabel = stringResource(R.string.decision_haptics)

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.decision_maker_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = stringResource(R.string.decision_help_title),
                        onClick = { onEvent(DecisionMakerUiEvent.OnShowHelpDialog(true)) }
                    )
                    Box {
                        KlickIconButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.settings_title),
                            onClick = { menuExpanded = true }
                        )
                        KlickPopupMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            horizontalAlignment = Alignment.End,
                            entries = listOf(
                                KlickPopupMenuEntry.Item(
                                    label = hapticsLabel,
                                    icon = if (state.hapticsEnabled) Icons.Rounded.Check else Icons.Rounded.Vibration,
                                    highlighted = state.hapticsEnabled,
                                    dismissOnClick = false,
                                    onClick = {
                                        onEvent(
                                            DecisionMakerUiEvent.OnHapticsEnabledChange(!state.hapticsEnabled)
                                        )
                                    }
                                )
                            )
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 960.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                ModeSelector(
                    mode = state.mode,
                    onSelect = { onEvent(DecisionMakerUiEvent.OnSelectMode(it)) }
                )

                if (state.mode != DecisionMode.COIN && state.mode != DecisionMode.DICE) {
                    TopicHeader(
                        topic = currentTopic,
                        onEdit = { onEvent(DecisionMakerUiEvent.OnShowOptionEditor(true)) },
                        onManage = { onEvent(DecisionMakerUiEvent.OnShowTopicManager(true)) }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when {
                        state.mode == DecisionMode.COIN -> CoinPanel(
                            state = state,
                            onEvent = onEvent,
                            modifier = Modifier.fillMaxSize()
                        )

                        state.mode == DecisionMode.DICE -> DicePanel(
                            state = state,
                            onEvent = onEvent,
                            modifier = Modifier.fillMaxSize()
                        )

                        currentTopic == null -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = spacing.pageMargin),
                            contentAlignment = Alignment.Center
                        ) {
                            KlickEmptyState(
                                title = stringResource(R.string.decision_empty_title),
                                subtitle = stringResource(R.string.decision_empty_desc),
                                icon = Icons.Rounded.Casino,
                                accent = KlickAccent.Yellow,
                                actionText = stringResource(R.string.decision_topic_create),
                                onAction = { onEvent(DecisionMakerUiEvent.OnCreateTopic) }
                            )
                        }

                        currentTopic.playableOptions.isEmpty() -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = spacing.pageMargin),
                            contentAlignment = Alignment.Center
                        ) {
                            KlickEmptyState(
                                title = stringResource(R.string.decision_empty_title),
                                subtitle = stringResource(R.string.decision_empty_desc),
                                icon = Icons.Rounded.Casino,
                                accent = KlickAccent.Yellow,
                                actionText = stringResource(R.string.decision_empty_action),
                                onAction = { onEvent(DecisionMakerUiEvent.OnShowOptionEditor(true)) }
                            )
                        }

                        state.mode == DecisionMode.WHEEL -> Column(modifier = Modifier.fillMaxSize()) {
                            var pointedOption by remember(state.currentTopic) { mutableStateOf<DecisionOption?>(null) }

                            DecisionWheel(
                                topic = currentTopic,
                                result = state.result,
                                highlightResult = state.hasResult,
                                animationToken = state.animationToken,
                                enabled = state.canPlay && !state.isBusy,
                                hapticsEnabled = state.hapticsEnabled,
                                spinDurationMillis = WHEEL_SPIN_DURATION_MS,
                                onSpin = { onEvent(DecisionMakerUiEvent.OnStartSpin) },
                                onSpinFinished = { onEvent(DecisionMakerUiEvent.OnSpinFinished) },
                                onSliceChange = { pointedOption = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = RESULT_PLATE_MIN_HEIGHT)
                                    .padding(bottom = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                DecisionResultPlate(
                                    option = if (state.isBusy) pointedOption else state.result,
                                    settled = state.hasResult,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }

                        else -> Column(modifier = Modifier.fillMaxSize()) {
                            FortuneStickStage(
                                state = state,
                                currentTopic = currentTopic,
                                onEvent = onEvent,
                                onCopyResult = onCopyResult,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                if (state.mode == DecisionMode.WHEEL ||
                    (state.mode != DecisionMode.COIN &&
                        state.mode != DecisionMode.DICE &&
                        (currentTopic == null || currentTopic.playableOptions.isEmpty()))
                ) {
                    BottomBar(state = state)
                }
            }
        }
    }
}

@Composable
private fun ShakeSensorEffect(
    enabled: Boolean,
    onShake: () -> Unit,
    onShakeImpulse: (dirX: Float, dirY: Float, power: Float) -> Unit
) {
    val context = LocalContext.current
    val currentOnShake by rememberUpdatedState(onShake)
    val currentOnImpulse by rememberUpdatedState(onShakeImpulse)

    LifecycleResumeEffect(enabled) {
        val detector = ShakeDetector(
            onShakeTick = { currentOnShake() },
            onShakeImpulse = { dirX, dirY, power -> currentOnImpulse(dirX, dirY, power) }
        )
        if (enabled) detector.start(context)
        onPauseOrDispose { detector.stop() }
    }
}

@Composable
private fun ModeSelector(mode: DecisionMode, onSelect: (DecisionMode) -> Unit) {
    val wheelLabel = stringResource(R.string.decision_mode_wheel)
    val stickLabel = stringResource(R.string.decision_mode_stick)
    val coinLabel = stringResource(R.string.decision_mode_coin)
    val diceLabel = stringResource(R.string.decision_mode_dice)

    KlickSegmentedControl(
        options = DecisionMode.entries,
        selectedOption = mode,
        onOptionSelected = onSelect,
        optionLabel = { entry ->
            when (entry) {
                DecisionMode.WHEEL -> wheelLabel
                DecisionMode.FORTUNE_STICK -> stickLabel
                DecisionMode.COIN -> coinLabel
                DecisionMode.DICE -> diceLabel
            }
        },
        accent = KlickAccent.Yellow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun TopicHeader(
    topic: DecisionTopic?,
    onEdit: () -> Unit,
    onManage: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.pageMargin)
            .padding(bottom = spacing.gutterSm),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                KlickText(
                    text = topic?.title ?: stringResource(R.string.decision_topic_empty),
                    style = KlickTextStyle.TitleMedium
                )
                KlickText(
                    text = stringResource(R.string.decision_topic_summary, topic?.options?.size ?: 0),
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                KlickIconButton(
                    icon = Icons.Rounded.EditNote,
                    contentDescription = stringResource(R.string.decision_topic_edit),
                    size = 36.dp,
                    iconSize = 18.dp,
                    enabled = topic != null,
                    backgroundColor = colors.canvas,
                    onClick = onEdit
                )
                KlickIconButton(
                    icon = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.decision_topic_manage),
                    size = 36.dp,
                    iconSize = 18.dp,
                    backgroundColor = colors.accents.yellow,
                    onClick = onManage
                )
            }
        }
    }
}

@Composable
private fun FortuneStickStage(
    state: DecisionMakerUiState,
    currentTopic: DecisionTopic,
    onEvent: (DecisionMakerUiEvent) -> Unit,
    onCopyResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val playableCount = state.playableOptionCount
    val remainingCount = state.remainingOptionCount

    Column(modifier = modifier) {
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

                FortuneStickTube(
                    topicId = currentTopic.id,
                    phase = state.phase,
                    energy = state.shakeEnergy,
                    isAutoShaking = state.isAutoShaking,
                    isHoldCharging = state.isHoldCharging,
                    drawnSlotIndex = state.drawnSlotIndex,
                    stickNumber = state.resultStickNumber,
                    animationToken = state.animationToken,
                    isPoolExhausted = state.isPoolExhausted,
                    hapticsEnabled = state.hapticsEnabled,
                    onShakeProgress = { onEvent(DecisionMakerUiEvent.OnShakeProgress(it)) },
                    onStartHoldCharge = { onEvent(DecisionMakerUiEvent.OnStartHoldCharge) },
                    onReleaseCharge = { onEvent(DecisionMakerUiEvent.OnReleaseCharge) },
                    onCancelCharge = { onEvent(DecisionMakerUiEvent.OnCancelCharge) },
                    onTapDraw = { onEvent(DecisionMakerUiEvent.OnStartAutoDraw) },
                    onFlingDraw = { onEvent(DecisionMakerUiEvent.OnFlingDraw) },
                    onExhaustedAttempt = { onEvent(DecisionMakerUiEvent.OnExhaustedAttempt) },
                    onDrawFinished = { onEvent(DecisionMakerUiEvent.OnDrawFinished) },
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
                    when {
                        state.isPoolExhausted -> KlickStatusBadge(
                            text = stringResource(R.string.decision_stick_capsule_exhausted, playableCount),
                            accent = KlickAccent.Coral,
                            showDot = true
                        )
                        state.phase == DecisionPhase.SHAKING && !state.isAutoShaking -> KlickStatusBadge(
                            text = stringResource(R.string.decision_stick_capsule_charging),
                            accent = KlickAccent.Yellow,
                            showDot = true
                        )
                        state.noReplacement -> KlickStatusBadge(
                            text = stringResource(
                                R.string.decision_stick_capsule_no_repeat,
                                remainingCount,
                                playableCount
                            ),
                            accent = KlickAccent.Yellow,
                            showDot = true
                        )
                        else -> KlickStatusBadge(
                            text = stringResource(R.string.decision_stick_capsule_hint),
                            backgroundColor = colors.surfaceSubtle,
                            leadingIcon = Icons.Rounded.Vibration
                        )
                    }

                    KlickShadowSafeAnimatedVisibility(
                        visible = state.noReplacement && state.drawnOptionIds.isNotEmpty()
                    ) {
                        KlickIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.decision_reset_pool),
                            size = 32.dp,
                            iconSize = 16.dp,
                            enabled = !state.isBusy && !state.isHoldCharging,
                            backgroundColor = colors.surfaceSubtle,
                            onClick = { onEvent(DecisionMakerUiEvent.OnResetDrawPool) }
                        )
                    }
                }

                KlickShadowSafeAnimatedVisibility(
                    visible = state.phase == DecisionPhase.SHAKING && state.shakeEnergy > 0f,
                    enter = fadeIn(tween(140)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp)
                ) {
                    ShakeEnergyOverlay(
                        energy = state.shakeEnergy,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        DecisionResultPlate(
            option = if (state.hasResult) state.result else null,
            settled = state.hasResult,
            badgeText = if (state.hasResult) {
                state.resultStickNumber?.let { stringResource(R.string.decision_stick_number, it) }
            } else {
                null
            },
            pendingText = stringResource(
                if (state.isPoolExhausted) {
                    R.string.decision_stick_result_exhausted
                } else {
                    R.string.decision_stick_result_pending
                }
            ),
            onCopy = onCopyResult,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin)
        )

        Spacer(modifier = Modifier.height(12.dp))

        StickActionBar(
            state = state,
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
private fun ShakeEnergyOverlay(energy: Float, modifier: Modifier = Modifier) {
    val colors = KlickTheme.colors
    val progress by animateFloatAsState(
        targetValue = energy.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 80),
        label = "shakeEnergy"
    )
    val safeProgress = progress.coerceIn(0f, 1f)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KlickProgressBar(
            progress = safeProgress,
            accent = KlickAccent.Yellow,
            height = 12.dp,
            modifier = Modifier.weight(1f)
        )
        KlickText(
            text = stringResource(
                R.string.decision_shake_energy_value,
                (safeProgress * 100).roundToInt()
            ),
            style = KlickTextStyle.LabelSmall,
            fontFeatureSettings = "tnum",
            maxLines = 1,
            softWrap = false,
            color = colors.onSurface
        )
    }
}

@Composable
private fun StickActionBar(
    state: DecisionMakerUiState,
    onEvent: (DecisionMakerUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KlickChip(
            label = stringResource(R.string.decision_no_replacement),
            selected = state.noReplacement,
            selectedAccent = KlickAccent.Yellow,
            leadingIcon = if (state.noReplacement) KlickIcons.Check else null,
            enabled = !state.isBusy && !state.isHoldCharging,
            onClick = { onEvent(DecisionMakerUiEvent.OnToggleNoReplacement(!state.noReplacement)) }
        )

        if (state.isPoolExhausted) {
            KlickButton(
                text = stringResource(R.string.decision_reset_pool),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Coral,
                leadingIcon = Icons.Rounded.Refresh,
                onClick = { onEvent(DecisionMakerUiEvent.OnResetDrawPool) },
                modifier = Modifier.weight(1f)
            )
        } else {
            StickDrawChargeButton(
                state = state,
                onEvent = onEvent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StickDrawChargeButton(
    state: DecisionMakerUiState,
    onEvent: (DecisionMakerUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val elevation = KlickTheme.elevation
    val scope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }

    val loading = state.isAutoShaking || state.phase == DecisionPhase.DRAWING
    val enabled = state.canPlay && !loading
    val interactive = enabled
    val isCharging = state.phase == DecisionPhase.SHAKING && !state.isAutoShaking

    val canPlayState = rememberUpdatedState(state.canPlay)
    val isBusyState = rememberUpdatedState(state.isBusy)
    val isExhaustedState = rememberUpdatedState(state.isPoolExhausted)
    val onEventState = rememberUpdatedState(onEvent)

    val containerColor = when {
        !enabled -> colors.disabledContainer
        isCharging -> colors.accents.yellow
        else -> colors.primary
    }
    val contentColor = if (!enabled) {
        colors.onSurfaceDisabled
    } else {
        colors.contentColorFor(containerColor)
    }
    val borderColor = if (!enabled) {
        colors.outlineDisabled
    } else {
        colors.borderColorFor(containerColor)
    }

    val actionText = when {
        isCharging -> stringResource(R.string.decision_stick_action_release)
        loading -> stringResource(R.string.decision_stick_drawing_action)
        state.hasResult -> stringResource(R.string.decision_draw_again)
        else -> stringResource(R.string.decision_draw_stick)
    }

    KlickSurface(
        modifier = modifier
            .semantics { role = Role.Button }
            .pointerInput(state.currentTopic?.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!canPlayState.value || isBusyState.value || isExhaustedState.value) {
                        return@awaitEachGesture
                    }
                    down.consume()
                    isPressed = true
                    var enteredCharge = false
                    var completedNormally = false
                    val chargeJob = scope.launch {
                        delay(STICK_HOLD_CHARGE_DELAY_MS)
                        if (canPlayState.value && !isBusyState.value && !isExhaustedState.value) {
                            enteredCharge = true
                            onEventState.value(DecisionMakerUiEvent.OnStartHoldCharge)
                        }
                    }

                    try {
                        val up = waitForUpOrCancellation()
                        completedNormally = true
                        chargeJob.cancel()
                        if (up != null) {
                            up.consume()
                            if (enteredCharge) {
                                onEventState.value(DecisionMakerUiEvent.OnReleaseCharge)
                            } else if (canPlayState.value && !isBusyState.value && !isExhaustedState.value) {
                                onEventState.value(DecisionMakerUiEvent.OnStartAutoDraw)
                            }
                        } else if (enteredCharge) {
                            onEventState.value(DecisionMakerUiEvent.OnCancelCharge)
                        }
                    } finally {
                        chargeJob.cancel()
                        isPressed = false
                        if (!completedNormally && enteredCharge) {
                            onEventState.value(DecisionMakerUiEvent.OnCancelCharge)
                        }
                    }
                }
            },
        shape = KlickTheme.shapes.medium,
        backgroundColor = containerColor,
        contentColor = contentColor,
        borderColor = borderColor,
        borderWidth = elevation.borderWidth,
        shadowEnabled = interactive,
        pressTranslation = elevation.pressTranslation,
        pressed = (isPressed && interactive) || (loading && state.canPlay),
        enabled = interactive,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                KlickLoadingIndicator(
                    size = 16.dp,
                    strokeWidth = 2.dp,
                    color = contentColor,
                    trackColor = containerColor,
                    borderColor = borderColor
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
            } else {
                KlickIcon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
            }
            KlickText(
                text = actionText,
                style = KlickTextStyle.LabelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BottomBar(state: DecisionMakerUiState) {
    val colors = KlickTheme.colors
    val hint = when {
        state.playableOptionCount == 0 -> R.string.decision_empty_title
        !state.canPlay -> R.string.decision_need_two_options
        state.mode == DecisionMode.WHEEL && state.isBusy -> R.string.decision_hint_wheel_busy
        state.mode == DecisionMode.WHEEL && state.hasResult -> R.string.decision_hint_wheel_done
        state.mode == DecisionMode.WHEEL -> R.string.decision_hint_wheel
        state.hasResult -> R.string.decision_hint_stick_done
        state.phase == DecisionPhase.DRAWING -> R.string.decision_hint_drawing
        state.phase == DecisionPhase.SHAKING -> R.string.decision_hint_shaking
        else -> R.string.decision_hint_stick
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 6.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KlickIcon(
            imageVector = Icons.Rounded.Casino,
            contentDescription = null,
            tint = colors.onSurfaceMuted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        KlickText(
            text = stringResource(hint),
            style = KlickTextStyle.LabelMedium,
            muted = true,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DecisionHelpDialog(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.decision_help_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_got_it),
            showDismissButton = false,
            onConfirm = onDismiss,
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                R.string.decision_help_p1,
                R.string.decision_help_p2,
                R.string.decision_help_p3,
                R.string.decision_help_p4,
                R.string.decision_help_p5,
                R.string.decision_help_p6
            ).forEach { res ->
                KlickText(
                    text = stringResource(res),
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
            }
        }
    }
}
