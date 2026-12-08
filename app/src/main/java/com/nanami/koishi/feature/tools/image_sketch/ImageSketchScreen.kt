package com.nanami.koishi.feature.tools.image_sketch

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.KlickButton
import com.nanami.klickui.components.KlickButtonVariant
import com.nanami.klickui.components.KlickIconButton
import com.nanami.klickui.components.KlickLoadingIndicator
import com.nanami.klickui.components.KlickModalDialog
import com.nanami.klickui.components.KlickScaffold
import com.nanami.klickui.components.KlickStatusBadge
import com.nanami.klickui.components.KlickSurface
import com.nanami.klickui.components.KlickText
import com.nanami.klickui.components.KlickTextStyle
import com.nanami.klickui.components.KlickToastTone
import com.nanami.klickui.components.KlickTopBar
import com.nanami.klickui.components.composite.KlickFileDropzone
import com.nanami.klickui.components.composite.KlickLabeledSlider
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.image_sketch.engine.ImageSketchEngine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ImageSketchRoute(
    viewModel: ImageSketchViewModel,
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
            val tone = resolveImageSketchToastTone(context, userMessage)
            viewModel.onEvent(ImageSketchUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    ImageSketchScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun ImageSketchScreen(
    state: ImageSketchUiState,
    onEvent: (ImageSketchUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onEvent(ImageSketchUiEvent.OnImageSelected(it)) }
    }

    val pickImage = {
        imagePickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    var showPreviewDialog by remember { mutableStateOf(false) }

    if (showPreviewDialog && state.previewBitmap != null) {
        ImagePreviewDialog(
            images = listOf(state.previewBitmap),
            title = stringResource(R.string.image_sketch_title),
            albumFolder = AlbumFolders.IMAGE_SKETCH,
            onDismissRequest = { showPreviewDialog = false }
        )
    }

    if (state.isHelpDialogOpen) {
        ImageSketchHelpDialog(onDismiss = { onEvent(ImageSketchUiEvent.OnToggleHelpDialog(false)) })
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.image_sketch_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.image_sketch_reset_params),
                        enabled = state.hasImage,
                        onClick = { onEvent(ImageSketchUiEvent.OnResetParams) }
                    )
                    KlickButton(
                        text = stringResource(R.string.help),
                        variant = KlickButtonVariant.Ghost,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = { onEvent(ImageSketchUiEvent.OnToggleHelpDialog(true)) }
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SketchPreviewCard(
                    state = state,
                    onPickImage = pickImage,
                    onClearImage = { onEvent(ImageSketchUiEvent.OnClearImage) },
                    onPreviewClick = { showPreviewDialog = true }
                )

                SketchParamCard(
                    state = state,
                    onRadiusChanged = { onEvent(ImageSketchUiEvent.OnRadiusChanged(it)) },
                    onResetParams = { onEvent(ImageSketchUiEvent.OnResetParams) }
                )

                KlickButton(
                    text = stringResource(R.string.image_sketch_save),
                    onClick = { onEvent(ImageSketchUiEvent.OnSaveResult) },
                    variant = KlickButtonVariant.Primary,
                    enabled = state.canSave,
                    loading = state.isSaving,
                    leadingIcon = Icons.Rounded.Save,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SketchPreviewCard(
    state: ImageSketchUiState,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onPreviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val preview = state.previewBitmap

    if (preview != null && !preview.isRecycled) {
        KlickSurface(
            modifier = modifier
                .fillMaxWidth()
                .height(300.dp),
            shape = KlickTheme.shapes.medium,
            backgroundColor = colors.surface,
            borderColor = colors.outline,
            onClick = onPreviewClick
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = stringResource(R.string.image_sketch_title),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentScale = ContentScale.Fit
                )

                KlickStatusBadge(
                    text = stringResource(R.string.image_sketch_zoom_hint),
                    leadingIcon = Icons.Rounded.ZoomIn,
                    accent = KlickAccent.Yellow,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                )

                KlickIconButton(
                    icon = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.grid_split_clear_image),
                    backgroundColor = colors.accentCoral,
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onClearImage,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                )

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
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                KlickFileDropzone(
                    selectedFile = null,
                    onPickFile = onPickImage,
                    onClearFile = onClearImage,
                    emptyTitle = stringResource(R.string.image_sketch_pick_image),
                    emptyAccent = KlickAccent.Coral
                )
                KlickText(
                    text = stringResource(R.string.image_sketch_empty_prompt),
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }

            if (state.isProcessing) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(KlickTheme.shapes.medium)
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
private fun SketchParamCard(
    state: ImageSketchUiState,
    onRadiusChanged: (Int) -> Unit,
    onResetParams: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    KlickText(
                        text = stringResource(R.string.image_sketch_param_title),
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface
                    )
                    if (state.sourceBitmap != null) {
                        KlickText(
                            text = stringResource(
                                R.string.image_sketch_source_resolution,
                                state.sourceBitmap.width,
                                state.sourceBitmap.height
                            ),
                            style = KlickTextStyle.LabelSmall,
                            muted = true
                        )
                    }
                }
                KlickButton(
                    text = stringResource(R.string.image_sketch_reset_params),
                    variant = KlickButtonVariant.Ghost,
                    leadingIcon = Icons.Rounded.Refresh,
                    enabled = state.hasImage,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    onClick = onResetParams
                )
            }

            SketchPipelineRow()

            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)
                ) {
                    KlickLabeledSlider(
                        label = stringResource(R.string.image_sketch_radius_label),
                        value = state.params.radius.toFloat(),
                        onValueChange = { onRadiusChanged(it.roundToInt()) },
                        valueRange = ImageSketchEngine.MIN_RADIUS.toFloat()..ImageSketchEngine.MAX_RADIUS.toFloat(),
                        steps = 0,
                        valueFormatter = { raw ->
                            val normalized = ImageSketchEngine.normalizeRadius(raw.roundToInt())
                            context.getString(R.string.image_sketch_radius_value, normalized)
                        },
                        accent = KlickAccent.Coral
                    )

                    KlickText(
                        text = stringResource(R.string.image_sketch_radius_hint),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
            }
        }
    }
}

