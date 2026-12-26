package com.nanami.koishi.feature.tools.fake_detail

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedContent
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickAlertDialog
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.crop.ImageCropActivity
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.fake_detail.canvas.DeviceFrameChrome
import com.nanami.koishi.feature.tools.fake_detail.core.export.FakeDetailExporter
import com.nanami.koishi.feature.tools.fake_detail.core.model.ExportRange
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode
import com.nanami.koishi.feature.tools.fake_detail.generators.ai.FakeDetailCanvasDispatcher
import com.nanami.koishi.feature.tools.fake_detail.hub.FakeDetailHubScreen
import com.nanami.koishi.feature.tools.fake_detail.registry.FakeDetailRegistry
import com.nanami.koishi.feature.tools.fake_detail.workspace.FakeDetailWorkspaceScreen
import kotlinx.coroutines.launch

@Composable
fun FakeDetailRoute(
    viewModel: FakeDetailViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isChinese = configuration.locales.get(0)?.language?.startsWith("zh") != false

    val cropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val outUriStr = result.data?.getStringExtra(ImageCropActivity.EXTRA_OUTPUT_URI)
            if (!outUriStr.isNullOrBlank()) {
                viewModel.onImagePicked(Uri.parse(outUriStr))
            } else {
                viewModel.onEvent(FakeDetailUiEvent.OnCancelImagePick)
            }
        } else {
            viewModel.onEvent(FakeDetailUiEvent.OnCancelImagePick)
        }
    }

    val pickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        val target = uiState.pendingImagePick
        if (uri == null || target == null) {
            viewModel.onEvent(FakeDetailUiEvent.OnCancelImagePick)
            return@rememberLauncherForActivityResult
        }
        val shouldCropSquare = when (target) {
            ImagePickTarget.PeerAvatar,
            ImagePickTarget.SelfAvatar,
            ImagePickTarget.GroupAvatar,
            ImagePickTarget.AccountAvatar,
            is ImagePickTarget.MemberAvatar,
            -> true
            ImagePickTarget.Wallpaper,
            is ImagePickTarget.MessageMedia,
            -> false
        }
        if (shouldCropSquare) {
            cropLauncher.launch(ImageCropActivity.createIntent(context, uri, isSquare = true, target = "avatar"))
        } else {
            viewModel.onImagePicked(uri)
        }
    }

    LaunchedEffect(uiState.pendingImagePick) {
        if (uiState.pendingImagePick != null) {
            pickLauncher.launch("image/*")
        }
    }

    BackHandler(enabled = uiState.activeSheet != WorkspaceSheet.NONE || uiState.screenMode == FakeDetailScreenMode.WORKSPACE) {
        when {
            uiState.activeSheet != WorkspaceSheet.NONE -> viewModel.onEvent(FakeDetailUiEvent.OnDismissSheet)
            uiState.screenMode == FakeDetailScreenMode.WORKSPACE -> viewModel.onEvent(FakeDetailUiEvent.OnBackToHub)
        }
    }

    fun triggerExport(directSave: Boolean) {
        val project = uiState.activeProject ?: return
        val options = uiState.exportOptions
        val spec = FakeDetailRegistry.specOf(project.generatorId)
        val (baseW, baseH) = project.display.resolvedLogicalSize()
        val extraBezel = if (options.includeDeviceFrame) {
            if (project.display.viewport == ViewportMode.DESKTOP) 12 else 20
        } else {
            0
        }
        val isFullLength = options.range == ExportRange.FULL_LENGTH
        val scale = if (project.display.viewport == ViewportMode.DESKTOP) 2f else 2.5f

        viewModel.onEvent(FakeDetailUiEvent.OnSetExporting(true))
        scope.launch {
            val bitmap = FakeDetailExporter.captureComposable(
                context = context,
                logicalWidthDp = baseW + extraBezel,
                logicalHeightDp = baseH + extraBezel,
                options = options,
                scaleFactor = scale,
            ) {
                DeviceFrameChrome(
                    display = project.display,
                    showDeviceFrame = options.includeDeviceFrame,
                    isExportFullLength = isFullLength,
                ) {
                    FakeDetailCanvasDispatcher(
                        project = project,
                        bitmaps = uiState.bitmaps,
                        isExportFullLength = isFullLength,
                        isChinese = isChinese,
                        onTargetClick = null,
                    )
                }
            }

            if (bitmap == null) {
                viewModel.onEvent(FakeDetailUiEvent.OnExportFinished(null))
                toastHost?.showToast(
                    message = context.getString(R.string.fd_export_failed),
                    tone = KlickToastTone.Error,
                )
                return@launch
            }

            if (directSave) {
                val saved = FakeDetailExporter.saveBitmapToGallery(
                    context = context,
                    bitmap = bitmap,
                    prefix = spec.exportPrefix,
                    options = options,
                )
                viewModel.onEvent(FakeDetailUiEvent.OnExportFinished(null))
                toastHost?.showToast(
                    message = context.getString(if (saved) R.string.fd_export_saved else R.string.fd_export_failed),
                    tone = if (saved) KlickToastTone.Success else KlickToastTone.Error,
                )
            } else {
                viewModel.onEvent(FakeDetailUiEvent.OnExportFinished(bitmap))
            }
        }
    }

    KlickShadowSafeAnimatedContent(
        targetState = uiState.screenMode,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "fakeDetailScreenMode",
    ) { mode ->
        when (mode) {
            FakeDetailScreenMode.HUB -> FakeDetailHubScreen(
                state = uiState,
                isChinese = isChinese,
                onBack = onBack,
                onEvent = viewModel::onEvent,
            )

            FakeDetailScreenMode.WORKSPACE -> FakeDetailWorkspaceScreen(
                state = uiState,
                isChinese = isChinese,
                onEvent = viewModel::onEvent,
                onExportPreview = { triggerExport(directSave = false) },
                onDirectSave = { triggerExport(directSave = true) },
            )
        }
    }

    val exported = uiState.exportedBitmap
    if (exported != null) {
        ImagePreviewDialog(
            images = listOf(exported),
            title = uiState.activeProject?.name,
            albumFolder = AlbumFolders.FAKE_DETAIL,
            showSaveButton = true,
            onDismissRequest = { viewModel.onEvent(FakeDetailUiEvent.OnDismissExportedPreview) },
        )
    }

    KlickAlertDialog(
        visible = uiState.showResetConfirm,
        onDismissRequest = { viewModel.onEvent(FakeDetailUiEvent.OnToggleResetConfirm(false)) },
        title = stringResource(R.string.fd_reset_confirm_title),
        confirmText = stringResource(R.string.fd_reset),
        dismissText = stringResource(R.string.fd_cancel),
        onConfirm = { viewModel.onEvent(FakeDetailUiEvent.OnConfirmReset(isChinese)) },
    ) {
        KlickText(
            text = stringResource(R.string.fd_reset_confirm_desc),
            style = KlickTextStyle.BodyMedium,
            color = KlickTheme.colors.onSurfaceMuted,
        )
    }
}
