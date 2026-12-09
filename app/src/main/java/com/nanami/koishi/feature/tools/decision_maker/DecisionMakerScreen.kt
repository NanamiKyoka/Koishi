package com.nanami.koishi.feature.tools.decision_maker

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Vibration
import com.nanami.klickui.components.foundation.KlickIcon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.overlays.KlickPopupMenu
import com.nanami.klickui.components.overlays.KlickPopupMenuEntry
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.decision_maker.components.DecisionResultPlate
import com.nanami.koishi.feature.tools.decision_maker.components.DecisionWheel
import com.nanami.koishi.feature.tools.decision_maker.components.FortuneStickTube
import com.nanami.koishi.feature.tools.decision_maker.components.OptionEditorSheet
import com.nanami.koishi.feature.tools.decision_maker.components.TopicManagerSheet
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionMode
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionOption
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionPhase
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionTopic
import com.nanami.koishi.feature.tools.decision_maker.engine.ShakeDetector
import com.nanami.koishi.feature.tools.decision_maker.engine.playableOptions
import kotlinx.coroutines.launch

private const val WHEEL_SPIN_DURATION_MS = 3400
private const val EXPORT_FILE_NAME = "koishi_decisions.json"
private val RESULT_PLATE_MIN_HEIGHT = 118.dp

@Composable
fun DecisionMakerRoute(
    viewModel: DecisionMakerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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

    DecisionMakerScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun DecisionMakerScreen(
    state: DecisionMakerUiState,
    onEvent: (DecisionMakerUiEvent) -> Unit,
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
        enabled = state.mode == DecisionMode.FORTUNE_STICK && state.canPlay && !state.isBusy
    ) {
        onEvent(DecisionMakerUiEvent.OnShakeImpulse)
    }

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

    val manageLabel = stringResource(R.string.decision_topic_manage)
    val importLabel = stringResource(R.string.decision_topic_import)
    val exportLabel = stringResource(R.string.decision_topic_export)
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
                            contentDescription = manageLabel,
                            onClick = { menuExpanded = true }
                        )
                        KlickPopupMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            horizontalAlignment = Alignment.End,
                            entries = listOf(
                                KlickPopupMenuEntry.Item(
                                    label = manageLabel,
                                    icon = Icons.Rounded.SwapHoriz,
                                    onClick = { onEvent(DecisionMakerUiEvent.OnShowTopicManager(true)) }
                                ),
                                KlickPopupMenuEntry.Item(
                                    label = importLabel,
                                    icon = Icons.Rounded.FileDownload,
                                    onClick = { importLauncher.launch(arrayOf("*/*")) }
                                ),
                                KlickPopupMenuEntry.Item(
                                    label = exportLabel,
                                    icon = Icons.Rounded.FileUpload,
                                    onClick = { exportLauncher.launch(EXPORT_FILE_NAME) }
                                ),
                                KlickPopupMenuEntry.Divider,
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

                TopicHeader(
                    topic = currentTopic,
                    onEdit = { onEvent(DecisionMakerUiEvent.OnShowOptionEditor(true)) },
                    onManage = { onEvent(DecisionMakerUiEvent.OnShowTopicManager(true)) }
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when {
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
                                    settled = state.hasResult
                                )
                            }
                        }

                        else -> Column(modifier = Modifier.fillMaxSize()) {
                            FortuneStickTube(
                                topic = currentTopic,
                                result = state.result,
                                phase = state.phase,
                                energy = state.shakeEnergy,
                                hapticsEnabled = state.hapticsEnabled,
                                onShakeProgress = {
                                    onEvent(DecisionMakerUiEvent.OnShakeProgress(it))
                                },
                                onDrawFinished = { onEvent(DecisionMakerUiEvent.OnDrawFinished) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            ShakeEnergyBar(
                                energy = state.shakeEnergy,
                                phase = state.phase,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 28.dp)
                                    .padding(bottom = 4.dp)
                            )
                        }
                    }
                }

                BottomBar(state = state)
            }
        }
    }
}

@Composable
private fun ShakeSensorEffect(enabled: Boolean, onShake: () -> Unit) {
    val context = LocalContext.current
    val currentOnShake by rememberUpdatedState(onShake)

    LifecycleResumeEffect(enabled) {
        val detector = ShakeDetector(onShakeTick = { currentOnShake() })
        if (enabled) detector.start(context)
        onPauseOrDispose { detector.stop() }
    }
}

@Composable
private fun ModeSelector(mode: DecisionMode, onSelect: (DecisionMode) -> Unit) {
    val wheelLabel = stringResource(R.string.decision_mode_wheel)
    val stickLabel = stringResource(R.string.decision_mode_stick)

    KlickSegmentedControl(
        options = DecisionMode.entries,
        selectedOption = mode,
        onOptionSelected = onSelect,
        optionLabel = { entry ->
            if (entry == DecisionMode.WHEEL) wheelLabel else stickLabel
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
private fun ShakeEnergyBar(energy: Float, phase: DecisionPhase, modifier: Modifier = Modifier) {
    val colors = KlickTheme.colors
    val progress by animateFloatAsState(
        targetValue = energy,
        animationSpec = tween(durationMillis = 90),
        label = "shakeEnergy"
    )

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KlickText(
                text = stringResource(R.string.decision_shake_energy),
                style = KlickTextStyle.LabelSmall,
                muted = true
            )
            Spacer(modifier = Modifier.weight(1f))
            KlickText(
                text = stringResource(
                    R.string.decision_shake_energy_value,
                    (progress.coerceIn(0f, 1f) * 100).toInt()
                ),
                style = KlickTextStyle.LabelSmall,
                color = if (progress >= 1f) colors.onSurface else colors.onSurfaceMuted
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        KlickProgressBar(
            progress = progress.coerceIn(0f, 1f),
            accent = if (phase == DecisionPhase.SHAKING) KlickAccent.Yellow else KlickAccent.Mint,
            height = 12.dp
        )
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
                R.string.decision_help_p4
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
