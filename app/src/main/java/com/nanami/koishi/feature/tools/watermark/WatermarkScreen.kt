package com.nanami.koishi.feature.tools.watermark

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ZoomIn
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickColorPickerDialog
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.crop.rememberCropImageLauncher
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.watermark.engine.WatermarkFont
import com.nanami.koishi.feature.tools.watermark.engine.WatermarkType
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun WatermarkRoute(
    viewModel: WatermarkViewModel,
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
            val tone = resolveWatermarkToastTone(context, userMessage)
            viewModel.onEvent(WatermarkUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    WatermarkScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun WatermarkScreen(
    state: WatermarkUiState,
    onEvent: (WatermarkUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    val bgCropLauncher = rememberCropImageLauncher { uri ->
        onEvent(WatermarkUiEvent.OnBackgroundSelected(uri))
    }
    val watermarkCropLauncher = rememberCropImageLauncher { uri ->
        onEvent(WatermarkUiEvent.OnWatermarkImageSelected(uri))
    }

    val bgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onEvent(WatermarkUiEvent.OnBackgroundSelected(it)) }
    }
    val watermarkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onEvent(WatermarkUiEvent.OnWatermarkImageSelected(it)) }
    }

    var showPreviewDialog by remember { mutableStateOf(false) }

    if (showPreviewDialog && state.previewBitmap != null) {
        ImagePreviewDialog(
            images = listOf(state.previewBitmap),
            title = stringResource(R.string.watermark_title),
            albumFolder = AlbumFolders.WATERMARK,
            onDismissRequest = { showPreviewDialog = false }
        )
    }

    KlickColorPickerDialog(
        visible = state.showColorPicker,
        onDismissRequest = { onEvent(WatermarkUiEvent.OnToggleColorPicker(false)) },
        onConfirm = { color ->
            onEvent(WatermarkUiEvent.OnTextColorChanged(color.toArgb()))
        },
        initialColor = Color(state.config.textColor),
        originalColor = Color(state.config.textColor),
        title = stringResource(R.string.watermark_color_label),
        showAlpha = true,
        accent = KlickAccent.Coral
    )

    val textTabLabel = stringResource(R.string.watermark_tab_text)
    val imageTabLabel = stringResource(R.string.watermark_tab_image)

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.watermark_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.mirage_tank_reset_params),
                        onClick = { onEvent(WatermarkUiEvent.OnResetConfig) }
                    )
                    if (state.isSaving) {
                        KlickSurface(
                            modifier = Modifier.size(40.dp),
                            shape = KlickTheme.shapes.small,
                            backgroundColor = colors.accents.coral,
                            borderColor = colors.outlineAccent,
                            contentAlignment = Alignment.Center
                        ) {
                            KlickLoadingIndicator(
                                size = 20.dp,
                                strokeWidth = 2.5.dp,
                                color = colors.contentColorFor(colors.accents.coral)
                            )
                        }
                    } else {
                        KlickIconButton(
                            icon = Icons.Rounded.Save,
                            contentDescription = stringResource(R.string.watermark_save),
                            enabled = state.backgroundBitmap != null,
                            backgroundColor = colors.accents.coral,
                            onClick = { onEvent(WatermarkUiEvent.OnSaveResult) }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 1200.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                WatermarkPreviewCard(
                    state = state,
                    onPickBg = {
                        bgPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onCropBg = { bgCropLauncher.launch(isSquare = false, target = "watermark_bg") },
                    onClearBg = { onEvent(WatermarkUiEvent.OnClearBackground) },
                    onPreviewClick = { showPreviewDialog = true }
                )

                KlickSegmentedControl(
                    options = WatermarkType.entries,
                    selectedOption = state.config.type,
                    onOptionSelected = { onEvent(WatermarkUiEvent.OnModeChanged(it)) },
                    optionLabel = { type ->
                        when (type) {
                            WatermarkType.TEXT -> textTabLabel
                            WatermarkType.IMAGE -> imageTabLabel
                        }
                    },
                    accent = KlickAccent.Coral,
                    modifier = Modifier.fillMaxWidth()
                )

                when (state.config.type) {
                    WatermarkType.TEXT -> {
                        TextWatermarkPanel(
                            state = state,
                            onEvent = onEvent
                        )
                    }
                    WatermarkType.IMAGE -> {
                        ImageWatermarkPanel(
                            state = state,
                            onPickWatermark = {
                                watermarkPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onCropWatermark = {
                                watermarkCropLauncher.launch(isSquare = false, target = "watermark_fg")
                            },
                            onClearWatermark = { onEvent(WatermarkUiEvent.OnClearWatermarkImage) }
                        )
                    }
                }

                CommonSettingsPanel(
                    state = state,
                    onEvent = onEvent
                )
            }
        }
    }
}

