package com.nanami.koishi.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.VisibilityOff
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.foundation.KlickSectionHeader
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickMotion
import com.nanami.klickui.theme.KlickTheme
import kotlin.math.roundToInt
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.adaptive.LocalBottomBarVisibilityController
import com.nanami.koishi.core.designsystem.adaptive.LocalWindowLayoutMode
import com.nanami.koishi.core.designsystem.adaptive.WindowLayoutMode
import com.nanami.koishi.core.model.ToolCategory
import com.nanami.koishi.core.model.ToolItem
import com.nanami.koishi.feature.favorites.FavoritesScreen
import com.nanami.koishi.feature.home.components.CategoryChips
import com.nanami.koishi.feature.home.components.CategorySectionCard
import com.nanami.koishi.feature.home.components.SearchInputField
import com.nanami.koishi.feature.home.components.SearchResultItem
import com.nanami.koishi.feature.home.components.ToolChip
import com.nanami.koishi.feature.home.poetry.PoetryDetailDialog
import com.nanami.koishi.feature.home.poetry.PoetryHeadline
import com.nanami.koishi.feature.home.poetry.PoetryUiEvent
import com.nanami.koishi.feature.home.poetry.PoetryUiState
import com.nanami.koishi.feature.home.poetry.PoetryViewModel
import com.nanami.koishi.feature.settings.SettingsScreen
import com.nanami.koishi.feature.settings.SettingsViewModel

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    poetryViewModel: PoetryViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigateToTool: (ToolItem) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val poetryState by poetryViewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        poetryState = poetryState,
        onPoetryEvent = poetryViewModel::onEvent,
        onToolClick = onNavigateToTool,
        settingsContent = {
            SettingsScreen(
                uiState = settingsState,
                onEvent = settingsViewModel::onEvent,
                contentPadding = contentPadding,
            )
        },
        modifier = modifier,
        contentPadding = contentPadding,
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    poetryState: PoetryUiState,
    onPoetryEvent: (PoetryUiEvent) -> Unit,
    onToolClick: (ToolItem) -> Unit,
    settingsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KlickTheme.colors.canvas),
    ) {
        AnimatedContent(
            targetState = uiState.currentTab,
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            transitionSpec = {
                val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                (slideInHorizontally(
                    animationSpec = KlickMotion.tabSwitchSpec(),
                    initialOffsetX = { fullWidth -> direction * (fullWidth * 0.06f).roundToInt() },
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 140, easing = KlickMotion.StandardEasing),
                )) togetherWith (slideOutHorizontally(
                    animationSpec = KlickMotion.tabSwitchSpec(),
                    targetOffsetX = { fullWidth -> -direction * (fullWidth * 0.06f).roundToInt() },
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 110, easing = KlickMotion.StandardEasing),
                ))
            },
            label = "homeMainTabSwitch",
        ) { tab ->
            when (tab) {
                MainTab.FAVORITES -> {
                    FavoritesScreen(
                        favoriteTools = uiState.favoriteTools,
                        onToolClick = onToolClick,
                        onToggleFavorite = { onEvent(HomeUiEvent.OnToggleFavorite(it)) },
                        onNavigateToToolbox = { onEvent(HomeUiEvent.OnSelectTab(MainTab.TOOLBOX)) },
                        contentPadding = contentPadding,
                    )
                }
                MainTab.TOOLBOX -> {
                    ToolboxTabContent(
                        uiState = uiState,
                        onEvent = onEvent,
                        poetryState = poetryState,
                        onPoetryEvent = onPoetryEvent,
                        onToolClick = onToolClick,
                        contentPadding = contentPadding,
                    )
                }
                MainTab.SETTINGS -> {
                    settingsContent()
                }
            }
        }
    }

    val sentence = poetryState.sentence
    if (sentence != null) {
        PoetryDetailDialog(
            sentence = sentence,
            isRefreshing = poetryState.isRefreshing,
            onRefresh = { onPoetryEvent(PoetryUiEvent.OnRefresh) },
            onDismiss = { onPoetryEvent(PoetryUiEvent.OnDismissDetail) },
            visible = poetryState.detailVisible,
        )
    }
}

