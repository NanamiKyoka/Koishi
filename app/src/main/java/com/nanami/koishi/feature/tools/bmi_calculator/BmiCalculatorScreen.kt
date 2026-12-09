package com.nanami.koishi.feature.tools.bmi_calculator

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.nanami.koishi.core.designsystem.component.KoishiShadowSafeAnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.MonitorWeight
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSectionHeader
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickMotion
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.bmi_calculator.components.BmiCategoryChip
import com.nanami.koishi.feature.tools.bmi_calculator.components.BmiChartLegend
import com.nanami.koishi.feature.tools.bmi_calculator.components.BmiClearAllDialog
import com.nanami.koishi.feature.tools.bmi_calculator.components.BmiRecordItem
import com.nanami.koishi.feature.tools.bmi_calculator.components.BmiScaleGauge
import com.nanami.koishi.feature.tools.bmi_calculator.components.BmiTrendChart
import com.nanami.koishi.feature.tools.bmi_calculator.components.rememberBmiBandColors
import com.nanami.koishi.feature.tools.bmi_calculator.engine.BmiCategory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BmiCalculatorRoute(
    viewModel: BmiCalculatorViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BmiCalculatorScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun BmiCalculatorScreen(
    uiState: BmiCalculatorUiState,
    onEvent: (BmiCalculatorUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val messageText = uiState.messageRes?.let { messageRes ->
        if (uiState.messageArgs.isEmpty()) {
            stringResource(messageRes)
        } else {
            stringResource(messageRes, *uiState.messageArgs.toTypedArray())
        }
    }

    LaunchedEffect(uiState.messageRes, messageText, uiState.messageHasUndo) {
        val currentRes = uiState.messageRes
        if (currentRes == null || messageText == null) return@LaunchedEffect
        if (uiState.messageHasUndo) {
            delay(3500L)
            onEvent(BmiCalculatorUiEvent.OnDismissMessage)
        } else {
            val tone = resolveBmiToastTone(currentRes)
            onEvent(BmiCalculatorUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = messageText, tone = tone)
            }
        }
    }

    BmiClearAllDialog(
        visible = uiState.showClearConfirm,
        recordCount = uiState.trendRecords.size,
        onConfirm = { onEvent(BmiCalculatorUiEvent.OnConfirmClearAll) },
        onDismiss = { onEvent(BmiCalculatorUiEvent.OnDismissClearAll) }
    )

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.bmi_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    if (uiState.hasRecords) {
                        KlickIconButton(
                            icon = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.bmi_history_clear),
                            onClick = { onEvent(BmiCalculatorUiEvent.OnRequestClearAll) }
                        )
                    }
                }
            )
        },
        bottomBar = {
            KoishiShadowSafeAnimatedVisibility(
                visible = uiState.messageHasUndo && messageText != null,
                enter = fadeIn(animationSpec = KlickMotion.surfaceEnterSpec()) +
                    slideInVertically(animationSpec = KlickMotion.surfaceEnterSpec()) { it / 2 },
                exit = fadeOut(animationSpec = KlickMotion.surfaceExitSpec()) +
                    slideOutVertically(animationSpec = KlickMotion.surfaceExitSpec()) { it / 2 }
            ) {
                BmiUndoBar(
                    message = messageText.orEmpty(),
                    onUndo = {
                        onEvent(BmiCalculatorUiEvent.OnUndoDelete)
                        onEvent(BmiCalculatorUiEvent.OnDismissMessage)
                    },
                    onDismiss = { onEvent(BmiCalculatorUiEvent.OnDismissMessage) }
                )
            }
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 1100.dp) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = spacing.pageMargin,
                    end = spacing.pageMargin,
                    top = spacing.gutterMd,
                    bottom = spacing.gutterXl
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                item(key = "input") {
                    BmiInputCard(uiState = uiState, onEvent = onEvent)
                }

                uiState.previewCategory?.let { category ->
                    item(key = "result") {
                        BmiResultCard(uiState = uiState, category = category)
                    }
                }

                item(key = "trend") {
                    BmiTrendCard(uiState = uiState, onEvent = onEvent)
                }

                if (uiState.hasRecords) {
                    item(key = "history-header") {
                        KlickSectionHeader(
                            title = stringResource(R.string.bmi_history_title),
                            modifier = Modifier.padding(top = spacing.gutterXs),
                            trailingContent = {
                                KlickButton(
                                    text = stringResource(R.string.bmi_history_clear),
                                    variant = KlickButtonVariant.Ghost,
                                    onClick = { onEvent(BmiCalculatorUiEvent.OnRequestClearAll) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        )
                    }

                    items(
                        items = uiState.historyRecords,
                        key = { it.id }
                    ) { record ->
                        BmiRecordItem(
                            record = record,
                            isSelected = record.id == uiState.selectedRecordId,
                            onClick = { onEvent(BmiCalculatorUiEvent.OnSelectRecord(record.id)) },
                            onDelete = { onEvent(BmiCalculatorUiEvent.OnDeleteRecord(record.id)) }
                        )
                    }
                }

                item(key = "reference") {
                    BmiReferenceCard()
                }
            }
        }
    }
}

