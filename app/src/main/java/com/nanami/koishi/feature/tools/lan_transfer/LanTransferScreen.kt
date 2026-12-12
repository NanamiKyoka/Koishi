package com.nanami.koishi.feature.tools.lan_transfer

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickBadge
import com.nanami.klickui.components.display.KlickBadgeBox
import com.nanami.klickui.components.display.KlickBadgeTone
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSectionHeader
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.display.KlickKeyValueRow
import com.nanami.klickui.components.display.KlickKeyValueTable
import com.nanami.klickui.components.overlays.KlickPopupMenu
import com.nanami.klickui.components.overlays.KlickPopupMenuEntry
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.lan_transfer.engine.model.LanDevice
import com.nanami.koishi.feature.tools.lan_transfer.engine.model.LanDeviceType
import com.nanami.koishi.feature.tools.lan_transfer.engine.transfer.ContentUriFileSource
import kotlinx.coroutines.launch

@Composable
fun LanTransferRoute(
    viewModel: LanTransferViewModel,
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
            viewModel.onEvent(LanTransferUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage)
            }
        }
    }

    val handleUris: (List<Uri>) -> Unit = { uris ->
        val picked = uris.mapNotNull { ContentUriFileSource.describe(context.contentResolver, it) }
        if (picked.isNotEmpty()) viewModel.onEvent(LanTransferUiEvent.OnFilesPicked(picked))
    }
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> handleUris(uris) }
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris -> handleUris(uris) }
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.onEvent(LanTransferUiEvent.OnFolderPicked(uri.toString()))
        }
    }
    val notificationPermissionHint = stringResource(R.string.lan_transfer_notification_permission_denied)
    var pendingEnableReceive by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (pendingEnableReceive) {
            pendingEnableReceive = false
            viewModel.onEvent(LanTransferUiEvent.OnToggleReceive(true))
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

    fun requestReceiveToggle(enabled: Boolean) {
        if (!enabled) {
            viewModel.onEvent(LanTransferUiEvent.OnToggleReceive(false))
            return
        }
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingEnableReceive = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onEvent(LanTransferUiEvent.OnToggleReceive(true))
        }
    }

    LanTransferScreen(
        state = state,
        onBack = onBack,
        onPickFiles = { filePicker.launch(arrayOf("*/*")) },
        onPickImages = {
            mediaPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
            )
        },
        onPickFolder = { folderPicker.launch(null) },
        onToggleReceive = ::requestReceiveToggle,
        onEvent = viewModel::onEvent,
        modifier = modifier
    )
}

