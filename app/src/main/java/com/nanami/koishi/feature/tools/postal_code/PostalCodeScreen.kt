package com.nanami.koishi.feature.tools.postal_code

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickSearchBar
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.postal_code.components.PostalEmptyState
import com.nanami.koishi.feature.tools.postal_code.components.PostalHistorySection
import com.nanami.koishi.feature.tools.postal_code.components.PostalResultCard
import com.nanami.koishi.feature.tools.postal_code.components.PostalResultHeader
import com.nanami.koishi.feature.tools.postal_code.engine.PostalCountries
import com.nanami.koishi.feature.tools.postal_code.engine.PostalDirection
import com.nanami.koishi.feature.tools.postal_code.engine.PostalSource
import kotlinx.coroutines.launch

@Composable
fun PostalCodeRoute(
    viewModel: PostalCodeViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    PostalCodeScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun PostalCodeScreen(
    uiState: PostalCodeUiState,
    onEvent: (PostalCodeUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()

    val message = uiState.userMessageRes?.let { stringResource(it) }

    LaunchedEffect(uiState.userMessageRes, message) {
        val currentRes = uiState.userMessageRes
        if (currentRes != null && message != null) {
            val tone = resolvePostalToastTone(currentRes)
            onEvent(PostalCodeUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = message, tone = tone)
            }
        }
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.postal_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    val datasetReady = uiState.datasetState is PostalDatasetState.Ready
                    if (datasetReady) {
                        KlickIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.postal_dataset_clear),
                            iconTint = colors.accents.coral,
                            onClick = { onEvent(PostalCodeUiEvent.OnClearDataset) }
                        )
                    }
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.postal_refresh),
                        enabled = uiState.records.isNotEmpty() && !uiState.isLoading,
                        onClick = { onEvent(PostalCodeUiEvent.OnRefresh) }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 1100.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                PostalControlPanel(uiState = uiState, onEvent = onEvent)

                KlickDivider(
                    thickness = 1.dp,
                    color = colors.outline.copy(alpha = 0.2f)
                )

                if (uiState.requiresDatasetDownload) {
                    PostalDatasetSection(
                        datasetState = uiState.datasetState,
                        onDownload = { onEvent(PostalCodeUiEvent.OnDownloadDataset) },
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                    )
                } else {
                    PostalContent(
                        uiState = uiState,
                        onEvent = onEvent,
                        onCopy = {
                            copyToClipboard(context, it)
                            onEvent(PostalCodeUiEvent.OnCopyPostalCode(it))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PostalDatasetSection(
    datasetState: PostalDatasetState,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    when (datasetState) {
        is PostalDatasetState.Absent -> PostalEmptyState(
            title = stringResource(R.string.postal_dataset_title),
            description = stringResource(R.string.postal_dataset_desc),
            icon = Icons.Rounded.CloudDownload,
            modifier = modifier,
            action = {
                KlickButton(
                    text = stringResource(R.string.postal_dataset_download_action),
                    onClick = onDownload,
                    variant = KlickButtonVariant.Primary,
                    leadingIcon = Icons.Rounded.Download
                )
            },
            footer = {
                KlickText(
                    text = stringResource(R.string.postal_dataset_size_hint),
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }
        )

        is PostalDatasetState.Downloading -> Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin, vertical = 48.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.large,
                backgroundColor = colors.surface,
                borderColor = colors.outline,
                contentPadding = PaddingValues(spacing.gutterLg)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                ) {
                    KlickProgressBar(
                        progress = datasetState.progress / 100f,
                        accent = KlickAccent.Blue
                    )
                    KlickText(
                        text = stringResource(R.string.postal_dataset_downloading, datasetState.progress),
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface
                    )
                    KlickText(
                        text = stringResource(R.string.postal_dataset_size_hint),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
            }
        }

        is PostalDatasetState.Failed -> PostalEmptyState(
            title = stringResource(R.string.postal_dataset_failed_title),
            description = stringResource(datasetState.messageRes),
            icon = Icons.Rounded.ErrorOutline,
            accent = KlickAccent.Coral,
            modifier = modifier,
            action = {
                KlickButton(
                    text = stringResource(R.string.postal_retry),
                    onClick = onDownload,
                    variant = KlickButtonVariant.Primary,
                    leadingIcon = Icons.Rounded.Refresh
                )
            }
        )

        is PostalDatasetState.Ready -> Unit
    }
}

@Composable
private fun PostalControlPanel(
    uiState: PostalCodeUiState,
    onEvent: (PostalCodeUiEvent) -> Unit
) {
    val spacing = KlickTheme.spacing
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = spacing.pageMargin,
                end = spacing.pageMargin,
                top = spacing.gutterSm,
                bottom = spacing.gutterMd
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        (uiState.datasetState as? PostalDatasetState.Ready)?.let { ready ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                KlickStatusBadge(
                    text = stringResource(R.string.postal_dataset_ready_label, ready.areaCount),
                    accent = KlickAccent.Mint,
                    showDot = true
                )
            }
        }

        KlickSegmentedControl(
            options = PostalDirection.entries,
            selectedOption = uiState.direction,
            onOptionSelected = { onEvent(PostalCodeUiEvent.OnDirectionChange(it)) },
            optionLabel = { context.getString(it.labelRes()) },
            accent = KlickAccent.Blue
        )

        if (uiState.direction == PostalDirection.CODE_TO_REGION) {
            PostalCountrySelector(
                selectedCode = uiState.countryCode,
                onSelect = { onEvent(PostalCodeUiEvent.OnCountryChange(it)) }
            )
        }

        PostalSearchField(
            value = uiState.queryInput,
            direction = uiState.direction,
            canSubmit = uiState.canSubmit,
            onValueChange = { onEvent(PostalCodeUiEvent.OnQueryInputChange(it)) },
            onSubmit = { onEvent(PostalCodeUiEvent.OnSubmit) }
        )
    }
}

@Composable
private fun PostalCountrySelector(
    selectedCode: String,
    onSelect: (String) -> Unit
) {
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset),
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        items(
            items = PostalCountries.supported,
            key = { it.code }
        ) { country ->
            val isSelected = country.code.equals(selectedCode, ignoreCase = true)
            KlickChip(
                label = "${country.code.uppercase()} · ${stringResource(country.nameRes)}",
                selected = isSelected,
                selectedAccent = KlickAccent.Blue,
                onClick = { onSelect(country.code) }
            )
        }
    }
}