@Composable
private fun ToolboxTabContent(
    uiState: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    poetryState: PoetryUiState,
    onPoetryEvent: (PoetryUiEvent) -> Unit,
    onToolClick: (ToolItem) -> Unit,
    contentPadding: PaddingValues,
) {
    val density = LocalDensity.current
    val verticalShiftPx = with(density) { 12.dp.roundToPx() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(uiState.isSearchActive) {
        if (!uiState.isSearchActive) {
            runCatching { focusManager.clearFocus() }
            keyboardController?.hide()
        }
    }

    AnimatedContent(
        targetState = uiState.isSearchActive,
        transitionSpec = {
            if (targetState) {
                (slideInVertically(
                    animationSpec = KlickMotion.tabSwitchSpec(),
                    initialOffsetY = { verticalShiftPx },
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 160, easing = KlickMotion.StandardEasing),
                )) togetherWith (slideOutVertically(
                    animationSpec = KlickMotion.tabSwitchSpec(),
                    targetOffsetY = { -verticalShiftPx },
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 120, easing = KlickMotion.StandardEasing),
                ))
            } else {
                (slideInVertically(
                    animationSpec = KlickMotion.tabSwitchSpec(),
                    initialOffsetY = { -verticalShiftPx },
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 160, easing = KlickMotion.StandardEasing),
                )) togetherWith (slideOutVertically(
                    animationSpec = KlickMotion.tabSwitchSpec(),
                    targetOffsetY = { verticalShiftPx },
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 120, easing = KlickMotion.StandardEasing),
                ))
            }
        },
        label = "toolboxSearchSwitch",
    ) { isSearchActive ->
        if (isSearchActive) {
            ToolSearchContent(
                uiState = uiState,
                onEvent = onEvent,
                onToolClick = onToolClick,
                contentPadding = contentPadding,
            )
        } else {
            ToolboxOverview(
                uiState = uiState,
                onEvent = onEvent,
                poetryState = poetryState,
                onPoetryEvent = onPoetryEvent,
                onToolClick = onToolClick,
                contentPadding = contentPadding,
            )
        }
    }
}

