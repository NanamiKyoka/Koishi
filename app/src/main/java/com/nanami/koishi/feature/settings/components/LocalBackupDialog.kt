package com.nanami.koishi.feature.settings.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickAlertDialog
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R

@Composable
fun LocalBackupDialog(
    includeSensitive: Boolean,
    busy: Boolean,
    onIncludeSensitiveChange: (Boolean) -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExport(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImport(uri) }

    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickModalDialog(
        visible = true,
        onDismissRequest = { if (!busy) onDismiss() },
        title = stringResource(R.string.settings_local_backup),
        actions = null,
        dismissOnClickOutside = !busy,
        footer = {
            KlickButton(
                text = stringResource(R.string.dialog_cancel),
                variant = KlickButtonVariant.Ghost,
                enabled = !busy,
                onClick = onDismiss,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = KlickTheme.elevation.shadowOffset, bottom = KlickTheme.elevation.shadowOffset),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
        ) {
            KlickText(
                text = stringResource(R.string.settings_local_backup_dialog_desc),
                style = KlickTextStyle.BodyMedium,
                muted = true,
            )

            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                enabled = !busy,
                onClick = { onIncludeSensitiveChange(!includeSensitive) },
                contentPadding = PaddingValues(spacing.gutterMd),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        KlickText(
                            text = stringResource(R.string.settings_local_backup_include_sensitive),
                            style = KlickTextStyle.TitleMedium,
                        )
                        KlickText(
                            text = stringResource(R.string.settings_local_backup_include_sensitive_desc),
                            style = KlickTextStyle.LabelSmall,
                            muted = true,
                        )
                    }
                    Spacer(modifier = Modifier.width(spacing.gutterSm))
                    KlickSwitch(
                        checked = includeSensitive,
                        onCheckedChange = onIncludeSensitiveChange,
                        enabled = !busy,
                    )
                }
            }

            if (busy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KlickLoadingIndicator(size = 24.dp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
            ) {
                KlickButton(
                    text = stringResource(R.string.settings_local_backup_import),
                    variant = KlickButtonVariant.Surface,
                    enabled = !busy,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = { importLauncher.launch(BACKUP_MIME_TYPES) },
                    modifier = Modifier.weight(1f),
                )
                KlickButton(
                    text = stringResource(R.string.settings_local_backup_export),
                    variant = KlickButtonVariant.Primary,
                    enabled = !busy,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = { exportLauncher.launch(BACKUP_FILE_NAME) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun LocalImportConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    KlickAlertDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_local_backup_import_confirm_title),
        confirmText = stringResource(R.string.settings_local_backup_import),
        dismissText = stringResource(R.string.dialog_cancel),
        onConfirm = onConfirm,
    ) {
        KlickText(
            text = stringResource(R.string.settings_local_backup_import_confirm),
            style = KlickTextStyle.BodyMedium,
        )
    }
}

private const val BACKUP_FILE_NAME = "koishi-backup.json"

private val BACKUP_MIME_TYPES = arrayOf(
    "application/json",
    "text/plain",
    "application/octet-stream"
)
