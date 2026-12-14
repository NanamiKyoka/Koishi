package com.nanami.koishi.feature.tools.meme_maker

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TextFields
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickColorPickerDialog
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.LocalWindowLayoutMode
import com.nanami.koishi.core.designsystem.adaptive.WindowLayoutMode
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.meme_maker.components.ForegroundMaskPanel
import com.nanami.koishi.feature.tools.meme_maker.components.StickerCanvas
import com.nanami.koishi.feature.tools.meme_maker.components.StickerLibraryPanel
import com.nanami.koishi.feature.tools.meme_maker.components.StickerTuningPanel
import com.nanami.koishi.feature.tools.meme_maker.engine.MemeTextFont
import kotlinx.coroutines.launch

@Composable
fun MemeMakerRoute(
    viewModel: MemeMakerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { message ->
            val tone = resolveMemeMakerToastTone(context, message)
            viewModel.onEvent(MemeMakerUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = message, tone = tone)
            }
        }
    }

    val backgroundPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.onEvent(MemeMakerUiEvent.OnBackgroundPicked(it)) }
    }

    val localStickerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.onEvent(MemeMakerUiEvent.OnLocalStickerPicked(it)) }
    }

    MemeMakerScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onPickBackground = {
            backgroundPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onPickLocalSticker = {
            localStickerPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        modifier = modifier
    )
}

