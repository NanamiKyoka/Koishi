package com.nanami.koishi.feature.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickAlertDialog
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.data.update.ReleaseAsset
import com.nanami.koishi.feature.settings.UpdateUiState
import java.io.File
import java.util.Locale

@Composable
fun UpdateDialog(
    state: UpdateUiState,
    canInstallPackages: Boolean,
    onDismiss: () -> Unit,
    onDownload: (ReleaseAsset) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenWebPage: (String) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    when (state) {
        is UpdateUiState.Idle -> Unit
        is UpdateUiState.Available -> {
            KlickModalDialog(
                visible = true,
                onDismissRequest = onDismiss,
                title = stringResource(R.string.update_dialog_new_version_title),
                actions = null,
                footer = {
                    KlickButton(
                        text = stringResource(R.string.dialog_cancel),
                        variant = KlickButtonVariant.Ghost,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        onClick = onDismiss,
                    )
                    if (state.matchedAsset != null) {
                        KlickButton(
                            text = stringResource(R.string.update_dialog_btn_browser),
                            variant = KlickButtonVariant.Surface,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = { onOpenWebPage(state.release.htmlUrl) },
                        )
                        KlickButton(
                            text = stringResource(R.string.update_dialog_btn_update),
                            variant = KlickButtonVariant.Primary,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            onClick = { onDownload(state.matchedAsset) },
                        )
                    } else {
                        KlickButton(
                            text = stringResource(R.string.update_dialog_btn_browser),
                            variant = KlickButtonVariant.Primary,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            onClick = { onOpenWebPage(state.release.htmlUrl) },
                        )
                    }
                },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                ) {
                    KlickText(
                        text = stringResource(R.string.update_dialog_new_version_label, state.release.versionName),
                        style = KlickTextStyle.TitleMedium,
                    )
                    if (state.matchedAsset != null) {
                        KlickText(
                            text = stringResource(R.string.update_dialog_asset_size, formatFileSize(state.matchedAsset.size)),
                            style = KlickTextStyle.BodyMedium,
                            muted = true,
                        )
                    }
                    if (state.release.changelog.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        KlickText(
                            text = stringResource(R.string.update_dialog_changelog),
                            style = KlickTextStyle.LabelMedium,
                            color = colors.primary,
                        )
                        KlickSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = KlickTheme.shapes.small,
                            backgroundColor = colors.canvas,
                            borderColor = colors.outline,
                            shadowEnabled = false,
                            contentPadding = PaddingValues(spacing.gutterMd),
                        ) {
                            KlickText(
                                text = state.release.changelog.trim(),
                                style = KlickTextStyle.LabelSmall,
                                color = colors.onSurface,
                            )
                        }
                    }
                    if (state.matchedAsset == null) {
                        KlickText(
                            text = stringResource(R.string.update_dialog_no_asset),
                            style = KlickTextStyle.LabelSmall,
                            color = colors.accents.coral,
                        )
                    }
                }
            }
        }
        is UpdateUiState.Downloading -> {
            KlickModalDialog(
                visible = true,
                onDismissRequest = {},
                actions = null,
                dismissOnClickOutside = false,
                title = stringResource(R.string.update_dialog_downloading),
                footer = {
                    KlickButton(
                        text = stringResource(R.string.dialog_cancel),
                        variant = KlickButtonVariant.Ghost,
                        onClick = onCancelDownload,
                    )
                },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = KlickTheme.elevation.shadowOffset, bottom = KlickTheme.elevation.shadowOffset),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                ) {
                    KlickProgressBar(
                        progress = state.progress.coerceIn(0f, 1f),
                        accent = KlickAccent.Blue,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        KlickText(
                            text = "${(state.progress * 100).toInt()}%",
                            style = KlickTextStyle.LabelMedium,
                        )
                        KlickText(
                            text = "${formatFileSize(state.bytesDownloaded)} / ${formatFileSize(state.totalBytes)}",
                            style = KlickTextStyle.LabelSmall,
                            muted = true,
                        )
                    }
                }
            }
        }
        is UpdateUiState.ReadyToInstall -> {
            KlickModalDialog(
                visible = true,
                onDismissRequest = onDismiss,
                title = stringResource(R.string.update_dialog_install),
                actions = null,
                footer = {
                    KlickButton(
                        text = stringResource(R.string.dialog_cancel),
                        variant = KlickButtonVariant.Ghost,
                        onClick = onDismiss,
                    )
                    if (!canInstallPackages) {
                        KlickButton(
                            text = stringResource(R.string.update_dialog_permission_action),
                            variant = KlickButtonVariant.Accent,
                            accent = KlickAccent.Yellow,
                            onClick = onRequestPermission,
                        )
                    } else {
                        KlickButton(
                            text = stringResource(R.string.update_dialog_install),
                            variant = KlickButtonVariant.Primary,
                            onClick = { onInstall(state.apkFile) },
                        )
                    }
                },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                ) {
                    KlickText(
                        text = stringResource(R.string.update_dialog_ready_to_install),
                        style = KlickTextStyle.BodyMedium,
                    )
                    if (!canInstallPackages) {
                        KlickText(
                            text = stringResource(R.string.update_dialog_permission_request),
                            style = KlickTextStyle.LabelSmall,
                            color = colors.accents.coral,
                        )
                    }
                }
            }
        }
        is UpdateUiState.Error -> {
            val message = state.messageRes?.let { stringResource(it) } ?: state.message.orEmpty()
            KlickAlertDialog(
                visible = true,
                onDismissRequest = onDismiss,
                title = stringResource(R.string.update_dialog_error_title),
                onConfirm = onDismiss,
                footer = {
                    KlickButton(
                        text = stringResource(R.string.dialog_confirm),
                        variant = KlickButtonVariant.Primary,
                        onClick = onDismiss,
                    )
                },
            ) {
                KlickText(
                    text = message.ifBlank { stringResource(R.string.update_dialog_download_error) },
                    style = KlickTextStyle.BodyMedium,
                )
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024
    val gb = mb * 1024
    return when {
        bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
        else -> "$bytes B"
    }
}
