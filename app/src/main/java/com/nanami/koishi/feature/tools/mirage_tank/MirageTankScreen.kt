package com.nanami.koishi.feature.tools.mirage_tank

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedVisibility
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.lists.KlickExpandableCard
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.picker.ImageSourceCard
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.mirage_tank.engine.MirageTankMode
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MirageTankRoute(
    viewModel: MirageTankViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val userMessage = uiState.userMessage

    LaunchedEffect(userMessage) {
        if (userMessage != null) {
            val tone = resolveMirageTankToastTone(context, userMessage)
            viewModel.onEvent(MirageTankUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    MirageTankScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun MirageTankScreen(
    state: MirageTankUiState,
    onEvent: (MirageTankUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    val frontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onEvent(MirageTankUiEvent.OnFrontImageSelected(it)) }
    }

    val backPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onEvent(MirageTankUiEvent.OnBackImageSelected(it)) }
    }

    val sourcePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onEvent(MirageTankUiEvent.OnSourceImageSelected(it)) }
    }

    var previewImages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var previewIndex by remember { mutableIntStateOf(0) }
    var paramsExpanded by rememberSaveable { mutableStateOf(true) }

    MirageTankHelpDialog(
        visible = state.isHelpDialogOpen,
        onDismiss = { onEvent(MirageTankUiEvent.OnToggleHelpDialog(false)) }
    )

    if (previewImages.isNotEmpty()) {
        ImagePreviewDialog(
            images = previewImages,
            initialIndex = previewIndex,
            albumFolder = AlbumFolders.MIRAGE_TANK,
            onDismissRequest = { previewImages = emptyList() }
        )
    }

    val createTabLabel = stringResource(R.string.mirage_tank_tab_create)
    val revealTabLabel = stringResource(R.string.mirage_tank_tab_reveal)
    val grayscaleLabel = stringResource(R.string.mirage_tank_mode_grayscale)
    val colorLabel = stringResource(R.string.mirage_tank_mode_color)

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.mirage_tank_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    if (state.panel == MirageTankPanel.CREATE &&
                        (state.frontImage != null || state.backImage != null)
                    ) {
                        KlickIconButton(
                            icon = Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.mirage_tank_swap_images),
                            onClick = { onEvent(MirageTankUiEvent.OnSwapImages) }
                        )
                    }
                    KlickButton(
                        text = stringResource(R.string.help),
                        variant = KlickButtonVariant.Ghost,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = { onEvent(MirageTankUiEvent.OnToggleHelpDialog(true)) }
                    )
                }
            )
        }
    ) { innerPadding ->
        AdaptiveContentWidth(maxWidth = 1200.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                KlickSegmentedControl(
                    options = MirageTankPanel.entries,
                    selectedOption = state.panel,
                    onOptionSelected = { onEvent(MirageTankUiEvent.OnPanelChanged(it)) },
                    optionLabel = { panel ->
                        when (panel) {
                            MirageTankPanel.CREATE -> createTabLabel
                            MirageTankPanel.REVEAL -> revealTabLabel
                        }
                    },
                    accent = KlickAccent.Coral,
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.panel == MirageTankPanel.CREATE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                    ) {
                        ImageSourceCard(
                            title = stringResource(R.string.mirage_tank_front_image),
                            subTitle = stringResource(R.string.mirage_tank_front_image_desc),
                            badgeColor = colors.accents.coral,
                            bitmap = state.frontImage?.bitmap,
                            placeholderText = stringResource(R.string.mirage_tank_tap_to_pick),
                            onPick = {
                                frontPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onClear = { onEvent(MirageTankUiEvent.OnClearFrontImage) },
                            modifier = Modifier.weight(1f)
                        )

                        ImageSourceCard(
                            title = stringResource(R.string.mirage_tank_back_image),
                            subTitle = stringResource(R.string.mirage_tank_back_image_desc),
                            badgeColor = colors.accents.blue,
                            bitmap = state.backImage?.bitmap,
                            placeholderText = stringResource(R.string.mirage_tank_tap_to_pick),
                            onPick = {
                                backPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onClear = { onEvent(MirageTankUiEvent.OnClearBackImage) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    KlickExpandableCard(
                        title = stringResource(R.string.mirage_tank_mode_and_params),
                        expanded = paramsExpanded,
                        onExpandedChange = { paramsExpanded = it },
                        badgeText = if (state.params.mode == MirageTankMode.GRAYSCALE) grayscaleLabel else colorLabel,
                        badgeAccent = KlickAccent.Coral,
                        shape = KlickTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KlickSegmentedControl(
                                    options = MirageTankMode.entries,
                                    selectedOption = state.params.mode,
                                    onOptionSelected = { onEvent(MirageTankUiEvent.OnModeChanged(it)) },
                                    optionLabel = { mode ->
                                        when (mode) {
                                            MirageTankMode.GRAYSCALE -> grayscaleLabel
                                            MirageTankMode.COLOR -> colorLabel
                                        }
                                    },
                                    accent = KlickAccent.Coral,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.size(spacing.gutterSm))
                                KlickIconButton(
                                    icon = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.mirage_tank_reset_params),
                                    onClick = { onEvent(MirageTankUiEvent.OnResetParams) }
                                )
                            }

                            KlickLabeledSlider(
                                label = stringResource(R.string.mirage_tank_front_lightness),
                                value = state.params.frontLightness,
                                onValueChange = { onEvent(MirageTankUiEvent.OnFrontLightnessChanged(it)) },
                                valueRange = 0.5f..1.5f,
                                valueFormatter = { String.format(Locale.US, "%.2fx", it) },
                                accent = KlickAccent.Coral
                            )

                            KlickLabeledSlider(
                                label = stringResource(R.string.mirage_tank_front_contrast),
                                value = state.params.frontContrast,
                                onValueChange = { onEvent(MirageTankUiEvent.OnFrontContrastChanged(it)) },
                                valueRange = 0.5f..1.5f,
                                valueFormatter = { String.format(Locale.US, "%.2fx", it) },
                                accent = KlickAccent.Coral
                            )

                            KlickDivider()

                            KlickLabeledSlider(
                                label = stringResource(R.string.mirage_tank_back_lightness),
                                value = state.params.backLightness,
                                onValueChange = { onEvent(MirageTankUiEvent.OnBackLightnessChanged(it)) },
                                valueRange = 0.5f..1.5f,
                                valueFormatter = { String.format(Locale.US, "%.2fx", it) },
                                accent = KlickAccent.Coral
                            )

                            KlickLabeledSlider(
                                label = stringResource(R.string.mirage_tank_back_contrast),
                                value = state.params.backContrast,
                                onValueChange = { onEvent(MirageTankUiEvent.OnBackContrastChanged(it)) },
                                valueRange = 0.5f..1.5f,
                                valueFormatter = { String.format(Locale.US, "%.2fx", it) },
                                accent = KlickAccent.Coral
                            )

                            KlickDivider()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = spacing.gutterMd)
                                ) {
                                    KlickText(
                                        text = stringResource(R.string.mirage_tank_checkerboard),
                                        style = KlickTextStyle.LabelLarge,
                                        color = colors.onSurface
                                    )
                                    KlickText(
                                        text = stringResource(R.string.mirage_tank_checkerboard_desc),
                                        style = KlickTextStyle.LabelSmall,
                                        muted = true
                                    )
                                }
                                KlickSwitch(
                                    checked = state.params.enableCheckerboard,
                                    onCheckedChange = { onEvent(MirageTankUiEvent.OnCheckerboardToggled(it)) },
                                    checkedAccent = KlickAccent.Coral
                                )
                            }

                            KlickShadowSafeAnimatedVisibility(visible = state.params.enableCheckerboard) {
                                KlickLabeledSlider(
                                    label = stringResource(R.string.mirage_tank_checkerboard_strength),
                                    value = state.params.checkerboardStrength,
                                    onValueChange = { onEvent(MirageTankUiEvent.OnCheckerboardStrengthChanged(it)) },
                                    valueRange = 0.05f..0.4f,
                                    valueFormatter = { String.format(Locale.US, "%.2fx", it) },
                                    accent = KlickAccent.Coral
                                )
                            }
                        }
                    }

                    KlickSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = KlickTheme.shapes.large,
                        backgroundColor = colors.surface,
                        borderColor = colors.outline,
                        contentPadding = PaddingValues(spacing.gutterLg)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KlickText(
                                text = stringResource(R.string.mirage_tank_preview_title),
                                style = KlickTextStyle.TitleMedium,
                                color = colors.onSurface
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KlickChip(
                                    label = stringResource(R.string.mirage_tank_preview_white),
                                    leadingIcon = Icons.Rounded.LightMode,
                                    selected = state.previewBackgroundMode == PreviewBackgroundMode.WHITE,
                                    onClick = { onEvent(MirageTankUiEvent.OnPreviewBackgroundModeChanged(PreviewBackgroundMode.WHITE)) },
                                    selectedAccent = KlickAccent.Coral,
                                    modifier = Modifier.weight(1f)
                                )
                                KlickChip(
                                    label = stringResource(R.string.mirage_tank_preview_black),
                                    leadingIcon = Icons.Rounded.DarkMode,
                                    selected = state.previewBackgroundMode == PreviewBackgroundMode.BLACK,
                                    onClick = { onEvent(MirageTankUiEvent.OnPreviewBackgroundModeChanged(PreviewBackgroundMode.BLACK)) },
                                    selectedAccent = KlickAccent.Coral,
                                    modifier = Modifier.weight(1f)
                                )
                                KlickChip(
                                    label = stringResource(R.string.mirage_tank_preview_custom),
                                    leadingIcon = Icons.Rounded.Contrast,
                                    selected = state.previewBackgroundMode == PreviewBackgroundMode.CUSTOM,
                                    onClick = { onEvent(MirageTankUiEvent.OnPreviewBackgroundModeChanged(PreviewBackgroundMode.CUSTOM)) },
                                    selectedAccent = KlickAccent.Coral,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            KlickShadowSafeAnimatedVisibility(visible = state.previewBackgroundMode == PreviewBackgroundMode.CUSTOM) {
                                KlickLabeledSlider(
                                    label = stringResource(R.string.mirage_tank_bg_ratio_label),
                                    value = state.customBackgroundRatio,
                                    onValueChange = { onEvent(MirageTankUiEvent.OnCustomBackgroundRatioChanged(it)) },
                                    valueRange = 0f..1f,
                                    valueFormatter = { String.format(Locale.US, "%d%%", (it * 100).toInt()) },
                                    accent = KlickAccent.Coral
                                )
                            }

                            val targetBgColor = when (state.previewBackgroundMode) {
                                PreviewBackgroundMode.WHITE -> Color.White
                                PreviewBackgroundMode.BLACK -> Color.Black
                                PreviewBackgroundMode.CUSTOM -> {
                                    val ratio = state.customBackgroundRatio
                                    Color(red = ratio, green = ratio, blue = ratio, alpha = 1f)
                                }
                            }

                            val animatedBgColor by animateColorAsState(
                                targetValue = targetBgColor,
                                animationSpec = tween(durationMillis = 200),
                                label = "preview_bg_anim"
                            )

                            val overlayContentColor = if (targetBgColor.red < 0.5f) {
                                Color.White
                            } else {
                                Color(0xFF1E1E1E)
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .clip(KlickTheme.shapes.medium)
                                    .background(animatedBgColor)
                                    .border(
                                        width = KlickTheme.elevation.borderWidth,
                                        color = colors.outline,
                                        shape = KlickTheme.shapes.medium
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                val resultBitmap = state.resultBitmap
                                if (resultBitmap != null) {
                                    Image(
                                        bitmap = resultBitmap.asImageBitmap(),
                                        contentDescription = stringResource(R.string.mirage_tank_preview_title),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        KlickIcon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = null,
                                            tint = overlayContentColor,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        KlickText(
                                            text = if (!state.hasBothImages) {
                                                stringResource(R.string.mirage_tank_hint_pick_both)
                                            } else {
                                                stringResource(R.string.mirage_tank_hint_ready)
                                            },
                                            style = KlickTextStyle.BodyMedium,
                                            color = overlayContentColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                if (state.isProcessing) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(colors.scrim),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        KlickLoadingIndicator(size = 36.dp, accent = KlickAccent.Coral)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KlickButton(
                            text = stringResource(R.string.mirage_tank_generate),
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.AutoAwesome,
                            enabled = state.hasBothImages && !state.isProcessing,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f),
                            onClick = { onEvent(MirageTankUiEvent.OnGenerateTank) }
                        )

                        KlickButton(
                            text = stringResource(R.string.mirage_tank_save_lossless),
                            variant = KlickButtonVariant.Accent,
                            accent = KlickAccent.Coral,
                            leadingIcon = Icons.Rounded.SaveAlt,
                            enabled = state.canSave,
                            loading = state.isSaving,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1.2f),
                            onClick = { onEvent(MirageTankUiEvent.OnSaveTank) }
                        )
                    }
                }

                if (state.panel == MirageTankPanel.REVEAL) {
                    RevealPanel(
                        state = state,
                        onEvent = onEvent,
                        onPickSource = {
                            sourcePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPreview = { index ->
                            previewImages = listOfNotNull(state.revealedFront, state.revealedBack)
                            previewIndex = index
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MirageTankHelpDialog(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    val colors = KlickTheme.colors

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.mirage_tank_help_title),
        actions = KlickDialogActions(
            confirmText = stringResource(android.R.string.ok),
            showDismissButton = false,
            confirmAccent = KlickAccent.Coral,
            onConfirm = onDismiss,
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KlickText(
                text = stringResource(R.string.mirage_tank_help_p1),
                style = KlickTextStyle.BodyMedium,
                color = colors.onSurface
            )
            KlickText(
                text = stringResource(R.string.mirage_tank_help_p2),
                style = KlickTextStyle.BodyMedium,
                color = colors.onSurface
            )
            KlickText(
                text = stringResource(R.string.mirage_tank_help_p3),
                style = KlickTextStyle.BodyMedium,
                color = colors.onSurface
            )
        }
    }
}

@Composable
private fun RevealPanel(
    state: MirageTankUiState,
    onEvent: (MirageTankUiEvent) -> Unit,
    onPickSource: () -> Unit,
    onPreview: (Int) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)) {
        ImageSourceCard(
            title = stringResource(R.string.mirage_tank_source_image),
            subTitle = stringResource(R.string.mirage_tank_source_desc),
            badgeColor = colors.accents.coral,
            bitmap = state.sourceImage?.bitmap,
            placeholderText = stringResource(R.string.mirage_tank_tap_to_pick),
            onPick = onPickSource,
            onClear = { onEvent(MirageTankUiEvent.OnClearSourceImage) },
            modifier = Modifier.fillMaxWidth(0.5f)
        )

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.large,
            backgroundColor = colors.surface,
            borderColor = colors.outline,
            contentPadding = PaddingValues(spacing.gutterLg)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KlickText(
                    text = stringResource(R.string.mirage_tank_preview_title),
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RevealResultCard(
                        title = stringResource(R.string.mirage_tank_result_front),
                        bitmap = state.revealedFront,
                        onClick = { onPreview(0) },
                        modifier = Modifier.weight(1f)
                    )
                    RevealResultCard(
                        title = stringResource(R.string.mirage_tank_result_back),
                        bitmap = state.revealedBack,
                        onClick = { onPreview(1) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!state.hasRevealed) {
                    KlickText(
                        text = stringResource(R.string.mirage_tank_no_source),
                        style = KlickTextStyle.BodyMedium,
                        muted = true
                    )
                }

                if (state.isProcessing) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        KlickLoadingIndicator(size = 28.dp, accent = KlickAccent.Coral)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KlickButton(
                text = stringResource(R.string.mirage_tank_save_front),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.SaveAlt,
                enabled = state.revealedFront != null && !state.isSaving,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f),
                onClick = { onEvent(MirageTankUiEvent.OnSaveRevealedFront) }
            )

            KlickButton(
                text = stringResource(R.string.mirage_tank_save_back),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Coral,
                leadingIcon = Icons.Rounded.SaveAlt,
                enabled = state.revealedBack != null && !state.isSaving,
                loading = state.isSaving,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f),
                onClick = { onEvent(MirageTankUiEvent.OnSaveRevealedBack) }
            )
        }
    }
}

@Composable
private fun RevealResultCard(
    title: String,
    bitmap: Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        KlickText(
            text = title,
            style = KlickTextStyle.LabelLarge,
            color = colors.onSurface
        )
        KlickSurface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            shape = KlickTheme.shapes.medium,
            backgroundColor = colors.canvas,
            borderColor = colors.outline,
            shadowEnabled = bitmap != null,
            enabled = bitmap != null,
            onClick = if (bitmap != null) onClick else null,
            contentPadding = PaddingValues(0.dp),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                KlickIcon(
                    imageVector = Icons.Rounded.Contrast,
                    contentDescription = null,
                    tint = colors.onSurfaceMuted
                )
            }
        }
    }
}

private fun resolveMirageTankToastTone(context: Context, message: String): KlickToastTone = when {
    message == context.getString(R.string.mirage_tank_saved_success) -> KlickToastTone.Success
    message == context.getString(R.string.mirage_tank_no_alpha) ||
        message == context.getString(R.string.mirage_tank_no_result_to_save) -> KlickToastTone.Warning
    message == context.getString(R.string.mirage_tank_load_failed) ||
        message == context.getString(R.string.mirage_tank_process_failed) ||
        message == context.getString(R.string.mirage_tank_save_failed) ||
        message.contains("失败") ||
        message.contains("异常") -> KlickToastTone.Error
    else -> KlickToastTone.Default
}
