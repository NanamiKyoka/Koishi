package com.nanami.koishi.feature.tools.image_obfuscation

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Key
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedVisibility
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.overlays.KlickPopupMenu
import com.nanami.klickui.components.overlays.KlickPopupMenuEntry
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.image_obfuscation.engine.ObfuscationMode
import kotlinx.coroutines.launch

@Composable
fun ImageObfuscationRoute(
    viewModel: ImageObfuscationViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ImageObfuscationScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun ImageObfuscationScreen(
    uiState: ImageObfuscationUiState,
    onEvent: (ImageObfuscationUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var showPreview by remember { mutableStateOf(false) }

    val multiplePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onEvent(ImageObfuscationUiEvent.OnImagesSelected(uris))
        }
    }

    val pickImages = {
        multiplePhotoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val userMessage = uiState.userMessage
    LaunchedEffect(userMessage) {
        if (userMessage != null) {
            val tone = resolveImageObfuscationToastTone(context, userMessage)
            onEvent(ImageObfuscationUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    if (uiState.isHelpDialogOpen) {
        HelpDialog(onDismiss = { onEvent(ImageObfuscationUiEvent.OnToggleHelpDialog(false)) })
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.image_obfuscation_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    if (uiState.currentBitmap != null) {
                        KlickIconButton(
                            icon = Icons.AutoMirrored.Rounded.RotateRight,
                            contentDescription = stringResource(R.string.rotate_90),
                            onClick = { onEvent(ImageObfuscationUiEvent.OnRotateCurrent) }
                        )
                    }
                    KlickButton(
                        text = stringResource(R.string.help),
                        variant = KlickButtonVariant.Ghost,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = { onEvent(ImageObfuscationUiEvent.OnToggleHelpDialog(true)) }
                    )
                }
            )
        }
    ) { innerPadding ->
        AdaptiveContentWidth(maxWidth = 1400.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val countText = if (uiState.totalCount > 0) {
                        stringResource(R.string.selected_images_count, uiState.totalCount)
                    } else {
                        stringResource(R.string.no_images_selected)
                    }
                    KlickStatusBadge(
                        text = countText,
                        accent = if (uiState.totalCount > 0) KlickAccent.Mint else null
                    )
                    if (uiState.imageWidth > 0 && uiState.imageHeight > 0) {
                        KlickStatusBadge(
                            text = stringResource(R.string.resolution_format, uiState.imageWidth, uiState.imageHeight),
                            accent = KlickAccent.Blue
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                ModeSelectorBar(
                    currentMode = uiState.mode,
                    onModeSelected = { onEvent(ImageObfuscationUiEvent.OnModeSelected(it)) }
                )

                KlickShadowSafeAnimatedVisibility(visible = uiState.mode.requiresKey) {
                    KeyInputField(
                        mode = uiState.mode,
                        key = uiState.key,
                        onKeyChanged = { onEvent(ImageObfuscationUiEvent.OnKeyChanged(it)) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val currentBitmap = uiState.currentBitmap
                    if (currentBitmap != null) {
                        KlickSurface(
                            modifier = Modifier.fillMaxSize(),
                            shape = KlickTheme.shapes.medium,
                            backgroundColor = colors.surface,
                            borderColor = colors.outline,
                            onClick = { showPreview = true },
                            contentPadding = PaddingValues(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = currentBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.preview_image),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                    } else {
                        KlickEmptyState(
                            title = stringResource(R.string.no_images_selected),
                            subtitle = stringResource(R.string.supported_algorithms_hint),
                            icon = Icons.Rounded.AddPhotoAlternate,
                            accent = KlickAccent.Coral,
                            actionText = stringResource(R.string.tap_to_pick_images),
                            onAction = pickImages
                        )
                    }

                    if (uiState.isProcessing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(KlickTheme.shapes.medium)
                                .background(Color.Black.copy(alpha = 0.52f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KlickLoadingIndicator(
                                    size = 36.dp,
                                    accent = KlickAccent.Yellow,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    borderColor = Color.White.copy(alpha = 0.5f)
                                )
                                KlickText(
                                    text = stringResource(R.string.calculating),
                                    color = Color.White,
                                    style = KlickTextStyle.LabelLarge
                                )
                                if (uiState.processingProgress > 0f) {
                                    KlickProgressBar(
                                        progress = uiState.processingProgress,
                                        accent = KlickAccent.Coral,
                                        modifier = Modifier.width(180.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.images.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))

                    ThumbnailRow(
                        images = uiState.images,
                        selectedIndex = uiState.selectedIndex,
                        onSelectIndex = { onEvent(ImageObfuscationUiEvent.OnSelectImageIndex(it)) },
                        onAddClick = pickImages
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                ActionButtonsGrid(
                    hasImage = uiState.totalCount > 0,
                    isProcessing = uiState.isProcessing,
                    onObfuscateCurrent = { onEvent(ImageObfuscationUiEvent.OnObfuscateCurrent) },
                    onDeobfuscateCurrent = { onEvent(ImageObfuscationUiEvent.OnDeobfuscateCurrent) },
                    onRemoveCurrent = { onEvent(ImageObfuscationUiEvent.OnRemoveCurrent) },
                    onRestoreCurrent = { onEvent(ImageObfuscationUiEvent.OnRestoreCurrent) },
                    onSaveCurrent = { onEvent(ImageObfuscationUiEvent.OnSaveCurrent) },
                    onObfuscateAll = { onEvent(ImageObfuscationUiEvent.OnObfuscateAll) },
                    onDeobfuscateAll = { onEvent(ImageObfuscationUiEvent.OnDeobfuscateAll) },
                    onRemoveAll = { onEvent(ImageObfuscationUiEvent.OnRemoveAll) },
                    onRestoreAll = { onEvent(ImageObfuscationUiEvent.OnRestoreAll) },
                    onSaveAll = { onEvent(ImageObfuscationUiEvent.OnSaveAll) }
                )
            }
        }
    }

    if (showPreview && uiState.currentBitmap != null) {
        val previewImages = if (uiState.images.isNotEmpty()) {
            uiState.images.map { it.bitmap }
        } else {
            listOfNotNull(uiState.currentBitmap)
        }
        val initialIdx = uiState.selectedIndex.coerceIn(0, (previewImages.size - 1).coerceAtLeast(0))

        ImagePreviewDialog(
            images = previewImages,
            initialIndex = initialIdx,
            title = stringResource(R.string.preview_image),
            albumFolder = AlbumFolders.IMAGE_OBFUSCATION,
            onIndexChanged = { newIndex ->
                if (newIndex in uiState.images.indices && newIndex != uiState.selectedIndex) {
                    onEvent(ImageObfuscationUiEvent.OnSelectImageIndex(newIndex))
                }
            },
            onDismissRequest = { showPreview = false }
        )
    }
}

@Composable
private fun ModeSelectorBar(
    currentMode: ObfuscationMode,
    onModeSelected: (ObfuscationMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "arrowRotation"
    )

    val modeEntries = ObfuscationMode.entries.map { mode ->
        val isSelected = mode == currentMode
        KlickPopupMenuEntry.Item(
            label = stringResource(mode.titleRes),
            supportingText = stringResource(mode.descRes),
            icon = if (isSelected) Icons.Rounded.Check else null,
            highlighted = isSelected,
            onClick = { onModeSelected(mode) }
        )
    }

    Box(modifier = modifier.fillMaxWidth()) {
        KlickSurface(
            onClick = { expanded = true },
            shape = KlickTheme.shapes.medium,
            backgroundColor = colors.surface,
            borderColor = colors.outline,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KlickText(
                        text = stringResource(R.string.mode_prefix),
                        style = KlickTextStyle.LabelMedium,
                        muted = true
                    )
                    KlickText(
                        text = stringResource(currentMode.titleRes),
                        style = KlickTextStyle.LabelLarge,
                        color = colors.primary
                    )
                }
                KlickIcon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = stringResource(R.string.select_mode),
                    tint = colors.onSurfaceMuted,
                    modifier = Modifier.graphicsLayer { rotationZ = arrowRotation }
                )
            }
        }

        KlickPopupMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            entries = modeEntries,
            maxWidth = 340.dp,
            accent = KlickAccent.Coral
        )
    }
}

@Composable
private fun KeyInputField(
    mode: ObfuscationMode,
    key: String,
    onKeyChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    KlickTextField(
        value = key,
        onValueChange = onKeyChanged,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        placeholder = stringResource(mode.keyHintRes),
        leadingIcon = {
            KlickIcon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp)
            )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (mode.isNumericKey) KeyboardType.Decimal else KeyboardType.Text
        )
    )
}

@Composable
private fun ThumbnailRow(
    images: List<ObfuscatedImageItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val elevation = KlickTheme.elevation

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(
            start = 4.dp,
            top = 2.dp,
            end = elevation.shadowOffset.coerceAtLeast(4.dp),
            bottom = elevation.shadowOffset
        )
    ) {
        itemsIndexed(images, key = { _, item -> item.id }) { index, item ->
            val isSelected = index == selectedIndex
            KlickSurface(
                modifier = Modifier.size(60.dp),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.surface,
                borderColor = if (isSelected) colors.accents.coral else colors.outline,
                borderWidth = if (isSelected) 2.5.dp else elevation.borderWidth,
                shadowEnabled = isSelected,
                onClick = { onSelectIndex(index) }
            ) {
                Image(
                    bitmap = item.thumbnail.asImageBitmap(),
                    contentDescription = item.filename,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        item {
            KlickIconButton(
                icon = Icons.Rounded.AddPhotoAlternate,
                contentDescription = stringResource(R.string.add_more_images),
                size = 60.dp,
                iconSize = 26.dp,
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.surface,
                onClick = onAddClick
            )
        }
    }
}

@Composable
private fun ActionButtonsGrid(
    hasImage: Boolean,
    isProcessing: Boolean,
    onObfuscateCurrent: () -> Unit,
    onDeobfuscateCurrent: () -> Unit,
    onRemoveCurrent: () -> Unit,
    onRestoreCurrent: () -> Unit,
    onSaveCurrent: () -> Unit,
    onObfuscateAll: () -> Unit,
    onDeobfuscateAll: () -> Unit,
    onRemoveAll: () -> Unit,
    onRestoreAll: () -> Unit,
    onSaveAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEnabled = hasImage && !isProcessing
    val buttonShape = KlickTheme.shapes.small
    val buttonPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
    val allLabel = stringResource(R.string.btn_all)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KlickButton(
                text = stringResource(R.string.btn_obfuscate),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Purple,
                enabled = isEnabled,
                shape = buttonShape,
                contentPadding = buttonPadding,
                onClick = onObfuscateCurrent,
                modifier = Modifier.weight(1f)
            )
            KlickButton(
                text = stringResource(R.string.btn_deobfuscate),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Blue,
                enabled = isEnabled,
                shape = buttonShape,
                contentPadding = buttonPadding,
                onClick = onDeobfuscateCurrent,
                modifier = Modifier.weight(1f)
            )
            KlickButton(
                text = stringResource(R.string.btn_remove),
                variant = KlickButtonVariant.Destructive,
                enabled = isEnabled,
                shape = buttonShape,
                contentPadding = buttonPadding,
                onClick = onRemoveCurrent,
                modifier = Modifier.weight(1f)
            )
            KlickButton(
                text = stringResource(R.string.btn_restore),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Yellow,
                enabled = isEnabled,
                shape = buttonShape,
                contentPadding = buttonPadding,
                onClick = onRestoreCurrent,
                modifier = Modifier.weight(1f)
            )
            KlickButton(
                text = stringResource(R.string.btn_save),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Mint,
                enabled = isEnabled,
                shape = buttonShape,
                contentPadding = buttonPadding,
                onClick = onSaveCurrent,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KlickButton(
                text = allLabel,
                variant = KlickButtonVariant.Surface,
                enabled = isEnabled,
                shape = buttonShape,
                contentPadding = buttonPadding,
                onClick = onObfuscateAll,
                modifier = Modifier.weight(1f)
            )
            KlickButton(
                text = allLabel,
                variant = KlickButtonVariant.Surface,
                enabled = isEnabled,
                shape = buttonShape,
                contentPadding = buttonPadding,
                onClick = onDeobfuscateAll,
                modifier = Modifier.weight(1f)
            )
            KlickButton(
                text = allLabel,
                variant = KlickButtonVariant.Surface,
                enabled = isEnabled,
                shape = buttonShape,
                contentPadding = buttonPadding,
                onClick = onRemoveAll,
                modifier = Modifier.weight(1f)
            )
            KlickButton(
                text = allLabel,
                variant = KlickButtonVariant.Surface,
                enabled = isEnabled,
                shape = buttonShape,
                contentPadding = buttonPadding,
                onClick = onRestoreAll,
                modifier = Modifier.weight(1f)
            )
            KlickButton(
                text = allLabel,
                variant = KlickButtonVariant.Surface,
                enabled = isEnabled,
                shape = buttonShape,
                contentPadding = buttonPadding,
                onClick = onSaveAll,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HelpDialog(onDismiss: () -> Unit) {
    val colors = KlickTheme.colors

    KlickModalDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.dialog_help_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_got_it),
            showDismissButton = false,
            onConfirm = onDismiss,
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KlickText(
                text = stringResource(R.string.dialog_help_1),
                style = KlickTextStyle.BodyMedium
            )
            KlickText(
                text = stringResource(R.string.dialog_help_2),
                style = KlickTextStyle.BodyMedium
            )
            KlickText(
                text = stringResource(R.string.dialog_help_3),
                style = KlickTextStyle.BodyMedium
            )
            KlickText(
                text = stringResource(R.string.dialog_help_4),
                style = KlickTextStyle.BodyMedium
            )
            KlickText(
                text = stringResource(R.string.dialog_help_5),
                style = KlickTextStyle.LabelSmall,
                color = colors.accents.coral
            )
        }
    }
}

private fun resolveImageObfuscationToastTone(context: Context, message: String): KlickToastTone = when {
    message.startsWith(context.getString(R.string.msg_loaded_images, 0).substringBefore("0")) ||
        message.endsWith(context.getString(R.string.msg_action_completed, "")) ||
        message == context.getString(R.string.msg_restored_current) ||
        message == context.getString(R.string.msg_restored_all) ||
        message == context.getString(R.string.msg_saved_to_gallery) ||
        message.startsWith(context.getString(R.string.msg_saved_all_to_gallery, 0).substringBefore("0")) -> {
        KlickToastTone.Success
    }
    message == context.getString(R.string.msg_select_images_first) ||
        message == context.getString(R.string.msg_invalid_decimal_key) ||
        message == context.getString(R.string.msg_invalid_text_key) ||
        message == context.getString(R.string.msg_no_image_to_save) -> {
        KlickToastTone.Warning
    }
    message == context.getString(R.string.msg_save_failed) ||
        message == context.getString(R.string.msg_oom_error) ||
        message == context.getString(R.string.file_not_found) ||
        message.startsWith(context.getString(R.string.msg_process_failed, "")) ||
        message.startsWith(context.getString(R.string.msg_batch_failed, "")) -> {
        KlickToastTone.Error
    }
    else -> KlickToastTone.Default
}
