package com.nanami.koishi.feature.tools.web_share

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inbox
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickBanner
import com.nanami.klickui.components.display.KlickBannerTone
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.foundation.KlickSectionHeader
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.overlays.KlickAlertDialog
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.lan_transfer.engine.transfer.ContentUriFileSource
import com.nanami.koishi.feature.tools.web_share.components.ActiveUploadCard
import com.nanami.koishi.feature.tools.web_share.components.ReceivedFileRow
import com.nanami.koishi.feature.tools.web_share.components.SharedFileRow
import com.nanami.koishi.feature.tools.web_share.components.WebShareControlCard
import com.nanami.koishi.feature.tools.web_share.engine.ReceivedFileEntry
import com.nanami.koishi.feature.tools.web_share.engine.WebShareFileStore
import kotlinx.coroutines.launch

@Composable
fun WebShareRoute(
    viewModel: WebShareViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()

    val userMessage = state.userMessageRes?.let { res ->
        if (state.userMessageArgs.isEmpty()) stringResource(res)
        else stringResource(res, *state.userMessageArgs.toTypedArray())
    }
    LaunchedEffect(state.userMessageRes, userMessage) {
        if (userMessage != null) {
            val tone = if (state.userMessageIsError) KlickToastTone.Error else KlickToastTone.Success
            viewModel.onEvent(WebShareUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    val handleUris: (List<Uri>) -> Unit = { uris ->
        val picked = uris.mapNotNull { ContentUriFileSource.describe(context.contentResolver, it) }
        if (picked.isNotEmpty()) {
            viewModel.onEvent(WebShareUiEvent.OnFilesPicked(picked))
        }
    }
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> handleUris(uris) }
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris -> handleUris(uris) }

    val notificationPermissionHint = stringResource(R.string.web_share_notification_permission_denied)
    val storagePermissionHint = stringResource(R.string.web_share_storage_permission_denied)
    val openFailedHint = stringResource(R.string.web_share_open_failed)

    var pendingStartServer by remember { mutableStateOf(false) }
    var pendingEnableUpload by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (pendingStartServer) {
            pendingStartServer = false
            viewModel.onEvent(WebShareUiEvent.OnToggleServer(true))
            if (!granted) {
                coroutineScope.launch {
                    toastHost?.showToast(
                        message = notificationPermissionHint,
                        tone = KlickToastTone.Warning
                    )
                }
            }
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val shouldStart = pendingStartServer
        val shouldEnableUpload = pendingEnableUpload
        pendingStartServer = false
        pendingEnableUpload = false
        if (granted) {
            if (shouldEnableUpload) {
                viewModel.onEvent(WebShareUiEvent.OnToggleAllowUpload(true))
            }
            if (shouldStart) {
                viewModel.onEvent(WebShareUiEvent.OnToggleServer(true))
            }
        } else {
            coroutineScope.launch {
                toastHost?.showToast(
                    message = storagePermissionHint,
                    tone = KlickToastTone.Warning
                )
            }
            if (shouldStart) {
                viewModel.onEvent(WebShareUiEvent.OnToggleAllowUpload(false))
                viewModel.onEvent(WebShareUiEvent.OnToggleServer(true))
            }
        }
    }

    fun needsLegacyStoragePermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED

    fun requestToggleServer(enabled: Boolean) {
        if (!enabled) {
            viewModel.onEvent(WebShareUiEvent.OnToggleServer(false))
            return
        }
        if (state.allowUpload && needsLegacyStoragePermission()) {
            pendingStartServer = true
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        val needsNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (needsNotification) {
            pendingStartServer = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onEvent(WebShareUiEvent.OnToggleServer(true))
        }
    }

    fun requestToggleAllowUpload(enabled: Boolean) {
        if (!enabled) {
            viewModel.onEvent(WebShareUiEvent.OnToggleAllowUpload(false))
            return
        }
        if (needsLegacyStoragePermission()) {
            pendingEnableUpload = true
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            viewModel.onEvent(WebShareUiEvent.OnToggleAllowUpload(true))
        }
    }

    WebShareScreen(
        state = state,
        onBack = onBack,
        onToggleServer = ::requestToggleServer,
        onToggleAllowUpload = ::requestToggleAllowUpload,
        onPickFiles = { filePicker.launch(arrayOf("*/*")) },
        onPickImages = {
            mediaPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
            )
        },
        onOpenReceivedFile = { entry ->
            if (!WebShareFileStore.openReceivedFile(context, entry)) {
                coroutineScope.launch {
                    toastHost?.showToast(message = openFailedHint, tone = KlickToastTone.Warning)
                }
            }
        },
        onOpenDownloadFolder = {
            if (!WebShareFileStore.openFolder(context, state.folderUri)) {
                coroutineScope.launch {
                    toastHost?.showToast(message = openFailedHint, tone = KlickToastTone.Warning)
                }
            }
        },
        onEvent = viewModel::onEvent,
        modifier = modifier
    )
}

@Composable
fun WebShareScreen(
    state: WebShareUiState,
    onBack: () -> Unit,
    onToggleServer: (Boolean) -> Unit,
    onToggleAllowUpload: (Boolean) -> Unit,
    onPickFiles: () -> Unit,
    onPickImages: () -> Unit,
    onOpenReceivedFile: (ReceivedFileEntry) -> Unit,
    onOpenDownloadFolder: () -> Unit,
    onEvent: (WebShareUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset
    var showClearSharedConfirm by remember { mutableStateOf(false) }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.web_share_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.web_share_refresh_network),
                        onClick = { onEvent(WebShareUiEvent.OnRefreshNetwork) }
                    )
                }
            )
        }
    ) { innerPadding ->
        AdaptiveContentWidth(
            maxWidth = 960.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.pageMargin,
                    end = maxOf(spacing.pageMargin, shadowOffset),
                    top = spacing.gutterSm,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                if (state.localAddresses.isEmpty()) {
                    item {
                        KlickBanner(
                            title = stringResource(R.string.web_share_no_lan_title),
                            message = stringResource(R.string.web_share_no_lan_desc),
                            tone = KlickBannerTone.Warning,
                            actionLabel = stringResource(R.string.web_share_refresh_network),
                            onAction = { onEvent(WebShareUiEvent.OnRefreshNetwork) }
                        )
                    }
                }

                item {
                    WebShareControlCard(
                        state = state,
                        onToggleServer = onToggleServer,
                        onSelectAddress = { onEvent(WebShareUiEvent.OnSelectAddress(it)) },
                        onTogglePasscode = { onEvent(WebShareUiEvent.OnTogglePasscode(it)) },
                        onRegeneratePasscode = { onEvent(WebShareUiEvent.OnRegeneratePasscode) },
                        onToggleAllowUpload = onToggleAllowUpload
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                        KlickSectionHeader(
                            title = stringResource(R.string.web_share_shared_section, state.sharedFiles.size),
                            trailingContent = {
                                if (state.sharedFiles.isNotEmpty()) {
                                    KlickIconButton(
                                        icon = Icons.Rounded.DeleteSweep,
                                        contentDescription = stringResource(R.string.web_share_clear_all),
                                        onClick = { showClearSharedConfirm = true }
                                    )
                                }
                            }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                        ) {
                            KlickButton(
                                text = stringResource(R.string.web_share_pick_files),
                                onClick = onPickFiles,
                                variant = KlickButtonVariant.Surface,
                                leadingIcon = Icons.Rounded.Add,
                                modifier = Modifier.weight(1f)
                            )
                            KlickButton(
                                text = stringResource(R.string.web_share_pick_media),
                                onClick = onPickImages,
                                variant = KlickButtonVariant.Surface,
                                leadingIcon = Icons.Rounded.Image,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (state.sharedFiles.isEmpty()) {
                    item {
                        KlickEmptyState(
                            title = stringResource(R.string.web_share_shared_empty_title),
                            subtitle = stringResource(R.string.web_share_shared_empty_desc),
                            icon = Icons.Rounded.Inbox,
                            accent = KlickAccent.Blue
                        )
                    }
                } else {
                    items(state.sharedFiles, key = { it.id }) { entry ->
                        SharedFileRow(
                            entry = entry,
                            onRemove = { onEvent(WebShareUiEvent.OnRemoveSharedFile(entry.id)) }
                        )
                    }
                }

                if (state.activeUploads.isNotEmpty()) {
                    item {
                        KlickSectionHeader(
                            title = stringResource(R.string.web_share_uploading_section)
                        )
                    }
                    items(state.activeUploads, key = { "upload_${it.id}" }) { upload ->
                        ActiveUploadCard(entry = upload)
                    }
                }

                item {
                    KlickSectionHeader(
                        title = stringResource(R.string.web_share_received_section, state.receivedFiles.size),
                        trailingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                KlickIconButton(
                                    icon = Icons.Rounded.FolderOpen,
                                    contentDescription = stringResource(R.string.web_share_open_folder),
                                    onClick = onOpenDownloadFolder
                                )
                                if (state.receivedFiles.isNotEmpty()) {
                                    KlickIconButton(
                                        icon = Icons.Rounded.DeleteSweep,
                                        contentDescription = stringResource(R.string.web_share_clear_received),
                                        onClick = { onEvent(WebShareUiEvent.OnClearReceivedRecords) }
                                    )
                                }
                            }
                        }
                    )
                }

                if (state.receivedFiles.isEmpty()) {
                    item {
                        KlickText(
                            text = stringResource(R.string.web_share_received_empty),
                            style = KlickTextStyle.BodyMedium,
                            muted = true,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                } else {
                    items(state.receivedFiles, key = { "recv_${it.id}" }) { entry ->
                        ReceivedFileRow(
                            entry = entry,
                            onOpen = { onOpenReceivedFile(entry) },
                            onRemove = { onEvent(WebShareUiEvent.OnRemoveReceivedRecord(entry.id)) }
                        )
                    }
                }
            }
        }
    }

    KlickAlertDialog(
        visible = showClearSharedConfirm,
        onDismissRequest = { showClearSharedConfirm = false },
        title = stringResource(R.string.web_share_clear_all),
        confirmText = stringResource(R.string.web_share_clear_all),
        dismissText = stringResource(R.string.dialog_cancel),
        onConfirm = {
            showClearSharedConfirm = false
            onEvent(WebShareUiEvent.OnClearSharedFiles)
        }
    ) {
        KlickText(
            text = stringResource(R.string.web_share_clear_shared_confirm, state.sharedFiles.size),
            style = KlickTextStyle.BodyMedium,
            muted = true
        )
    }
}