@Composable
fun LanTransferScreen(
    state: LanTransferUiState,
    onBack: () -> Unit,
    onPickFiles: () -> Unit,
    onPickImages: () -> Unit,
    onPickFolder: () -> Unit,
    onToggleReceive: (Boolean) -> Unit,
    onEvent: (LanTransferUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var showSettings by remember { mutableStateOf(false) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showAddItems by remember { mutableStateOf(false) }
    var showTextInput by remember { mutableStateOf(false) }
    var editingItems by remember { mutableStateOf(false) }
    var showTextTargetPicker by remember { mutableStateOf(false) }
    var textTarget by remember { mutableStateOf<LanDevice?>(null) }
    var cachedTextTarget by remember { mutableStateOf<LanDevice?>(null) }
    var cachedPinPrompt by remember { mutableStateOf<PinPromptUi?>(null) }
    var cachedIncomingFiles by remember { mutableStateOf<IncomingRequestUi.Files?>(null) }
    var cachedIncomingText by remember { mutableStateOf<IncomingRequestUi.Text?>(null) }

    if (textTarget != null) cachedTextTarget = textTarget
    if (state.pinPrompt != null) cachedPinPrompt = state.pinPrompt
    when (val req = state.incomingRequest) {
        is IncomingRequestUi.Files -> cachedIncomingFiles = req
        is IncomingRequestUi.Text -> cachedIncomingText = req
        null -> Unit
    }

    fun saveSettings(settings: LanTransferSettingsUi) {
        onEvent(
            LanTransferUiEvent.OnSaveSettings(
                alias = settings.alias,
                pinEnabled = settings.pinEnabled,
                pin = settings.pin,
                saveDirectory = settings.saveDirectory,
                autoAccept = settings.autoAccept,
                computeChecksums = settings.computeChecksums,
                verifyChecksums = settings.verifyChecksums
            )
        )
    }

    LaunchedEffect(state.selectedFiles.isEmpty()) {
        if (editingItems && state.selectedFiles.isEmpty()) editingItems = false
    }

    if (editingItems) {
        LanTransferSelectedItemsScreen(
            files = state.selectedFiles,
            onBack = { editingItems = false },
            onRemove = { onEvent(LanTransferUiEvent.OnRemoveFile(it)) },
            onClear = { onEvent(LanTransferUiEvent.OnClearFiles) },
            onUpdateText = { uri, text -> onEvent(LanTransferUiEvent.OnUpdateText(uri, text)) }
        )
    } else {
        KlickScaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = colors.canvas,
            topBar = {
                KlickTopBar(
                    title = stringResource(R.string.lan_transfer_title),
                    onNavigateBack = onBack,
                    navigationDescription = stringResource(R.string.btn_back),
                    actions = {
                        if (state.selectedFiles.isNotEmpty()) {
                            KlickBadgeBox(
                                visible = true,
                                badge = {
                                    KlickBadge(
                                        count = state.selectedFiles.size,
                                        tone = KlickBadgeTone.Primary
                                    )
                                }
                            ) {
                                KlickIconButton(
                                    icon = Icons.Rounded.FolderOpen,
                                    contentDescription = stringResource(R.string.lan_transfer_edit_items),
                                    onClick = { editingItems = true }
                                )
                            }
                        }
                        if (state.isScanning) {
                            KlickSurface(
                                modifier = Modifier.size(40.dp),
                                shape = KlickTheme.shapes.small,
                                backgroundColor = colors.surface,
                                contentAlignment = Alignment.Center
                            ) {
                                KlickLoadingIndicator(
                                    size = 18.dp,
                                    strokeWidth = 2.dp,
                                    accent = KlickAccent.Blue
                                )
                            }
                        } else {
                            KlickIconButton(
                                icon = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.lan_transfer_refresh),
                                onClick = { onEvent(LanTransferUiEvent.OnRefresh) }
                            )
                        }
                        KlickIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.lan_transfer_settings),
                            onClick = { showSettings = true }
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
                        end = spacing.pageMargin,
                        top = spacing.gutterSm,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                ) {
                    item {
                        ReceiveStatusCard(
                            enabled = state.receiveEnabled,
                            alias = state.alias.ifBlank { state.settings.alias },
                            pinEnabled = state.settings.pinEnabled && state.settings.pin.isNotBlank(),
                            pin = state.settings.pin,
                            localAddresses = state.localAddresses,
                            listenPort = state.listenPort,
                            onToggleReceive = onToggleReceive,
                            onTogglePin = { enabled ->
                                if (enabled) {
                                    showPinSetup = true
                                } else {
                                    saveSettings(state.settings.copy(pinEnabled = false, pin = ""))
                                }
                            },
                            onEditPin = { showPinSetup = true }
                        )
                    }
                    if (state.isImportingFiles) {
                        item {
                            KlickSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = KlickTheme.shapes.medium,
                                backgroundColor = colors.surface,
                                contentPadding = PaddingValues(spacing.gutterMd)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                                    KlickProgressBar(accent = KlickAccent.Blue)
                                    KlickText(
                                        text = stringResource(R.string.lan_transfer_folder_importing),
                                        style = KlickTextStyle.LabelSmall,
                                        muted = true
                                    )
                                }
                            }
                        }
                    }
                    item {
                        if (state.selectedFiles.isEmpty()) {
                            SendSelectionOptions(
                                onPickFiles = onPickFiles,
                                onPickMedia = onPickImages,
                                onPickText = { showTextInput = true },
                                onPickFolder = onPickFolder
                            )
                        } else {
                            SelectedItemsSummaryCard(
                                files = state.selectedFiles,
                                onClear = { onEvent(LanTransferUiEvent.OnClearFiles) },
                                onEdit = { editingItems = true },
                                onAdd = { showAddItems = true }
                            )
                        }
                    }
                    item {
                        DeviceSectionHeader(isScanning = state.isScanning)
                    }
                    if (state.devices.isEmpty()) {
                        item {
                            EmptyDevices(isScanning = state.isScanning) {
                                onEvent(LanTransferUiEvent.OnRefresh)
                            }
                        }
                    } else {
                        items(state.devices, key = { it.id }) { device ->
                            DeviceRow(
                                device = device,
                                selectedFilesCount = state.selectedFiles.size,
                                activeSendDeviceId = state.activeSendDeviceId,
                                progress = state.transfers
                                    .filter { it.direction == TransferDirection.SENDING && it.status == TransferItemStatus.IN_PROGRESS }
                                    .takeIf { state.activeSendDeviceId == device.id }
                                    ?.map { it.progress }
                                    ?.average()
                                    ?.toFloat(),
                                onSend = { onEvent(LanTransferUiEvent.OnSendTo(device.id)) },
                                onSendText = { textTarget = device }
                            )
                        }
                    }
                    if (state.transfers.isNotEmpty()) {
                        item {
                            KlickSectionHeader(title = stringResource(R.string.lan_transfer_transfers_title))
                        }
                        items(state.transfers, key = { it.id }) { transfer ->
                            TransferRow(
                                item = transfer,
                                onCancel = { onEvent(LanTransferUiEvent.OnCancelTransfer(transfer.id)) },
                                onRetry = { onEvent(LanTransferUiEvent.OnRetryTransfer(transfer.id)) },
                                onDismiss = { onEvent(LanTransferUiEvent.OnDismissTransfer(transfer.id)) }
                            )
                        }
                    }
                }
            }
        }
    }

    PinPromptDialog(
        visible = state.pinPrompt != null,
        prompt = cachedPinPrompt,
        onDismiss = { onEvent(LanTransferUiEvent.OnCancelPinPrompt) },
        onSubmit = { onEvent(LanTransferUiEvent.OnSubmitPin(it)) }
    )

    IncomingFileRequestDialog(
        visible = state.incomingRequest is IncomingRequestUi.Files,
        request = cachedIncomingFiles,
        onAccept = { onEvent(LanTransferUiEvent.OnAcceptIncoming(true)) },
        onReject = { onEvent(LanTransferUiEvent.OnAcceptIncoming(false)) }
    )

    IncomingTextDialog(
        visible = state.incomingRequest is IncomingRequestUi.Text,
        request = cachedIncomingText,
        onCopy = { onEvent(LanTransferUiEvent.OnAcceptIncoming(true)) },
        onReject = { onEvent(LanTransferUiEvent.OnAcceptIncoming(false)) }
    )

    SendTextTargetDialog(
        visible = showTextTargetPicker,
        devices = state.devices,
        onDismiss = { showTextTargetPicker = false },
        onSelect = { device ->
            showTextTargetPicker = false
            textTarget = device
        }
    )

    SendTextDialog(
        visible = textTarget != null,
        deviceAlias = cachedTextTarget?.alias.orEmpty(),
        onDismiss = { textTarget = null },
        onSend = { text ->
            val target = cachedTextTarget
            textTarget = null
            if (target != null) {
                onEvent(LanTransferUiEvent.OnSendText(target.id, text))
            }
        }
    )

    PinSetupDialog(
        visible = showPinSetup,
        initialPin = state.settings.pin,
        onDismiss = { showPinSetup = false },
        onSave = { pin ->
            showPinSetup = false
            saveSettings(state.settings.copy(pinEnabled = true, pin = pin))
        }
    )

    AddItemsBottomSheet(
        visible = showAddItems,
        onDismiss = { showAddItems = false },
        onPickFiles = {
            showAddItems = false
            onPickFiles()
        },
        onPickMedia = {
            showAddItems = false
            onPickImages()
        },
        onPickText = {
            showAddItems = false
            showTextInput = true
        },
        onPickFolder = {
            showAddItems = false
            onPickFolder()
        }
    )

    TextInputDialog(
        visible = showTextInput,
        title = stringResource(R.string.lan_transfer_preview_text),
        onDismiss = { showTextInput = false },
        onConfirm = { text ->
            showTextInput = false
            onEvent(LanTransferUiEvent.OnAddText(text))
        }
    )

    LanTransferSettingsSheet(
        visible = showSettings,
        settings = state.settings,
        onDismiss = { showSettings = false },
        onSave = { settings ->
            showSettings = false
            saveSettings(settings)
        }
    )
}

