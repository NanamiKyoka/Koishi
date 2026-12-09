package com.nanami.koishi.feature.tools.image_stitching

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.ViewColumn
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.controls.KlickRangeSlider
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.foundation.klickShadowSafeVerticalScroll
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ImageStitchingRoute(
    viewModel: ImageStitchingViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val userMessage = uiState.userMessage

    LaunchedEffect(userMessage) {
        if (userMessage != null) {
            val tone = resolveImageStitchingToastTone(context, userMessage)
            viewModel.onEvent(ImageStitchingUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    ImageStitchingScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack
    )
}

@Composable
fun ImageStitchingScreen(
    uiState: ImageStitchingUiState,
    onEvent: (ImageStitchingUiEvent) -> Unit,
    onBack: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    val pickImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            onEvent(ImageStitchingUiEvent.OnImagesSelected(uris))
        }
    }

    KlickScaffold(
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = when (uiState.stage) {
                    StitchingPageStage.IMAGE_LIST -> stringResource(R.string.stitching_title)
                    StitchingPageStage.SUBTITLE_EDITOR -> stringResource(R.string.stitching_subtitle_editor_title)
                    StitchingPageStage.RESULT_PREVIEW -> stringResource(R.string.stitching_preview_title)
                },
                onNavigateBack = {
                    when (uiState.stage) {
                        StitchingPageStage.IMAGE_LIST -> onBack()
                        else -> onEvent(ImageStitchingUiEvent.OnBackToImageList)
                    }
                },
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    if (uiState.stage == StitchingPageStage.IMAGE_LIST && uiState.images.isNotEmpty()) {
                        KlickIconButton(
                            icon = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.stitching_clear_all),
                            backgroundColor = colors.accents.coral,
                            onClick = { onEvent(ImageStitchingUiEvent.OnClearAllImages) }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 1400.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (uiState.stage) {
                    StitchingPageStage.IMAGE_LIST -> {
                        ImageListContent(
                            images = uiState.images,
                            onAddImages = { pickImagesLauncher.launch("image/*") },
                            onRemoveImage = { onEvent(ImageStitchingUiEvent.OnRemoveImage(it)) },
                            onMoveImage = { from, to -> onEvent(ImageStitchingUiEvent.OnMoveImage(from, to)) },
                            onOpenModeSelector = { onEvent(ImageStitchingUiEvent.OnShowModeDialog(true)) }
                        )
                    }
                    StitchingPageStage.SUBTITLE_EDITOR -> {
                        SubtitleEditorContent(
                            uiState = uiState,
                            onUpdateSettings = { onEvent(ImageStitchingUiEvent.OnUpdateSubtitleSettings(it)) },
                            onSave = { onEvent(ImageStitchingUiEvent.OnSaveResult) },
                            onBackToList = { onEvent(ImageStitchingUiEvent.OnBackToImageList) }
                        )
                    }
                    StitchingPageStage.RESULT_PREVIEW -> {
                        ResultPreviewContent(
                            uiState = uiState,
                            onReconfigure = { onEvent(ImageStitchingUiEvent.OnShowSettingsDialog(true)) },
                            onSave = { onEvent(ImageStitchingUiEvent.OnSaveResult) }
                        )
                    }
                }

                if (uiState.isProcessing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.scrim),
                        contentAlignment = Alignment.Center
                    ) {
                        KlickSurface(
                            shape = KlickTheme.shapes.large,
                            backgroundColor = colors.surface,
                            borderColor = colors.outline,
                            contentPadding = PaddingValues(spacing.gutterXl)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.gutterLg)
                            ) {
                                KlickLoadingIndicator(
                                    size = 28.dp,
                                    strokeWidth = 3.dp,
                                    accent = KlickAccent.Coral
                                )
                                KlickText(
                                    text = stringResource(R.string.stitching_processing),
                                    style = KlickTextStyle.BodyMedium,
                                    color = colors.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    SelectModeBottomDrawer(
        visible = uiState.showModeDialog,
        onDismiss = { onEvent(ImageStitchingUiEvent.OnShowModeDialog(false)) },
        onSelectMode = { onEvent(ImageStitchingUiEvent.OnSelectMode(it)) }
    )

    StitchingSettingsBottomDrawer(
        visible = uiState.showSettingsDialog &&
            (uiState.selectedMode == StitchingMode.HORIZONTAL || uiState.selectedMode == StitchingMode.VERTICAL),
        mode = uiState.selectedMode,
        settings = uiState.commonSettings,
        onDismiss = { onEvent(ImageStitchingUiEvent.OnShowSettingsDialog(false)) },
        onUpdateSettings = { onEvent(ImageStitchingUiEvent.OnUpdateCommonSettings(it)) },
        onStartStitching = { onEvent(ImageStitchingUiEvent.OnStartStitching) }
    )
}

@Composable
fun ImageListContent(
    images: List<StitchImageItem>,
    onAddImages: () -> Unit,
    onRemoveImage: (String) -> Unit,
    onMoveImage: (Int, Int) -> Unit,
    onOpenModeSelector: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        if (images.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(spacing.pageMargin),
                contentAlignment = Alignment.Center
            ) {
                KlickEmptyState(
                    title = stringResource(R.string.stitching_title),
                    icon = Icons.Rounded.PhotoLibrary,
                    accent = KlickAccent.Coral,
                    actionText = stringResource(R.string.stitching_add_image),
                    actionVariant = KlickButtonVariant.Accent,
                    onAction = onAddImages
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 110.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(spacing.pageMargin),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(images, key = { _, item -> item.id }) { index, item ->
                    ImageGridCard(
                        item = item,
                        index = index,
                        totalCount = images.size,
                        onRemove = { onRemoveImage(item.id) },
                        onMoveLeft = { if (index > 0) onMoveImage(index, index - 1) },
                        onMoveRight = { if (index < images.size - 1) onMoveImage(index, index + 1) }
                    )
                }

                item {
                    AddMoreCard(onClick = onAddImages)
                }
            }

            KlickDivider()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                contentAlignment = Alignment.Center
            ) {
                KlickButton(
                    text = if (images.size >= 2) {
                        stringResource(R.string.stitching_btn_select_mode)
                    } else {
                        stringResource(R.string.stitching_need_at_least_two)
                    },
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Coral,
                    enabled = images.size >= 2,
                    leadingIcon = Icons.Rounded.AutoAwesomeMotion,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenModeSelector
                )
            }
        }
    }
}

@Composable
fun ImageGridCard(
    item: StitchImageItem,
    index: Int,
    totalCount: Int,
    onRemove: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit
) {
    val colors = KlickTheme.colors

    KlickSurface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                bitmap = item.thumbnail.asImageBitmap(),
                contentDescription = item.filename,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            KlickSurface(
                modifier = Modifier
                    .padding(6.dp)
                    .align(Alignment.TopStart)
                    .size(24.dp),
                shape = CircleShape,
                backgroundColor = colors.accents.coral,
                borderColor = colors.outlineAccent,
                shadowEnabled = false,
                contentAlignment = Alignment.Center
            ) {
                KlickText(
                    text = "#${index + 1}",
                    style = KlickTextStyle.LabelSmall,
                    color = colors.contentColorFor(colors.accents.coral),
                    fontFamily = FontFamily.Monospace
                )
            }

            KlickIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.btn_remove),
                size = 28.dp,
                iconSize = 16.dp,
                shape = CircleShape,
                backgroundColor = colors.accents.coral,
                onClick = onRemove,
                modifier = Modifier
                    .padding(6.dp)
                    .align(Alignment.TopEnd)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.72f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable(enabled = index > 0, onClick = onMoveLeft),
                        contentAlignment = Alignment.Center
                    ) {
                        KlickIcon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = if (index > 0) Color.White else Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    KlickText(
                        text = "${item.width}×${item.height}",
                        style = KlickTextStyle.LabelSmall,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable(enabled = index < totalCount - 1, onClick = onMoveRight),
                        contentAlignment = Alignment.Center
                    ) {
                        KlickIcon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = if (index < totalCount - 1) Color.White else Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddMoreCard(onClick: () -> Unit) {
    val colors = KlickTheme.colors

    KlickSurface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KlickIconBadge(
                icon = Icons.Rounded.AddPhotoAlternate,
                accent = KlickAccent.Coral,
                size = 40.dp,
                iconSize = 22.dp,
                shape = CircleShape,
                bordered = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            KlickText(
                text = stringResource(R.string.stitching_add_image),
                style = KlickTextStyle.LabelMedium,
                muted = true
            )
        }
    }
}

@Composable
private fun SelectModeBottomDrawer(
    visible: Boolean,
    onDismiss: () -> Unit,
    onSelectMode: (StitchingMode) -> Unit
) {
    val spacing = KlickTheme.spacing

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.stitching_select_mode_title)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            ModeSelectionCard(
                title = stringResource(R.string.stitching_mode_horizontal),
                description = stringResource(R.string.stitching_mode_horizontal_desc),
                icon = Icons.Rounded.ViewColumn,
                onClick = { onSelectMode(StitchingMode.HORIZONTAL) }
            )

            ModeSelectionCard(
                title = stringResource(R.string.stitching_mode_vertical),
                description = stringResource(R.string.stitching_mode_vertical_desc),
                icon = Icons.Rounded.TableRows,
                onClick = { onSelectMode(StitchingMode.VERTICAL) }
            )

            ModeSelectionCard(
                title = stringResource(R.string.stitching_mode_subtitle),
                description = stringResource(R.string.stitching_mode_subtitle_desc),
                icon = Icons.Rounded.Movie,
                onClick = { onSelectMode(StitchingMode.SUBTITLE) }
            )
        }
    }
}