@Composable
private fun BmiUndoBar(
    message: String,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = if (colors.isDark) colors.surface else colors.primary,
        contentColor = if (colors.isDark) colors.onSurface else colors.onPrimary,
        borderColor = colors.outline,
        contentPadding = PaddingValues(horizontal = spacing.gutterLg, vertical = spacing.gutterSm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            KlickText(
                text = message,
                style = KlickTextStyle.LabelMedium,
                color = if (colors.isDark) colors.onSurface else colors.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            KlickButton(
                text = stringResource(R.string.bmi_undo),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Yellow,
                onClick = onUndo,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            )
            KlickIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.bmi_clear_cancel),
                size = 30.dp,
                iconSize = 16.dp,
                backgroundColor = colors.surface,
                onClick = onDismiss
            )
        }
    }
}

@Composable
private fun BmiInputCard(
    uiState: BmiCalculatorUiState,
    onEvent: (BmiCalculatorUiEvent) -> Unit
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
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
                KlickTextField(
                    value = uiState.heightInput,
                    onValueChange = { onEvent(BmiCalculatorUiEvent.OnHeightChange(it)) },
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.bmi_height_label),
                    placeholder = "170",
                    isError = uiState.heightError,
                    trailingIcon = {
                        KlickText(
                            text = stringResource(R.string.bmi_unit_cm),
                            style = KlickTextStyle.LabelMedium,
                            muted = true
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    )
                )

                KlickTextField(
                    value = uiState.weightInput,
                    onValueChange = { onEvent(BmiCalculatorUiEvent.OnWeightChange(it)) },
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.bmi_weight_label),
                    placeholder = "65",
                    isError = uiState.weightError,
                    trailingIcon = {
                        KlickText(
                            text = stringResource(R.string.bmi_unit_kg),
                            style = KlickTextStyle.LabelMedium,
                            muted = true
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    )
                )
            }

            KlickButton(
                text = stringResource(R.string.bmi_save_record),
                onClick = { onEvent(BmiCalculatorUiEvent.OnSaveRecord) },
                variant = KlickButtonVariant.Primary,
                leadingIcon = Icons.Rounded.Add,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BmiResultCard(
    uiState: BmiCalculatorUiState,
    category: BmiCategory
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val bandColors = rememberBmiBandColors()

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            KlickText(
                text = stringResource(R.string.bmi_current_label),
                style = KlickTextStyle.LabelMedium,
                muted = true
            )

            Spacer(modifier = Modifier.height(spacing.gutterXs))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                KlickText(
                    text = uiState.previewBmiText,
                    style = KlickTextStyle.HeadlineLarge,
                    color = bandColors.textOf(category),
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
                BmiCategoryChip(category = category, emphasized = true)
            }

            Spacer(modifier = Modifier.height(spacing.gutterLg))

            BmiScaleGauge(
                fraction = uiState.gaugeFraction,
                category = category,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(spacing.gutterMd))

            Row(verticalAlignment = Alignment.CenterVertically) {
                KlickIcon(
                    imageVector = Icons.Rounded.MonitorWeight,
                    contentDescription = null,
                    tint = colors.onSurfaceMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(spacing.gutterXs))
                KlickText(
                    text = stringResource(
                        R.string.bmi_healthy_weight,
                        uiState.healthyWeightMinText,
                        uiState.healthyWeightMaxText
                    ),
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }

            val hintRes = uiState.healthyHintRes
            if (hintRes != null) {
                Spacer(modifier = Modifier.height(spacing.gutterXs))
                KlickText(
                    text = if (uiState.healthyHintArgs.isEmpty()) {
                        stringResource(hintRes)
                    } else {
                        stringResource(hintRes, *uiState.healthyHintArgs.toTypedArray())
                    },
                    style = KlickTextStyle.LabelMedium,
                    color = colors.onSurface
                )
            }
        }
    }
}