@Composable
private fun ReceiveStatusCard(
    enabled: Boolean,
    alias: String,
    pinEnabled: Boolean,
    pin: String,
    localAddresses: List<String>,
    listenPort: Int?,
    onToggleReceive: (Boolean) -> Unit,
    onTogglePin: (Boolean) -> Unit,
    onEditPin: () -> Unit
) {
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val pinCopiedMessage = stringResource(R.string.lan_transfer_pin_copied)
    val addressCopiedMessage = stringResource(R.string.lan_transfer_local_address_copied)

    val hasAddress = localAddresses.isNotEmpty() && listenPort != null
    val addressDisplay = if (hasAddress) {
        localAddresses.joinToString("\n") { "$it:$listenPort" }
    } else {
        stringResource(R.string.lan_transfer_local_address_empty)
    }

    val infoRows = buildList {
        add(
            KlickKeyValueRow(
                key = stringResource(R.string.lan_transfer_local_address),
                value = addressDisplay,
                monospaceValue = hasAddress,
                stacked = hasAddress,
                onCopy = if (hasAddress) {
                    {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        val address = localAddresses.joinToString("\n") { "$it:$listenPort" }
                        clipboard.setPrimaryClip(ClipData.newPlainText("Koishi LAN Transfer Address", address))
                        coroutineScope.launch {
                            toastHost?.showToast(message = addressCopiedMessage, tone = KlickToastTone.Success)
                        }
                    }
                } else {
                    null
                }
            )
        )
        if (pinEnabled) {
            add(
                KlickKeyValueRow(
                    key = stringResource(R.string.lan_transfer_pin),
                    value = pin,
                    monospaceValue = true,
                    onCopy = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard.setPrimaryClip(ClipData.newPlainText("Koishi LAN Transfer PIN", pin))
                        coroutineScope.launch {
                            toastHost?.showToast(message = pinCopiedMessage, tone = KlickToastTone.Success)
                        }
                    }
                )
            )
        }
    }

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KlickIconBadge(
                    icon = Icons.Rounded.Wifi,
                    accent = if (enabled) KlickAccent.Mint else KlickAccent.Yellow,
                    size = 44.dp,
                    iconSize = 22.dp,
                    bordered = true
                )
                Spacer(modifier = Modifier.width(spacing.gutterMd))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                    ) {
                        KlickText(
                            text = alias.ifBlank { stringResource(R.string.lan_transfer_title) },
                            style = KlickTextStyle.TitleMedium,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        KlickStatusBadge(
                            text = stringResource(
                                if (enabled) R.string.lan_transfer_receive_on_status
                                else R.string.lan_transfer_receive_off_status
                            ),
                            accent = if (enabled) KlickAccent.Mint else null,
                            backgroundColor = if (enabled) null else colors.canvas,
                            showDot = enabled
                        )
                    }
                    KlickStatusBadge(
                        text = stringResource(R.string.lan_transfer_protocol_badge),
                        backgroundColor = colors.canvas
                    )
                }
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickSwitch(
                    checked = enabled,
                    onCheckedChange = onToggleReceive,
                    checkedAccent = KlickAccent.Mint
                )
            }

            KlickKeyValueTable(rows = infoRows)

            KlickDivider(
                thickness = 1.dp,
                color = colors.outline.copy(alpha = 0.2f)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                KlickIcon(
                    imageVector = if (pinEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = null,
                    tint = colors.onSurfaceMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickText(
                    text = stringResource(
                        if (pinEnabled) R.string.lan_transfer_pin_enabled_status
                        else R.string.lan_transfer_pin_disabled_status
                    ),
                    style = KlickTextStyle.BodyMedium,
                    modifier = Modifier.weight(1f)
                )
                if (pinEnabled) {
                    KlickButton(
                        text = stringResource(R.string.lan_transfer_pin_setup),
                        variant = KlickButtonVariant.Ghost,
                        borderWidth = 1.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = onEditPin
                    )
                    Spacer(modifier = Modifier.width(spacing.gutterSm))
                }
                KlickSwitch(
                    checked = pinEnabled,
                    onCheckedChange = onTogglePin,
                    checkedAccent = KlickAccent.Blue
                )
            }

            KlickText(
                text = stringResource(
                    if (enabled) R.string.lan_transfer_receive_on_hint
                    else R.string.lan_transfer_receive_off_hint
                ),
                style = KlickTextStyle.LabelSmall,
                muted = true
            )
        }
    }
}

