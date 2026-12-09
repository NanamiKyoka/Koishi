package com.nanami.koishi.feature.settings.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiFind
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickAlertDialog
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickCheckbox
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.data.sync.WebDavConfig
import com.nanami.koishi.feature.settings.WebDavSyncUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WebDavSyncDialog(
    config: WebDavConfig,
    syncState: WebDavSyncUiState,
    onUpdateConfig: (WebDavConfig) -> Unit,
    onTestConnection: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onDismissStatus: () -> Unit,
    onDismiss: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }

    val isLoading = syncState is WebDavSyncUiState.Testing ||
        syncState is WebDavSyncUiState.BackingUp ||
        syncState is WebDavSyncUiState.Restoring

    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickModalDialog(
        visible = true,
        onDismissRequest = {
            if (!isLoading) {
                onDismissStatus()
                onDismiss()
            }
        },
        dismissOnClickOutside = !isLoading,
        title = stringResource(R.string.webdav_dialog_title),
        actions = null,
        footer = {
            KlickButton(
                text = stringResource(R.string.dialog_cancel),
                variant = KlickButtonVariant.Ghost,
                enabled = !isLoading,
                onClick = {
                    onDismissStatus()
                    onDismiss()
                },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = KlickTheme.elevation.shadowOffset, bottom = KlickTheme.elevation.shadowOffset),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
        ) {
            KlickTextField(
                value = config.serverUrl,
                onValueChange = {
                    onDismissStatus()
                    onUpdateConfig(config.copy(serverUrl = it))
                },
                label = stringResource(R.string.webdav_server_url),
                placeholder = stringResource(R.string.webdav_server_url_hint),
                singleLine = true,
                enabled = !isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )

            KlickTextField(
                value = config.username,
                onValueChange = {
                    onDismissStatus()
                    onUpdateConfig(config.copy(username = it))
                },
                label = stringResource(R.string.webdav_username),
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth(),
            )

            KlickTextField(
                value = config.password,
                onValueChange = {
                    onDismissStatus()
                    onUpdateConfig(config.copy(password = it))
                },
                label = stringResource(R.string.webdav_password),
                singleLine = true,
                enabled = !isLoading,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    val icon = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility
                    KlickIconButton(
                        icon = icon,
                        contentDescription = null,
                        size = 32.dp,
                        iconSize = 18.dp,
                        backgroundColor = colors.canvas,
                        onClick = { passwordVisible = !passwordVisible },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                enabled = !isLoading,
                onClick = {
                    onDismissStatus()
                    onUpdateConfig(config.copy(syncSensitive = !config.syncSensitive))
                },
                contentPadding = PaddingValues(spacing.gutterMd),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KlickCheckbox(
                        checked = config.syncSensitive,
                        onCheckedChange = { checked ->
                            onDismissStatus()
                            onUpdateConfig(config.copy(syncSensitive = checked))
                        },
                        enabled = !isLoading,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KlickIcon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = colors.primary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            KlickText(
                                text = stringResource(R.string.webdav_sync_sensitive),
                                style = KlickTextStyle.TitleMedium,
                            )
                        }
                        KlickText(
                            text = stringResource(R.string.webdav_sync_sensitive_desc),
                            style = KlickTextStyle.LabelSmall,
                            muted = true,
                        )
                    }
                }
            }

            SyncStatusSection(syncState = syncState)

            SyncTimestampSection(config = config)

            KlickButton(
                text = stringResource(R.string.webdav_test_connection),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.WifiFind,
                enabled = !isLoading,
                onClick = onTestConnection,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
            ) {
                KlickButton(
                    text = stringResource(R.string.webdav_backup_now),
                    variant = KlickButtonVariant.Primary,
                    leadingIcon = Icons.Rounded.CloudUpload,
                    enabled = !isLoading,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = onBackup,
                    modifier = Modifier.weight(1f),
                )

                KlickButton(
                    text = stringResource(R.string.webdav_restore_now),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Blue,
                    leadingIcon = Icons.Rounded.CloudDownload,
                    enabled = !isLoading,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = { showRestoreConfirmDialog = true },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    KlickAlertDialog(
        visible = showRestoreConfirmDialog,
        onDismissRequest = { showRestoreConfirmDialog = false },
        title = stringResource(R.string.webdav_restore_confirm_title),
        confirmText = stringResource(R.string.dialog_confirm),
        dismissText = stringResource(R.string.dialog_cancel),
        onConfirm = {
            showRestoreConfirmDialog = false
            onRestore()
        },
    ) {
        KlickText(
            text = stringResource(R.string.webdav_restore_confirm_msg),
            style = KlickTextStyle.BodyMedium,
        )
    }
}

@Composable
private fun SyncStatusSection(syncState: WebDavSyncUiState) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    AnimatedVisibility(visible = syncState !is WebDavSyncUiState.Idle) {
        val bgColor = when (syncState) {
            is WebDavSyncUiState.Success -> colors.accents.mint
            is WebDavSyncUiState.Error -> colors.accents.coral
            else -> colors.canvas
        }
        val fgColor = colors.contentColorFor(bgColor)

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.small,
            backgroundColor = bgColor,
            contentColor = fgColor,
            borderColor = colors.borderColorFor(bgColor),
            shadowEnabled = false,
            contentPadding = PaddingValues(spacing.gutterMd),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (syncState) {
                    is WebDavSyncUiState.Testing -> {
                        KlickLoadingIndicator(size = 18.dp, strokeWidth = 2.5.dp, accent = KlickAccent.Blue)
                        Spacer(modifier = Modifier.width(10.dp))
                        KlickText(
                            text = stringResource(R.string.webdav_status_testing),
                            style = KlickTextStyle.BodyMedium,
                            color = fgColor,
                        )
                    }
                    is WebDavSyncUiState.BackingUp -> {
                        KlickLoadingIndicator(size = 18.dp, strokeWidth = 2.5.dp, accent = KlickAccent.Blue)
                        Spacer(modifier = Modifier.width(10.dp))
                        KlickText(
                            text = stringResource(R.string.webdav_status_backing_up),
                            style = KlickTextStyle.BodyMedium,
                            color = fgColor,
                        )
                    }
                    is WebDavSyncUiState.Restoring -> {
                        KlickLoadingIndicator(size = 18.dp, strokeWidth = 2.5.dp, accent = KlickAccent.Blue)
                        Spacer(modifier = Modifier.width(10.dp))
                        KlickText(
                            text = stringResource(R.string.webdav_status_restoring),
                            style = KlickTextStyle.BodyMedium,
                            color = fgColor,
                        )
                    }
                    is WebDavSyncUiState.Success -> {
                        KlickIcon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        KlickText(
                            text = stringResource(syncState.messageRes),
                            style = KlickTextStyle.BodyMedium,
                            color = fgColor,
                        )
                    }
                    is WebDavSyncUiState.Error -> {
                        KlickIcon(
                            imageVector = Icons.Rounded.Error,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        val text = if (syncState.messageRes != null) {
                            stringResource(syncState.messageRes)
                        } else {
                            stringResource(R.string.webdav_error_failed, syncState.message.orEmpty())
                        }
                        KlickText(
                            text = text,
                            style = KlickTextStyle.BodyMedium,
                            color = fgColor,
                        )
                    }
                    WebDavSyncUiState.Idle -> Unit
                }
            }
        }
    }
}

@Composable
private fun SyncTimestampSection(config: WebDavConfig) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val neverText = stringResource(R.string.webdav_never_synced)

    val backupTimeText = if (config.lastBackupTime > 0L) {
        formatter.format(Date(config.lastBackupTime))
    } else {
        neverText
    }

    val restoreTimeText = if (config.lastRestoreTime > 0L) {
        formatter.format(Date(config.lastRestoreTime))
    } else {
        neverText
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        KlickText(
            text = stringResource(R.string.webdav_last_backup, backupTimeText),
            style = KlickTextStyle.LabelSmall,
            muted = true,
        )
        KlickText(
            text = stringResource(R.string.webdav_last_restore, restoreTimeText),
            style = KlickTextStyle.LabelSmall,
            muted = true,
        )
    }
}
