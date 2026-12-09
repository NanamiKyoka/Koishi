package com.nanami.koishi.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.StringRes
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VisibilityOff
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickAlertDialog
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.controls.KlickRadioButton
import com.nanami.klickui.components.foundation.KlickSectionHeader
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.preferences.KlickSettingRow
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.BuildConfig
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.theme.ThemeMode
import com.nanami.koishi.core.designsystem.theme.isDarkTheme
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.settings.components.AppThemePicker
import com.nanami.koishi.feature.settings.components.LocalBackupDialog
import com.nanami.koishi.feature.settings.components.LocalImportConfirmDialog
import com.nanami.koishi.feature.settings.components.ThemeModeSelector
import com.nanami.koishi.feature.settings.components.ToolVisibilityDialog
import com.nanami.koishi.feature.settings.components.UpdateDialog
import com.nanami.koishi.feature.settings.components.WebDavSyncDialog
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val userMessage = uiState.userMessage

    LaunchedEffect(userMessage) {
        if (userMessage != null) {
            toastHost?.showToast(
                message = context.getString(userMessage),
                tone = resolveSettingsToastTone(userMessage),
            )
            onEvent(SettingsUiEvent.OnDismissUserMessage)
        }
    }

    LaunchedEffect(Unit) {
        onEvent(SettingsUiEvent.OnRefreshStorageUsage)
    }

    if (uiState.showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = uiState.language,
            onSelect = { onEvent(SettingsUiEvent.OnLanguageSelected(it)) },
            onDismiss = { onEvent(SettingsUiEvent.OnShowLanguageDialog(false)) },
        )
    }

    if (uiState.showToolVisibilityDialog) {
        ToolVisibilityDialog(
            tools = uiState.allTools,
            hiddenToolIds = uiState.hiddenToolIds,
            onToolHiddenChange = { toolId, hidden ->
                onEvent(SettingsUiEvent.OnSetToolHidden(toolId, hidden))
            },
            onShowAll = { onEvent(SettingsUiEvent.OnShowAllTools) },
            onDismiss = { onEvent(SettingsUiEvent.OnShowToolVisibilityDialog(false)) },
        )
    }

    if (uiState.showWebDavDialog) {
        WebDavSyncDialog(
            config = uiState.webDavConfig,
            syncState = uiState.webDavSyncState,
            onUpdateConfig = { onEvent(SettingsUiEvent.OnUpdateWebDavConfig(it)) },
            onTestConnection = { onEvent(SettingsUiEvent.OnTestWebDavConnection) },
            onBackup = { onEvent(SettingsUiEvent.OnWebDavBackup) },
            onRestore = { onEvent(SettingsUiEvent.OnWebDavRestore) },
            onDismissStatus = { onEvent(SettingsUiEvent.OnDismissWebDavStatus) },
            onDismiss = { onEvent(SettingsUiEvent.OnShowWebDavDialog(false)) },
        )
    }

    if (uiState.updateState !is UpdateUiState.Idle) {
        val canInstall = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
        UpdateDialog(
            state = uiState.updateState,
            canInstallPackages = canInstall,
            onDismiss = { onEvent(SettingsUiEvent.OnDismissUpdateDialog) },
            onDownload = { onEvent(SettingsUiEvent.OnDownloadUpdate(it)) },
            onCancelDownload = { onEvent(SettingsUiEvent.OnCancelDownload) },
            onInstall = { onEvent(SettingsUiEvent.OnInstallUpdate(it)) },
            onRequestPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        val intent = Intent(
                            android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:${context.packageName}"),
                        ).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                    }
                }
            },
            onOpenWebPage = { openWebPage(context, it) },
        )
    }

    KlickAlertDialog(
        visible = uiState.showClearCacheDialog,
        onDismissRequest = { onEvent(SettingsUiEvent.OnShowClearCacheDialog(false)) },
        title = stringResource(R.string.settings_storage_cache),
        confirmText = stringResource(R.string.settings_storage_clear_action),
        dismissText = stringResource(R.string.dialog_cancel),
        onConfirm = { onEvent(SettingsUiEvent.OnClearCache) },
    ) {
        KlickText(
            text = stringResource(R.string.settings_storage_clear_confirm),
            style = KlickTextStyle.BodyMedium,
        )
    }

    if (uiState.showLocalBackupDialog) {
        LocalBackupDialog(
            includeSensitive = uiState.localBackupIncludeSensitive,
            busy = uiState.isLocalBackupBusy,
            onIncludeSensitiveChange = { onEvent(SettingsUiEvent.OnLocalBackupSensitiveChange(it)) },
            onExport = { onEvent(SettingsUiEvent.OnExportLocalBackup(it)) },
            onImport = { onEvent(SettingsUiEvent.OnImportLocalBackup(it)) },
            onDismiss = { onEvent(SettingsUiEvent.OnShowLocalBackupDialog(false)) },
        )
    }

    if (uiState.pendingImportBackup != null) {
        LocalImportConfirmDialog(
            onConfirm = { onEvent(SettingsUiEvent.OnConfirmLocalImport) },
            onDismiss = { onEvent(SettingsUiEvent.OnCancelLocalImport) },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        KlickTopBar(
            title = stringResource(R.string.settings_title),
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
        )

        AdaptiveContentWidth(
            maxWidth = 840.dp,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = spacing.pageMargin,
                        end = spacing.pageMargin,
                        top = 8.dp,
                        bottom = 24.dp + contentPadding.calculateBottomPadding(),
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KlickSectionHeader(title = stringResource(R.string.settings_category_appearance))

                ThemeModeSelector(
                    value = uiState.themeMode,
                    onSelect = { onEvent(SettingsUiEvent.OnThemeModeSelected(it)) },
                )

                AppThemePicker(
                    value = uiState.appTheme,
                    amoled = uiState.amoled,
                    darkTheme = uiState.themeMode.isDarkTheme,
                    onSelect = { onEvent(SettingsUiEvent.OnAppThemeSelected(it)) },
                )

                val amoledEnabled = uiState.themeMode != ThemeMode.LIGHT
                KlickSettingRow(
                    title = stringResource(R.string.settings_amoled),
                    subtitle = stringResource(R.string.settings_amoled_desc),
                    icon = Icons.Rounded.DarkMode,
                    accent = KlickAccent.Purple,
                    enabled = amoledEnabled,
                    onClick = { onEvent(SettingsUiEvent.OnAmoledToggled(!uiState.amoled)) },
                    trailing = {
                        KlickSwitch(
                            checked = uiState.amoled,
                            onCheckedChange = { onEvent(SettingsUiEvent.OnAmoledToggled(it)) },
                            enabled = amoledEnabled,
                            checkedAccent = KlickAccent.Purple,
                        )
                    },
                )

                KlickDivider(
                    thickness = 1.dp,
                    color = colors.outline.copy(alpha = 0.16f),
                    modifier = Modifier.padding(vertical = 4.dp),
                )

                KlickSectionHeader(title = stringResource(R.string.settings_category_language))

                KlickSettingRow(
                    title = stringResource(R.string.settings_language),
                    subtitle = stringResource(uiState.language.titleRes),
                    icon = Icons.Rounded.Language,
                    accent = KlickAccent.Blue,
                    onClick = { onEvent(SettingsUiEvent.OnShowLanguageDialog(true)) },
                    trailing = { RowChevron() },
                )

                KlickDivider(
                    thickness = 1.dp,
                    color = colors.outline.copy(alpha = 0.16f),
                    modifier = Modifier.padding(vertical = 4.dp),
                )

                KlickSectionHeader(title = stringResource(R.string.settings_category_tools))

                KlickSettingRow(
                    title = stringResource(R.string.settings_tool_visibility),
                    subtitle = stringResource(
                        R.string.settings_tool_visibility_desc,
                        uiState.allTools.count { it.id in uiState.hiddenToolIds },
                    ),
                    icon = Icons.Rounded.VisibilityOff,
                    accent = KlickAccent.Yellow,
                    onClick = { onEvent(SettingsUiEvent.OnShowToolVisibilityDialog(true)) },
                    trailing = { RowChevron() },
                )

                KlickDivider(
                    thickness = 1.dp,
                    color = colors.outline.copy(alpha = 0.16f),
                    modifier = Modifier.padding(vertical = 4.dp),
                )

                KlickSectionHeader(title = stringResource(R.string.settings_category_data))

                KlickSettingRow(
                    title = stringResource(R.string.settings_webdav_sync),
                    subtitle = stringResource(R.string.settings_webdav_sync_desc),
                    icon = Icons.Rounded.CloudSync,
                    accent = KlickAccent.Mint,
                    onClick = { onEvent(SettingsUiEvent.OnShowWebDavDialog(true)) },
                    trailing = { RowChevron() },
                )

                KlickSettingRow(
                    title = stringResource(R.string.settings_local_backup),
                    subtitle = stringResource(R.string.settings_local_backup_desc),
                    icon = Icons.Rounded.Backup,
                    accent = KlickAccent.Blue,
                    onClick = { onEvent(SettingsUiEvent.OnShowLocalBackupDialog(true)) },
                    trailing = { RowChevron() },
                )

                KlickDivider(
                    thickness = 1.dp,
                    color = colors.outline.copy(alpha = 0.16f),
                    modifier = Modifier.padding(vertical = 4.dp),
                )

                KlickSectionHeader(title = stringResource(R.string.settings_category_storage))

                KlickSettingRow(
                    title = stringResource(R.string.settings_storage_cache),
                    subtitle = if (uiState.cacheSizeBytes > 0) {
                        stringResource(R.string.settings_storage_cache_usage, formatBytes(uiState.cacheSizeBytes))
                    } else {
                        stringResource(R.string.settings_storage_cache_empty)
                    },
                    icon = Icons.Rounded.DeleteSweep,
                    accent = KlickAccent.Coral,
                    onClick = { onEvent(SettingsUiEvent.OnShowClearCacheDialog(true)) },
                    trailing = {
                        if (uiState.isClearingCache) {
                            KlickLoadingIndicator(size = 20.dp, strokeWidth = 2.5.dp, accent = KlickAccent.Coral)
                        } else {
                            RowChevron()
                        }
                    },
                )

                KlickSettingRow(
                    title = stringResource(R.string.settings_storage_data),
                    subtitle = stringResource(R.string.settings_storage_data_usage, formatBytes(uiState.dataSizeBytes)),
                    icon = Icons.Rounded.Storage,
                    accent = KlickAccent.ElectricPurple,
                )

                KlickDivider(
                    thickness = 1.dp,
                    color = colors.outline.copy(alpha = 0.16f),
                    modifier = Modifier.padding(vertical = 4.dp),
                )

                KlickSectionHeader(title = stringResource(R.string.settings_category_about))

                KlickSettingRow(
                    title = stringResource(R.string.settings_check_update),
                    subtitle = stringResource(R.string.settings_check_update_desc),
                    icon = Icons.Rounded.SystemUpdate,
                    accent = KlickAccent.Mint,
                    onClick = { onEvent(SettingsUiEvent.OnCheckForUpdate) },
                    trailing = {
                        if (uiState.isCheckingUpdate) {
                            KlickLoadingIndicator(size = 20.dp, strokeWidth = 2.5.dp, accent = KlickAccent.Mint)
                        } else {
                            RowChevron()
                        }
                    },
                )

                val projectUrl = stringResource(R.string.settings_project_url)
                KoishiAboutRow(
                    versionText = "${stringResource(R.string.settings_version)} ${BuildConfig.VERSION_NAME}",
                    descText = stringResource(R.string.settings_about_desc),
                    onClick = { openWebPage(context, projectUrl) },
                )

                val developerUrl = stringResource(R.string.settings_developer_url)
                KlickSettingRow(
                    title = stringResource(R.string.settings_developer),
                    subtitle = "NanamiKyoka",
                    icon = Icons.Rounded.Person,
                    accent = KlickAccent.Purple,
                    onClick = { openWebPage(context, developerUrl) },
                    trailing = { RowChevron() },
                )
            }
        }
    }
}

