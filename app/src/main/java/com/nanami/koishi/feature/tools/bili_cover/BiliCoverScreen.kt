package com.nanami.koishi.feature.tools.bili_cover

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickSkeletonBox
import com.nanami.klickui.components.display.KlickSkeletonText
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
import com.nanami.klickui.components.display.KlickResultCard
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.bili_cover.engine.BiliCoverAsset
import com.nanami.koishi.feature.tools.bili_cover.engine.BiliCoverResult
import kotlinx.coroutines.launch

@Composable
fun BiliCoverRoute(
    viewModel: BiliCoverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()

    val userMessage = uiState.userMessageRes?.let { messageRes ->
        if (uiState.userMessageArgs.isEmpty()) {
            stringResource(messageRes)
        } else {
            stringResource(messageRes, *uiState.userMessageArgs.toTypedArray())
        }
    }

    LaunchedEffect(uiState.userMessageRes, userMessage) {
        if (userMessage != null) {
            val tone = resolveBiliCoverToastTone(uiState.userMessageRes)
            viewModel.onEvent(BiliCoverUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    BiliCoverScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onPasteFromClipboard = { text ->
            if (text.isBlank()) {
                coroutineScope.launch {
                    toastHost?.showToast(
                        message = context.getString(R.string.bili_cover_clipboard_empty),
                        tone = KlickToastTone.Warning
                    )
                }
            } else {
                viewModel.onEvent(BiliCoverUiEvent.OnInputChange(text))
            }
        },
        onCopyLink = { url ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("BiliCover", url))
            coroutineScope.launch {
                toastHost?.showToast(
                    message = context.getString(R.string.bili_cover_copied),
                    tone = KlickToastTone.Success
                )
            }
        },
        onOpenPage = { url ->
            openWebPage(context, url) { errorMessage ->
                coroutineScope.launch {
                    toastHost?.showToast(message = errorMessage, tone = KlickToastTone.Error)
                }
            }
        },
        modifier = modifier
    )
}

@Composable
fun BiliCoverScreen(
    state: BiliCoverUiState,
    onEvent: (BiliCoverUiEvent) -> Unit,
    onBack: () -> Unit,
    onPasteFromClipboard: (String) -> Unit,
    onCopyLink: (String) -> Unit,
    onOpenPage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    val result = state.currentResult

    LaunchedEffect(result) {
        previewIndex = null
    }

    previewIndex?.let { index ->
        val covers = result?.covers.orEmpty()
        if (index in covers.indices) {
            ImagePreviewDialog(
                images = covers.map { it.url },
                initialIndex = index,
                title = result?.title?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.bili_cover_title),
                albumFolder = AlbumFolders.BILI_COVER,
                onDismissRequest = { previewIndex = null }
            )
        }
    }

    BiliCoverHelpDialog(
        visible = state.showHelp,
        onDismiss = { onEvent(BiliCoverUiEvent.OnShowHelp(false)) }
    )

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.bili_cover_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = stringResource(R.string.bili_cover_help),
                        onClick = { onEvent(BiliCoverUiEvent.OnShowHelp(true)) }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 960.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                InputCard(
                    state = state,
                    onEvent = onEvent,
                    onPasteFromClipboard = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val text = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        onPasteFromClipboard(text)
                    }
                )

                if (state.recentQueries.isNotEmpty()) {
                    RecentQueriesCard(
                        queries = state.recentQueries,
                        onSelect = { onEvent(BiliCoverUiEvent.OnSelectRecent(it)) },
                        onClear = { onEvent(BiliCoverUiEvent.OnClearRecent) }
                    )
                }

                when (val loadState = state.loadState) {
                    is BiliCoverLoadState.Idle -> EmptyHint()
                    is BiliCoverLoadState.Loading -> LoadingCard()
                    is BiliCoverLoadState.Success -> ResultSection(
                        result = loadState.result,
                        onPreview = { previewIndex = it },
                        onSaveAll = { onEvent(BiliCoverUiEvent.OnSaveAllCovers) },
                        onCopyLink = onCopyLink,
                        onOpenPage = { onOpenPage(loadState.result.target.canonicalUrl) }
                    )
                    is BiliCoverLoadState.Error -> ErrorCard(
                        messageRes = loadState.messageRes,
                        detail = loadState.detail,
                        onRetry = { onEvent(BiliCoverUiEvent.OnFetch) }
                    )
                }

                Spacer(modifier = Modifier.height(spacing.gutterLg))
            }
        }
    }
}