@Composable
private fun WatermarkPreviewCard(
    state: WatermarkUiState,
    onPickBg: () -> Unit,
    onCropBg: () -> Unit,
    onClearBg: () -> Unit,
    onPreviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val preview = state.previewBitmap
            if (preview != null && !preview.isRecycled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClick = onPreviewClick),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = stringResource(R.string.watermark_title),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )

                    KlickSurface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                        shape = CircleShape,
                        backgroundColor = colors.surface,
                        borderColor = colors.outline,
                        shadowEnabled = false,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            KlickIcon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = colors.accents.coral
                            )
                            KlickText(
                                text = stringResource(R.string.watermark_zoom_hint),
                                style = KlickTextStyle.LabelSmall,
                                color = colors.onSurface
                            )
                        }
                    }

                    KlickIconButton(
                        icon = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.grid_split_clear_image),
                        backgroundColor = colors.accents.coral,
                        size = 36.dp,
                        iconSize = 18.dp,
                        onClick = onClearBg,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(spacing.gutterLg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    KlickIconBadge(
                        icon = Icons.Rounded.AddPhotoAlternate,
                        accent = KlickAccent.Coral,
                        size = 52.dp,
                        iconSize = 26.dp,
                        shape = KlickTheme.shapes.medium,
                        bordered = true
                    )
                    Spacer(Modifier.height(spacing.gutterMd))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KlickButton(
                            text = stringResource(R.string.watermark_pick_bg),
                            variant = KlickButtonVariant.Accent,
                            accent = KlickAccent.Coral,
                            leadingIcon = Icons.Rounded.AddPhotoAlternate,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            onClick = onPickBg
                        )
                        KlickButton(
                            text = stringResource(R.string.watermark_crop_bg_action),
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.Crop,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            onClick = onCropBg
                        )
                    }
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

@Composable
private fun TextWatermarkPanel(
    state: WatermarkUiState,
    onEvent: (WatermarkUiEvent) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            KlickTextField(
                value = state.config.text,
                onValueChange = { onEvent(WatermarkUiEvent.OnTextChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.watermark_tab_text),
                placeholder = stringResource(R.string.watermark_input_hint),
                singleLine = true,
                trailingIcon = if (state.config.text.isNotEmpty()) {
                    {
                        KlickIconButton(
                            icon = Icons.Rounded.Clear,
                            contentDescription = null,
                            size = 28.dp,
                            iconSize = 16.dp,
                            onClick = { onEvent(WatermarkUiEvent.OnTextChanged("")) }
                        )
                    }
                } else {
                    null
                }
            )

            val presets = listOf(
                stringResource(R.string.watermark_preset_sample),
                stringResource(R.string.watermark_preset_confidential),
                stringResource(R.string.watermark_preset_audit),
                stringResource(R.string.watermark_preset_repost)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset)
            ) {
                items(presets) { preset ->
                    KlickChip(
                        label = preset,
                        selected = state.config.text == preset,
                        onClick = { onEvent(WatermarkUiEvent.OnTextChanged(preset)) },
                        selectedAccent = KlickAccent.Coral
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KlickText(
                    text = stringResource(R.string.watermark_font_label),
                    style = KlickTextStyle.LabelLarge,
                    color = colors.onSurface
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset)
                ) {
                    items(WatermarkFont.entries) { font ->
                        KlickChip(
                            label = stringResource(font.labelRes),
                            selected = state.config.font == font,
                            onClick = { onEvent(WatermarkUiEvent.OnFontChanged(font)) },
                            selectedAccent = KlickAccent.Coral
                        )
                    }
                }
            }

            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                onClick = { onEvent(WatermarkUiEvent.OnToggleColorPicker(true)) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KlickIcon(
                            imageVector = Icons.Rounded.FormatColorFill,
                            contentDescription = null,
                            tint = colors.accents.coral
                        )
                        KlickText(
                            text = stringResource(R.string.watermark_color_label),
                            style = KlickTextStyle.BodyMedium,
                            color = colors.onSurface
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp, 24.dp)
                                .clip(CircleShape)
                                .background(Color(state.config.textColor))
                                .border(KlickTheme.elevation.borderWidth, colors.outline, CircleShape)
                        )
                        KlickIcon(
                            imageVector = Icons.Rounded.Colorize,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.onSurface
                        )
                        KlickText(
                            text = String.format("#%06X", (0xFFFFFF and state.config.textColor)),
                            style = KlickTextStyle.LabelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageWatermarkPanel(
    state: WatermarkUiState,
    onPickWatermark: () -> Unit,
    onCropWatermark: () -> Unit,
    onClearWatermark: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        val wmBmp = state.config.watermarkBitmap
        if (wmBmp != null && !wmBmp.isRecycled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KlickSurface(
                    modifier = Modifier.size(64.dp),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = colors.canvas,
                    borderColor = colors.outline,
                    shadowEnabled = false,
                    contentPadding = PaddingValues(4.dp)
                ) {
                    Image(
                        bitmap = wmBmp.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KlickText(
                        text = "${wmBmp.width} × ${wmBmp.height} px",
                        style = KlickTextStyle.BodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = colors.onSurface
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            KlickButton(
                                text = stringResource(R.string.watermark_pick_watermark_img),
                                variant = KlickButtonVariant.Accent,
                                accent = KlickAccent.Coral,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = onPickWatermark
                            )
                        }
                        item {
                            KlickButton(
                                text = stringResource(R.string.watermark_crop_watermark_img),
                                variant = KlickButtonVariant.Surface,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = onCropWatermark
                            )
                        }
                    }
                }

                KlickIconButton(
                    icon = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.grid_split_clear_image),
                    backgroundColor = colors.accents.coral,
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onClearWatermark
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPickWatermark)
                    .padding(vertical = spacing.gutterMd),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                KlickIconBadge(
                    icon = Icons.Rounded.Image,
                    accent = KlickAccent.Coral,
                    size = 48.dp,
                    iconSize = 24.dp,
                    shape = KlickTheme.shapes.medium,
                    bordered = true
                )
                Spacer(Modifier.height(spacing.gutterSm))
                KlickText(
                    text = stringResource(R.string.watermark_no_watermark_img),
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
                Spacer(Modifier.height(spacing.gutterMd))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickButton(
                        text = stringResource(R.string.watermark_pick_watermark_img),
                        variant = KlickButtonVariant.Accent,
                        accent = KlickAccent.Coral,
                        leadingIcon = Icons.Rounded.AddPhotoAlternate,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                        onClick = onPickWatermark
                    )
                    KlickButton(
                        text = stringResource(R.string.watermark_crop_watermark_img),
                        variant = KlickButtonVariant.Surface,
                        leadingIcon = Icons.Rounded.Crop,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                        onClick = onCropWatermark
                    )
                }
            }
        }
    }
}