@Composable
private fun SketchPipelineRow(modifier: Modifier = Modifier) {
    val steps = listOf(
        stringResource(R.string.image_sketch_step_grayscale),
        stringResource(R.string.image_sketch_step_invert),
        stringResource(R.string.image_sketch_step_blur),
        stringResource(R.string.image_sketch_step_dodge)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        steps.forEachIndexed { index, step ->
            KlickStatusBadge(
                text = step,
                accent = KlickAccent.Blue
            )
            if (index != steps.lastIndex) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.TrendingFlat,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = KlickTheme.colors.onSurfaceMuted
                )
            }
        }
    }
}

@Composable
private fun ImageSketchHelpDialog(onDismiss: () -> Unit) {
    KlickModalDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.image_sketch_help_title),
        showDismissButton = false,
        confirmText = stringResource(android.R.string.ok),
        onConfirm = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KlickText(
                text = stringResource(R.string.image_sketch_help_p1),
                style = KlickTextStyle.BodyMedium
            )
            KlickText(
                text = stringResource(R.string.image_sketch_help_p2),
                style = KlickTextStyle.BodyMedium
            )
            KlickText(
                text = stringResource(R.string.image_sketch_help_p3),
                style = KlickTextStyle.BodyMedium
            )
        }
    }
}

private fun resolveImageSketchToastTone(context: Context, message: String): KlickToastTone = when (message) {
    context.getString(R.string.image_sketch_saved_success) -> KlickToastTone.Success
    context.getString(R.string.image_sketch_need_image) -> KlickToastTone.Warning
    context.getString(R.string.image_sketch_load_failed),
    context.getString(R.string.image_sketch_process_failed),
    context.getString(R.string.image_sketch_save_failed) -> KlickToastTone.Error
    else -> KlickToastTone.Default
}
