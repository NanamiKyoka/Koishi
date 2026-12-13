package com.nanami.koishi.feature.tools.mini_apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.TravelExplore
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickFloatingActionButton
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickSkeletonCard
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.mini_apps.components.AddMiniAppDialog
import com.nanami.koishi.feature.tools.mini_apps.components.ClearBrowsingDataDialog
import com.nanami.koishi.feature.tools.mini_apps.components.MiniAppReorderableList
import com.nanami.koishi.feature.tools.mini_apps.engine.MiniAppEntry
import com.nanami.koishi.feature.tools.mini_apps.engine.WebViewDataCleaner
import kotlinx.coroutines.launch

@Composable
fun MiniAppsRoute(
    viewModel: MiniAppsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    var activeEntry by remember { mutableStateOf<MiniAppEntry?>(null) }
    var showCleanDialog by remember { mutableStateOf(false) }

    val userMessage = uiState.userMessageRes?.let { messageRes ->
        stringResource(messageRes, *uiState.userMessageArgs.toTypedArray())
    }

    LaunchedEffect(uiState.userMessageRes, userMessage) {
        if (userMessage != null) {
            viewModel.onEvent(MiniAppsUiEvent.OnDismissMessage)
            scope.launch {
                toastHost?.showToast(message = userMessage)
            }
        }
    }

    val openedEntry = activeEntry
    if (openedEntry == null) {
        MiniAppsScreen(
            state = uiState,
            onEvent = viewModel::onEvent,
            onBack = onBack,
            onOpenEntry = { activeEntry = it },
            onCleanRequest = { showCleanDialog = true },
            modifier = modifier
        )
    } else {
        val entry = uiState.entries.firstOrNull { it.id == openedEntry.id } ?: openedEntry
        MiniWebScreen(
            entry = entry,
            onExit = { activeEntry = null },
            onToggleDesktopMode = { viewModel.setDesktopMode(entry.id, !entry.desktopMode) },
            onPageTitleResolved = { title -> viewModel.resolvePageTitle(entry.id, title, entry.url) },
            modifier = modifier
        )
    }

    AddMiniAppDialog(
        visible = uiState.isAddDialogVisible,
        onDismiss = { viewModel.onEvent(MiniAppsUiEvent.OnShowAddDialog(false)) },
        onConfirm = { url, title -> viewModel.onEvent(MiniAppsUiEvent.OnAddEntry(url, title)) }
    )

    ClearBrowsingDataDialog(
        visible = showCleanDialog,
        onDismiss = { showCleanDialog = false },
        onConfirm = {
            showCleanDialog = false
            scope.launch {
                val cleared = try {
                    WebViewDataCleaner.clearAll(context)
                    true
                } catch (_: Exception) {
                    false
                }
                toastHost?.showToast(
                    message = context.getString(
                        if (cleared) R.string.mini_apps_clean_done else R.string.mini_apps_clean_failed
                    ),
                    tone = if (cleared) KlickToastTone.Success else KlickToastTone.Error
                )
            }
        }
    )
}

@Composable
fun MiniAppsScreen(
    state: MiniAppsUiState,
    onEvent: (MiniAppsUiEvent) -> Unit,
    onBack: () -> Unit,
    onOpenEntry: (MiniAppEntry) -> Unit,
    onCleanRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.mini_apps_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    if (state.hasEntries) {
                        KlickStatusBadge(
                            text = stringResource(R.string.mini_apps_count, state.entries.size),
                            accent = KlickAccent.Yellow
                        )
                    }
                    KlickIconButton(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.mini_apps_clean),
                        onClick = onCleanRequest
                    )
                }
            )
        },
        floatingActionButton = if (state.hasEntries) {
            {
                KlickFloatingActionButton(
                    text = stringResource(R.string.mini_apps_add),
                    icon = Icons.Rounded.Add,
                    accent = KlickAccent.Yellow,
                    onClick = { onEvent(MiniAppsUiEvent.OnShowAddDialog(true)) }
                )
            }
        } else {
            null
        }
    ) { innerPadding ->
        AdaptiveContentWidth(
            maxWidth = 1200.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.isLoading -> MiniAppsLoadingSkeleton()

                    state.isEmpty -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(spacing.pageMargin),
                        contentAlignment = Alignment.Center
                    ) {
                        KlickEmptyState(
                            title = stringResource(R.string.mini_apps_empty_title),
                            subtitle = stringResource(R.string.mini_apps_empty_desc),
                            icon = Icons.Rounded.TravelExplore,
                            accent = KlickAccent.Yellow,
                            actionText = stringResource(R.string.mini_apps_add),
                            onAction = { onEvent(MiniAppsUiEvent.OnShowAddDialog(true)) }
                        )
                    }

                    else -> Column(modifier = Modifier.fillMaxSize()) {
                        if (state.entries.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.pageMargin,
                                        end = spacing.pageMargin,
                                        top = spacing.gutterSm
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KlickIcon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = null,
                                    tint = colors.onSurfaceMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                KlickText(
                                    text = stringResource(R.string.mini_apps_reorder_hint),
                                    style = KlickTextStyle.LabelSmall,
                                    muted = true
                                )
                            }
                        }

                        MiniAppReorderableList(
                            entries = state.entries,
                            onOpenEntry = onOpenEntry,
                            onRemoveEntry = { onEvent(MiniAppsUiEvent.OnRemoveEntry(it.id)) },
                            onMoveEntry = { fromIndex, toIndex ->
                                onEvent(MiniAppsUiEvent.OnMoveEntry(fromIndex, toIndex))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAppsLoadingSkeleton() {
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = false,
        contentPadding = PaddingValues(
            start = spacing.pageMargin,
            end = spacing.pageMargin.coerceAtLeast(shadowOffset),
            top = spacing.gutterMd,
            bottom = 96.dp.coerceAtLeast(shadowOffset)
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(5) {
            KlickSkeletonCard(
                showMedia = false,
                lines = 0
            )
        }
    }
}
