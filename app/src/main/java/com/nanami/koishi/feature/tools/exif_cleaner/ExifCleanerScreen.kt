package com.nanami.koishi.feature.tools.exif_cleaner

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickFileDropzone
import com.nanami.klickui.components.display.KlickKeyValueRow
import com.nanami.klickui.components.display.KlickKeyValueTable
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickResultCard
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
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.exif_cleaner.components.ExifBatchSelectorRow
import com.nanami.koishi.feature.tools.exif_cleaner.components.ExifCleanModeCard
import com.nanami.koishi.feature.tools.exif_cleaner.components.ExifPreviewCard
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifFieldGroup
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifFieldItem
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifFieldLabel
import kotlinx.coroutines.launch

@Composable
fun ExifCleanerRoute(
    viewModel: ExifCleanerViewModel,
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
            viewModel.onEvent(ExifCleanerUiEvent.OnAddImages(uris))
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onEvent(ExifCleanerUiEvent.OnAddImages(uris))
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val shouldStart = pendingSave
        pendingSave = false
        if (granted && shouldStart) {
            viewModel.onEvent(ExifCleanerUiEvent.OnStartClean)
        } else if (!granted) {
            coroutineScope.launch {
                toastHost?.showToast(
                    message = context.getString(R.string.exif_cleaner_storage_permission_denied),
                    tone = KlickToastTone.Warning
                )
            }
        }
    }

    LaunchedEffect(viewModel, context, toastHost) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ExifCleanerEffect.ShowToast -> {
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

    val copyToClipboard: (String) -> Unit = { text ->
        if (text.isNotBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Koishi EXIF", text))
            coroutineScope.launch {
                toastHost?.showToast(
                    message = context.getString(R.string.exif_cleaner_copied_toast),
                    tone = KlickToastTone.Success
                )
            }
        }
    }

    val dispatchEvent: (ExifCleanerUiEvent) -> Unit = { event ->
        if (event is ExifCleanerUiEvent.OnStartClean &&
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

    ExifCleanerScreen(
        state = uiState,
        onEvent = dispatchEvent,
        onPickPhotos = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onPickFiles = { filePickerLauncher.launch(arrayOf("image/*")) },
        onCopyText = copyToClipboard,
        onCopySummary = { item ->
            val summary = buildExifSummaryText(context, item)
            if (summary.isNotBlank()) {
                copyToClipboard(summary)
            }
        },
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun ExifCleanerScreen(
    state: ExifCleanerUiState,
    onEvent: (ExifCleanerUiEvent) -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onCopyText: (String) -> Unit,
    onCopySummary: (ExifImageItem) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset
    val selectedItem = state.selectedItem
    var previewIndex by remember { mutableStateOf<Int?>(null) }

    if (previewIndex != null && state.items.isNotEmpty()) {
        ImagePreviewDialog(
            images = state.items.map { it.uriString },
            initialIndex = previewIndex ?: 0,
            albumFolder = AlbumFolders.EXIF_CLEANER,
            showSaveButton = false,
            onDismissRequest = { previewIndex = null }
        )
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_exif_cleaner_name),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    if (selectedItem != null && selectedItem.parsedData.fields.isNotEmpty()) {
                        KlickIconButton(
                            icon = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.exif_cleaner_copy_summary),
                            onClick = { onCopySummary(selectedItem) }
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (state.items.isNotEmpty()) {
                AdaptiveContentWidth(maxWidth = 720.dp) {
                    val cleanButtonText = if (state.items.size > 1) {
                        stringResource(R.string.exif_cleaner_clean_batch_button, state.items.size)
                    } else {
                        stringResource(R.string.exif_cleaner_clean_button)
                    }
                    KlickSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = KlickTheme.shapes.large,
                        backgroundColor = colors.surface,
                        borderColor = colors.outline,
                        shadowEnabled = true,
                        contentPadding = PaddingValues(spacing.gutterMd)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectedItem != null) {
                                KlickIconButton(
                                    icon = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.exif_cleaner_copy_summary),
                                    enabled = selectedItem.parsedData.fields.isNotEmpty() && !state.isProcessing,
                                    backgroundColor = colors.surfaceSubtle,
                                    onClick = { onCopySummary(selectedItem) }
                                )
                            }
                            KlickButton(
                                text = cleanButtonText,
                                variant = KlickButtonVariant.Accent,
                                accent = KlickAccent.Coral,
                                leadingIcon = Icons.Rounded.CleaningServices,
                                enabled = state.canClean,
                                loading = state.isProcessing,
                                modifier = Modifier.weight(1f),
                                onClick = { onEvent(ExifCleanerUiEvent.OnStartClean) }
                            )
                        }
                    }
                }
            }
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
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                if (state.items.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                        KlickFileDropzone(
                            selectedFile = null,
                            onPickFile = onPickPhotos,
                            onClearFile = {},
                            emptyTitle = stringResource(R.string.exif_cleaner_pick_photos),
                            emptyAccent = KlickAccent.Coral,
                            enabled = !state.isInspecting && !state.isProcessing
                        )
                        KlickButton(
                            text = stringResource(R.string.exif_cleaner_pick_files),
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.FolderOpen,
                            enabled = !state.isInspecting && !state.isProcessing,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onPickFiles
                        )
                    }

                    if (state.isInspecting) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KlickLoadingIndicator(size = 20.dp, accent = KlickAccent.Coral)
                            Spacer(modifier = Modifier.width(spacing.gutterSm))
                            KlickText(
                                text = stringResource(R.string.exif_cleaner_inspecting),
                                style = KlickTextStyle.BodyMedium,
                                muted = true
                            )
                        }
                    }
                } else if (selectedItem != null) {
                    ExifBatchSelectorRow(
                        items = state.items,
                        selectedItemId = selectedItem.id,
                        highRiskCount = state.highRiskCount,
                        enabled = !state.isProcessing,
                        onSelectItem = { onEvent(ExifCleanerUiEvent.OnSelectItem(it)) },
                        onRemoveItem = { onEvent(ExifCleanerUiEvent.OnRemoveItem(it)) },
                        onAddPhotos = onPickPhotos,
                        onAddFiles = onPickFiles,
                        onClearAll = { onEvent(ExifCleanerUiEvent.OnClearImages) }
                    )

                    ExifPreviewCard(
                        item = selectedItem,
                        onPreviewImage = {
                            val idx = state.items.indexOfFirst { it.id == selectedItem.id }
                            if (idx >= 0) previewIndex = idx
                        },
                        onCopySummary = { onCopySummary(selectedItem) }
                    )

                    val sensitiveFields = selectedItem.parsedData.fieldsFor(ExifFieldGroup.SENSITIVE)
                    val deviceFields = selectedItem.parsedData.fieldsFor(ExifFieldGroup.DEVICE)
                    val cameraFields = selectedItem.parsedData.fieldsFor(ExifFieldGroup.CAMERA)

                    if (selectedItem.parsedData.fields.isEmpty()) {
                        KlickEmptyState(
                            title = stringResource(R.string.exif_cleaner_empty_exif_title),
                            subtitle = stringResource(R.string.exif_cleaner_empty_exif_subtitle),
                            icon = Icons.Rounded.VerifiedUser,
                            accent = KlickAccent.Mint
                        )
                    } else {
                        if (sensitiveFields.isNotEmpty()) {
                            KlickKeyValueTable(
                                title = stringResource(R.string.exif_cleaner_group_sensitive),
                                rows = sensitiveFields.map { field ->
                                    field.toKeyValueRow(
                                        label = stringResource(field.label.titleRes()),
                                        onCopy = onCopyText
                                    )
                                }
                            )
                        }

                        if (deviceFields.isNotEmpty()) {
                            KlickKeyValueTable(
                                title = stringResource(R.string.exif_cleaner_group_device),
                                rows = deviceFields.map { field ->
                                    field.toKeyValueRow(
                                        label = stringResource(field.label.titleRes()),
                                        onCopy = onCopyText
                                    )
                                }
                            )
                        }

                        if (cameraFields.isNotEmpty()) {
                            KlickKeyValueTable(
                                title = stringResource(R.string.exif_cleaner_group_camera),
                                rows = cameraFields.map { field ->
                                    field.toKeyValueRow(
                                        label = stringResource(field.label.titleRes()),
                                        onCopy = onCopyText
                                    )
                                }
                            )
                        }
                    }

                    ExifCleanModeCard(
                        mode = state.cleanMode,
                        items = state.items,
                        enabled = !state.isProcessing,
                        onModeChange = { onEvent(ExifCleanerUiEvent.OnCleanModeChange(it)) }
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
                                        text = stringResource(R.string.exif_cleaner_processing),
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

                    state.batchSummary?.let { summary ->
                        KlickResultCard(
                            title = stringResource(R.string.exif_cleaner_result_title)
                        ) {
                            KlickText(
                                text = if (summary.failedCount > 0) {
                                    stringResource(
                                        R.string.exif_cleaner_result_partial_summary,
                                        summary.successCount,
                                        summary.failedCount
                                    )
                                } else {
                                    stringResource(
                                        R.string.exif_cleaner_result_count_summary,
                                        summary.successCount
                                    )
                                },
                                style = KlickTextStyle.BodyMedium
                            )

                            KlickText(
                                text = stringResource(
                                    R.string.exif_cleaner_result_compare_summary,
                                    summary.totalBeforeSensitiveCount,
                                    summary.totalAfterSensitiveCount
                                ),
                                style = KlickTextStyle.LabelMedium,
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum"
                            )

                            KlickText(
                                text = summary.lastOutputPathOrUri ?: summary.folderPath,
                                style = KlickTextStyle.LabelSmall,
                                fontFamily = FontFamily.Monospace,
                                muted = true,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.gutterSm))
            }
        }
    }
}