@Composable
private fun PostalSearchField(
    value: String,
    direction: PostalDirection,
    canSubmit: Boolean,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        KlickSearchBar(
            query = value,
            onQueryChange = onValueChange,
            placeholder = stringResource(direction.hintRes()),
            onSearch = {
                if (canSubmit) {
                    onSubmit()
                }
            },
            onClear = { onValueChange("") },
            modifier = Modifier.weight(1f)
        )

        KlickIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = stringResource(R.string.postal_search_action),
            enabled = canSubmit,
            size = 44.dp,
            iconSize = 20.dp,
            backgroundColor = colors.accents.blue,
            onClick = onSubmit
        )
    }
}

@Composable
private fun PostalContent(
    uiState: PostalCodeUiState,
    onEvent: (PostalCodeUiEvent) -> Unit,
    onCopy: (String) -> Unit
) {
    val spacing = KlickTheme.spacing

    when (val loadState = uiState.loadState) {
        PostalLoadState.Idle -> PostalIdleContent(uiState = uiState, onEvent = onEvent)
        PostalLoadState.Loading -> PostalLoading()
        is PostalLoadState.Success -> LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = spacing.pageMargin,
                end = spacing.pageMargin,
                top = spacing.gutterMd,
                bottom = spacing.gutterXl
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            item(key = "header") {
                PostalResultHeader(
                    resultCount = loadState.records.size,
                    sourceLabel = stringResource(loadState.source.labelRes()),
                    fromCache = loadState.fromCache
                )
            }
            itemsIndexed(
                items = loadState.records,
                key = { index, record -> "$index-${record.postalCode}-${record.regionPath.joinToString()}" }
            ) { _, record ->
                PostalResultCard(
                    record = record,
                    onCopy = { onCopy(record.postalCode) }
                )
            }
        }

        PostalLoadState.Empty -> PostalEmptyState(
            title = stringResource(R.string.postal_empty_title),
            description = stringResource(R.string.postal_empty_desc),
            icon = Icons.Rounded.SearchOff,
            modifier = Modifier.navigationBarsPadding()
        )

        is PostalLoadState.Error -> PostalEmptyState(
            title = stringResource(R.string.postal_error_title),
            description = stringResource(loadState.messageRes),
            icon = Icons.Rounded.ErrorOutline,
            accent = KlickAccent.Coral,
            modifier = Modifier.navigationBarsPadding(),
            action = {
                KlickButton(
                    text = stringResource(R.string.postal_retry),
                    onClick = { onEvent(PostalCodeUiEvent.OnSubmit) },
                    variant = KlickButtonVariant.Primary
                )
            }
        )
    }
}

