package com.nanami.koishi.feature.tools.app_manager.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickKeyValueRow
import com.nanami.klickui.components.display.KlickKeyValueTable
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickSkeletonText
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.lists.KlickExpandableCard
import com.nanami.klickui.components.overlays.KlickAdaptiveSheet
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.app_manager.engine.AppDetailInfo
import com.nanami.koishi.feature.tools.app_manager.engine.AppPackageLogic
import com.nanami.koishi.feature.tools.app_manager.engine.InstalledAppInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDetailSheet(
    app: InstalledAppInfo?,
    detail: AppDetailInfo?,
    isLoadingDetail: Boolean,
    isExporting: Boolean,
    exportProgress: Float,
    exportingLabelRes: Int?,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenSystemInfo: (InstalledAppInfo) -> Unit,
    onUninstallApp: (InstalledAppInfo) -> Unit,
    onExportApk: (InstalledAppInfo) -> Unit,
    onShareApk: (InstalledAppInfo) -> Unit,
    onCopyText: (String) -> Unit
) {
    val spacing = KlickTheme.spacing
    val colors = KlickTheme.colors
    var permissionsExpanded by remember(app?.packageName) { mutableStateOf(false) }

    KlickAdaptiveSheet(
        visible = app != null,
        onDismissRequest = onDismiss,
        title = app?.appName,
        subtitle = app?.packageName,
        dialogMaxWidth = 560.dp,
        dialogMaxHeight = 680.dp
    ) {
        if (app == null) return@KlickAdaptiveSheet

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)
            ) {
                KlickStatusBadge(
                    text = stringResource(
                        if (app.isSystemApp) R.string.app_manager_type_system
                        else R.string.app_manager_type_user
                    ),
                    accent = if (app.isSystemApp) KlickAccent.Blue else KlickAccent.Mint
                )
                if (app.isSplitApk) {
                    KlickStatusBadge(
                        text = stringResource(
                            R.string.app_manager_badge_split_count,
                            app.splitApkPaths.size
                        ),
                        accent = KlickAccent.Yellow
                    )
                }
                KlickStatusBadge(
                    text = AppPackageLogic.formatFileSize(app.totalApkSizeBytes),
                    backgroundColor = colors.surfaceSubtle
                )
            }

            if (isExporting) {
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = colors.surfaceSubtle,
                    shadowEnabled = false,
                    contentPadding = PaddingValues(spacing.gutterMd)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            KlickText(
                                text = stringResource(exportingLabelRes ?: R.string.app_manager_exporting),
                                style = KlickTextStyle.LabelLarge
                            )
                            KlickText(
                                text = "${(exportProgress * 100).toInt()}%",
                                style = KlickTextStyle.LabelLarge,
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum"
                            )
                        }
                        KlickProgressBar(
                            progress = exportProgress,
                            accent = KlickAccent.Purple
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                if (app.isLaunchable) {
                    KlickButton(
                        text = stringResource(R.string.app_manager_action_launch),
                        variant = KlickButtonVariant.Accent,
                        accent = KlickAccent.Mint,
                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = { onLaunchApp(app) }
                    )
                }
                KlickButton(
                    text = stringResource(R.string.app_manager_action_system_info),
                    variant = KlickButtonVariant.Surface,
                    leadingIcon = Icons.Rounded.Info,
                    onClick = { onOpenSystemInfo(app) }
                )
                KlickButton(
                    text = stringResource(
                        if (app.isSplitApk) R.string.app_manager_action_export_split
                        else R.string.app_manager_action_export_apk
                    ),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Purple,
                    leadingIcon = Icons.Rounded.Download,
                    enabled = !isExporting,
                    onClick = { onExportApk(app) }
                )
                KlickButton(
                    text = stringResource(R.string.app_manager_action_share_apk),
                    variant = KlickButtonVariant.Surface,
                    leadingIcon = Icons.Rounded.Share,
                    enabled = !isExporting,
                    onClick = { onShareApk(app) }
                )
                if (!app.isSystemApp) {
                    KlickButton(
                        text = stringResource(R.string.app_manager_action_uninstall),
                        variant = KlickButtonVariant.Destructive,
                        leadingIcon = Icons.Rounded.DeleteOutline,
                        onClick = { onUninstallApp(app) }
                    )
                }
            }

            val sha1Value = when {
                isLoadingDetail -> stringResource(R.string.app_manager_loading_value)
                detail == null || detail.sha1Signatures.isEmpty() -> stringResource(R.string.app_manager_unavailable)
                else -> detail.sha1Signatures.joinToString("\n")
            }
            val sha256Value = when {
                isLoadingDetail -> stringResource(R.string.app_manager_loading_value)
                detail == null || detail.sha256Signatures.isEmpty() -> stringResource(R.string.app_manager_unavailable)
                else -> detail.sha256Signatures.joinToString("\n")
            }

            KlickKeyValueTable(
                title = stringResource(R.string.app_manager_detail_info_title),
                rows = listOf(
                    KlickKeyValueRow(
                        key = stringResource(R.string.app_manager_detail_package),
                        value = app.packageName,
                        stacked = true,
                        onCopy = { onCopyText(app.packageName) }
                    ),
                    KlickKeyValueRow(
                        key = stringResource(R.string.app_manager_detail_version),
                        value = "${app.versionName} (${app.versionCode})",
                        onCopy = { onCopyText("${app.versionName} (${app.versionCode})") }
                    ),
                    KlickKeyValueRow(
                        key = stringResource(R.string.app_manager_detail_sdk),
                        value = "Target ${app.targetSdk} / Min ${app.minSdk}"
                    ),
                    KlickKeyValueRow(
                        key = stringResource(R.string.app_manager_detail_size),
                        value = AppPackageLogic.formatFileSize(app.totalApkSizeBytes)
                    ),
                    KlickKeyValueRow(
                        key = stringResource(R.string.app_manager_detail_first_install),
                        value = formatTimestamp(app.firstInstallTimeMs)
                    ),
                    KlickKeyValueRow(
                        key = stringResource(R.string.app_manager_detail_last_update),
                        value = formatTimestamp(app.lastUpdateTimeMs)
                    ),
                    KlickKeyValueRow(
                        key = stringResource(R.string.app_manager_detail_source_dir),
                        value = app.baseApkPath.ifBlank { stringResource(R.string.app_manager_unavailable) },
                        stacked = true,
                        onCopy = if (app.baseApkPath.isNotBlank()) {
                            { onCopyText(app.baseApkPath) }
                        } else {
                            null
                        }
                    ),
                    KlickKeyValueRow(
                        key = stringResource(R.string.app_manager_detail_sha1),
                        value = sha1Value,
                        stacked = true,
                        onCopy = detail?.sha1Signatures?.takeIf { it.isNotEmpty() }?.let { sigs ->
                            { onCopyText(sigs.joinToString("\n")) }
                        }
                    ),
                    KlickKeyValueRow(
                        key = stringResource(R.string.app_manager_detail_sha256),
                        value = sha256Value,
                        stacked = true,
                        onCopy = detail?.sha256Signatures?.takeIf { it.isNotEmpty() }?.let { sigs ->
                            { onCopyText(sigs.joinToString("\n")) }
                        }
                    )
                )
            )

            val permissions = detail?.requestedPermissions.orEmpty()
            KlickExpandableCard(
                title = stringResource(R.string.app_manager_permissions_title),
                expanded = permissionsExpanded,
                onExpandedChange = { permissionsExpanded = it },
                count = if (isLoadingDetail) null else permissions.size,
                badgeAccent = KlickAccent.Blue,
                leading = {
                    KlickStatusBadge(
                        text = "",
                        leadingIcon = Icons.Rounded.Security,
                        accent = KlickAccent.Blue
                    )
                }
            ) {
                when {
                    isLoadingDetail -> KlickSkeletonText(lines = 3)
                    permissions.isEmpty() -> {
                        KlickText(
                            text = stringResource(R.string.app_manager_permissions_empty),
                            style = KlickTextStyle.BodyMedium,
                            muted = true
                        )
                    }
                    else -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            permissions.forEachIndexed { index, permission ->
                                KlickText(
                                    text = permission,
                                    style = KlickTextStyle.LabelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            interactionSource = remember(permission) { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onCopyText(permission) }
                                        )
                                        .padding(vertical = 6.dp)
                                )
                                if (index < permissions.lastIndex) {
                                    KlickDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "-"
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(epochMs))
}
