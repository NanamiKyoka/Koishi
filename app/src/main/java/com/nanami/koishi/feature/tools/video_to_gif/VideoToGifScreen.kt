package com.nanami.koishi.feature.tools.video_to_gif

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.controls.KlickRangeSlider
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.display.KlickFileDropzone
import com.nanami.klickui.components.display.KlickResultCard
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun VideoToGifRoute(
    viewModel: VideoToGifViewModel,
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
            val tone = resolveVideoToGifToastTone(context, userMessage)
            viewModel.onEvent(VideoToGifUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    VideoToGifScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class, UnstableApi::class)
@Composable
fun VideoToGifScreen(
    state: VideoToGifUiState,
    onEvent: (VideoToGifUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    val pickVisualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onEvent(VideoToGifUiEvent.OnVideoSelected(it)) }
    }

    val pickVideo = {
        pickVisualMediaLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    val gifImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    LaunchedEffect(state.videoUri) {
        val uri = state.videoUri
        if (uri != null) {
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }

    LaunchedEffect(state.startTrimMs) {
        if (state.hasVideo) {
            exoPlayer.seekTo(state.startTrimMs)
        }
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.video_to_gif_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = stringResource(R.string.help),
                        onClick = { onEvent(VideoToGifUiEvent.OnToggleHelpDialog(true)) }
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
                if (!state.hasVideo) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.gutterLg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                    ) {
                        KlickFileDropzone(
                            selectedFile = null,
                            onPickFile = pickVideo,
                            onClearFile = {},
                            emptyTitle = stringResource(R.string.video_to_gif_pick_video),
                            emptyAccent = KlickAccent.Coral
                        )
                        KlickText(
                            text = stringResource(R.string.video_to_gif_pick_tip),
                            style = KlickTextStyle.LabelSmall,
                            muted = true
                        )
                    }
                } else {
                    KlickSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = KlickTheme.shapes.large,
                        backgroundColor = colors.surface,
                        borderColor = colors.outline,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                    .background(Color.Black)
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            player = exoPlayer
                                            useController = true
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            KlickDivider()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.gutterLg),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    KlickText(
                                        text = state.videoName.ifBlank { stringResource(R.string.video_to_gif_title) },
                                        style = KlickTextStyle.LabelLarge,
                                        color = colors.onSurface
                                    )
                                    KlickText(
                                        text = stringResource(
                                            R.string.video_to_gif_dimension_format,
                                            state.videoWidth,
                                            state.videoHeight
                                        ),
                                        style = KlickTextStyle.LabelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        muted = true
                                    )
                                }

                                Spacer(modifier = Modifier.size(spacing.gutterSm))

                                KlickButton(
                                    text = stringResource(R.string.video_to_gif_reselect),
                                    variant = KlickButtonVariant.Surface,
                                    leadingIcon = Icons.Rounded.Refresh,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                                    onClick = pickVideo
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KlickIcon(
                                    imageVector = Icons.Rounded.ContentCut,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = colors.accents.coral
                                )
                                KlickText(
                                    text = stringResource(R.string.video_to_gif_trim_title),
                                    style = KlickTextStyle.TitleMedium,
                                    color = colors.onSurface
                                )
                            }

                            KlickText(
                                text = stringResource(
                                    R.string.video_to_gif_trim_format,
                                    state.trimDurationMs / 1000f,
                                    formatTime(state.startTrimMs),
                                    formatTime(state.endTrimMs)
                                ),
                                style = KlickTextStyle.BodyMedium,
                                fontFamily = FontFamily.Monospace,
                                muted = true
                            )

                            KlickRangeSlider(
                                value = state.startTrimMs.toFloat()..state.endTrimMs.toFloat(),
                                onValueChange = { range ->
                                    onEvent(
                                        VideoToGifUiEvent.OnTrimRangeChanged(
                                            range.start.toLong(),
                                            range.endInclusive.toLong()
                                        )
                                    )
                                },
                                valueRange = 0f..state.videoDurationMs.toFloat().coerceAtLeast(1f),
                                activeTrackColor = colors.accents.coral,
                                modifier = Modifier.fillMaxWidth()
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                KlickChip(
                                    label = stringResource(R.string.video_to_gif_quick_3s),
                                    selected = false,
                                    selectedAccent = KlickAccent.Coral,
                                    onClick = { onEvent(VideoToGifUiEvent.OnQuickDurationSelected(3)) }
                                )
                                KlickChip(
                                    label = stringResource(R.string.video_to_gif_quick_5s),
                                    selected = false,
                                    selectedAccent = KlickAccent.Coral,
                                    onClick = { onEvent(VideoToGifUiEvent.OnQuickDurationSelected(5)) }
                                )
                                KlickChip(
                                    label = stringResource(R.string.video_to_gif_quick_10s),
                                    selected = false,
                                    selectedAccent = KlickAccent.Coral,
                                    onClick = { onEvent(VideoToGifUiEvent.OnQuickDurationSelected(10)) }
                                )
                                KlickChip(
                                    label = stringResource(R.string.video_to_gif_quick_all),
                                    selected = state.startTrimMs == 0L && state.endTrimMs == state.videoDurationMs,
                                    selectedAccent = KlickAccent.Coral,
                                    onClick = {
                                        onEvent(
                                            VideoToGifUiEvent.OnTrimRangeChanged(
                                                0L,
                                                state.videoDurationMs
                                            )
                                        )
                                    }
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KlickText(
                                    text = stringResource(R.string.video_to_gif_resolution_title),
                                    style = KlickTextStyle.TitleMedium,
                                    color = colors.onSurface
                                )

                                val (calcW, calcH) = state.selectedResolution.calculateTargetDimensions(
                                    state.videoWidth,
                                    state.videoHeight
                                )
                                KlickStatusBadge(
                                    text = "${calcW} × ${calcH}",
                                    accent = KlickAccent.Coral
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ResolutionScale.entries.forEach { res ->
                                    val isSelected = state.selectedResolution == res
                                    KlickChip(
                                        label = stringResource(res.labelRes),
                                        selected = isSelected,
                                        leadingIcon = if (isSelected) Icons.Rounded.Check else null,
                                        selectedAccent = KlickAccent.Coral,
                                        onClick = { onEvent(VideoToGifUiEvent.OnResolutionChanged(res)) }
                                    )
                                }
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KlickIcon(
                                        imageVector = Icons.Rounded.Speed,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = colors.accents.coral
                                    )
                                    KlickText(
                                        text = stringResource(R.string.video_to_gif_fps_title),
                                        style = KlickTextStyle.TitleMedium,
                                        color = colors.onSurface
                                    )
                                }

                                KlickStatusBadge(
                                    text = stringResource(
                                        R.string.video_to_gif_estimate_frames,
                                        state.estimatedFrameCount
                                    ),
                                    accent = KlickAccent.Coral
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    10 to R.string.video_to_gif_fps_10,
                                    15 to R.string.video_to_gif_fps_15,
                                    24 to R.string.video_to_gif_fps_24
                                ).forEach { (fpsValue, labelRes) ->
                                    val isSelected = state.selectedFps == fpsValue
                                    KlickChip(
                                        label = stringResource(labelRes),
                                        selected = isSelected,
                                        leadingIcon = if (isSelected) Icons.Rounded.Check else null,
                                        selectedAccent = KlickAccent.Coral,
                                        onClick = { onEvent(VideoToGifUiEvent.OnFpsChanged(fpsValue)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    KlickButton(
                        text = stringResource(R.string.video_to_gif_convert_btn),
                        variant = KlickButtonVariant.Accent,
                        accent = KlickAccent.Coral,
                        leadingIcon = Icons.Rounded.Gif,
                        enabled = state.canConvert,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onEvent(VideoToGifUiEvent.OnStartConvert) }
                    )
                }

                if (state.resultGifFile != null && state.resultGifUri != null) {
                    val shareAction = {
                        val shareUri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            state.resultGifFile
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/gif"
                            putExtra(Intent.EXTRA_STREAM, shareUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(
                                shareIntent,
                                context.getString(R.string.video_to_gif_share_action)
                            )
                        )
                    }

                    KlickResultCard(
                        title = stringResource(R.string.video_to_gif_convert_success),
                        onShare = shareAction,
                        onExport = if (!state.isSaving) {
                            { onEvent(VideoToGifUiEvent.OnSaveToGallery) }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(KlickTheme.shapes.medium)
                                    .background(colors.surface)
                            ) {
                                AsyncImage(
                                    model = state.resultGifFile,
                                    imageLoader = gifImageLoader,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            KlickText(
                                text = stringResource(
                                    R.string.video_to_gif_size_format,
                                    formatFileSize(state.resultGifSizeBytes)
                                ),
                                style = KlickTextStyle.BodyMedium,
                                fontFamily = FontFamily.Monospace,
                                color = colors.onSurface
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                KlickButton(
                                    text = stringResource(R.string.video_to_gif_save_action),
                                    variant = KlickButtonVariant.Accent,
                                    accent = KlickAccent.Coral,
                                    leadingIcon = Icons.Rounded.FileDownload,
                                    enabled = !state.isSaving,
                                    loading = state.isSaving,
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onEvent(VideoToGifUiEvent.OnSaveToGallery) }
                                )

                                KlickButton(
                                    text = stringResource(R.string.video_to_gif_share_action),
                                    variant = KlickButtonVariant.Surface,
                                    leadingIcon = Icons.Rounded.Share,
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f),
                                    onClick = shareAction
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    KlickModalDialog(
        visible = state.isProcessing,
        onDismissRequest = {},
        title = stringResource(R.string.video_to_gif_title),
        actions = null,
        dismissOnClickOutside = false,
        footer = {
            KlickButton(
                text = stringResource(R.string.video_to_gif_cancel),
                variant = KlickButtonVariant.Destructive,
                onClick = { onEvent(VideoToGifUiEvent.OnCancelConvert) }
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            KlickLoadingIndicator(size = 44.dp, accent = KlickAccent.Coral)

            KlickText(
                text = state.progressStage,
                style = KlickTextStyle.BodyMedium,
                muted = true
            )

            KlickProgressBar(
                progress = state.progressPercent.coerceIn(0f, 1f),
                accent = KlickAccent.Coral,
                modifier = Modifier.fillMaxWidth()
            )

            KlickText(
                text = "${(state.progressPercent.coerceIn(0f, 1f) * 100).toInt()}%",
                style = KlickTextStyle.LabelLarge,
                fontFamily = FontFamily.Monospace,
                color = colors.onSurface
            )
        }
    }

    KlickModalDialog(
        visible = state.isHelpDialogOpen,
        onDismissRequest = { onEvent(VideoToGifUiEvent.OnToggleHelpDialog(false)) },
        title = stringResource(R.string.video_to_gif_help_title),
        actions = KlickDialogActions(
            confirmText = stringResource(android.R.string.ok),
            showDismissButton = false,
            confirmAccent = KlickAccent.Coral,
            onConfirm = { onEvent(VideoToGifUiEvent.OnToggleHelpDialog(false)) },
        )
    ) {
        KlickText(
            text = stringResource(R.string.video_to_gif_help_content),
            style = KlickTextStyle.BodyMedium,
            color = colors.onSurface
        )
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val tenths = (millis % 1000) / 100
    return String.format(Locale.getDefault(), "%02d:%02d.%d", minutes, seconds, tenths)
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024) {
        return String.format(Locale.getDefault(), "%.1f KB", kb)
    }
    val mb = kb / 1024.0
    return String.format(Locale.getDefault(), "%.2f MB", mb)
}

private fun resolveVideoToGifToastTone(context: Context, message: String): KlickToastTone = when {
    message == context.getString(R.string.video_to_gif_convert_success) ||
        message == context.getString(R.string.video_to_gif_saved_to_gallery) -> KlickToastTone.Success
    message == context.getString(R.string.video_to_gif_canceled) -> KlickToastTone.Warning
    message == context.getString(R.string.video_to_gif_load_failed) ||
        message == context.getString(R.string.video_to_gif_save_failed) ||
        message.startsWith(context.getString(R.string.video_to_gif_convert_failed, "")) -> KlickToastTone.Error
    else -> KlickToastTone.Default
}
