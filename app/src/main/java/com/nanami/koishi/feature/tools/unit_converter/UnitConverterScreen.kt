package com.nanami.koishi.feature.tools.unit_converter

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.components.navigation.KlickScaffold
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
import com.nanami.koishi.feature.tools.unit_converter.engine.UnitCategory
import com.nanami.koishi.feature.tools.unit_converter.engine.UnitConverterCatalog
import com.nanami.koishi.feature.tools.unit_converter.engine.UnitDefinition
import kotlinx.coroutines.launch

@Composable
fun UnitConverterRoute(
    viewModel: UnitConverterViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(uiState.copiedText) {
        if (uiState.copiedText.isNotEmpty()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("unit_converter", uiState.copiedText))
        }
    }

    UnitConverterScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun UnitConverterScreen(
    uiState: UnitConverterUiState,
    onEvent: (UnitConverterUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val message = uiState.messageRes?.let { stringResource(it) }
    var cachedTarget by remember { mutableStateOf<UnitPickerTarget?>(null) }

    if (uiState.pickerTarget != null) {
        cachedTarget = uiState.pickerTarget
    }

    LaunchedEffect(message) {
        if (message != null) {
            onEvent(UnitConverterUiEvent.OnMessageShown)
            coroutineScope.launch {
                toastHost?.showToast(message = message, tone = KlickToastTone.Success)
            }
        }
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.unit_converter_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back)
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 840.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.pageMargin,
                    end = spacing.pageMargin,
                    top = spacing.gutterSm,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                item(key = "categories") {
                    CategoryRow(
                        selected = uiState.category,
                        onSelected = { onEvent(UnitConverterUiEvent.OnCategorySelected(it)) }
                    )
                }
                item(key = "converter") {
                    ConverterCard(uiState = uiState, onEvent = onEvent)
                }
                item(key = "result") {
                    ResultCard(uiState = uiState, onEvent = onEvent)
                }
                if (uiState.category == UnitCategory.DATA) {
                    item(key = "data-note") {
                        KlickText(
                            text = stringResource(R.string.unit_converter_data_note),
                            style = KlickTextStyle.LabelSmall,
                            muted = true,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }

    cachedTarget?.let { target ->
        UnitPickerSheet(
            visible = uiState.pickerTarget != null,
            category = uiState.category,
            selectedUnitId = if (target == UnitPickerTarget.FROM) uiState.fromUnit.id else uiState.toUnit.id,
            onSelect = { onEvent(UnitConverterUiEvent.OnUnitSelected(target, it)) },
            onDismiss = { onEvent(UnitConverterUiEvent.OnDismissPicker) }
        )
    }
}

@Composable
private fun CategoryRow(
    selected: UnitCategory,
    onSelected: (UnitCategory) -> Unit
) {
    val shadowOffset = KlickTheme.elevation.shadowOffset

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm),
        contentPadding = PaddingValues(top = 2.dp, end = shadowOffset, bottom = shadowOffset)
    ) {
        items(UnitCategory.entries, key = { it.id }) { category ->
            KlickChip(
                label = stringResource(category.titleRes),
                selected = category == selected,
                selectedAccent = KlickAccent.ElectricPurple,
                onClick = { onSelected(category) }
            )
        }
    }
}

@Composable
private fun ConverterCard(
    uiState: UnitConverterUiState,
    onEvent: (UnitConverterUiEvent) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickTextField(
                value = uiState.input,
                onValueChange = { onEvent(UnitConverterUiEvent.OnInputChange(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.unit_converter_input_label),
                singleLine = true,
                isError = uiState.inputErrorRes != null,
                supportingText = uiState.inputErrorRes?.let { stringResource(it) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UnitSelectorButton(
                    label = stringResource(R.string.unit_converter_from),
                    unit = uiState.fromUnit,
                    onClick = { onEvent(UnitConverterUiEvent.OnOpenPicker(UnitPickerTarget.FROM)) },
                    modifier = Modifier.weight(1f)
                )
                KlickIconButton(
                    icon = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.unit_converter_swap),
                    backgroundColor = colors.accents.yellow,
                    onClick = { onEvent(UnitConverterUiEvent.OnSwapUnits) }
                )
                UnitSelectorButton(
                    label = stringResource(R.string.unit_converter_to),
                    unit = uiState.toUnit,
                    onClick = { onEvent(UnitConverterUiEvent.OnOpenPicker(UnitPickerTarget.TO)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun UnitSelectorButton(
    label: String,
    unit: UnitDefinition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    KlickSurface(
        modifier = modifier,
        shape = KlickTheme.shapes.medium,
        backgroundColor = KlickTheme.colors.canvas,
        shadowEnabled = false,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            KlickText(
                text = label,
                style = KlickTextStyle.LabelSmall,
                muted = true
            )
            Spacer(modifier = Modifier.height(4.dp))
            KlickText(
                text = stringResource(unit.nameRes),
                style = KlickTextStyle.TitleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            KlickText(
                text = unit.symbol,
                style = KlickTextStyle.LabelSmall,
                muted = true,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ResultCard(
    uiState: UnitConverterUiState,
    onEvent: (UnitConverterUiEvent) -> Unit
) {
    KlickResultCard(
        title = stringResource(R.string.unit_converter_result),
        onCopy = if (uiState.resultText.isNotEmpty()) {
            { onEvent(UnitConverterUiEvent.OnCopy) }
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            KlickText(
                text = uiState.resultText.ifEmpty { "—" },
                style = KlickTextStyle.HeadlineMedium,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(KlickTheme.spacing.gutterSm))
            KlickText(
                text = uiState.toUnit.symbol,
                style = KlickTextStyle.TitleMedium,
                muted = true
            )
        }
        if (uiState.reverseText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            KlickText(
                text = "1 ${uiState.toUnit.symbol} = ${uiState.reverseText} ${uiState.fromUnit.symbol}",
                style = KlickTextStyle.BodyMedium,
                muted = true
            )
        }
    }
}

@Composable
private fun UnitPickerSheet(
    visible: Boolean,
    category: UnitCategory,
    selectedUnitId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember(visible) { mutableStateOf("") }
    val context = LocalContext.current
    val filteredUnits = remember(category, query) {
        UnitConverterCatalog.units(category).filter { unit ->
            query.isBlank() ||
                context.getString(unit.nameRes).contains(query, ignoreCase = true) ||
                unit.symbol.contains(query, ignoreCase = true)
        }
    }

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.unit_converter_select_unit)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm)
        ) {
            KlickTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.unit_converter_search_unit),
                leadingIcon = {
                    KlickIcon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true
            )
            if (filteredUnits.isEmpty()) {
                KlickEmptyState(
                    subtitle = stringResource(R.string.unit_converter_no_unit),
                    accent = KlickAccent.ElectricPurple,
                    bordered = false
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(
                        end = KlickTheme.elevation.shadowOffset,
                        bottom = KlickTheme.spacing.gutterMd
                    ),
                    verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm)
                ) {
                    items(filteredUnits, key = { it.id }) { unit ->
                        val isSelected = unit.id == selectedUnitId
                        KlickListItem(
                            headline = stringResource(unit.nameRes),
                            supportingText = unit.symbol,
                            selected = isSelected,
                            accent = KlickAccent.ElectricPurple,
                            trailing = if (isSelected) {
                                {
                                    KlickIcon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = { onSelect(unit.id) }
                        )
                    }
                }
            }
        }
    }
}
