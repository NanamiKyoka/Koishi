package com.nanami.koishi.feature.tools.lan_transfer

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.foundation.klickShadowSafeVerticalScroll
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.lan_transfer.engine.model.LanDevice
import com.nanami.koishi.feature.tools.lan_transfer.engine.model.LanDeviceType
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.Locale

@Composable
internal fun PinSetupDialog(
    visible: Boolean,
    initialPin: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var pin by remember(visible, initialPin) {
        mutableStateOf(initialPin.ifBlank { generatePin() })
    }
    var showLengthError by remember(visible) { mutableStateOf(false) }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.lan_transfer_pin_setup_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            confirmAccent = KlickAccent.Blue,
            onConfirm = {
                val normalized = pin.trim()
                if (normalized.length < 4) {
                    showLengthError = true
                } else {
                    onSave(normalized)
                }
            },
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd)) {
            KlickText(
                text = stringResource(R.string.lan_transfer_pin_setup_desc),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )
            KlickTextField(
                value = pin,
                onValueChange = {
                    pin = it.filterNot(Char::isWhitespace).uppercase(Locale.US).take(16)
                    showLengthError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.lan_transfer_pin),
                singleLine = true,
                isError = showLengthError,
                supportingText = if (showLengthError) {
                    stringResource(R.string.lan_transfer_pin_length_error)
                } else {
                    null
                },
                trailingIcon = {
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.lan_transfer_pin_generate),
                        size = 30.dp,
                        iconSize = 16.dp,
                        backgroundColor = KlickTheme.colors.canvas,
                        onClick = { pin = generatePin() }
                    )
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                )
            )
        }
    }
}

@Composable
internal fun PinPromptDialog(
    visible: Boolean,
    prompt: PinPromptUi?,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val activePrompt = prompt ?: return
    var pin by remember(visible, activePrompt.deviceId, activePrompt.attempt) { mutableStateOf("") }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.lan_transfer_pin_prompt_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            confirmEnabled = pin.isNotBlank(),
            confirmAccent = KlickAccent.Blue,
            onConfirm = { onSubmit(pin.trim()) },
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd)) {
            KlickText(
                text = stringResource(R.string.lan_transfer_pin_prompt_desc, activePrompt.deviceAlias),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )
            KlickTextField(
                value = pin,
                onValueChange = { pin = it.filterNot(Char::isWhitespace).uppercase(Locale.US).take(16) },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.lan_transfer_pin),
                singleLine = true,
                isError = activePrompt.invalid,
                supportingText = if (activePrompt.invalid) {
                    stringResource(R.string.lan_transfer_pin_prompt_invalid)
                } else {
                    null
                },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                )
            )
        }
    }
}

@Composable
internal fun LanTransferSettingsSheet(
    visible: Boolean,
    settings: LanTransferSettingsUi,
    onDismiss: () -> Unit,
    onSave: (LanTransferSettingsUi) -> Unit
) {
    var alias by remember(visible, settings.alias) { mutableStateOf(settings.alias) }
    var saveDirectory by remember(visible, settings.saveDirectory) { mutableStateOf(settings.saveDirectory) }
    var autoAccept by remember(visible, settings.autoAccept) { mutableStateOf(settings.autoAccept) }
    var computeChecksums by remember(visible, settings.computeChecksums) { mutableStateOf(settings.computeChecksums) }
    var verifyChecksums by remember(visible, settings.verifyChecksums) { mutableStateOf(settings.verifyChecksums) }

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.lan_transfer_settings_advanced),
        footer = {
            KlickButton(
                text = stringResource(R.string.dialog_confirm),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Blue,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onSave(
                        settings.copy(
                            alias = alias,
                            saveDirectory = saveDirectory,
                            autoAccept = autoAccept,
                            computeChecksums = computeChecksums,
                            verifyChecksums = verifyChecksums
                        )
                    )
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .klickShadowSafeVerticalScroll(
                    state = rememberScrollState(),
                    shadowOffset = KlickTheme.elevation.shadowOffset,
                ),
            verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd)
        ) {
            KlickTextField(
                value = alias,
                onValueChange = { alias = it },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.lan_transfer_device_name),
                singleLine = true
            )
            KlickTextField(
                value = saveDirectory,
                onValueChange = { saveDirectory = it },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.lan_transfer_save_directory),
                singleLine = true
            )
            SettingsToggleRow(
                title = stringResource(R.string.lan_transfer_auto_accept),
                checked = autoAccept,
                onCheckedChange = { autoAccept = it }
            )
            SettingsToggleRow(
                title = stringResource(R.string.lan_transfer_compute_checksums),
                checked = computeChecksums,
                onCheckedChange = { computeChecksums = it }
            )
            SettingsToggleRow(
                title = stringResource(R.string.lan_transfer_verify_checksums),
                checked = verifyChecksums,
                onCheckedChange = { verifyChecksums = it }
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    KlickListItem(
        headline = title,
        trailing = {
            KlickSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                checkedAccent = KlickAccent.Blue
            )
        },
        onClick = { onCheckedChange(!checked) },
        shadowEnabled = false,
        backgroundColor = KlickTheme.colors.canvas,
        contentPadding = PaddingValues(
            horizontal = KlickTheme.spacing.gutterMd,
            vertical = KlickTheme.spacing.gutterSm
        )
    )
}