@Composable
private fun DeviceSectionHeader(isScanning: Boolean) {
    KlickSectionHeader(
        title = stringResource(R.string.lan_transfer_devices_title),
        trailingContent = if (isScanning) {
            {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm)
                ) {
                    KlickStatusBadge(
                        text = stringResource(R.string.lan_transfer_scanning),
                        accent = KlickAccent.Blue,
                        showDot = true
                    )
                    KlickLoadingIndicator(
                        size = 18.dp,
                        strokeWidth = 2.dp,
                        accent = KlickAccent.Blue
                    )
                }
            }
        } else {
            null
        }
    )
}

@Composable
private fun EmptyDevices(
    isScanning: Boolean,
    onRefresh: () -> Unit
) {
    KlickEmptyState(
        title = stringResource(
            if (isScanning) R.string.lan_transfer_devices_empty
            else R.string.lan_transfer_devices_none
        ),
        icon = Icons.Rounded.Wifi,
        accent = KlickAccent.Blue,
        action = {
            if (isScanning) {
                KlickLoadingIndicator(
                    size = 28.dp,
                    strokeWidth = 3.dp,
                    accent = KlickAccent.Blue
                )
            } else {
                KlickButton(
                    text = stringResource(R.string.lan_transfer_refresh),
                    variant = KlickButtonVariant.Surface,
                    leadingIcon = Icons.Rounded.Refresh,
                    onClick = onRefresh
                )
            }
        }
    )
}