@Composable
private fun RowChevron() {
    KlickIcon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = KlickTheme.colors.onSurfaceMuted,
        modifier = Modifier.size(20.dp),
    )
}

@Composable
private fun KoishiAboutRow(
    versionText: String,
    descText: String,
    onClick: () -> Unit,
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        contentColor = colors.onSurface,
        borderColor = colors.outline,
        onClick = onClick,
        role = Role.Button,
        contentPadding = PaddingValues(horizontal = spacing.gutterLg, vertical = spacing.gutterMd),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KlickIconBadge(
                icon = Icons.Rounded.Info,
                accent = KlickAccent.Yellow,
                size = 36.dp,
                iconSize = 20.dp,
            )
            Spacer(modifier = Modifier.width(spacing.gutterMd))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                KlickText(
                    text = "Koishi",
                    style = KlickTextStyle.TitleMedium,
                )
                KlickText(
                    text = "$versionText\n$descText",
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                )
            }
            Spacer(modifier = Modifier.width(spacing.gutterMd))
            RowChevron()
        }
    }
}

@Composable
private fun LanguageSelectionDialog(
    currentLanguage: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KlickTheme.colors

    KlickModalDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_language),
        actions = null,
        footer = {
            KlickButton(
                text = stringResource(R.string.dialog_cancel),
                variant = KlickButtonVariant.Ghost,
                onClick = onDismiss,
            )
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AppLanguage.entries.forEachIndexed { index, lang ->
                if (index > 0) {
                    KlickDivider(
                        thickness = 1.dp,
                        color = colors.outline.copy(alpha = 0.2f),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(lang) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KlickRadioButton(
                        selected = lang == currentLanguage,
                        onClick = { onSelect(lang) },
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    KlickText(
                        text = stringResource(lang.titleRes),
                        style = KlickTextStyle.BodyMedium,
                    )
                }
            }
        }
    }
}

private fun resolveSettingsToastTone(@StringRes messageRes: Int): KlickToastTone = when (messageRes) {
    R.string.settings_storage_cleared,
    R.string.settings_local_backup_exported,
    R.string.settings_local_backup_imported -> KlickToastTone.Success
    R.string.settings_local_backup_export_failed,
    R.string.settings_local_backup_import_failed,
    R.string.settings_update_failed -> KlickToastTone.Error
    else -> KlickToastTone.Default
}

private fun openWebPage(context: Context, url: String) {
    try {
        CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
        }
    }
}

private fun formatBytes(bytes: Long): String {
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
