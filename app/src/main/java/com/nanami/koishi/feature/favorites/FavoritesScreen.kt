package com.nanami.koishi.feature.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.KlickAlertDialog
import com.nanami.klickui.components.KlickEmptyState
import com.nanami.klickui.components.KlickText
import com.nanami.klickui.components.KlickTextStyle
import com.nanami.klickui.components.KlickTopBar
import com.nanami.klickui.components.composite.KlickExpandableCard
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.adaptive.LocalWindowLayoutMode
import com.nanami.koishi.core.designsystem.adaptive.WindowLayoutMode
import com.nanami.koishi.core.model.ToolItem
import com.nanami.koishi.feature.home.components.ToolCard

@Composable
fun FavoritesScreen(
    favoriteTools: List<ToolItem>,
    recentTools: List<ToolItem>,
    isRecentExpanded: Boolean,
    isFavoritesExpanded: Boolean,
    onToolClick: (ToolItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleRecentExpanded: () -> Unit,
    onToggleFavoritesExpanded: () -> Unit,
    onNavigateToToolbox: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val spacing = KlickTheme.spacing
    var pendingRemoveTool by remember { mutableStateOf<ToolItem?>(null) }
    var lastPendingRemoveTool by remember { mutableStateOf<ToolItem?>(null) }

    val handleFavoriteRequest: (ToolItem) -> Unit = { tool ->
        if (tool.isFavorite) {
            lastPendingRemoveTool = tool
            pendingRemoveTool = tool
        } else {
            onToggleFavorite(tool.id)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KlickTheme.colors.canvas),
    ) {
        KlickTopBar(
            title = stringResource(R.string.favorites_title),
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
        )

        if (favoriteTools.isEmpty() && recentTools.isEmpty()) {
            AdaptiveContentWidth(
                maxWidth = 640.dp,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = spacing.pageMargin,
                            end = spacing.pageMargin,
                            bottom = contentPadding.calculateBottomPadding(),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    KlickEmptyState(
                        title = stringResource(R.string.favorites_add_guide),
                        icon = Icons.Rounded.FavoriteBorder,
                        accent = KlickAccent.Coral,
                        actionText = stringResource(R.string.go_to_toolbox),
                        onAction = onNavigateToToolbox,
                    )
                }
            }
        } else {
            AdaptiveContentWidth(
                maxWidth = 960.dp,
                modifier = Modifier.weight(1f),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = spacing.pageMargin,
                        end = spacing.pageMargin,
                        top = 8.dp,
                        bottom = 24.dp + contentPadding.calculateBottomPadding(),
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (recentTools.isNotEmpty()) {
                        item(key = "recent_tools") {
                            ToolCollectionCard(
                                title = stringResource(R.string.favorites_recent_title),
                                tools = recentTools,
                                badgeAccent = KlickAccent.Blue,
                                isExpanded = isRecentExpanded,
                                onToolClick = onToolClick,
                                onRequestToggleFavorite = handleFavoriteRequest,
                                onToggleExpand = onToggleRecentExpanded,
                            )
                        }
                    }
                    if (favoriteTools.isNotEmpty()) {
                        item(key = "favorite_tools") {
                            ToolCollectionCard(
                                title = stringResource(R.string.favorites_title),
                                tools = favoriteTools,
                                badgeAccent = KlickAccent.Coral,
                                isExpanded = isFavoritesExpanded,
                                onToolClick = onToolClick,
                                onRequestToggleFavorite = handleFavoriteRequest,
                                onToggleExpand = onToggleFavoritesExpanded,
                            )
                        }
                    }
                }
            }
        }
    }

    val dialogTool = pendingRemoveTool ?: lastPendingRemoveTool
    if (dialogTool != null) {
        KlickAlertDialog(
            visible = pendingRemoveTool != null,
            onDismissRequest = { pendingRemoveTool = null },
            title = stringResource(R.string.remove_favorite),
            confirmText = stringResource(R.string.dialog_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            onConfirm = {
                pendingRemoveTool?.let { onToggleFavorite(it.id) }
                pendingRemoveTool = null
            },
        ) {
            KlickText(
                text = stringResource(dialogTool.nameRes),
                style = KlickTextStyle.BodyMedium,
                color = KlickTheme.colors.onSurface,
            )
        }
    }
}

@Composable
private fun ToolCollectionCard(
    title: String,
    tools: List<ToolItem>,
    badgeAccent: KlickAccent,
    isExpanded: Boolean,
    onToolClick: (ToolItem) -> Unit,
    onRequestToggleFavorite: (ToolItem) -> Unit,
    onToggleExpand: () -> Unit,
) {
    val columns = when (LocalWindowLayoutMode.current) {
        WindowLayoutMode.COMPACT -> 2
        WindowLayoutMode.MEDIUM -> 3
        WindowLayoutMode.EXPANDED -> 4
    }
    val shadowPad = KlickTheme.elevation.shadowOffset

    KlickExpandableCard(
        title = title,
        expanded = isExpanded,
        onExpandedChange = { onToggleExpand() },
        count = tools.size,
        badgeAccent = badgeAccent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = shadowPad, bottom = shadowPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            tools.chunked(columns).forEach { rowTools ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowTools.forEach { tool ->
                        ToolCard(
                            tool = tool,
                            onClick = { onToolClick(tool) },
                            onToggleFavorite = { onRequestToggleFavorite(tool) },
                            onLongClick = { onRequestToggleFavorite(tool) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowTools.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