@Composable
fun ModeSelectionCard(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.canvas,
        borderColor = colors.outline,
        onClick = onClick,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KlickIconBadge(
                icon = icon,
                accent = KlickAccent.Coral,
                size = 46.dp,
                iconSize = 22.dp,
                shape = CircleShape,
                bordered = true
            )

            Spacer(modifier = Modifier.width(spacing.gutterLg))

            Column(modifier = Modifier.weight(1f)) {
                KlickText(
                    text = title,
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                KlickText(
                    text = description,
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }
        }
    }
}

@Composable
private fun StitchingSettingsBottomDrawer(
    visible: Boolean,
    mode: StitchingMode?,
    settings: StitchingCommonSettings,
    onDismiss: () -> Unit,
    onUpdateSettings: (StitchingCommonSettings) -> Unit,
    onStartStitching: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    val modeLabel = when (mode) {
        StitchingMode.HORIZONTAL -> stringResource(R.string.stitching_mode_horizontal)
        StitchingMode.VERTICAL -> stringResource(R.string.stitching_mode_vertical)
        else -> null
    }

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.stitching_settings_title),
        subtitle = modeLabel,
        footer = {
            KlickButton(
                text = stringResource(R.string.stitching_start),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Coral,
                leadingIcon = Icons.Rounded.Check,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                onClick = onStartStitching
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .klickShadowSafeVerticalScroll(
                    state = rememberScrollState(),
                    shadowOffset = KlickTheme.elevation.shadowOffset,
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val scalePct = (settings.scaleRatio * 100).roundToInt()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KlickLabeledSlider(
                    label = stringResource(R.string.stitching_scale_ratio, scalePct),
                    value = settings.scaleRatio,
                    onValueChange = { onUpdateSettings(settings.copy(scaleRatio = it)) },
                    valueRange = 0.10f..1.00f,
                    steps = 17,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                    accent = KlickAccent.Coral
                )
                KlickText(
                    text = stringResource(R.string.stitching_scale_ratio_hint),
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }

            KlickDivider()

            KlickLabeledSlider(
                label = stringResource(R.string.stitching_gap, settings.gapPx),
                value = settings.gapPx.toFloat(),
                onValueChange = { onUpdateSettings(settings.copy(gapPx = it.roundToInt())) },
                valueRange = 0f..80f,
                valueFormatter = { "${it.roundToInt()} px" },
                accent = KlickAccent.Coral
            )

            KlickDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = spacing.gutterLg)
                ) {
                    KlickText(
                        text = stringResource(R.string.stitching_auto_scale_to_min),
                        style = KlickTextStyle.LabelLarge,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    KlickText(
                        text = stringResource(R.string.stitching_auto_scale_to_min_desc),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
                KlickSwitch(
                    checked = settings.autoScaleToMin,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoScaleToMin = it)) },
                    checkedAccent = KlickAccent.Coral
                )
            }

            KlickDivider()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KlickText(
                    text = stringResource(R.string.stitching_background_color),
                    style = KlickTextStyle.LabelLarge,
                    color = colors.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StitchBackgroundColor.entries.forEach { bg ->
                        val label = when (bg) {
                            StitchBackgroundColor.WHITE -> stringResource(R.string.stitching_bg_white)
                            StitchBackgroundColor.BLACK -> stringResource(R.string.stitching_bg_black)
                            StitchBackgroundColor.TRANSPARENT -> stringResource(R.string.stitching_bg_transparent)
                        }
                        KlickChip(
                            label = label,
                            selected = settings.backgroundColor == bg,
                            onClick = { onUpdateSettings(settings.copy(backgroundColor = bg)) },
                            selectedAccent = KlickAccent.Coral
                        )
                    }
                }
            }

            KlickDivider()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KlickText(
                    text = stringResource(R.string.stitching_output_format),
                    style = KlickTextStyle.LabelLarge,
                    color = colors.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutputFormat.entries.forEach { format ->
                        KlickChip(
                            label = format.name,
                            selected = settings.outputFormat == format,
                            onClick = { onUpdateSettings(settings.copy(outputFormat = format)) },
                            selectedAccent = KlickAccent.Coral
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubtitleEditorContent(
    uiState: ImageStitchingUiState,
    onUpdateSettings: (SubtitleSettings) -> Unit,
    onSave: () -> Unit,
    onBackToList: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var scale by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.5f, 3.5f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val preview = uiState.subtitlePreviewBitmap
            if (preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = scale, scaleY = scale),
                    contentScale = ContentScale.Fit
                )
            } else {
                KlickLoadingIndicator(accent = KlickAccent.Coral)
            }
        }

        KlickDivider()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .navigationBarsPadding()
                .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val startPct = (uiState.subtitleSettings.cropRange.start * 100).roundToInt()
                val endPct = (uiState.subtitleSettings.cropRange.endInclusive * 100).roundToInt()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    KlickText(
                        text = stringResource(R.string.stitching_subtitle_crop_range, startPct, endPct),
                        style = KlickTextStyle.LabelLarge,
                        color = colors.onSurface
                    )
                    KlickStatusBadge(
                        text = "$startPct% - $endPct%",
                        accent = KlickAccent.Coral
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                KlickRangeSlider(
                    value = uiState.subtitleSettings.cropRange,
                    onValueChange = { range ->
                        onUpdateSettings(uiState.subtitleSettings.copy(cropRange = range))
                    },
                    valueRange = 0.50f..1.00f,
                    steps = 49,
                    activeTrackColor = colors.accents.coral,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        KlickText(
                            text = stringResource(R.string.stitching_remove_black_borders),
                            style = KlickTextStyle.BodyMedium,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        KlickSwitch(
                            checked = uiState.subtitleSettings.removeBlackBorders,
                            onCheckedChange = {
                                onUpdateSettings(uiState.subtitleSettings.copy(removeBlackBorders = it))
                            },
                            checkedAccent = KlickAccent.Coral
                        )
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        KlickText(
                            text = stringResource(R.string.stitching_compress_toggle),
                            style = KlickTextStyle.BodyMedium,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        KlickSwitch(
                            checked = uiState.subtitleSettings.isCompressed,
                            onCheckedChange = {
                                onUpdateSettings(uiState.subtitleSettings.copy(isCompressed = it))
                            },
                            checkedAccent = KlickAccent.Coral
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.gutterMd))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KlickButton(
                        text = stringResource(R.string.btn_back),
                        variant = KlickButtonVariant.Surface,
                        modifier = Modifier.weight(1f),
                        onClick = onBackToList
                    )

                    KlickButton(
                        text = stringResource(R.string.stitching_save_to_gallery),
                        variant = KlickButtonVariant.Accent,
                        accent = KlickAccent.Coral,
                        leadingIcon = Icons.Rounded.Save,
                        modifier = Modifier.weight(1.6f),
                        onClick = onSave
                    )
                }
            }
        }
    }
}

