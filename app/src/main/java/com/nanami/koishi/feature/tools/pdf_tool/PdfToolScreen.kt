package com.nanami.koishi.feature.tools.pdf_tool

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.foundation.klickShadowSafeVerticalScroll
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.pdf_tool.components.ImageToPdfPanel
import com.nanami.koishi.feature.tools.pdf_tool.components.PdfToImagePanel
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfToolMode
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PdfToolRoute(
    viewModel: PdfToolViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    var pendingLegacyEvent by remember { mutableStateOf<PdfToolUiEvent?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onEvent(PdfToolUiEvent.OnAddImages(uris))
        }
    }

    val imageDocsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onEvent(PdfToolUiEvent.OnAddImages(uris))
        }
    }

    val pdfDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(PdfToolUiEvent.OnPickPdf(uri))
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingLegacyEvent
        pendingLegacyEvent = null
        if (granted && pending != null) {
            viewModel.onEvent(pending)
        } else if (!granted) {
            coroutineScope.launch {
                toastHost?.showToast(
                    message = context.getString(R.string.pdf_tool_storage_permission_denied),
                    tone = KlickToastTone.Warning
                )
            }
        }
    }

    LaunchedEffect(viewModel, context, toastHost) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is PdfToolEffect.ShowToast -> {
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

    val dispatchWithStorageCheck: (PdfToolUiEvent) -> Unit = { event ->
        val needsStorage = event is PdfToolUiEvent.OnGeneratePdf ||
            event is PdfToolUiEvent.OnExportPdfImages
        if (!needsStorage || Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            viewModel.onEvent(event)
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.onEvent(event)
            } else {
                pendingLegacyEvent = event
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    val openPdfFile: (File) -> Unit = { file ->
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }.onFailure {
            coroutineScope.launch {
                toastHost?.showToast(
                    message = context.getString(R.string.pdf_tool_no_viewer),
                    tone = KlickToastTone.Warning
                )
            }
        }
    }

    val sharePdfFile: (File) -> Unit = { file ->
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(
                    intent,
                    context.getString(R.string.pdf_tool_share_chooser_title)
                )
            )
        }.onFailure {
            coroutineScope.launch {
                toastHost?.showToast(
                    message = context.getString(R.string.pdf_tool_share_failed),
                    tone = KlickToastTone.Error
                )
            }
        }
    }

    PdfToolScreen(
        state = uiState,
        onEvent = dispatchWithStorageCheck,
        onPickPhotos = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onPickImageFiles = { imageDocsLauncher.launch(arrayOf("image/*")) },
        onPickPdf = { pdfDocLauncher.launch(arrayOf("application/pdf")) },
        onOpenPdf = openPdfFile,
        onSharePdf = sharePdfFile,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun PdfToolScreen(
    state: PdfToolUiState,
    onEvent: (PdfToolUiEvent) -> Unit,
    onPickPhotos: () -> Unit,
    onPickImageFiles: () -> Unit,
    onPickPdf: () -> Unit,
    onOpenPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset
    val imgToPdfLabel = stringResource(R.string.pdf_tool_mode_image_to_pdf)
    val pdfToImgLabel = stringResource(R.string.pdf_tool_mode_pdf_to_image)

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_pdf_tool_name),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back)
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
                KlickSegmentedControl(
                    options = PdfToolMode.entries,
                    selectedOption = state.mode,
                    onOptionSelected = { onEvent(PdfToolUiEvent.OnModeChange(it)) },
                    optionLabel = { mode ->
                        when (mode) {
                            PdfToolMode.IMAGE_TO_PDF -> imgToPdfLabel
                            PdfToolMode.PDF_TO_IMAGE -> pdfToImgLabel
                        }
                    },
                    accent = KlickAccent.Blue,
                    enabled = !state.isGeneratingPdf && !state.isExportingImages
                )

                when (state.mode) {
                    PdfToolMode.IMAGE_TO_PDF -> ImageToPdfPanel(
                        state = state,
                        onEvent = onEvent,
                        onPickPhotos = onPickPhotos,
                        onPickImageFiles = onPickImageFiles,
                        onOpenPdf = onOpenPdf,
                        onSharePdf = onSharePdf,
                        modifier = Modifier.fillMaxWidth()
                    )

                    PdfToolMode.PDF_TO_IMAGE -> PdfToImagePanel(
                        state = state,
                        onEvent = onEvent,
                        onPickPdf = onPickPdf,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(spacing.gutterSm))
            }
        }
    }
}