private fun ExifFieldItem.toKeyValueRow(
    label: String,
    onCopy: (String) -> Unit
): KlickKeyValueRow = KlickKeyValueRow(
    key = label,
    value = value,
    monospaceValue = isMonospace,
    stacked = value.length > 26,
    onCopy = { onCopy(value) }
)

@StringRes
private fun ExifFieldLabel.titleRes(): Int = when (this) {
    ExifFieldLabel.GPS_COORDINATES -> R.string.exif_cleaner_field_gps_coordinates
    ExifFieldLabel.GPS_ALTITUDE -> R.string.exif_cleaner_field_gps_altitude
    ExifFieldLabel.GPS_TIMESTAMP -> R.string.exif_cleaner_field_gps_timestamp
    ExifFieldLabel.DATETIME_ORIGINAL -> R.string.exif_cleaner_field_datetime_original
    ExifFieldLabel.DATETIME_DIGITIZED -> R.string.exif_cleaner_field_datetime_digitized
    ExifFieldLabel.DATETIME_MODIFIED -> R.string.exif_cleaner_field_datetime_modified
    ExifFieldLabel.MAKE -> R.string.exif_cleaner_field_make
    ExifFieldLabel.MODEL -> R.string.exif_cleaner_field_model
    ExifFieldLabel.LENS_MODEL -> R.string.exif_cleaner_field_lens_model
    ExifFieldLabel.SOFTWARE -> R.string.exif_cleaner_field_software
    ExifFieldLabel.SERIAL_OR_ID -> R.string.exif_cleaner_field_serial_or_id
    ExifFieldLabel.AUTHOR_COPYRIGHT -> R.string.exif_cleaner_field_author_copyright
    ExifFieldLabel.APERTURE -> R.string.exif_cleaner_field_aperture
    ExifFieldLabel.SHUTTER_SPEED -> R.string.exif_cleaner_field_shutter_speed
    ExifFieldLabel.ISO -> R.string.exif_cleaner_field_iso
    ExifFieldLabel.FOCAL_LENGTH -> R.string.exif_cleaner_field_focal_length
    ExifFieldLabel.FLASH -> R.string.exif_cleaner_field_flash
    ExifFieldLabel.WHITE_BALANCE -> R.string.exif_cleaner_field_white_balance
    ExifFieldLabel.EXPOSURE_BIAS -> R.string.exif_cleaner_field_exposure_bias
    ExifFieldLabel.RESOLUTION -> R.string.exif_cleaner_field_resolution
    ExifFieldLabel.ORIENTATION -> R.string.exif_cleaner_field_orientation
}

private fun buildExifSummaryText(context: Context, item: ExifImageItem): String {
    val fields = item.parsedData.fields
    if (fields.isEmpty()) return ""
    return buildString {
        appendLine(item.displayName)
        if (item.parsedData.width > 0 && item.parsedData.height > 0) {
            appendLine("${item.parsedData.width}×${item.parsedData.height}")
        }
        fields.forEach { field ->
            appendLine("${context.getString(field.label.titleRes())}: ${field.value}")
        }
    }.trim()
}