@Composable
private fun PostalIdleContent(
    uiState: PostalCodeUiState,
    onEvent: (PostalCodeUiEvent) -> Unit
) {
    val spacing = KlickTheme.spacing

    if (uiState.history.isNotEmpty()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = spacing.gutterXl)
        ) {
            item(key = "history") {
                PostalHistorySection(
                    history = uiState.history,
                    onPick = { onEvent(PostalCodeUiEvent.OnHistoryPick(it)) },
                    onClearAll = { onEvent(PostalCodeUiEvent.OnClearHistory) }
                )
            }
            item(key = "guide") {
                PostalGuideCard(
                    direction = uiState.direction,
                    showAttribution = uiState.isDomestic
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            PostalGuideCard(
                direction = uiState.direction,
                showAttribution = uiState.isDomestic
            )
        }
    }
}

@Composable
private fun PostalGuideCard(direction: PostalDirection, showAttribution: Boolean) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd)
    ) {
        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.large,
            backgroundColor = colors.surface,
            borderColor = colors.outline,
            contentPadding = PaddingValues(spacing.gutterLg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickIconBadge(
                    icon = Icons.Rounded.TravelExplore,
                    accent = KlickAccent.Blue,
                    size = 40.dp,
                    iconSize = 20.dp,
                    bordered = true
                )
                Spacer(modifier = Modifier.width(spacing.gutterMd))
                KlickText(
                    text = stringResource(direction.guideRes()),
                    style = KlickTextStyle.BodyMedium,
                    muted = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (showAttribution) {
            Spacer(modifier = Modifier.height(spacing.gutterSm))
            KlickText(
                text = stringResource(R.string.postal_dataset_attribution),
                style = KlickTextStyle.LabelSmall,
                muted = true,
                modifier = Modifier.padding(horizontal = spacing.gutterXs)
            )
        }
    }
}

@Composable
private fun PostalLoading() {
    val spacing = KlickTheme.spacing

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickLoadingIndicator(accent = KlickAccent.Blue)
            KlickText(
                text = stringResource(R.string.postal_loading),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )
        }
    }
}

private fun resolvePostalToastTone(messageRes: Int): KlickToastTone = when (messageRes) {
    R.string.postal_dataset_ready,
    R.string.postal_code_copied,
    R.string.postal_dataset_cleared,
    R.string.postal_history_cleared -> KlickToastTone.Success

    R.string.postal_error_dataset_missing,
    R.string.postal_error_not_found,
    R.string.postal_error_network,
    R.string.postal_error_parse,
    R.string.postal_error_server -> KlickToastTone.Error

    else -> KlickToastTone.Default
}

private fun PostalDirection.labelRes(): Int = when (this) {
    PostalDirection.CODE_TO_REGION -> R.string.postal_direction_code_to_region
    PostalDirection.REGION_TO_CODE -> R.string.postal_direction_region_to_code
}

private fun PostalDirection.hintRes(): Int = when (this) {
    PostalDirection.CODE_TO_REGION -> R.string.postal_code_hint
    PostalDirection.REGION_TO_CODE -> R.string.postal_region_hint
}

private fun PostalDirection.guideRes(): Int = when (this) {
    PostalDirection.CODE_TO_REGION -> R.string.postal_code_guide
    PostalDirection.REGION_TO_CODE -> R.string.postal_region_guide
}

private fun PostalSource.labelRes(): Int = when (this) {
    PostalSource.OFFLINE_DATASET -> R.string.postal_source_offline
    PostalSource.ZIPPOPOTAM -> R.string.postal_source_zippopotam
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Postal Code", text))
}