@Composable
private fun CommonSettingsPanel(
    state: WatermarkUiState,
    onEvent: (WatermarkUiEvent) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            KlickLabeledSlider(
                label = stringResource(R.string.watermark_alpha_label),
                value = state.config.alpha,
                onValueChange = { onEvent(WatermarkUiEvent.OnAlphaChanged(it)) },
                valueRange = 0.05f..1f,
                valueFormatter = { "${(it * 100).roundToInt()}%" },
                accent = KlickAccent.Coral
            )

            KlickDivider()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KlickLabeledSlider(
                    label = stringResource(R.string.watermark_rotation_label),
                    value = state.config.rotation,
                    onValueChange = { onEvent(WatermarkUiEvent.OnRotationChanged(it)) },
                    valueRange = -180f..180f,
                    valueFormatter = { "${it.roundToInt()}°" },
                    accent = KlickAccent.Coral
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset)
                ) {
                    val angles = listOf(-90f, -45f, -30f, 0f, 30f, 45f, 90f)
                    items(angles) { angle ->
                        val isSelected = state.config.rotation.roundToInt() == angle.roundToInt()
                        KlickChip(
                            label = "${angle.toInt()}°",
                            selected = isSelected,
                            onClick = { onEvent(WatermarkUiEvent.OnRotationChanged(angle)) },
                            selectedAccent = KlickAccent.Coral
                        )
                    }
                }
            }

            KlickDivider()

            if (state.config.type == WatermarkType.TEXT) {
                KlickLabeledSlider(
                    label = stringResource(R.string.watermark_size_label),
                    value = state.config.textSize,
                    onValueChange = { onEvent(WatermarkUiEvent.OnTextSizeChanged(it)) },
                    valueRange = 12f..96f,
                    valueFormatter = { "${it.roundToInt()} sp" },
                    accent = KlickAccent.Coral
                )
            } else {
                KlickLabeledSlider(
                    label = stringResource(R.string.watermark_scale_label),
                    value = state.config.imageScale,
                    onValueChange = { onEvent(WatermarkUiEvent.OnImageScaleChanged(it)) },
                    valueRange = 0.1f..3f,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                    accent = KlickAccent.Coral
                )
            }

            KlickDivider()

            KlickLabeledSlider(
                label = stringResource(R.string.watermark_spacing_h_label),
                value = state.config.horizontalSpacing,
                onValueChange = { onEvent(WatermarkUiEvent.OnHorizontalSpacingChanged(it)) },
                valueRange = 20f..400f,
                valueFormatter = { "${it.roundToInt()} px" },
                accent = KlickAccent.Coral
            )

            KlickDivider()

            KlickLabeledSlider(
                label = stringResource(R.string.watermark_spacing_v_label),
                value = state.config.verticalSpacing,
                onValueChange = { onEvent(WatermarkUiEvent.OnVerticalSpacingChanged(it)) },
                valueRange = 20f..400f,
                valueFormatter = { "${it.roundToInt()} px" },
                accent = KlickAccent.Coral
            )
        }
    }
}

private fun resolveWatermarkToastTone(context: Context, message: String): KlickToastTone = when {
    message == context.getString(R.string.watermark_saved_success) -> KlickToastTone.Success
    message == context.getString(R.string.watermark_need_bg_prompt) ||
        message == context.getString(R.string.watermark_need_wm_img_prompt) -> KlickToastTone.Warning
    message == context.getString(R.string.watermark_save_failed) ||
        message == context.getString(R.string.crop_read_failed) ||
        message == context.getString(R.string.image_preview_load_failed) ||
        message.startsWith(context.getString(R.string.crop_load_error, "")) ||
        message.startsWith(context.getString(R.string.msg_process_failed, "")) -> KlickToastTone.Error
    else -> KlickToastTone.Default
}