@Composable
private fun InputCard(
    state: BiliCoverUiState,
    onEvent: (BiliCoverUiEvent) -> Unit,
    onPasteFromClipboard: () -> Unit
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
            KlickTextField(
                value = state.input,
                onValueChange = { onEvent(BiliCoverUiEvent.OnInputChange(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.bili_cover_input_label),
                placeholder = stringResource(R.string.bili_cover_input_hint),
                singleLine = false,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(onSearch = { onEvent(BiliCoverUiEvent.OnFetch) }),
                trailingIcon = {
                    if (state.input.isBlank()) {
                        KlickIconButton(
                            icon = Icons.Rounded.ContentPaste,
                            contentDescription = stringResource(R.string.bili_cover_paste),
                            size = 28.dp,
                            iconSize = 16.dp,
                            backgroundColor = colors.canvas,
                            onClick = onPasteFromClipboard
                        )
                    } else {
                        KlickIconButton(
                            icon = Icons.Rounded.Clear,
                            contentDescription = stringResource(R.string.bili_cover_clear_input),
                            size = 28.dp,
                            iconSize = 16.dp,
                            backgroundColor = colors.canvas,
                            onClick = { onEvent(BiliCoverUiEvent.OnInputChange("")) }
                        )
                    }
                }
            )

            KlickButton(
                text = stringResource(
                    if (state.isLoading) R.string.bili_cover_fetching else R.string.bili_cover_fetch
                ),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Coral,
                enabled = state.canFetch,
                loading = state.isLoading,
                leadingIcon = Icons.Rounded.PhotoLibrary,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                onClick = { onEvent(BiliCoverUiEvent.OnFetch) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentQueriesCard(
    queries: List<String>,
    onSelect: (String) -> Unit,
    onClear: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickText(
                    text = stringResource(R.string.bili_cover_recent),
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface
                )
                KlickButton(
                    text = stringResource(R.string.bili_cover_recent_clear),
                    variant = KlickButtonVariant.Ghost,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    onClick = onClear
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                queries.forEach { query ->
                    KlickChip(
                        label = query,
                        selected = false,
                        selectedAccent = KlickAccent.Coral,
                        onClick = { onSelect(query) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultSection(
    result: BiliCoverResult,
    onPreview: (Int) -> Unit,
    onSaveAll: () -> Unit,
    onCopyLink: (String) -> Unit,
    onOpenPage: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val cardTitle = result.title.ifBlank { stringResource(result.target.type.labelRes) }
    val primaryCopyAction = result.covers.firstOrNull()?.let { firstCover ->
        { onCopyLink(firstCover.url) }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
    ) {
        KlickResultCard(
            title = cardTitle,
            onCopy = primaryCopyAction,
            onExport = onSaveAll
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)
            ) {
                KlickStatusBadge(
                    text = stringResource(result.target.type.labelRes),
                    accent = KlickAccent.Coral
                )
                result.statusRes?.let { statusRes ->
                    KlickStatusBadge(
                        text = stringResource(statusRes),
                        accent = KlickAccent.Mint
                    )
                }
                KlickStatusBadge(
                    text = result.target.identifier,
                    backgroundColor = colors.surface
                )
            }

            if (result.author.isNotBlank()) {
                Spacer(modifier = Modifier.height(spacing.gutterXs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KlickIcon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = colors.onSurfaceMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    KlickText(
                        text = result.author,
                        style = KlickTextStyle.BodyMedium,
                        muted = true,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (result.meta.isNotEmpty()) {
                Spacer(modifier = Modifier.height(spacing.gutterXs))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    result.meta.forEach { item ->
                        KlickSurface(
                            shape = KlickTheme.shapes.small,
                            backgroundColor = colors.surface,
                            borderColor = colors.outline,
                            shadowEnabled = false,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                KlickText(
                                    text = stringResource(item.labelRes),
                                    style = KlickTextStyle.LabelSmall,
                                    muted = true
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                KlickText(
                                    text = item.value,
                                    style = KlickTextStyle.LabelMedium,
                                    color = colors.onSurface,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.gutterSm))
            CoverGrid(covers = result.covers, onPreview = onPreview, onCopyLink = onCopyLink)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            KlickButton(
                text = stringResource(
                    if (result.covers.size > 1) R.string.bili_cover_save_all
                    else R.string.bili_cover_save
                ),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Coral,
                leadingIcon = Icons.Rounded.Save,
                modifier = Modifier.weight(1f),
                onClick = onSaveAll
            )

            KlickButton(
                text = stringResource(R.string.bili_cover_open_source),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                modifier = Modifier.weight(1f),
                onClick = onOpenPage
            )
        }
    }
}

@Composable
private fun CoverGrid(
    covers: List<BiliCoverAsset>,
    onPreview: (Int) -> Unit,
    onCopyLink: (String) -> Unit
) {
    val spacing = KlickTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
        covers.chunked(2).forEachIndexed { rowIndex, rowCovers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                rowCovers.forEachIndexed { columnIndex, cover ->
                    val index = rowIndex * 2 + columnIndex
                    CoverTile(
                        cover = cover,
                        modifier = Modifier.weight(1f),
                        onPreview = { onPreview(index) },
                        onCopyLink = { onCopyLink(cover.url) }
                    )
                }
                if (rowCovers.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CoverTile(
    cover: BiliCoverAsset,
    modifier: Modifier = Modifier,
    onPreview: () -> Unit,
    onCopyLink: () -> Unit
) {
    val colors = KlickTheme.colors

    KlickSurface(
        modifier = modifier.aspectRatio(16f / 9f),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        shadowEnabled = false,
        onClick = onPreview,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(cover.url)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            KlickStatusBadge(
                text = if (cover.labelArg > 0) {
                    stringResource(cover.labelRes, cover.labelArg)
                } else {
                    stringResource(cover.labelRes)
                },
                backgroundColor = colors.surface,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            )

            KlickIconButton(
                icon = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.bili_cover_copy_link),
                size = 30.dp,
                iconSize = 15.dp,
                shape = CircleShape,
                backgroundColor = colors.surface,
                onClick = onCopyLink,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            )
        }
    }
}

@Composable
private fun EmptyHint() {
    KlickEmptyState(
        title = stringResource(R.string.bili_cover_empty_title),
        subtitle = stringResource(R.string.bili_cover_empty_desc),
        icon = Icons.Rounded.PhotoLibrary,
        accent = KlickAccent.Coral
    )
}

@Composable
private fun LoadingCard() {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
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
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                KlickSkeletonBox(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(20.dp),
                    shape = RoundedCornerShape(6.dp),
                    borderWidth = 1.dp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                    KlickSkeletonBox(
                        modifier = Modifier
                            .width(68.dp)
                            .height(24.dp),
                        shape = CircleShape,
                        borderWidth = 1.dp
                    )
                    KlickSkeletonBox(
                        modifier = Modifier
                            .width(88.dp)
                            .height(24.dp),
                        shape = CircleShape,
                        borderWidth = 1.dp
                    )
                }
                KlickSkeletonText(
                    lines = 2,
                    lastLineWidthFraction = 0.55f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    repeat(2) {
                        KlickSkeletonBox(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(16f / 9f),
                            shape = KlickTheme.shapes.medium
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            repeat(2) {
                KlickSkeletonBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = KlickTheme.shapes.medium
                )
            }
        }
    }
}

@Composable
private fun ErrorCard(
    messageRes: Int,
    detail: String?,
    onRetry: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterXl)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickIconBadge(
                icon = Icons.Rounded.ErrorOutline,
                accent = KlickAccent.Coral,
                size = 48.dp,
                iconSize = 24.dp,
                bordered = true
            )
            KlickText(
                text = stringResource(messageRes),
                style = KlickTextStyle.TitleMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )
            if (!detail.isNullOrBlank()) {
                KlickText(
                    text = detail,
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    textAlign = TextAlign.Center
                )
            }
            KlickButton(
                text = stringResource(R.string.bili_cover_retry),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.Refresh,
                onClick = onRetry
            )
        }
    }
}

@Composable
private fun BiliCoverHelpDialog(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    val spacing = KlickTheme.spacing

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.bili_cover_help_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.bili_cover_help_confirm),
            showDismissButton = false,
            confirmAccent = KlickAccent.Coral,
            onConfirm = onDismiss,
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
            KlickText(
                text = stringResource(R.string.bili_cover_help_content),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )
            KlickText(
                text = stringResource(R.string.bili_cover_help_types),
                style = KlickTextStyle.LabelSmall,
                muted = true
            )
        }
    }
}

private fun resolveBiliCoverToastTone(@StringRes messageRes: Int?): KlickToastTone = when (messageRes) {
    R.string.bili_cover_saved,
    R.string.bili_cover_saved_count,
    R.string.bili_cover_copied -> KlickToastTone.Success
    R.string.bili_cover_saved_partial,
    R.string.bili_cover_error_empty_input -> KlickToastTone.Warning
    R.string.bili_cover_save_failed -> KlickToastTone.Error
    else -> KlickToastTone.Default
}

private fun openWebPage(
    context: Context,
    url: String,
    onError: (String) -> Unit
) {
    val errorText = context.getString(R.string.bili_cover_error_browser)
    if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) {
        onError(errorText)
        return
    }
    try {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(url))
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            onError(errorText)
        }
    }
}