@Composable
fun MemeMakerScreen(
    state: MemeMakerUiState,
    onEvent: (MemeMakerUiEvent) -> Unit,
    onBack: () -> Unit,
    onPickBackground: () -> Unit,
    onPickLocalSticker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickScaffold(
        modifier = modifier,
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.meme_maker_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = stringResource(R.string.meme_help_title),
                        onClick = { onEvent(MemeMakerUiEvent.OnToggleHelpDialog(true)) }
                    )
                    KlickIconButton(
                        icon = Icons.Rounded.Save,
                        contentDescription = stringResource(R.string.image_preview_save),
                        backgroundColor = colors.accents.coral,
                        onClick = { onEvent(MemeMakerUiEvent.OnSavePng) }
                    )
                }
            )
        }
    ) { padding ->
        val isExpanded = LocalWindowLayoutMode.current == WindowLayoutMode.EXPANDED
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = spacing.pageMargin)
            .navigationBarsPadding()

        if (isExpanded) {
            Row(
                modifier = contentModifier,
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd),
            ) {
                MemeCanvasArea(
                    state = state,
                    onEvent = onEvent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                Column(
                    modifier = Modifier
                        .width(380.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        MemeControlsPanel(
                            state = state,
                            onEvent = onEvent,
                            onPickLocalSticker = onPickLocalSticker,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (state.editMode == MemeEditMode.NORMAL) {
                        MemeToolbar(
                            state = state,
                            onEvent = onEvent,
                            onPickBackground = onPickBackground,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = contentModifier,
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
            ) {
                MemeCanvasArea(
                    state = state,
                    onEvent = onEvent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                MemeControlsPanel(
                    state = state,
                    onEvent = onEvent,
                    onPickLocalSticker = onPickLocalSticker,
                )
                if (state.editMode == MemeEditMode.NORMAL) {
                    MemeToolbar(
                        state = state,
                        onEvent = onEvent,
                        onPickBackground = onPickBackground,
                    )
                }
            }
        }
    }

    val editingStickerId = state.textEditorStickerId
    TextStickerEditorDialog(
        visible = editingStickerId != null,
        text = state.editorText,
        font = state.editorFont,
        strokeEnabled = state.editorStrokeEnabled,
        color = state.editorColor,
        strokeColor = state.editorStrokeColor,
        onTextChanged = { onEvent(MemeMakerUiEvent.OnEditorTextChanged(it)) },
        onFontChanged = { onEvent(MemeMakerUiEvent.OnEditorFontChanged(it)) },
        onStrokeToggled = { onEvent(MemeMakerUiEvent.OnEditorStrokeToggled(it)) },
        onPickColor = { onEvent(MemeMakerUiEvent.OnOpenColorPicker(it)) },
        onDeleteSticker = {
            editingStickerId?.let { onEvent(MemeMakerUiEvent.OnDeleteSticker(it)) }
        },
        onDismiss = { onEvent(MemeMakerUiEvent.OnCloseTextEditor) }
    )

    var cachedColorTarget by remember { mutableStateOf<MemeColorTarget?>(null) }
    if (state.colorTarget != null) cachedColorTarget = state.colorTarget
    val activeColorTarget = cachedColorTarget ?: MemeColorTarget.TEXT
    KlickColorPickerDialog(
        visible = state.colorTarget != null,
        onDismissRequest = { onEvent(MemeMakerUiEvent.OnCloseColorPicker) },
        onConfirm = { onEvent(MemeMakerUiEvent.OnColorPicked(it.toArgb())) },
        initialColor = Color(
            if (activeColorTarget == MemeColorTarget.TEXT) state.editorColor else state.editorStrokeColor
        ),
        title = stringResource(
            if (activeColorTarget == MemeColorTarget.TEXT) R.string.meme_text_color else R.string.meme_text_stroke_color
        ),
        showAlpha = true,
        accent = KlickAccent.Coral
    )

    KlickModalDialog(
        visible = state.showHelpDialog,
        onDismissRequest = { onEvent(MemeMakerUiEvent.OnToggleHelpDialog(false)) },
        title = stringResource(R.string.meme_help_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.meme_confirm),
            showDismissButton = false,
            confirmAccent = KlickAccent.Coral,
            onConfirm = { onEvent(MemeMakerUiEvent.OnToggleHelpDialog(false)) },
        )
    ) {
        KlickText(
            text = stringResource(R.string.meme_help_content),
            style = KlickTextStyle.BodyMedium,
            muted = true
        )
    }

    state.previewBitmap?.let { bitmap ->
        ImagePreviewDialog(
            bitmap = bitmap,
            title = stringResource(R.string.meme_preview_title),
            albumFolder = AlbumFolders.MEME_MAKER,
            onDismissRequest = { onEvent(MemeMakerUiEvent.OnClosePreview) }
        )
    }

    KlickModalDialog(
        visible = state.isProcessing && state.progressStage.isNotBlank(),
        onDismissRequest = {},
        title = state.progressStage.ifBlank { stringResource(R.string.meme_maker_title) },
        actions = null,
        dismissOnClickOutside = false,
    ) {
        KlickProgressBar(
            accent = KlickAccent.Coral,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MemeCanvasArea(
    state: MemeMakerUiState,
    onEvent: (MemeMakerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        StickerCanvas(
            background = state.backgroundBitmap,
            foregroundOverlay = state.foregroundOverlayBitmap,
            stickers = state.stickers,
            stickerBitmaps = state.stickerBitmaps,
            canvasWidth = state.canvasWidth,
            canvasHeight = state.canvasHeight,
            selectedStickerId = state.selectedStickerId,
            editMode = state.editMode,
            maskTool = state.maskTool,
            maskBrushSize = state.maskBrushSize,
            penPath = state.penDraft,
            onSelectSticker = { onEvent(MemeMakerUiEvent.OnSelectSticker(it)) },
            onTransformSticker = { id, transform ->
                onEvent(MemeMakerUiEvent.OnTransformSticker(id, transform))
            },
            onCommitMaskOperation = { onEvent(MemeMakerUiEvent.OnCommitMaskOperation(it)) },
            onPenPathChanged = { onEvent(MemeMakerUiEvent.OnPenPathChanged(it)) },
            onRequestPreview = { onEvent(MemeMakerUiEvent.OnRequestPreview) },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun MemeControlsPanel(
    state: MemeMakerUiState,
    onEvent: (MemeMakerUiEvent) -> Unit,
    onPickLocalSticker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.editMode == MemeEditMode.FOREGROUND) {
        ForegroundMaskPanel(
            tool = state.maskTool,
            brushSize = state.maskBrushSize,
            hasMask = state.hasForegroundContent,
            penPath = state.penDraft,
            onToolChanged = { onEvent(MemeMakerUiEvent.OnSetMaskTool(it)) },
            onBrushSizeChanged = { onEvent(MemeMakerUiEvent.OnSetMaskBrushSize(it)) },
            onUndo = { onEvent(MemeMakerUiEvent.OnUndoMaskOperation) },
            onClear = { onEvent(MemeMakerUiEvent.OnClearForegroundMask) },
            onClosePenPath = { onEvent(MemeMakerUiEvent.OnClosePenPath) },
            onUndoPenAnchor = { onEvent(MemeMakerUiEvent.OnUndoPenAnchor) },
            onCommitPenPath = { onEvent(MemeMakerUiEvent.OnCommitPenPath) },
            onCancelPenPath = { onEvent(MemeMakerUiEvent.OnCancelPenPath) },
            onCancel = { onEvent(MemeMakerUiEvent.OnCancelForegroundEdit) },
            onConfirm = { onEvent(MemeMakerUiEvent.OnConfirmForegroundEdit) },
            modifier = modifier,
        )
    } else if (state.showAssetPanel) {
        StickerLibraryPanel(
            packs = state.packs,
            assets = state.assets,
            localStickers = state.localStickers,
            downloadingPackId = state.downloadingPackId,
            downloadProgress = state.downloadProgress,
            onCollapse = { onEvent(MemeMakerUiEvent.OnToggleAssetPanel(false)) },
            onDownloadPack = { onEvent(MemeMakerUiEvent.OnDownloadPack(it)) },
            onRemovePack = { onEvent(MemeMakerUiEvent.OnRemovePack(it)) },
            onPickAsset = { onEvent(MemeMakerUiEvent.OnStickerAssetPicked(it)) },
            onImportLocal = onPickLocalSticker,
            onPickLocal = { onEvent(MemeMakerUiEvent.OnLocalStickerPicked(Uri.parse(it.uri))) },
            onRemoveLocal = { onEvent(MemeMakerUiEvent.OnRemoveLocalSticker(it)) },
            modifier = modifier,
        )
    } else {
        val sticker = state.selectedSticker
        StickerTuningPanel(
            sticker = sticker,
            onTransformChanged = { transform ->
                sticker?.let {
                    onEvent(MemeMakerUiEvent.OnTransformSticker(it.id, transform))
                }
            },
            onEditText = { sticker?.let { onEvent(MemeMakerUiEvent.OnOpenTextEditor(it.id)) } },
            onFlip = { sticker?.let { onEvent(MemeMakerUiEvent.OnFlipSticker(it.id)) } },
            onDuplicate = { sticker?.let { onEvent(MemeMakerUiEvent.OnDuplicateSticker(it.id)) } },
            onBringToFront = { sticker?.let { onEvent(MemeMakerUiEvent.OnBringStickerToFront(it.id)) } },
            onSendToBack = { sticker?.let { onEvent(MemeMakerUiEvent.OnSendStickerToBack(it.id)) } },
            onDelete = { sticker?.let { onEvent(MemeMakerUiEvent.OnDeleteSticker(it.id)) } },
            modifier = modifier,
        )
    }
}

@Composable
private fun MemeToolbar(
    state: MemeMakerUiState,
    onEvent: (MemeMakerUiEvent) -> Unit,
    onPickBackground: () -> Unit,
) {
    val spacing = KlickTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = spacing.gutterSm),
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
    ) {
        ToolBarButton(
            icon = Icons.Rounded.Layers,
            labelRes = R.string.meme_sticker_library,
            emphasized = state.showAssetPanel,
            onClick = { onEvent(MemeMakerUiEvent.OnToggleAssetPanel(!state.showAssetPanel)) },
            modifier = Modifier.weight(1f),
        )
        ToolBarButton(
            icon = Icons.Rounded.TextFields,
            labelRes = R.string.meme_add_text_sticker,
            onClick = { onEvent(MemeMakerUiEvent.OnAddTextSticker) },
            modifier = Modifier.weight(1f),
        )
        ToolBarButton(
            icon = Icons.Rounded.Brush,
            labelRes = R.string.meme_action_foreground,
            onClick = { onEvent(MemeMakerUiEvent.OnBeginForegroundEdit) },
            modifier = Modifier.weight(1f),
        )
        ToolBarButton(
            icon = Icons.Rounded.Image,
            labelRes = R.string.meme_pick_background,
            onClick = onPickBackground,
            onLongClick = if (state.background != null) {
                { onEvent(MemeMakerUiEvent.OnClearBackground) }
            } else {
                null
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ToolBarButton(
    icon: ImageVector,
    labelRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val colors = KlickTheme.colors
    val backgroundColor = if (emphasized) colors.accents.coral else colors.surface
    val contentColor = colors.contentColorFor(backgroundColor)
    val borderColor = if (emphasized) colors.outlineAccent else colors.outline

    KlickSurface(
        modifier = modifier.height(56.dp),
        shape = KlickTheme.shapes.medium,
        backgroundColor = backgroundColor,
        contentColor = contentColor,
        borderColor = borderColor,
        onClick = onClick,
        onLongClick = onLongClick,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KlickIcon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            KlickText(
                text = stringResource(labelRes),
                style = KlickTextStyle.LabelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TextStickerEditorDialog(
    visible: Boolean,
    text: String,
    font: MemeTextFont,
    strokeEnabled: Boolean,
    color: Int,
    strokeColor: Int,
    onTextChanged: (String) -> Unit,
    onFontChanged: (MemeTextFont) -> Unit,
    onStrokeToggled: (Boolean) -> Unit,
    onPickColor: (MemeColorTarget) -> Unit,
    onDeleteSticker: () -> Unit,
    onDismiss: () -> Unit
) {
    val spacing = KlickTheme.spacing

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.meme_text_editor_title),
        actions = null,
        footer = {
            KlickButton(
                text = stringResource(R.string.meme_text_delete_sticker),
                variant = KlickButtonVariant.Destructive,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = onDeleteSticker
            )
            KlickButton(
                text = stringResource(R.string.meme_confirm),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Coral,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = onDismiss
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
            KlickTextField(
                value = text,
                onValueChange = onTextChanged,
                label = stringResource(R.string.meme_text_hint),
                singleLine = false,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            KlickText(
                text = stringResource(R.string.meme_text_font),
                style = KlickTextStyle.LabelMedium
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                MemeTextFont.entries.forEach { item ->
                    KlickChip(
                        label = stringResource(item.labelRes),
                        selected = font == item,
                        selectedAccent = KlickAccent.Coral,
                        onClick = { onFontChanged(item) }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                KlickText(
                    text = stringResource(R.string.meme_text_stroke),
                    style = KlickTextStyle.LabelMedium,
                    modifier = Modifier.weight(1f)
                )
                KlickSwitch(
                    checked = strokeEnabled,
                    onCheckedChange = onStrokeToggled,
                    checkedAccent = KlickAccent.Coral
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
                ColorButton(
                    label = stringResource(R.string.meme_text_color),
                    color = color,
                    onClick = { onPickColor(MemeColorTarget.TEXT) },
                    modifier = Modifier.weight(1f)
                )
                ColorButton(
                    label = stringResource(R.string.meme_text_stroke_color),
                    color = strokeColor,
                    onClick = { onPickColor(MemeColorTarget.STROKE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ColorButton(
    label: String,
    color: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors

    KlickSurface(
        modifier = modifier,
        shape = CircleShape,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(Color(color), CircleShape)
                    .border(
                        width = KlickTheme.elevation.borderWidth,
                        color = colors.outline,
                        shape = CircleShape
                    )
            )
            Spacer(Modifier.width(6.dp))
            KlickText(
                text = label,
                style = KlickTextStyle.LabelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun resolveMemeMakerToastTone(context: Context, message: String): KlickToastTone = when {
    message == context.getString(R.string.meme_saved_image_success) ||
        message.contains("已下载") -> KlickToastTone.Success
    message == context.getString(R.string.meme_need_background) ||
        message == context.getString(R.string.meme_need_content) -> KlickToastTone.Warning
    message == context.getString(R.string.meme_image_read_failed) ||
        message == context.getString(R.string.meme_sticker_unavailable) ||
        message == context.getString(R.string.meme_asset_download_failed) ||
        message == context.getString(R.string.meme_save_failed) -> KlickToastTone.Error
    else -> KlickToastTone.Default
}
