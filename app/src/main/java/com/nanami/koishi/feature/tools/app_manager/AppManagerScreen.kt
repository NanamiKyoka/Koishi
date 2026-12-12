package com.nanami.koishi.feature.tools.app_manager

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Refresh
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
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickSkeletonCard
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.app_manager.components.AppDetailSheet
import com.nanami.koishi.feature.tools.app_manager.components.AppFilterBar
import com.nanami.koishi.feature.tools.app_manager.components.AppListItemCard
import com.nanami.koishi.feature.tools.app_manager.engine.InstalledAppInfo
import kotlinx.coroutines.launch

@Composable
fun AppManagerRoute(
    viewModel: AppManagerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    var pendingExportApp by remember { mutableStateOf<InstalledAppInfo?>(null) }

    val uninstallLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onEvent(AppManagerUiEvent.OnRefresh)
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val app = pendingExportApp
        pendingExportApp = null
        if (granted && app != null) {
            viewModel.onEvent(AppManagerUiEvent.OnExportApk(app))
        } else if (!granted) {
            coroutineScope.launch {
                toastHost?.showToast(
                    message = context.getString(R.string.app_manager_storage_permission_denied),
                    tone = KlickToastTone.Warning
                )
            }
        }
    }

    LaunchedEffect(viewModel, context, toastHost) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AppManagerEffect.ShowToast -> {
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

                is AppManagerEffect.ShareFile -> {
                    runCatching {
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            effect.file
                        )
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = effect.mimeType
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, effect.fileName)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(
                                intent,
                                context.getString(R.string.app_manager_share_chooser_title)
                            )
                        )
                    }.onFailure {
                        toastHost?.showToast(
                            message = context.getString(R.string.app_manager_share_failed),
                            tone = KlickToastTone.Error
                        )
                    }
                }
            }
        }
    }

    val showToast: (String, KlickToastTone) -> Unit = { message, tone ->
        coroutineScope.launch {
            toastHost?.showToast(message = message, tone = tone)
        }
    }

    val copyToClipboard: (String) -> Unit = { value ->
        if (value.isNotBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Koishi App Manager", value))
            showToast(context.getString(R.string.app_manager_copied), KlickToastTone.Success)
        }
    }

    val launchApp: (InstalledAppInfo) -> Unit = { app ->
        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }.onFailure {
                showToast(context.getString(R.string.app_manager_launch_failed), KlickToastTone.Error)
            }
        } else {
            showToast(context.getString(R.string.app_manager_launch_failed), KlickToastTone.Warning)
        }
    }

    val openSystemInfo: (InstalledAppInfo) -> Unit = { app ->
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", app.packageName, null)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            showToast(context.getString(R.string.app_manager_open_settings_failed), KlickToastTone.Error)
        }
    }

    val uninstallApp: (InstalledAppInfo) -> Unit = { app ->
        @Suppress("DEPRECATION")
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", app.packageName, null)
        }
        runCatching { uninstallLauncher.launch(intent) }.onFailure {
            showToast(context.getString(R.string.app_manager_uninstall_failed), KlickToastTone.Error)
        }
    }

    val exportApk: (InstalledAppInfo) -> Unit = { app ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            viewModel.onEvent(AppManagerUiEvent.OnExportApk(app))
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.onEvent(AppManagerUiEvent.OnExportApk(app))
            } else {
                pendingExportApp = app
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    AppManagerScreen(
        state = uiState,
        loadIcon = viewModel::loadAppIcon,
        onEvent = viewModel::onEvent,
        onLaunchApp = launchApp,
        onOpenSystemInfo = openSystemInfo,
        onUninstallApp = uninstallApp,
        onExportApk = exportApk,
        onCopyText = copyToClipboard,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun AppManagerScreen(
    state: AppManagerUiState,
    loadIcon: suspend (String) -> androidx.compose.ui.graphics.ImageBitmap?,
    onEvent: (AppManagerUiEvent) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenSystemInfo: (InstalledAppInfo) -> Unit,
    onUninstallApp: (InstalledAppInfo) -> Unit,
    onExportApk: (InstalledAppInfo) -> Unit,
    onCopyText: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_app_manager_name),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.app_manager_refresh),
                        onClick = { onEvent(AppManagerUiEvent.OnRefresh) }
                    )
                }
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
                modifier = Modifier.fillMaxSize()
            ) {
                AppFilterBar(
                    query = state.query,
                    filterType = state.filterType,
                    sortOrder = state.sortOrder,
                    resultCount = state.filteredApps.size,
                    onQueryChange = { onEvent(AppManagerUiEvent.OnQueryChange(it)) },
                    onFilterChange = { onEvent(AppManagerUiEvent.OnFilterChange(it)) },
                    onSortChange = { onEvent(AppManagerUiEvent.OnSortChange(it)) },
                    modifier = Modifier.padding(
                        start = spacing.pageMargin,
                        end = spacing.pageMargin + shadowOffset,
                        top = spacing.gutterMd,
                        bottom = spacing.gutterSm
                    )
                )

                when {
                    state.isLoading -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = spacing.pageMargin,
                                end = spacing.pageMargin + shadowOffset,
                                top = spacing.gutterSm,
                                bottom = spacing.gutterXl + shadowOffset + navBarsBottom
                            ),
                            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                        ) {
                            items(6) {
                                KlickSkeletonCard(lines = 2)
                            }
                        }
                    }

                    state.filteredApps.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.pageMargin,
                                    end = spacing.pageMargin + shadowOffset,
                                    top = spacing.gutterLg
                                )
                        ) {
                            KlickEmptyState(
                                title = stringResource(R.string.app_manager_empty_title),
                                subtitle = stringResource(R.string.app_manager_empty_desc),
                                icon = Icons.Rounded.Apps,
                                accent = KlickAccent.Purple
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = spacing.pageMargin,
                                end = spacing.pageMargin + shadowOffset,
                                top = spacing.gutterSm,
                                bottom = spacing.gutterXl + shadowOffset + navBarsBottom
                            ),
                            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                        ) {
                            items(
                                items = state.filteredApps,
                                key = { it.packageName }
                            ) { app ->
                                AppListItemCard(
                                    app = app,
                                    loadIcon = loadIcon,
                                    onClick = { onEvent(AppManagerUiEvent.OnSelectApp(app)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    AppDetailSheet(
        app = state.selectedApp,
        detail = state.selectedDetail,
        isLoadingDetail = state.isLoadingDetail,
        isExporting = state.isExporting,
        exportProgress = state.exportProgress,
        exportingLabelRes = state.exportingLabelRes,
        onDismiss = { onEvent(AppManagerUiEvent.OnDismissDetail) },
        onLaunchApp = onLaunchApp,
        onOpenSystemInfo = onOpenSystemInfo,
        onUninstallApp = onUninstallApp,
        onExportApk = onExportApk,
        onShareApk = { app -> onEvent(AppManagerUiEvent.OnShareApk(app)) },
        onCopyText = onCopyText
    )
}
