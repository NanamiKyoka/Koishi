package com.nanami.koishi.feature.tools.currency_converter

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickFloatingActionButton
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickSearchBar
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyConstants
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyConverterCalculator
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyInfo
import kotlinx.coroutines.launch

@Composable
fun CurrencyConverterRoute(
    viewModel: CurrencyConverterViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CurrencyConverterScreen(
        uiState = uiState,
        activeCurrencyCode = viewModel.activeCurrencyCode,
        activeAmountInput = viewModel.activeAmountInput,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun CurrencyConverterScreen(
    uiState: CurrencyConverterUiState,
    onEvent: (CurrencyConverterUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    activeCurrencyCode: String = uiState.activeCurrencyCode,
    activeAmountInput: String = uiState.activeAmountInput
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    var pendingFocusCode by remember { mutableStateOf<String?>(null) }

    val message = uiState.userMessageRes?.let { res ->
        if (uiState.userMessageArgs.isNotEmpty()) {
            stringResource(res, *uiState.userMessageArgs.toTypedArray())
        } else {
            stringResource(res)
        }
    }

    LaunchedEffect(uiState.userMessageRes, message) {
        val currentRes = uiState.userMessageRes
        if (currentRes != null && message != null) {
            val tone = resolveCurrencyToastTone(currentRes)
            onEvent(CurrencyConverterUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = message, tone = tone)
            }
        }
    }

    val refreshModifier = if (uiState.isRefreshing) {
        val refreshTransition = rememberInfiniteTransition(label = "refreshRotation")
        val refreshAngle by refreshTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing)
            ),
            label = "refreshAngle"
        )
        Modifier.rotate(refreshAngle)
    } else {
        Modifier
    }

    AddCurrencyBottomSheet(
        visible = uiState.showAddCurrencySheet,
        searchQuery = uiState.searchQuery,
        activeFilter = uiState.categoryFilter,
        currencies = uiState.availableCurrencies,
        selectedCodes = uiState.selectedCurrencyCodes,
        onSearchQueryChange = { onEvent(CurrencyConverterUiEvent.OnSearchQueryChange(it)) },
        onFilterChange = { onEvent(CurrencyConverterUiEvent.OnCategoryFilterChange(it)) },
        onAddCurrency = { onEvent(CurrencyConverterUiEvent.OnAddCurrency(it)) },
        onDismiss = { onEvent(CurrencyConverterUiEvent.OnDismissAddCurrencySheet) }
    )

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.currency_converter_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.currency_converter_update_rates),
                        enabled = !uiState.isRefreshing,
                        onClick = { onEvent(CurrencyConverterUiEvent.OnRefreshRates) },
                        modifier = refreshModifier
                    )
                }
            )
        },
        floatingActionButton = {
            KlickFloatingActionButton(
                text = stringResource(R.string.currency_converter_add_currency),
                icon = Icons.Rounded.Add,
                accent = KlickAccent.Yellow,
                onClick = { onEvent(CurrencyConverterUiEvent.OnOpenAddCurrencySheet) }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 1200.dp) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(
                    start = spacing.pageMargin,
                    end = spacing.pageMargin,
                    top = spacing.gutterMd,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                if (uiState.ratesDate.isNotEmpty()) {
                    item(key = "rates-status") {
                        RatesStatusBanner(
                            ratesDate = uiState.ratesDate,
                            lastUpdatedText = uiState.lastUpdatedText
                        )
                    }
                }

                items(
                    items = uiState.rows,
                    key = { it.code }
                ) { row ->
                    val isRowActive = row.code.equals(activeCurrencyCode, ignoreCase = true)
                    val amountToCopy = if (isRowActive) activeAmountInput.ifEmpty { "0" } else row.formattedAmount
                    CurrencyCard(
                        row = row,
                        isActive = isRowActive,
                        activeAmountInput = activeAmountInput,
                        shouldRequestFocus = isRowActive && pendingFocusCode.equals(row.code, ignoreCase = true),
                        onFocusHandled = { pendingFocusCode = null },
                        canDelete = uiState.rows.size > 2,
                        onCardClick = {
                            if (!isRowActive) {
                                pendingFocusCode = row.code
                                onEvent(CurrencyConverterUiEvent.OnActiveCurrencyChange(row.code))
                            }
                        },
                        onAmountChanged = { newText ->
                            onEvent(CurrencyConverterUiEvent.OnAmountInputChange(newText))
                        },
                        onDeleteClick = {
                            onEvent(CurrencyConverterUiEvent.OnRemoveCurrency(row.code))
                        },
                        onCopyClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Currency Amount", amountToCopy))
                            onEvent(CurrencyConverterUiEvent.OnCopyAmount(amountToCopy))
                        },
                        onClearClick = {
                            onEvent(CurrencyConverterUiEvent.OnClearInput)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RatesStatusBanner(
    ratesDate: String,
    lastUpdatedText: String
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val infoText = buildString {
        append(stringResource(R.string.currency_converter_rates_date, ratesDate))
        if (lastUpdatedText.isNotEmpty()) {
            append(" · ")
            append(lastUpdatedText)
        }
    }

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        shadowEnabled = false,
        contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            KlickStatusBadge(
                text = "FX",
                accent = KlickAccent.ElectricPurple
            )
            KlickText(
                text = infoText,
                style = KlickTextStyle.LabelSmall,
                muted = true,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CurrencyCard(
    row: CurrencyConversionRow,
    isActive: Boolean,
    activeAmountInput: String,
    shouldRequestFocus: Boolean,
    onFocusHandled: () -> Unit,
    canDelete: Boolean,
    onCardClick: () -> Unit,
    onAmountChanged: (String) -> Unit,
    onDeleteClick: () -> Unit,
    onCopyClick: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val canCopy = isActive || row.formattedAmount != CurrencyConverterCalculator.MISSING_RATE_DISPLAY

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = if (isActive) colors.accents.yellow.copy(alpha = 0.14f) else colors.surface,
        borderColor = if (isActive) colors.outlineAccent else colors.outline,
        onClick = if (isActive) null else onCardClick,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (row.isPreciousMetal) {
                                colors.accents.yellow.copy(alpha = 0.45f)
                            } else {
                                colors.canvas
                            }
                        )
                        .border(KlickTheme.elevation.borderWidth, colors.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    KlickText(
                        text = row.flag,
                        style = KlickTextStyle.TitleMedium
                    )
                }

                Spacer(modifier = Modifier.width(spacing.gutterMd))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs)
                    ) {
                        KlickText(
                            text = row.code,
                            style = KlickTextStyle.TitleMedium,
                            color = colors.onSurface
                        )
                        if (row.isPreciousMetal) {
                            KlickStatusBadge(
                                text = stringResource(R.string.currency_converter_metal_badge),
                                accent = KlickAccent.Yellow
                            )
                        }
                    }
                    KlickText(
                        text = row.displayName,
                        style = KlickTextStyle.LabelSmall,
                        muted = true,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(spacing.gutterSm))

                if (isActive) {
                    val focusRequester = remember { FocusRequester() }
                    var inputSyncTick by remember { mutableIntStateOf(0) }
                    LaunchedEffect(shouldRequestFocus) {
                        if (shouldRequestFocus) {
                            withFrameNanos { }
                            runCatching { focusRequester.requestFocus() }
                            onFocusHandled()
                        }
                    }

                    @Suppress("UNUSED_EXPRESSION")
                    inputSyncTick

                    KlickTextField(
                        value = activeAmountInput,
                        onValueChange = { newText ->
                            onAmountChanged(newText)
                            if (newText != activeAmountInput) {
                                inputSyncTick++
                            }
                        },
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        trailingIcon = if (activeAmountInput.isNotEmpty()) {
                            {
                                KlickIconButton(
                                    icon = Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.currency_converter_clear_input),
                                    size = 26.dp,
                                    iconSize = 14.dp,
                                    backgroundColor = colors.canvas,
                                    onClick = onClearClick
                                )
                            }
                        } else {
                            null
                        },
                        modifier = Modifier
                            .weight(1.35f)
                            .focusRequester(focusRequester)
                    )
                } else {
                    KlickText(
                        text = row.formattedAmount,
                        style = KlickTextStyle.HeadlineLargeMobile,
                        color = colors.onSurface,
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.35f)
                    )
                }
            }

            if (row.unitRateText.isNotEmpty() || canCopy || canDelete) {
                KlickDivider(
                    thickness = 1.dp,
                    color = colors.outline.copy(alpha = 0.16f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (row.unitRateText.isNotEmpty()) {
                        KlickText(
                            text = row.unitRateText,
                            style = KlickTextStyle.LabelSmall,
                            muted = true,
                            fontFamily = FontFamily.Monospace
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs)
                    ) {
                        if (canCopy) {
                            KlickIconButton(
                                icon = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.currency_converter_copy_amount),
                                size = 32.dp,
                                iconSize = 16.dp,
                                backgroundColor = colors.canvas,
                                onClick = onCopyClick
                            )
                        }

                        if (canDelete) {
                            KlickIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.currency_converter_delete_action),
                                size = 32.dp,
                                iconSize = 16.dp,
                                backgroundColor = colors.canvas,
                                iconTint = colors.accents.coral,
                                onClick = onDeleteClick
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCurrencyBottomSheet(
    visible: Boolean,
    searchQuery: String,
    activeFilter: CurrencyCategoryFilter,
    currencies: List<CurrencyInfo>,
    selectedCodes: Set<String>,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (CurrencyCategoryFilter) -> Unit,
    onAddCurrency: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val context = LocalContext.current
    val isZh = context.resources.configuration.locales[0].language.startsWith("zh")

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.currency_converter_add_currency_title)
    ) {
        KlickSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = stringResource(R.string.currency_converter_search_placeholder),
            onClear = { onSearchQueryChange("") }
        )

        Spacer(modifier = Modifier.height(spacing.gutterSm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            KlickChip(
                label = stringResource(R.string.currency_converter_tab_all),
                selected = activeFilter == CurrencyCategoryFilter.ALL,
                selectedAccent = KlickAccent.ElectricPurple,
                onClick = { onFilterChange(CurrencyCategoryFilter.ALL) }
            )
            KlickChip(
                label = stringResource(R.string.currency_converter_tab_fiat),
                selected = activeFilter == CurrencyCategoryFilter.FIAT,
                selectedAccent = KlickAccent.ElectricPurple,
                onClick = { onFilterChange(CurrencyCategoryFilter.FIAT) }
            )
            KlickChip(
                label = stringResource(R.string.currency_converter_tab_metals),
                selected = activeFilter == CurrencyCategoryFilter.METALS,
                selectedAccent = KlickAccent.Yellow,
                onClick = { onFilterChange(CurrencyCategoryFilter.METALS) }
            )
        }

        Spacer(modifier = Modifier.height(spacing.gutterMd))

        if (currencies.isEmpty()) {
            KlickEmptyState(
                title = stringResource(R.string.currency_converter_empty_search),
                icon = Icons.Rounded.CurrencyExchange,
                accent = KlickAccent.ElectricPurple,
                bordered = false
            )
        } else {
            val shadowOffset = KlickTheme.elevation.shadowOffset
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                items(currencies, key = { it.code }) { currency ->
                    val isAdded = selectedCodes.contains(currency.code.uppercase())
                    val localizedName = CurrencyConstants.getDisplayName(currency.code, currency.name, isZh)

                    KlickSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = KlickTheme.shapes.medium,
                        backgroundColor = colors.canvas,
                        borderColor = colors.outline,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (currency.isPreciousMetal) {
                                            colors.accents.yellow.copy(alpha = 0.45f)
                                        } else {
                                            colors.surface
                                        }
                                    )
                                    .border(1.dp, colors.outline, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                KlickText(
                                    text = currency.flag,
                                    style = KlickTextStyle.TitleMedium
                                )
                            }

                            Spacer(modifier = Modifier.width(spacing.gutterMd))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs)
                                ) {
                                    KlickText(
                                        text = currency.code,
                                        style = KlickTextStyle.TitleMedium,
                                        color = colors.onSurface
                                    )
                                    if (currency.isPreciousMetal) {
                                        KlickStatusBadge(
                                            text = stringResource(R.string.currency_converter_metal_badge),
                                            accent = KlickAccent.Yellow
                                        )
                                    }
                                }
                                KlickText(
                                    text = localizedName,
                                    style = KlickTextStyle.LabelSmall,
                                    muted = true,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isAdded) {
                                KlickStatusBadge(
                                    text = stringResource(R.string.currency_converter_already_added),
                                    accent = KlickAccent.Mint,
                                    leadingIcon = Icons.Rounded.Check
                                )
                            } else {
                                KlickIconButton(
                                    icon = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.currency_converter_add_currency),
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    backgroundColor = colors.accents.yellow,
                                    onClick = { onAddCurrency(currency.code) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolveCurrencyToastTone(messageRes: Int): KlickToastTone = when (messageRes) {
    R.string.currency_converter_refresh_failed -> KlickToastTone.Error
    R.string.currency_converter_min_limit_hint -> KlickToastTone.Warning
    R.string.currency_converter_added_success,
    R.string.currency_converter_removed_success,
    R.string.currency_converter_amount_copied,
    R.string.currency_converter_refresh_success -> KlickToastTone.Success
    else -> KlickToastTone.Default
}