@Composable
private fun DeviceRow(
    device: LanDevice,
    selectedFilesCount: Int,
    activeSendDeviceId: String?,
    progress: Float?,
    onSend: () -> Unit,
    onSendText: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isActive = activeSendDeviceId == device.id
    val sendTextLabel = stringResource(R.string.lan_transfer_send_text)

    Column(verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterXs)) {
        KlickListItem(
            headline = device.alias,
            overlineText = "${device.protocol.wireValue.uppercase()} · LocalSend ${device.version}",
            supportingText = if (selectedFilesCount == 0 && progress == null) {
                stringResource(R.string.lan_transfer_no_files)
            } else {
                device.deviceModel ?: device.host
            },
            selected = isActive,
            accent = KlickAccent.Blue,
            leading = {
                KlickIconBadge(
                    icon = if (device.deviceType == LanDeviceType.MOBILE) {
                        Icons.Rounded.PhoneAndroid
                    } else {
                        Icons.Rounded.Computer
                    },
                    accent = KlickAccent.Blue,
                    size = 44.dp,
                    iconSize = 22.dp,
                    bordered = true
                )
            },
            trailing = {
                Box {
                    KlickIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = sendTextLabel,
                        size = 36.dp,
                        iconSize = 18.dp,
                        backgroundColor = KlickTheme.colors.canvas,
                        onClick = { menuExpanded = true }
                    )
                    KlickPopupMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        horizontalAlignment = Alignment.End,
                        entries = listOf(
                            KlickPopupMenuEntry.Item(
                                label = sendTextLabel,
                                icon = Icons.AutoMirrored.Rounded.Chat,
                                onClick = onSendText
                            )
                        )
                    )
                }
                KlickBadgeBox(
                    visible = selectedFilesCount > 0,
                    badge = {
                        KlickBadge(
                            count = selectedFilesCount,
                            tone = KlickBadgeTone.Primary
                        )
                    }
                ) {
                    KlickButton(
                        text = stringResource(R.string.lan_transfer_send),
                        variant = KlickButtonVariant.Accent,
                        accent = KlickAccent.Blue,
                        leadingIcon = Icons.AutoMirrored.Rounded.Send,
                        enabled = activeSendDeviceId == null || isActive,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        onClick = onSend
                    )
                }
            },
            onClick = onSend
        )
        if (progress != null) {
            KlickProgressBar(
                progress = progress,
                accent = KlickAccent.Blue,
                modifier = Modifier.padding(horizontal = KlickTheme.spacing.gutterSm)
            )
        }
    }
}

