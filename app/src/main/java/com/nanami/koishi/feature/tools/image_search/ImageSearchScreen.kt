package com.nanami.koishi.feature.tools.image_search

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.Image
import com.nanami.koishi.core.designsystem.component.KoishiShadowSafeAnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.WarningAmber
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.foundation.KlickDividerOrientation
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.lists.KlickListItem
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
import com.nanami.klickui.components.lists.KlickExpandableCard
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.LocalWindowLayoutMode
import com.nanami.koishi.core.designsystem.adaptive.WindowLayoutMode
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.crop.rememberCropImageLauncher
import com.nanami.koishi.feature.tools.image_search.model.EngineSearchState
import com.nanami.koishi.feature.tools.image_search.model.EngineSearchStatus
import com.nanami.koishi.feature.tools.image_search.model.SearchEngineEnum
import com.nanami.koishi.feature.tools.image_search.model.SearchResultItem
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ImageSearchRoute(
    viewModel: ImageSearchViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    ImageSearchScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun ImageSearchScreen(
    state: ImageSearchUiState,
    onEvent: (ImageSearchUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val scrollState = rememberScrollState()
    val controlsScrollState = rememberScrollState()
    val resultsScrollState = rememberScrollState()

    val cropLauncher = rememberCropImageLauncher { uri ->
        onEvent(ImageSearchUiEvent.OnImageSelected(uri))
    }

    val userMessage = state.userMessageRes?.let { msgRes ->
        if (state.userMessageArgs.isNotEmpty()) {
            stringResource(msgRes, *state.userMessageArgs.toTypedArray())
        } else {
            stringResource(msgRes)
        }
    }

    LaunchedEffect(state.userMessageRes, userMessage) {
        if (userMessage != null) {
            val tone = resolveImageSearchToastTone(state.userMessageRes)
            onEvent(ImageSearchUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    val showToastError: (String) -> Unit = { errorMsg ->
        coroutineScope.launch {
            toastHost?.showToast(message = errorMsg, tone = KlickToastTone.Error)
        }
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.image_search_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.Key,
                        contentDescription = stringResource(R.string.image_search_saucenao_api_key),
                        onClick = { onEvent(ImageSearchUiEvent.OnShowApiKeyDialog(true)) }
                    )
                }
            )
        }
    ) { paddingValues ->
        val isExpanded = LocalWindowLayoutMode.current == WindowLayoutMode.EXPANDED
        val onPickImage = {
            cropLauncher.launch(isSquare = false, target = "image_search")
        }
        val onOpenUrl: (String) -> Unit = { url -> openWebUrl(context, url, showToastError) }
        val onSearchGoogleLens = {
            launchGoogleLens(context, state.selectedImageUri, showToastError)
        }

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .verticalScroll(controlsScrollState)
                        .navigationBarsPadding()
                        .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
                ) {
                    ImageSearchControls(
                        state = state,
                        onEvent = onEvent,
                        onPickImage = onPickImage
                    )
                }

                KlickDivider(orientation = KlickDividerOrientation.Vertical)

                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .verticalScroll(resultsScrollState)
                        .navigationBarsPadding()
                        .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
                ) {
                    ImageSearchResults(
                        state = state,
                        onEvent = onEvent,
                        onOpenUrl = onOpenUrl,
                        onSearchGoogleLens = onSearchGoogleLens
                    )
                    Spacer(modifier = Modifier.height(spacing.gutterLg))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                ImageSearchControls(
                    state = state,
                    onEvent = onEvent,
                    onPickImage = onPickImage
                )
                ImageSearchResults(
                    state = state,
                    onEvent = onEvent,
                    onOpenUrl = onOpenUrl,
                    onSearchGoogleLens = onSearchGoogleLens
                )
                Spacer(modifier = Modifier.height(spacing.gutterLg))
            }
        }
    }

    ApiKeyConfigDialog(
        visible = state.showApiKeyDialog,
        currentKey = state.sauceNaoApiKey,
        onDismiss = { onEvent(ImageSearchUiEvent.OnShowApiKeyDialog(false)) },
        onSave = { onEvent(ImageSearchUiEvent.OnSaveSauceNaoApiKey(it)) },
        onGetKey = {
            openWebUrl(context, "https://saucenao.com/user.php?page=search-api", showToastError)
        }
    )
}

