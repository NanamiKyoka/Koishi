package com.nanami.koishi.feature.tools.today_in_history

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.overlays.KlickPopupMenu
import com.nanami.klickui.components.overlays.KlickPopupMenuEntry
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.today_in_history.components.TimelineEmptyState
import com.nanami.koishi.feature.tools.today_in_history.components.TimelineEventItem
import com.nanami.koishi.feature.tools.today_in_history.engine.HistoryEngines
import com.nanami.koishi.feature.tools.today_in_history.engine.HistorySource
import kotlinx.coroutines.launch

@Composable
fun TodayInHistoryRoute(
    viewModel: TodayInHistoryViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val userMessage = uiState.userMessageRes?.let { stringResource(it) }

    LaunchedEffect(uiState.userMessageRes, userMessage) {
        val currentRes = uiState.userMessageRes
        if (currentRes != null && userMessage != null) {
            val tone = resolveHistoryToastTone(currentRes)
            viewModel.onEvent(TodayInHistoryUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    TodayInHistoryScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayInHistoryScreen(
    state: TodayInHistoryUiState,
    onEvent: (TodayInHistoryUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val context = LocalContext.current
    var previewIndex by remember { mutableStateOf<Int?>(null) }

    val imageEvents = state.events.filter { it.imageUrl.isNotBlank() }

    previewIndex?.let { index ->
        if (index in imageEvents.indices) {
            ImagePreviewDialog(
                images = imageEvents.map { it.imageUrl },
                initialIndex = index,
                title = stringResource(R.string.history_title),
                albumFolder = AlbumFolders.TODAY_IN_HISTORY,
                onDismissRequest = { previewIndex = null }
            )
        }
    }

    HistoryDatePickerDialog(
        visible = state.showDatePicker,
        initialMonth = state.month,
        initialDay = state.day,
        onConfirm = { month, day ->
            onEvent(TodayInHistoryUiEvent.OnDatePicked(month, day))
        },
        onDismiss = { onEvent(TodayInHistoryUiEvent.OnShowDatePicker(false)) }
    )

    ShowApiKeyDialog(
        visible = state.showApiKeyDialog,
        configured = state.showApiKeyConfigured,
        onSave = { onEvent(TodayInHistoryUiEvent.OnSaveShowApiKey(it)) },
        onClear = { onEvent(TodayInHistoryUiEvent.OnClearShowApiKey) },
        onDismiss = { onEvent(TodayInHistoryUiEvent.OnShowApiKeyDialog(false)) },
        onOpenConsole = {
            openWebPage(context, HistoryEngines.SHOW_API_HOME)
        }
    )

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.history_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.UnfoldMore,
                        contentDescription = stringResource(R.string.history_expand_all),
                        enabled = state.events.isNotEmpty(),
                        onClick = { onEvent(TodayInHistoryUiEvent.OnToggleAllEvents(true)) }
                    )
                    KlickIconButton(
                        icon = Icons.Rounded.Key,
                        contentDescription = stringResource(R.string.history_api_key_label),
                        backgroundColor = if (state.showApiKeyConfigured) colors.accents.yellow else colors.surface,
                        onClick = { onEvent(TodayInHistoryUiEvent.OnShowApiKeyDialog(true)) }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 1200.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                DateNavigator(
                    state = state,
                    onPrevious = { onEvent(TodayInHistoryUiEvent.OnPreviousDay) },
                    onNext = { onEvent(TodayInHistoryUiEvent.OnNextDay) },
                    onJumpToToday = { onEvent(TodayInHistoryUiEvent.OnJumpToToday) },
                    onRefresh = { onEvent(TodayInHistoryUiEvent.OnRefresh) },
                    onLongPressDate = { onEvent(TodayInHistoryUiEvent.OnShowDatePicker(true)) }
                )

                SourceBanner(
                    state = state,
                    onConfigureKey = { onEvent(TodayInHistoryUiEvent.OnShowApiKeyDialog(true)) }
                )

                PullToRefreshBox(
                    isRefreshing = state.isLoading,
                    onRefresh = { onEvent(TodayInHistoryUiEvent.OnRefresh) },
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                ) {
                    when (val loadState = state.loadState) {
                        is HistoryLoadState.Loading -> LoadingState()
                        is HistoryLoadState.Success -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = spacing.pageMargin,
                                end = spacing.pageMargin,
                                top = spacing.gutterSm,
                                bottom = spacing.gutterXl
                            )
                        ) {
                            itemsIndexed(
                                items = loadState.day.events,
                                key = { index, event ->
                                    TodayInHistoryViewModel.eventKey(index, event)
                                }
                            ) { index, event ->
                                val key = TodayInHistoryViewModel.eventKey(index, event)
                                TimelineEventItem(
                                    event = event,
                                    index = index,
                                    expanded = state.expandedEventKeys.contains(key),
                                    isFirst = index == 0,
                                    isLast = index == loadState.day.events.lastIndex,
                                    onToggle = {
                                        onEvent(TodayInHistoryUiEvent.OnToggleEventExpanded(key))
                                    },
                                    onImageClick = {
                                        previewIndex = imageEvents.indexOf(event)
                                    }
                                )
                            }
                        }

                        is HistoryLoadState.Empty -> TimelineEmptyState(
                            title = stringResource(R.string.history_empty_title),
                            description = stringResource(
                                R.string.history_empty_desc,
                                state.month,
                                state.day
                            ),
                            icon = Icons.Rounded.EventBusy,
                            action = {
                                KlickButton(
                                    text = stringResource(R.string.history_empty_action),
                                    onClick = { onEvent(TodayInHistoryUiEvent.OnPreviousDay) },
                                    variant = KlickButtonVariant.Primary
                                )
                            }
                        )

                        is HistoryLoadState.Error -> TimelineEmptyState(
                            title = stringResource(R.string.history_error_title),
                            description = stringResource(loadState.messageRes),
                            icon = Icons.Rounded.ErrorOutline,
                            accent = KlickAccent.Coral,
                            action = {
                                Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                                    KlickButton(
                                        text = stringResource(R.string.history_retry),
                                        onClick = { onEvent(TodayInHistoryUiEvent.OnRetry) },
                                        variant = KlickButtonVariant.Primary,
                                        leadingIcon = Icons.Rounded.Refresh
                                    )
                                    KlickButton(
                                        text = stringResource(R.string.history_api_key_label),
                                        onClick = { onEvent(TodayInHistoryUiEvent.OnShowApiKeyDialog(true)) },
                                        variant = KlickButtonVariant.Surface
                                    )
                                }
                            }
                        )

                        is HistoryLoadState.Idle -> LoadingState()
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    val spacing = KlickTheme.spacing

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickLoadingIndicator(accent = KlickAccent.Blue)
            KlickText(
                text = stringResource(R.string.history_loading),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )
        }
    }
}

@Composable
private fun DateNavigator(
    state: TodayInHistoryUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onJumpToToday: () -> Unit,
    onRefresh: () -> Unit,
    onLongPressDate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterXs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        KlickIconButton(
            icon = Icons.Rounded.ChevronLeft,
            contentDescription = stringResource(R.string.history_previous_day),
            size = 42.dp,
            shape = CircleShape,
            backgroundColor = colors.surface,
            onClick = onPrevious
        )

        val centerBg = colors.accents.yellow
        val centerFg = colors.contentColorFor(centerBg)
        KlickSurface(
            modifier = Modifier.weight(1f),
            shape = CircleShape,
            backgroundColor = centerBg,
            contentColor = centerFg,
            borderColor = colors.outlineAccent,
            onClick = { if (!state.isToday) onJumpToToday() },
            onLongClick = onLongPressDate,
            contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Today,
                    contentDescription = null,
                    tint = centerFg,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    KlickText(
                        text = stringResource(
                            R.string.history_date_label,
                            state.month,
                            state.day
                        ),
                        style = KlickTextStyle.LabelLarge,
                        color = centerFg
                    )
                    KlickText(
                        text = if (state.isToday) {
                            stringResource(R.string.history_long_press_to_pick)
                        } else {
                            stringResource(R.string.history_tap_to_today)
                        },
                        style = KlickTextStyle.LabelSmall,
                        color = centerFg.copy(alpha = 0.78f)
                    )
                }
            }
        }

        KlickIconButton(
            icon = Icons.Rounded.ChevronRight,
            contentDescription = stringResource(R.string.history_next_day),
            size = 42.dp,
            shape = CircleShape,
            backgroundColor = colors.surface,
            onClick = onNext
        )

        KlickIconButton(
            icon = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.history_refresh),
            size = 42.dp,
            shape = CircleShape,
            backgroundColor = colors.accents.blue,
            onClick = onRefresh
        )
    }
}