@Composable
fun ResultPreviewContent(
    uiState: ImageStitchingUiState,
    onReconfigure: () -> Unit,
    onSave: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var scale by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.5f, 4.0f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val result = uiState.resultBitmap
            if (result != null) {
                Image(
                    bitmap = result.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = scale, scaleY = scale),
                    contentScale = ContentScale.Fit
                )
            }

            uiState.resultDimensions?.let { (w, h) ->
                KlickSurface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                    shape = CircleShape,
                    backgroundColor = colors.surface,
                    borderColor = colors.outline,
                    shadowEnabled = false,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    KlickText(
                        text = stringResource(R.string.stitching_dimensions, w, h),
                        style = KlickTextStyle.LabelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = colors.onSurface
                    )
                }
            }
        }

        KlickDivider()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .navigationBarsPadding()
                .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KlickButton(
                    text = stringResource(R.string.stitching_reconfigure),
                    variant = KlickButtonVariant.Surface,
                    leadingIcon = Icons.Rounded.Settings,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1f),
                    onClick = onReconfigure
                )

                KlickButton(
                    text = stringResource(R.string.stitching_save_to_gallery),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Coral,
                    leadingIcon = Icons.Rounded.Save,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1.15f),
                    onClick = onSave
                )
            }
        }
    }
}

private fun resolveImageStitchingToastTone(context: Context, message: String): KlickToastTone = when {
    message == context.getString(R.string.stitching_saved_success) -> KlickToastTone.Success
    message == context.getString(R.string.stitching_need_at_least_two) ||
        message == context.getString(R.string.stitching_need_at_least_one) ||
        message == context.getString(R.string.stitching_no_image_to_save) -> KlickToastTone.Warning
    message.startsWith(context.getString(R.string.stitching_saved_failed, "")) ||
        message.startsWith(context.getString(R.string.stitching_failed, "")) -> KlickToastTone.Error
    else -> KlickToastTone.Default
}