@Composable
private fun ImageSearchControls(
    state: ImageSearchUiState,
    onEvent: (ImageSearchUiEvent) -> Unit,
    onPickImage: () -> Unit,
) {
    val spacing = KlickTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterLg),
    ) {
        ImagePreviewCard(
            state = state,
            onPickImage = onPickImage,
            onClearImage = { onEvent(ImageSearchUiEvent.OnClearImage) }
        )

        SearchEnginesCard(
            state = state,
            onToggleEngine = { onEvent(ImageSearchUiEvent.OnToggleEngine(it)) },
            onConfigureKey = { onEvent(ImageSearchUiEvent.OnShowApiKeyDialog(true)) }
        )

        KlickButton(
            text = stringResource(
                if (state.isSearching) R.string.image_search_searching else R.string.image_search_btn_search
            ),
            variant = KlickButtonVariant.Accent,
            accent = KlickAccent.Coral,
            enabled = state.canSearch,
            loading = state.isSearching,
            leadingIcon = Icons.Rounded.ImageSearch,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            onClick = { onEvent(ImageSearchUiEvent.OnStartSearch) }
        )
    }
}

@Composable
private fun ImageSearchResults(
    state: ImageSearchUiState,
    onEvent: (ImageSearchUiEvent) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSearchGoogleLens: () -> Unit,
) {
    val spacing = KlickTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterLg),
    ) {
        KoishiShadowSafeAnimatedVisibility(visible = state.engineStates.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg),
            ) {
                for (engine in state.selectedEngines) {
                    val engineState = state.engineStates[engine]
                    if (engineState != null) {
                        val isCollapsed = state.collapsedEngines.contains(engine)
                        EngineResultSection(
                            engineState = engineState,
                            isCollapsed = isCollapsed,
                            onToggleCollapse = { onEvent(ImageSearchUiEvent.OnToggleEngineCollapse(engine)) },
                            onOpenUrl = onOpenUrl,
                            onConfigureEngine = {
                                onEvent(ImageSearchUiEvent.OnShowApiKeyDialog(true))
                            },
                            onSearchGoogleLens = onSearchGoogleLens
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImagePreviewCard(
    state: ImageSearchUiState,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val bitmap = state.previewBitmap

    if (bitmap != null) {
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(KlickTheme.shapes.medium)
                        .background(colors.canvas)
                        .border(
                            width = KlickTheme.elevation.borderWidth,
                            color = colors.outline,
                            shape = KlickTheme.shapes.medium
                        )
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.preview_image),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickButton(
                        text = stringResource(R.string.image_search_change_image),
                        variant = KlickButtonVariant.Surface,
                        leadingIcon = Icons.Rounded.AddPhotoAlternate,
                        modifier = Modifier.weight(1f),
                        onClick = onPickImage
                    )

                    KlickButton(
                        text = stringResource(R.string.image_search_clear_image),
                        variant = KlickButtonVariant.Ghost,
                        leadingIcon = Icons.Rounded.Clear,
                        onClick = onClearImage
                    )
                }
            }
        }
    } else {
        KlickEmptyState(
            title = stringResource(R.string.image_search_empty_title),
            subtitle = stringResource(R.string.image_search_empty_desc),
            icon = Icons.Rounded.AddPhotoAlternate,
            accent = KlickAccent.Coral,
            actionText = stringResource(R.string.image_search_select_image),
            actionVariant = KlickButtonVariant.Accent,
            onAction = onPickImage
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchEnginesCard(
    state: ImageSearchUiState,
    onToggleEngine: (SearchEngineEnum) -> Unit,
    onConfigureKey: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickText(
                    text = stringResource(R.string.image_search_engines_label),
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface
                )

                if (state.selectedEngines.contains(SearchEngineEnum.SAUCENAO)) {
                    val hasKey = state.sauceNaoApiKey.isNotBlank()
                    KlickChip(
                        label = stringResource(
                            if (hasKey) R.string.image_search_saucenao_key_configured
                            else R.string.image_search_saucenao_key_not_configured
                        ),
                        selected = hasKey,
                        leadingIcon = Icons.Rounded.Key,
                        selectedAccent = KlickAccent.Mint,
                        onClick = onConfigureKey
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                for (engine in SearchEngineEnum.entries) {
                    val isSelected = state.selectedEngines.contains(engine)
                    KlickChip(
                        label = stringResource(engine.displayNameRes),
                        selected = isSelected,
                        leadingIcon = if (isSelected) Icons.Rounded.Check else null,
                        selectedAccent = KlickAccent.Coral,
                        onClick = { onToggleEngine(engine) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EngineResultSection(
    engineState: EngineSearchState,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onConfigureEngine: () -> Unit,
    onSearchGoogleLens: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickExpandableCard(
        title = stringResource(engineState.engine.displayNameRes),
        expanded = !isCollapsed,
        onExpandedChange = { onToggleCollapse() },
        count = engineState.results.size.takeIf { it > 0 },
        badgeAccent = KlickAccent.Coral,
        shape = KlickTheme.shapes.large
    ) {
        when (engineState.status) {
            EngineSearchStatus.IDLE -> {
                KlickText(
                    text = stringResource(R.string.image_search_engine_status_idle),
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
            }

            EngineSearchStatus.SEARCHING -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.gutterMd),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickLoadingIndicator(
                        size = 20.dp,
                        strokeWidth = 2.5.dp,
                        accent = KlickAccent.Coral
                    )
                    Spacer(modifier = Modifier.width(spacing.gutterMd))
                    KlickText(
                        text = stringResource(R.string.image_search_engine_status_searching),
                        style = KlickTextStyle.BodyMedium,
                        muted = true
                    )
                }
            }

            EngineSearchStatus.SUCCESS -> {
                if (engineState.engine == SearchEngineEnum.GOOGLE_LENS) {
                    GoogleLensActionCard(onSearchLens = onSearchGoogleLens)
                } else if (engineState.results.isEmpty()) {
                    KlickText(
                        text = stringResource(R.string.image_search_engine_status_empty),
                        style = KlickTextStyle.BodyMedium,
                        muted = true
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                    ) {
                        for (item in engineState.results) {
                            SearchResultCard(
                                item = item,
                                onOpenUrl = onOpenUrl
                            )
                        }
                    }
                }
            }

            EngineSearchStatus.EMPTY -> {
                KlickText(
                    text = stringResource(R.string.image_search_engine_status_empty),
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
            }

            EngineSearchStatus.ERROR -> {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                    val errorMsg = engineState.errorMessageRes?.let { stringResource(it) }
                        ?: engineState.errorMessage
                        ?: stringResource(R.string.image_search_error_network)
                    KlickText(
                        text = stringResource(R.string.image_search_engine_status_error, errorMsg),
                        style = KlickTextStyle.BodyMedium,
                        color = colors.accents.coral
                    )
                    engineState.fallbackUrl?.let { url ->
                        KlickButton(
                            text = stringResource(R.string.image_search_fallback_web),
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = { onOpenUrl(url) }
                        )
                    }
                }
            }

            EngineSearchStatus.CONFIG_REQUIRED -> {
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = colors.canvas,
                    borderColor = colors.outline,
                    shadowEnabled = false,
                    contentPadding = PaddingValues(spacing.gutterMd)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KlickIconBadge(
                                icon = Icons.Rounded.Key,
                                accent = KlickAccent.Yellow,
                                size = 32.dp,
                                iconSize = 18.dp,
                                bordered = true
                            )
                            Spacer(modifier = Modifier.width(spacing.gutterSm))
                            KlickText(
                                text = engineState.errorMessageRes?.let { stringResource(it) }
                                    ?: stringResource(R.string.image_search_engine_status_config_required),
                                style = KlickTextStyle.LabelSmall,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        KlickButton(
                            text = stringResource(R.string.image_search_saucenao_configure_action),
                            variant = KlickButtonVariant.Accent,
                            accent = KlickAccent.Coral,
                            leadingIcon = Icons.Rounded.Key,
                            onClick = onConfigureEngine
                        )
                    }
                }
            }

            EngineSearchStatus.FALLBACK_REQUIRED -> {
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = colors.canvas,
                    borderColor = colors.accents.coral,
                    shadowEnabled = false,
                    contentPadding = PaddingValues(spacing.gutterMd)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KlickIconBadge(
                                icon = Icons.Rounded.WarningAmber,
                                accent = KlickAccent.Coral,
                                size = 32.dp,
                                iconSize = 18.dp,
                                bordered = true
                            )
                            Spacer(modifier = Modifier.width(spacing.gutterSm))
                            val fallbackText = engineState.errorMessageRes?.let { stringResource(it) }
                                ?: engineState.errorMessage
                                ?: stringResource(R.string.image_search_engine_status_fallback)
                            KlickText(
                                text = fallbackText,
                                style = KlickTextStyle.LabelSmall,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        engineState.fallbackUrl?.let { url ->
                            KlickButton(
                                text = stringResource(R.string.image_search_fallback_web),
                                variant = KlickButtonVariant.Destructive,
                                leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                                onClick = { onOpenUrl(url) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    item: SearchResultItem,
    onOpenUrl: (String) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.canvas,
        borderColor = colors.outline,
        onClick = item.sourceUrl?.let { url -> { onOpenUrl(url) } },
        contentPadding = PaddingValues(spacing.gutterMd)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(item.thumbnailUrl)
                        .crossfade(true)
                        .diskCachePolicy(CachePolicy.DISABLED)
                        .build(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(KlickTheme.shapes.small)
                        .background(colors.surface)
                        .border(
                            width = KlickTheme.elevation.borderWidth,
                            color = colors.outline,
                            shape = KlickTheme.shapes.small
                        )
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val displayTitle = item.title.ifBlank {
                        when (item.engine) {
                            SearchEngineEnum.TRACE_MOE -> stringResource(R.string.image_search_unknown_anime)
                            else -> stringResource(R.string.image_search_unknown_title)
                        }
                    }
                    KlickText(
                        text = displayTitle,
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    item.similarity?.let { sim ->
                        Spacer(modifier = Modifier.width(6.dp))
                        SimilarityBadge(similarity = sim)
                    }
                }

                if (!item.author.isNullOrBlank()) {
                    KlickText(
                        text = stringResource(R.string.image_search_author, item.author),
                        style = KlickTextStyle.LabelSmall,
                        muted = true,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                for (extra in item.extraInfo) {
                    KlickText(
                        text = "${stringResource(extra.first)}: ${extra.second}",
                        style = KlickTextStyle.LabelSmall,
                        muted = true,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!item.sourceUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    KlickButton(
                        text = if (item.engine == SearchEngineEnum.TRACE_MOE) {
                            stringResource(R.string.image_search_open_anilist)
                        } else {
                            stringResource(R.string.image_search_open_source)
                        },
                        variant = KlickButtonVariant.Ghost,
                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.align(Alignment.End),
                        onClick = { onOpenUrl(item.sourceUrl) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SimilarityBadge(similarity: Float) {
    val accent = when {
        similarity >= 85f -> KlickAccent.Mint
        similarity >= 65f -> KlickAccent.Yellow
        else -> null
    }

    KlickStatusBadge(
        text = String.format(Locale.US, "%.1f%%", similarity),
        accent = accent,
        backgroundColor = if (accent == null) KlickTheme.colors.surface else null
    )
}

@Composable
private fun GoogleLensActionCard(
    onSearchLens: () -> Unit
) {
    KlickListItem(
        headline = stringResource(R.string.image_search_google_lens_action),
        supportingText = stringResource(R.string.image_search_engine_google_lens),
        leading = {
            KlickIconBadge(
                icon = Icons.Rounded.ImageSearch,
                accent = KlickAccent.Coral,
                size = 38.dp,
                iconSize = 20.dp,
                bordered = true
            )
        },
        trailing = {
            KlickIcon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        backgroundColor = KlickTheme.colors.canvas,
        onClick = onSearchLens
    )
}

@Composable
private fun ApiKeyConfigDialog(
    visible: Boolean,
    currentKey: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onGetKey: () -> Unit
) {
    val spacing = KlickTheme.spacing
    var keyInput by remember(currentKey, visible) { mutableStateOf(currentKey) }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.image_search_api_key_dialog_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.image_search_api_key_save),
            dismissText = stringResource(R.string.dialog_cancel),
            confirmEnabled = keyInput.isNotBlank(),
            confirmAccent = KlickAccent.Coral,
            onConfirm = { onSave(keyInput) },
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
            KlickText(
                text = stringResource(R.string.image_search_api_key_dialog_desc),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )

            KlickTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = stringResource(R.string.image_search_saucenao_api_key),
                placeholder = stringResource(R.string.image_search_api_key_hint),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.fillMaxWidth()
            )

            KlickButton(
                text = stringResource(R.string.image_search_api_key_get),
                variant = KlickButtonVariant.Ghost,
                leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.align(Alignment.End),
                onClick = onGetKey
            )
        }
    }
}

private fun resolveImageSearchToastTone(@StringRes messageRes: Int?): KlickToastTone = when (messageRes) {
    R.string.image_search_key_saved -> KlickToastTone.Success
    R.string.image_search_need_image,
    R.string.image_search_need_engine -> KlickToastTone.Warning
    R.string.image_search_error_read_image,
    R.string.image_search_error_load_image -> KlickToastTone.Error
    else -> KlickToastTone.Default
}

private fun launchGoogleLens(
    context: Context,
    imageUri: Uri?,
    onError: (String) -> Unit
) {
    if (imageUri != null) {
        val shareUri = if (imageUri.scheme == "file") {
            try {
                val file = java.io.File(imageUri.path ?: "")
                androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            } catch (_: Exception) {
                imageUri
            }
        } else {
            imageUri
        }

        val lensIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            setPackage("com.google.ar.lens")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (lensIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(lensIntent)
            return
        }

        val googleAppIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            setPackage("com.google.android.googlequicksearchbox")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (googleAppIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(googleAppIntent)
            return
        }

        try {
            val chooser = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                context.getString(R.string.image_search_google_lens_action)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            return
        } catch (_: Exception) {}
    }

    openWebUrl(context, "https://lens.google.com/", onError)
}

private fun openWebUrl(
    context: Context,
    url: String,
    onError: (String) -> Unit
) {
    val errorText = context.getString(R.string.image_search_error_browser)
    if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
        onError(errorText)
        return
    }
    try {
        val uri = Uri.parse(url)
        val customTabsIntent = CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
        customTabsIntent.launchUrl(context, uri)
    } catch (_: Exception) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            onError(errorText)
        }
    }
}