@Composable
private fun BmiTrendCard(
    uiState: BmiCalculatorUiState,
    onEvent: (BmiCalculatorUiEvent) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = spacing.gutterLg,
                        end = spacing.gutterMd,
                        top = spacing.gutterLg,
                        bottom = if (uiState.hasRecords) spacing.gutterXs else spacing.gutterSm
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    KlickText(
                        text = stringResource(R.string.bmi_trend_title),
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface
                    )
                    if (uiState.hasRecords) {
                        val selected = uiState.selectedRecord
                        KlickText(
                            text = if (selected != null) {
                                stringResource(
                                    R.string.bmi_trend_selected,
                                    selected.timeText,
                                    selected.bmiText
                                )
                            } else {
                                stringResource(R.string.bmi_trend_count, uiState.trendRecords.size)
                            },
                            style = KlickTextStyle.LabelSmall,
                            muted = true
                        )
                    }
                }

                if (uiState.selectedRecord != null) {
                    KlickIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.bmi_trend_clear_selection),
                        size = 32.dp,
                        iconSize = 16.dp,
                        backgroundColor = colors.canvas,
                        onClick = { onEvent(BmiCalculatorUiEvent.OnClearSelection) }
                    )
                }
            }

            if (uiState.hasRecords) {
                BmiTrendChart(
                    records = uiState.trendRecords,
                    selectedRecordId = uiState.selectedRecordId,
                    onSelectRecord = { onEvent(BmiCalculatorUiEvent.OnSelectRecord(it)) },
                    modifier = Modifier.padding(horizontal = spacing.gutterSm, vertical = spacing.gutterXs)
                )

                BmiChartLegend(
                    modifier = Modifier.padding(
                        start = spacing.gutterLg,
                        end = spacing.gutterLg,
                        top = spacing.gutterXs,
                        bottom = spacing.gutterLg
                    )
                )
            } else {
                KlickEmptyState(
                    title = stringResource(R.string.bmi_empty_title),
                    subtitle = stringResource(R.string.bmi_empty_desc),
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    accent = KlickAccent.ElectricPurple,
                    bordered = false
                )
            }
        }
    }
}

@Composable
private fun BmiReferenceCard() {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val bandColors = rememberBmiBandColors()

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            KlickText(
                text = stringResource(R.string.bmi_reference_title),
                style = KlickTextStyle.TitleMedium,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(spacing.gutterXs))
            KlickText(
                text = stringResource(R.string.bmi_reference_note),
                style = KlickTextStyle.LabelSmall,
                muted = true
            )

            Spacer(modifier = Modifier.height(spacing.gutterMd))

            BmiCategory.entries.forEachIndexed { index, category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.gutterSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(bandColors.of(category))
                            .border(1.dp, colors.outline, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(spacing.gutterSm))
                    KlickText(
                        text = stringResource(category.labelRes),
                        style = KlickTextStyle.BodyMedium,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    KlickText(
                        text = stringResource(category.rangeRes()),
                        style = KlickTextStyle.BodyMedium,
                        muted = true,
                        fontFamily = FontFamily.Monospace
                    )
                }
                if (index < BmiCategory.entries.lastIndex) {
                    KlickDivider(
                        thickness = 1.dp,
                        color = colors.outline.copy(alpha = 0.2f)
                    )
                }
            }
        }
    }
}

private fun resolveBmiToastTone(messageRes: Int): KlickToastTone = when (messageRes) {
    R.string.bmi_saved_done,
    R.string.bmi_undo_done,
    R.string.bmi_cleared_done -> KlickToastTone.Success

    R.string.bmi_invalid_height,
    R.string.bmi_invalid_weight -> KlickToastTone.Warning

    else -> KlickToastTone.Default
}

private fun BmiCategory.rangeRes(): Int = when (this) {
    BmiCategory.UNDERWEIGHT -> R.string.bmi_range_underweight
    BmiCategory.NORMAL -> R.string.bmi_range_normal
    BmiCategory.OVERWEIGHT -> R.string.bmi_range_overweight
    BmiCategory.OBESE -> R.string.bmi_range_obese
}