@Composable
private fun ToolSearchContent(
    uiState: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    onToolClick: (ToolItem) -> Unit,
    contentPadding: PaddingValues,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val bottomBarVisibilityController = LocalBottomBarVisibilityController.current
    val scrollModifier = Modifier.nestedScroll(bottomBarVisibilityController.nestedScrollConnection)
    val spacing = KlickTheme.spacing
    val bottomClearance = 24.dp + contentPadding.calculateBottomPadding()

    BackHandler(enabled = uiState.currentTab == MainTab.TOOLBOX && uiState.isSearchActive) {
        runCatching { focusManager.clearFocus() }
        keyboardController?.hide()
        onEvent(HomeUiEvent.OnSearchActiveChange(false))
    }

    LaunchedEffect(uiState.isSearchActive, uiState.currentTab) {
        if (uiState.isSearchActive && uiState.currentTab == MainTab.TOOLBOX) {
            withFrameNanos { }
            if (uiState.isSearchActive && uiState.currentTab == MainTab.TOOLBOX) {
                runCatching { focusRequester.requestFocus() }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KlickTheme.colors.canvas),
    ) {
        SearchInputField(
            value = uiState.searchQuery,
            onValueChange = { onEvent(HomeUiEvent.OnSearchQueryChange(it)) },
            focusRequester = focusRequester,
            onBack = {
                runCatching { focusManager.clearFocus() }
                keyboardController?.hide()
                onEvent(HomeUiEvent.OnSearchActiveChange(false))
            },
            onClear = {
                onEvent(HomeUiEvent.OnClearSearch)
            },
            onSearch = {
                onEvent(HomeUiEvent.OnSubmitSearch(uiState.searchQuery))
                keyboardController?.hide()
            },
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
        )

        if (uiState.searchQuery.isBlank()) {
            AdaptiveContentWidth(
                maxWidth = 840.dp,
                modifier = Modifier.weight(1f),
            ) {
                SearchSuggestions(
                    history = uiState.searchHistory,
                    onHistoryItemClick = { keyword ->
                        onEvent(HomeUiEvent.OnSearchHistoryClick(keyword))
                    },
                    onDeleteItem = { onEvent(HomeUiEvent.OnDeleteSearchHistoryItem(it)) },
                    onClearHistory = { onEvent(HomeUiEvent.OnClearHistory) },
                    bottomClearance = bottomClearance,
                    modifier = scrollModifier,
                )
            }
        } else {
            val results = uiState.filteredTools
            if (results.isEmpty()) {
                AdaptiveContentWidth(
                    maxWidth = 640.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    EmptySearchResult(
                        query = uiState.searchQuery,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = contentPadding.calculateBottomPadding()),
                    )
                }
            } else {
                AdaptiveContentWidth(
                    maxWidth = 960.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    SearchResultList(
                        query = uiState.searchQuery,
                        tools = results,
                        onToolClick = { tool ->
                            runCatching { focusManager.clearFocus() }
                            keyboardController?.hide()
                            onEvent(HomeUiEvent.OnSearchActiveChange(false))
                            onToolClick(tool)
                        },
                        onToggleFavorite = { onEvent(HomeUiEvent.OnToggleFavorite(it)) },
                        bottomClearance = bottomClearance,
                        modifier = scrollModifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultList(
    query: String,
    tools: List<ToolItem>,
    onToolClick: (ToolItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    bottomClearance: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val spacing = KlickTheme.spacing

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = spacing.pageMargin,
            end = spacing.pageMargin,
            top = spacing.gutterSm,
            bottom = bottomClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "search_result_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KlickSectionHeader(
                    title = stringResource(R.string.search_results_title),
                    trailingContent = {
                        KlickStatusBadge(
                            text = stringResource(R.string.tools_count_summary, tools.size),
                            accent = KlickAccent.Yellow,
                        )
                    },
                )
                KlickText(
                    text = stringResource(R.string.search_result_for, query),
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        items(
            items = tools,
            key = { it.id },
        ) { tool ->
            SearchResultItem(
                tool = tool,
                onClick = { onToolClick(tool) },
                onToggleFavorite = { onToggleFavorite(tool.id) },
            )
        }
    }
}

@Composable
private fun SearchSuggestions(
    history: List<String>,
    onHistoryItemClick: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    bottomClearance: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = spacing.pageMargin,
            end = spacing.pageMargin,
            top = spacing.gutterSm,
            bottom = bottomClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (history.isEmpty()) {
            item(key = "empty_history") {
                KlickEmptyState(
                    subtitle = stringResource(R.string.no_search_history),
                    icon = Icons.AutoMirrored.Rounded.ManageSearch,
                    accent = KlickAccent.Blue,
                    bordered = false,
                    modifier = Modifier.padding(vertical = 48.dp),
                )
            }
        } else {
            item(key = "history_header") {
                KlickSectionHeader(
                    title = stringResource(R.string.search_history),
                    trailingContent = {
                        KlickButton(
                            text = stringResource(R.string.clear_history),
                            variant = KlickButtonVariant.Ghost,
                            leadingIcon = Icons.Rounded.DeleteOutline,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            onClick = onClearHistory,
                        )
                    },
                )
            }

            item(key = "history_card") {
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = colors.surface,
                    borderColor = colors.outline,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        history.forEachIndexed { index, item ->
                            if (index > 0) {
                                KlickDivider(
                                    thickness = 1.dp,
                                    color = colors.outline.copy(alpha = 0.2f),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onHistoryItemClick(item) }
                                    .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KlickIcon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = colors.onSurfaceMuted,
                                    modifier = Modifier.size(16.dp),
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                KlickText(
                                    text = item,
                                    style = KlickTextStyle.BodyMedium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )

                                KlickIconButton(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.delete_history_item),
                                    onClick = { onDeleteItem(item) },
                                    size = 32.dp,
                                    iconSize = 16.dp,
                                    backgroundColor = colors.canvas,
                                    iconTint = colors.onSurfaceMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySearchResult(
    query: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        KlickEmptyState(
            title = if (query.isNotBlank()) {
                stringResource(R.string.empty_search_title, query)
            } else {
                stringResource(R.string.empty_category_title)
            },
            subtitle = stringResource(R.string.empty_search_tip),
            icon = Icons.Rounded.SearchOff,
            accent = KlickAccent.Coral,
        )
    }
}

@Composable
private fun ToolboxCategoryItem(
    category: ToolCategory,
    uiState: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    onToolClick: (ToolItem) -> Unit,
) {
    val toolsInCategory = uiState.allTools.filter { it.category == category }
    CategorySectionCard(
        category = category,
        tools = toolsInCategory,
        isExpanded = uiState.expandedCategories.contains(category),
        onToggleExpand = { onEvent(HomeUiEvent.OnToggleCategoryExpanded(category)) },
        onToolClick = onToolClick,
        onToggleFavorite = { onEvent(HomeUiEvent.OnToggleFavorite(it)) },
    )
}

@Composable
private fun ToolboxOverview(
    uiState: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    poetryState: PoetryUiState,
    onPoetryEvent: (PoetryUiEvent) -> Unit,
    onToolClick: (ToolItem) -> Unit,
    contentPadding: PaddingValues,
) {
    val spacing = KlickTheme.spacing
    val colors = KlickTheme.colors
    val availableCategories = uiState.categories.filter { category ->
        uiState.allTools.any { it.category == category }
    }
    val categoriesToDisplay = availableCategories.filter { category ->
        uiState.selectedCategory == ToolCategory.ALL || uiState.selectedCategory == category
    }
    val showRecentTools = uiState.selectedCategory == ToolCategory.ALL && uiState.recentTools.isNotEmpty()

    val layoutMode = LocalWindowLayoutMode.current
    val bottomBarVisibilityController = LocalBottomBarVisibilityController.current
    val scrollModifier = Modifier.nestedScroll(bottomBarVisibilityController.nestedScrollConnection)
    val bottomClearance = 24.dp + contentPadding.calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KlickText(
                text = stringResource(R.string.app_name),
                style = KlickTextStyle.HeadlineLargeMobile,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (poetryState.sentence != null) {
                PoetryHeadline(
                    sentence = poetryState.sentence,
                    onClick = { onPoetryEvent(PoetryUiEvent.OnOpenDetail) },
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp, end = spacing.gutterMd),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            KlickIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.search_icon_desc),
                onClick = { onEvent(HomeUiEvent.OnSearchActiveChange(true)) },
            )
        }

        AdaptiveContentWidth(
            maxWidth = if (layoutMode == WindowLayoutMode.EXPANDED) 1200.dp else 840.dp,
            modifier = Modifier.weight(1f),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (availableCategories.isNotEmpty()) {
                    CategoryChips(
                        categories = availableCategories,
                        selectedCategory = uiState.selectedCategory,
                        onSelectCategory = { onEvent(HomeUiEvent.OnSelectCategory(it)) },
                        modifier = Modifier.padding(bottom = spacing.gutterSm),
                    )
                }

                if (availableCategories.isEmpty()) {
                    ToolboxNoVisibleTools(
                        onOpenSettings = { onEvent(HomeUiEvent.OnSelectTab(MainTab.SETTINGS)) },
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = contentPadding.calculateBottomPadding()),
                    )
                } else if (categoriesToDisplay.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(
                                start = spacing.pageMargin,
                                end = spacing.pageMargin,
                                bottom = contentPadding.calculateBottomPadding(),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        KlickEmptyState(
                            title = stringResource(R.string.empty_category_title),
                            icon = Icons.Rounded.SearchOff,
                            accent = KlickAccent.Yellow,
                        )
                    }
                } else if (layoutMode == WindowLayoutMode.EXPANDED) {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Adaptive(minSize = 360.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(scrollModifier),
                        contentPadding = PaddingValues(
                            start = spacing.pageMargin,
                            end = spacing.pageMargin,
                            top = spacing.gutterXs,
                            bottom = bottomClearance,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalItemSpacing = 14.dp,
                    ) {
                        if (showRecentTools) {
                            item(
                                key = "recent_tools",
                                span = StaggeredGridItemSpan.FullLine,
                            ) {
                                RecentToolsStrip(
                                    recentTools = uiState.recentTools,
                                    onToolClick = onToolClick,
                                    onToggleFavorite = { onEvent(HomeUiEvent.OnToggleFavorite(it)) },
                                )
                            }
                        }
                        items(
                            count = categoriesToDisplay.size,
                            key = { categoriesToDisplay[it].name },
                        ) { index ->
                            ToolboxCategoryItem(
                                category = categoriesToDisplay[index],
                                uiState = uiState,
                                onEvent = onEvent,
                                onToolClick = onToolClick,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(scrollModifier),
                        contentPadding = PaddingValues(
                            start = spacing.pageMargin,
                            end = spacing.pageMargin,
                            top = spacing.gutterXs,
                            bottom = bottomClearance,
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (showRecentTools) {
                            item(key = "recent_tools") {
                                RecentToolsStrip(
                                    recentTools = uiState.recentTools,
                                    onToolClick = onToolClick,
                                    onToggleFavorite = { onEvent(HomeUiEvent.OnToggleFavorite(it)) },
                                )
                            }
                        }
                        items(
                            items = categoriesToDisplay,
                            key = { it.name },
                        ) { category ->
                            ToolboxCategoryItem(
                                category = category,
                                uiState = uiState,
                                onEvent = onEvent,
                                onToolClick = onToolClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentToolsStrip(
    recentTools: List<ToolItem>,
    onToolClick: (ToolItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = KlickTheme.spacing
    val shadowPad = KlickTheme.elevation.shadowOffset.coerceAtLeast(4.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        KlickText(
            text = stringResource(R.string.toolbox_recent_title),
            style = KlickTextStyle.LabelSmall,
            muted = true,
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                end = shadowPad,
                top = 2.dp,
                bottom = shadowPad,
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
        ) {
            items(
                items = recentTools,
                key = { it.id },
            ) { tool ->
                ToolChip(
                    tool = tool,
                    onClick = { onToolClick(tool) },
                    onLongClick = { onToggleFavorite(tool.id) },
                )
            }
        }
    }
}

@Composable
private fun ToolboxNoVisibleTools(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        KlickEmptyState(
            title = stringResource(R.string.toolbox_no_visible_tools_title),
            subtitle = stringResource(R.string.toolbox_no_visible_tools_desc),
            icon = Icons.Rounded.VisibilityOff,
            accent = KlickAccent.Purple,
            actionText = stringResource(R.string.toolbox_open_settings),
            onAction = onOpenSettings,
        )
    }
}