@Composable
private fun TransferRow(
    item: TransferItemUi,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val openFolderFailedMessage = stringResource(R.string.lan_transfer_open_folder_failed)

    val statusText = stringResource(
        when (item.status) {
            TransferItemStatus.DONE -> R.string.lan_transfer_status_done
            TransferItemStatus.FAILED -> R.string.lan_transfer_status_failed
            TransferItemStatus.CANCELLED -> R.string.lan_transfer_status_cancelled
            TransferItemStatus.IN_PROGRESS -> if (item.direction == TransferDirection.SENDING) {
                R.string.lan_transfer_status_sending
            } else {
                R.string.lan_transfer_status_receiving
            }
        }
    )

    val statusAccent = when (item.status) {
        TransferItemStatus.DONE -> KlickAccent.Mint
        TransferItemStatus.FAILED -> KlickAccent.Coral
        TransferItemStatus.IN_PROGRESS -> KlickAccent.Blue
        TransferItemStatus.CANCELLED -> null
    }

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KlickIconBadge(
                    icon = if (item.direction == TransferDirection.SENDING) {
                        Icons.AutoMirrored.Rounded.Send
                    } else {
                        Icons.Rounded.FolderOpen
                    },
                    accent = statusAccent ?: KlickAccent.Yellow,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Spacer(modifier = Modifier.width(spacing.gutterMd))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KlickText(
                        text = item.fileName,
                        style = KlickTextStyle.TitleMedium,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                    ) {
                        KlickStatusBadge(
                            text = statusText,
                            accent = statusAccent,
                            backgroundColor = if (statusAccent == null) colors.canvas else null,
                            showDot = item.status == TransferItemStatus.IN_PROGRESS
                        )
                    }
                    if (!item.errorMessage.isNullOrBlank()) {
                        KlickText(
                            text = item.errorMessage,
                            style = KlickTextStyle.LabelSmall,
                            color = colors.accents.coral,
                            maxLines = 2
                        )
                    }
                }
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                if (item.status == TransferItemStatus.IN_PROGRESS) {
                    KlickIconButton(
                        icon = Icons.Rounded.Cancel,
                        contentDescription = stringResource(R.string.lan_transfer_cancel),
                        size = 36.dp,
                        iconSize = 18.dp,
                        backgroundColor = colors.canvas,
                        onClick = onCancel
                    )
                    Spacer(modifier = Modifier.width(spacing.gutterXs))
                } else if (item.canRetry) {
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.lan_transfer_retry),
                        size = 36.dp,
                        iconSize = 18.dp,
                        backgroundColor = colors.canvas,
                        onClick = onRetry
                    )
                    Spacer(modifier = Modifier.width(spacing.gutterXs))
                }
                KlickIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.dialog_cancel),
                    size = 36.dp,
                    iconSize = 18.dp,
                    backgroundColor = colors.canvas,
                    onClick = onDismiss
                )
            }

            if (item.status == TransferItemStatus.IN_PROGRESS) {
                KlickProgressBar(
                    progress = item.progress,
                    accent = KlickAccent.Blue
                )
            }

            val location = item.receivedLocation
            if (
                item.direction == TransferDirection.RECEIVING &&
                item.status == TransferItemStatus.DONE &&
                location != null
            ) {
                KlickButton(
                    text = stringResource(R.string.lan_transfer_open_folder),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Mint,
                    leadingIcon = Icons.Rounded.FolderOpen,
                    onClick = {
                        if (!LanTransferFolderOpener.open(context, location)) {
                            coroutineScope.launch {
                                toastHost?.showToast(
                                    message = openFolderFailedMessage,
                                    tone = KlickToastTone.Error
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}
