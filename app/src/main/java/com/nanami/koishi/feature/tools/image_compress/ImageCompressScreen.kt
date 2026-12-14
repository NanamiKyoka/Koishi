package com.nanami.koishi.feature.tools.image_compress

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickFileDropzone
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickResultCard
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedVisibility
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.foundation.klickShadowSafeVerticalScroll
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.image_compress.components.ImageCompressControlsCard
import com.nanami.koishi.feature.tools.image_compress.components.ImageCompressItemCard
import com.nanami.koishi.feature.tools.image_compress.engine.ImageCompressMath
import kotlinx.coroutines.launch

@Composable
fun ImageCompressRoute(
    viewModel: ImageCompressViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    var pendingSave by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onEvent(ImageCompressUiEvent.OnAddImages(uris))
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onEvent(ImageCompressUiEvent.OnAddImages(uris))
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val shouldStart = pendingSave
        pendingSave = false
        if (granted && shouldStart) {
            viewModel.onEvent(ImageCompressUiEvent.OnStartCompress)
        } else if (!granted) {
            coroutineScope.launch {
                toastHost?.showToast(
                    message = context.getString(R.string.image_compress_storage_permission_denied),
                    tone = KlickToastTone.Warning
                )
            }
        }
    }

    LaunchedEffect(viewModel, context, toastHost) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ImageCompressEffect.ShowToast -> {
                    val message = if (effect.arg != null) {
                        context.getString(effect.messageRes, effect.arg)
                    } else {
                        context.getString(effect.messageRes)
                    }
                    toastHost?.showToast(
                        message = message,
                        tone = if (effect.isError) KlickToastTone.Error else KlickToastTone.Success
                    )
                }
            }
        }
    }

    val dispatchEvent: (ImageCompressUiEvent) -> Unit = { event ->
        if (event is ImageCompressUiEvent.OnStartCompress &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.onEvent(event)
            } else {
                pendingSave = true
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        } else {
            viewModel.onEvent(event)
        }
    }

    ImageCompressScreen(
        state = uiState,
        onEvent = dispatchEvent,
        onPickPhotos = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onPickFiles = { filePickerLauncher.launch(arrayOf("image/*")) },
        onBack = onBack,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageCompressScreen(
    state: ImageCompressUiState,
    onEvent: (ImageCompressUiEvent) -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_image_compress_name),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.image_compress_reset_params),
                        enabled = !state.isProcessing,
                        onClick = { onEvent(ImageCompressUiEvent.OnResetParams) }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 720.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .klickShadowSafeVerticalScroll(rememberScrollState(), shadowOffset)
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                if (state.items.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                        KlickFileDropzone(
                            selectedFile = null,
                            onPickFile = onPickPhotos,
                            onClearFile = {},
                            emptyTitle = stringResource(R.string.image_compress_pick_photos),
                            emptyAccent = KlickAccent.Coral,
                            enabled = !state.isProcessing
                        )
                        KlickButton(
                            text = stringResource(R.string.image_compress_pick_files),
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.FolderOpen,
                            enabled = !state.isProcessing,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onPickFiles
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KlickStatusBadge(
                                text = stringResource(
                                    R.string.image_compress_selected_count,
                                    state.items.size
                                ),
                                accent = KlickAccent.Coral
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs),
                                verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)
                            ) {
                                KlickButton(
                                    text = stringResource(R.string.image_compress_add_more),
                                    variant = KlickButtonVariant.Surface,
                                    leadingIcon = Icons.Rounded.AddPhotoAlternate,
                                    enabled = !state.isProcessing,
                                    onClick = onPickPhotos
                                )
                                KlickButton(
                                    text = stringResource(R.string.image_compress_clear_all),
                                    variant = KlickButtonVariant.Ghost,
                                    leadingIcon = Icons.Rounded.DeleteSweep,
                                    enabled = !state.isProcessing,
                                    onClick = { onEvent(ImageCompressUiEvent.OnClearImages) }
                                )
                            }
                        }

                        if (state.totalOriginalBytes > 0L) {
                            val totalOrigText = ImageCompressMath.formatFileSize(state.totalOriginalBytes)
                            val totalNewText = if (state.hasAllActualResults) {
                                ImageCompressMath.formatFileSize(state.totalActiveBytes)
                            } else {
                                "~${ImageCompressMath.formatFileSize(state.totalActiveBytes)}"
                            }
                            val totalSavings = state.totalSavingsPercent
                            val totalSavingsText = when {
                                totalSavings > 0 -> "-$totalSavings%"
                                totalSavings < 0 -> "+${-totalSavings}%"
                                else -> "0%"
                            }

                            KlickSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = KlickTheme.shapes.medium,
                                backgroundColor = colors.surfaceSubtle,
                                borderColor = colors.outline,
                                shadowEnabled = false,
                                contentPadding = PaddingValues(
                                    horizontal = spacing.gutterMd,
                                    vertical = spacing.gutterSm
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    KlickText(
                                        text = "$totalOrigText → $totalNewText",
                                        style = KlickTextStyle.LabelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontFeatureSettings = "tnum"
                                    )
                                    KlickStatusBadge(
                                        text = if (state.hasAllActualResults) {
                                            totalSavingsText
                                        } else {
                                            stringResource(
                                                R.string.image_compress_estimate_badge,
                                                totalSavingsText
                                            )
                                        },
                                        accent = if (totalSavings >= 0) KlickAccent.Mint else KlickAccent.Yellow
                                    )
                                }
                            }
                        }

                        state.items.forEach { item ->
                            ImageCompressItemCard(
                                item = item,
                                enabled = !state.isProcessing,
                                onRemove = { onEvent(ImageCompressUiEvent.OnRemoveImage(item.id)) }
                            )
                        }
                    }
                }

                ImageCompressControlsCard(
                    state = state,
                    onEvent = onEvent
                )

                KlickShadowSafeAnimatedVisibility(visible = state.isProcessing) {
                    KlickSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = KlickTheme.shapes.medium,
                        backgroundColor = colors.surface,
                        contentPadding = PaddingValues(spacing.gutterLg)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                KlickText(
                                    text = stringResource(R.string.image_compress_processing),
                                    style = KlickTextStyle.LabelLarge
                                )
                                KlickText(
                                    text = "${state.processedCount}/${state.totalCount}",
                                    style = KlickTextStyle.LabelLarge,
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum"
                                )
                            }
                            KlickProgressBar(
                                progress = state.progress,
                                accent = KlickAccent.Coral
                            )
                        }
                    }
                }

                KlickButton(
                    text = stringResource(R.string.image_compress_start_button),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Coral,
                    leadingIcon = Icons.Rounded.Compress,
                    enabled = state.canStartCompress,
                    loading = state.isProcessing,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onEvent(ImageCompressUiEvent.OnStartCompress) }
                )

                state.batchSummary?.let { summary ->
                    val savingsText = when {
                        summary.savingsPercent > 0 -> "-${summary.savingsPercent}%"
                        summary.savingsPercent < 0 -> "+${-summary.savingsPercent}%"
                        else -> "0%"
                    }
                    KlickResultCard(
                        title = stringResource(R.string.image_compress_result_title)
                    ) {
                        KlickText(
                            text = if (summary.failedCount > 0) {
                                stringResource(
                                    R.string.image_compress_result_partial_summary,
                                    summary.successCount,
                                    summary.failedCount
                                )
                            } else {
                                stringResource(
                                    R.string.image_compress_result_count_summary,
                                    summary.successCount
                                )
                            },
                            style = KlickTextStyle.BodyMedium
                        )
                        if (summary.totalOriginalBytes > 0L) {
                            KlickText(
                                text = stringResource(
                                    R.string.image_compress_result_size_summary,
                                    ImageCompressMath.formatFileSize(summary.totalOriginalBytes),
                                    ImageCompressMath.formatFileSize(summary.totalCompressedBytes),
                                    savingsText
                                ),
                                style = KlickTextStyle.LabelMedium,
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum"
                            )
                        }
                        KlickText(
                            text = summary.folderPath,
                            style = KlickTextStyle.LabelSmall,
                            fontFamily = FontFamily.Monospace,
                            muted = true
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.gutterSm))
            }
        }
    }
}