@Composable
internal fun SendTextTargetDialog(
    visible: Boolean,
    devices: List<LanDevice>,
    onDismiss: () -> Unit,
    onSelect: (LanDevice) -> Unit
) {
    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.lan_transfer_text_target_title),
        subtitle = stringResource(R.string.lan_transfer_text_target_desc),
        actions = null,
        footer = {
            KlickButton(
                text = stringResource(R.string.dialog_cancel),
                variant = KlickButtonVariant.Surface,
                onClick = onDismiss
            )
        }
    ) {
        if (devices.isEmpty()) {
            KlickEmptyState(
                subtitle = stringResource(R.string.lan_transfer_devices_none),
                accent = KlickAccent.Blue,
                bordered = false
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm)
            ) {
                devices.forEach { device ->
                    KlickListItem(
                        headline = device.alias,
                        supportingText = device.deviceModel ?: device.host,
                        leading = {
                            KlickIconBadge(
                                icon = if (device.deviceType == LanDeviceType.MOBILE) {
                                    Icons.Rounded.PhoneAndroid
                                } else {
                                    Icons.Rounded.Computer
                                },
                                accent = KlickAccent.Blue,
                                size = 36.dp,
                                iconSize = 18.dp
                            )
                        },
                        onClick = { onSelect(device) },
                        shadowEnabled = false
                    )
                }
            }
        }
    }
}

@Composable
internal fun SendTextDialog(
    visible: Boolean,
    deviceAlias: String,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var text by remember(visible, deviceAlias) { mutableStateOf("") }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.lan_transfer_send_text),
        subtitle = stringResource(R.string.lan_transfer_send_text_to, deviceAlias),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            confirmEnabled = text.isNotBlank(),
            confirmAccent = KlickAccent.Blue,
            onConfirm = { onSend(text) },
        )
    ) {
        KlickTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp),
            label = stringResource(R.string.lan_transfer_text_hint),
            singleLine = false,
            maxLines = 8
        )
    }
}

@Composable
internal fun IncomingFileRequestDialog(
    visible: Boolean,
    request: IncomingRequestUi.Files?,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    val activeRequest = request ?: return

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onReject,
        title = stringResource(R.string.lan_transfer_incoming_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.lan_transfer_accept),
            dismissText = stringResource(R.string.lan_transfer_reject),
            confirmAccent = KlickAccent.Mint,
            onConfirm = onAccept,
        )
    ) {
        KlickText(
            text = stringResource(
                R.string.lan_transfer_incoming_desc,
                activeRequest.peerAlias,
                activeRequest.fileCount,
                formatBytes(activeRequest.totalBytes)
            ),
            style = KlickTextStyle.BodyMedium,
            muted = true
        )
    }
}

@Composable
internal fun IncomingTextDialog(
    visible: Boolean,
    request: IncomingRequestUi.Text?,
    onCopy: () -> Unit,
    onReject: () -> Unit
) {
    val activeRequest = request ?: return
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.lan_transfer_text_copied)

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onReject,
        title = stringResource(R.string.lan_transfer_incoming_text_title),
        subtitle = stringResource(R.string.lan_transfer_incoming_text_from, activeRequest.peerAlias),
        actions = null,
        footer = {
            KlickButton(
                text = stringResource(R.string.lan_transfer_reject),
                variant = KlickButtonVariant.Surface,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = onReject
            )
            KlickButton(
                text = stringResource(R.string.lan_transfer_copy_text),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Blue,
                leadingIcon = Icons.Rounded.ContentCopy,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard.setPrimaryClip(ClipData.newPlainText("Koishi LAN Transfer", activeRequest.text))
                    coroutineScope.launch {
                        toastHost?.showToast(message = copiedMessage, tone = KlickToastTone.Success)
                    }
                    onCopy()
                }
            )
        }
    ) {
        KlickSurface(
            shape = KlickTheme.shapes.medium,
            backgroundColor = KlickTheme.colors.canvas,
            shadowEnabled = false,
            contentPadding = PaddingValues(KlickTheme.spacing.gutterMd)
        ) {
            KlickText(
                text = activeRequest.text,
                style = KlickTextStyle.BodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp, max = 280.dp)
                    .verticalScroll(rememberScrollState())
            )
        }
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024
    var unitIndex = 0
    while (value >= 1024 && unitIndex < units.lastIndex) {
        value /= 1024
        unitIndex += 1
    }
    return "%.1f %s".format(value, units[unitIndex])
}

private fun generatePin(): String = buildString(PIN_LENGTH) {
    repeat(PIN_LENGTH) {
        append(PIN_ALPHABET[secureRandom.nextInt(PIN_ALPHABET.length)])
    }
}

private val secureRandom = SecureRandom()
private const val PIN_LENGTH = 6
private const val PIN_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