@Composable
private fun SourceBanner(
    state: TodayInHistoryUiState,
    onConfigureKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val loadState = state.loadState
    if (loadState !is HistoryLoadState.Success) return

    val fromCache = loadState.fromCache
    val isPrimary = loadState.day.source == HistorySource.SHOW_API

    val icon: ImageVector
    val text: String
    val containerColor = when {
        isPrimary -> colors.accents.mint.copy(alpha = 0.22f)
        state.showApiKeyConfigured -> colors.accents.yellow.copy(alpha = 0.25f)
        else -> colors.surface
    }
    val badgeAccent = when {
        isPrimary -> KlickAccent.Mint
        state.showApiKeyConfigured -> KlickAccent.Yellow
        else -> KlickAccent.Blue
    }

    when {
        isPrimary && fromCache -> {
            icon = Icons.Rounded.HistoryEdu
            text = stringResource(R.string.history_source_cached, stringResource(R.string.history_source_showapi))
        }
        isPrimary -> {
            icon = Icons.Rounded.HistoryEdu
            text = stringResource(R.string.history_source_showapi)
        }
        state.showApiKeyConfigured -> {
            icon = Icons.Rounded.CloudOff
            text = stringResource(R.string.history_source_degraded)
        }
        else -> {
            icon = Icons.Rounded.CloudOff
            text = stringResource(R.string.history_source_free)
        }
    }

    KlickSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterXs),
        shape = KlickTheme.shapes.medium,
        backgroundColor = containerColor,
        borderColor = colors.outline,
        shadowEnabled = false,
        onClick = if (!state.showApiKeyConfigured) onConfigureKey else null,
        contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(spacing.gutterSm))
            KlickText(
                text = text,
                style = KlickTextStyle.LabelMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            KlickStatusBadge(
                text = stringResource(R.string.history_events_count, loadState.day.totalCount),
                accent = badgeAccent
            )
        }
    }
}

@Composable
private fun HistoryDatePickerDialog(
    visible: Boolean,
    initialMonth: Int,
    initialDay: Int,
    onConfirm: (month: Int, day: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val spacing = KlickTheme.spacing
    val monthOptions = remember { (1..12).map { it.toString() } }
    val dayOptions = remember(initialMonth) {
        (1..daysInMonth(initialMonth)).map { it.toString() }
    }
    var monthIndex by remember(visible, initialMonth) {
        mutableIntStateOf((initialMonth - 1).coerceIn(0, 11))
    }
    var dayIndex by remember(visible, initialMonth, initialDay) {
        mutableIntStateOf((initialDay - 1).coerceIn(0, daysInMonth(initialMonth) - 1))
    }
    var monthExpanded by remember { mutableStateOf(false) }
    var dayExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(initialMonth) {
        val maxDay = daysInMonth(initialMonth)
        if (dayIndex > maxDay - 1) dayIndex = maxDay - 1
    }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.history_date_picker_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.history_date_picker_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            confirmAccent = KlickAccent.Blue,
            onConfirm = { onConfirm(monthIndex + 1, dayIndex + 1) },
        )
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
            DateUnitSelector(
                label = stringResource(R.string.history_date_picker_month),
                options = monthOptions,
                selectedIndex = monthIndex,
                expanded = monthExpanded,
                onExpandedChange = { monthExpanded = it },
                onSelect = { monthIndex = it },
                modifier = Modifier.weight(1f)
            )
            DateUnitSelector(
                label = stringResource(R.string.history_date_picker_day),
                options = dayOptions,
                selectedIndex = dayIndex,
                expanded = dayExpanded,
                onExpandedChange = { dayExpanded = it },
                onSelect = { dayIndex = it },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DateUnitSelector(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors

    Box(modifier = modifier) {
        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.medium,
            backgroundColor = colors.surface,
            borderColor = colors.outline,
            onClick = { onExpandedChange(true) },
            contentPadding = PaddingValues(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    KlickText(
                        text = label,
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                    KlickText(
                        text = options.getOrElse(selectedIndex) { "" },
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = colors.onSurfaceMuted
                )
            }
        }

        KlickPopupMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            entries = options.mapIndexed { index, text ->
                KlickPopupMenuEntry.Item(
                    label = text,
                    highlighted = index == selectedIndex,
                    onClick = { onSelect(index) }
                )
            },
            minWidth = 100.dp,
            maxHeight = 260.dp,
            accent = KlickAccent.Blue
        )
    }
}

private fun daysInMonth(month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    else -> 29
}

@Composable
private fun ShowApiKeyDialog(
    visible: Boolean,
    configured: Boolean,
    onSave: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    onOpenConsole: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var keyInput by remember(visible) { mutableStateOf("") }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.history_api_key_dialog_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.history_api_key_save),
            dismissText = stringResource(R.string.dialog_cancel),
            confirmEnabled = keyInput.isNotBlank(),
            onConfirm = { onSave(keyInput) },
        ),
        footer = if (configured) {
            {
                KlickButton(
                    text = stringResource(R.string.history_api_key_clear),
                    variant = KlickButtonVariant.Destructive,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = onClear
                )
                Spacer(modifier = Modifier.weight(1f))
                KlickButton(
                    text = stringResource(R.string.dialog_cancel),
                    variant = KlickButtonVariant.Surface,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = onDismiss
                )
                KlickButton(
                    text = stringResource(R.string.history_api_key_save),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Yellow,
                    enabled = keyInput.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = { onSave(keyInput) }
                )
            }
        } else {
            null
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
            KlickText(
                text = stringResource(R.string.history_api_key_dialog_desc),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )

            KlickSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenConsole
                    ),
                shape = KlickTheme.shapes.medium,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = colors.accents.blue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(spacing.gutterSm))
                    KlickText(
                        text = stringResource(R.string.history_api_key_get),
                        style = KlickTextStyle.LabelMedium,
                        color = colors.accents.blue
                    )
                }
            }

            KlickTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.history_api_key_label),
                placeholder = stringResource(R.string.history_api_key_hint),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                )
            )

            KlickStatusBadge(
                text = stringResource(
                    if (configured) R.string.history_api_key_status_on
                    else R.string.history_api_key_status_off
                ),
                accent = if (configured) KlickAccent.Mint else KlickAccent.Yellow,
                showDot = configured
            )
        }
    }
}

private fun resolveHistoryToastTone(messageRes: Int): KlickToastTone = when (messageRes) {
    R.string.history_key_saved,
    R.string.history_key_cleared -> KlickToastTone.Success

    R.string.history_error_missing_key,
    R.string.history_error_invalid_key,
    R.string.history_error_quota,
    R.string.history_error_network,
    R.string.history_error_parse,
    R.string.history_error_server -> KlickToastTone.Error

    else -> KlickToastTone.Default
}

private fun openWebPage(context: android.content.Context, url: String) {
    try {
        val intent = CustomTabsIntent.Builder().build()
        intent.launchUrl(context, Uri.parse(url))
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
