package com.nanami.koishi.feature.tools.grid_split

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.navigation.KlickScaffold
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
import com.nanami.koishi.core.image.crop.rememberCropImageLauncher
import kotlinx.coroutines.launch
import kotlin.math.min

@Composable
fun GridSplitRoute(
    viewModel: GridSplitViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val userMessage = uiState.userMessage

    LaunchedEffect(userMessage) {
        if (userMessage != null) {
            val tone = resolveGridSplitToastTone(context, userMessage)
            viewModel.onEvent(GridSplitUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    GridSplitScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun GridSplitScreen(
    state: GridSplitUiState,
    onEvent: (GridSplitUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    val cropLauncher = rememberCropImageLauncher { uri ->
        onEvent(GridSplitUiEvent.OnImageSelected(uri))
    }

    val launchImagePicker = {
        val isSquare = state.mode == GridSplitMode.SQUARE
        cropLauncher.launch(
            isSquare = isSquare,
            target = if (isSquare) "grid_square" else "grid_custom"
        )
    }

    val squareLabel = stringResource(R.string.grid_split_tab_square)
    val customLabel = stringResource(R.string.grid_split_tab_custom)

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.grid_split_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    if (state.previewBitmap != null) {
                        KlickIconButton(
                            icon = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = stringResource(R.string.grid_split_change_image),
                            onClick = launchImagePicker
                        )
                        KlickIconButton(
                            icon = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.grid_split_clear_image),
                            backgroundColor = colors.accents.coral,
                            onClick = { onEvent(GridSplitUiEvent.OnClearImage) }
                        )
                    }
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
                KlickSegmentedControl(
                    options = GridSplitMode.entries,
                    selectedOption = state.mode,
                    onOptionSelected = { onEvent(GridSplitUiEvent.OnModeChanged(it)) },
                    optionLabel = { mode ->
                        when (mode) {
                            GridSplitMode.SQUARE -> squareLabel
                            GridSplitMode.CUSTOM -> customLabel
                        }
                    },
                    accent = KlickAccent.Coral,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.previewBitmap == null) {
                        KlickEmptyState(
                            title = stringResource(R.string.grid_split_empty_title),
                            icon = Icons.Rounded.GridView,
                            accent = KlickAccent.Coral,
                            actionText = stringResource(R.string.grid_split_select_image),
                            onAction = launchImagePicker
                        )
                    } else {
                        GridImageWithOverlay(
                            state = state,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                GridControlPanel(
                    state = state,
                    onEvent = onEvent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm)
                )
            }
        }
    }
}

@Composable
private fun GridImageWithOverlay(
    state: GridSplitUiState,
    modifier: Modifier = Modifier
) {
    val bitmap = state.previewBitmap ?: return
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val colors = KlickTheme.colors
    val elevation = KlickTheme.elevation
    val frameShape = KlickTheme.shapes.medium

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val maxW = maxWidth
        val maxH = maxHeight

        val (frameW, frameH, rows, cols) = when (state.mode) {
            GridSplitMode.SQUARE -> {
                val side = min(maxW.value, maxH.value).dp * 0.96f
                Quadruple(side, side, state.squareGridN, state.squareGridN)
            }
            GridSplitMode.CUSTOM -> {
                val imgAspect = if (state.imageHeight > 0) {
                    state.imageWidth.toFloat() / state.imageHeight.toFloat()
                } else 1.0f

                val availableAspect = maxW.value / maxH.value
                val (w, h) = if (availableAspect > imgAspect) {
                    val computedH = maxH.value * 0.96f
                    (computedH * imgAspect).dp to computedH.dp
                } else {
                    val computedW = maxW.value * 0.96f
                    computedW.dp to (computedW / imgAspect).dp
                }
                Quadruple(w, h, state.customRows, state.customCols)
            }
        }

        Box(
            modifier = Modifier
                .size(frameW, frameH)
                .clip(frameShape)
                .border(
                    width = elevation.borderWidth,
                    color = colors.outline,
                    shape = frameShape
                )
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = if (state.mode == GridSplitMode.SQUARE) ContentScale.Crop else ContentScale.FillBounds
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasW = size.width
                val canvasH = size.height

                val pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                val primaryLineColor = Color.White
                val shadowLineColor = Color.Black.copy(alpha = 0.5f)

                drawRect(
                    color = shadowLineColor,
                    topLeft = Offset.Zero,
                    size = Size(canvasW, canvasH),
                    style = Stroke(width = 4.dp.toPx())
                )
                drawRect(
                    color = primaryLineColor,
                    topLeft = Offset.Zero,
                    size = Size(canvasW, canvasH),
                    style = Stroke(width = 2.dp.toPx())
                )

                for (r in 1 until rows) {
                    val y = r * (canvasH / rows)
                    drawLine(
                        color = shadowLineColor,
                        start = Offset(0f, y),
                        end = Offset(canvasW, y),
                        strokeWidth = 3.dp.toPx(),
                        pathEffect = pathEffect
                    )
                    drawLine(
                        color = primaryLineColor,
                        start = Offset(0f, y),
                        end = Offset(canvasW, y),
                        strokeWidth = 1.8.dp.toPx(),
                        pathEffect = pathEffect
                    )
                }

                for (c in 1 until cols) {
                    val x = c * (canvasW / cols)
                    drawLine(
                        color = shadowLineColor,
                        start = Offset(x, 0f),
                        end = Offset(x, canvasH),
                        strokeWidth = 3.dp.toPx(),
                        pathEffect = pathEffect
                    )
                    drawLine(
                        color = primaryLineColor,
                        start = Offset(x, 0f),
                        end = Offset(x, canvasH),
                        strokeWidth = 1.8.dp.toPx(),
                        pathEffect = pathEffect
                    )
                }
            }
        }
    }
}

@Composable
private fun GridControlPanel(
    state: GridSplitUiState,
    onEvent: (GridSplitUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier,
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(horizontal = spacing.gutterLg, vertical = spacing.gutterLg)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            when (state.mode) {
                GridSplitMode.SQUARE -> {
                    SquareModeControls(
                        squareGridN = state.squareGridN,
                        totalSlices = state.totalSquareSlices,
                        onNChanged = { onEvent(GridSplitUiEvent.OnSquareGridNChanged(it)) }
                    )
                }
                GridSplitMode.CUSTOM -> {
                    CustomModeControls(
                        rows = state.customRows,
                        cols = state.customCols,
                        totalSlices = state.totalCustomSlices,
                        onRowsChanged = { onEvent(GridSplitUiEvent.OnCustomRowsChanged(it)) },
                        onColsChanged = { onEvent(GridSplitUiEvent.OnCustomColsChanged(it)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.gutterLg))

            KlickButton(
                text = stringResource(
                    if (state.isProcessing) R.string.grid_split_processing else R.string.grid_split_btn_crop
                ),
                onClick = { onEvent(GridSplitUiEvent.OnExecuteCrop) },
                variant = KlickButtonVariant.Primary,
                enabled = state.previewBitmap != null && !state.isProcessing,
                loading = state.isProcessing,
                leadingIcon = Icons.Rounded.Crop,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SquareModeControls(
    squareGridN: Int,
    totalSlices: Int,
    onNChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = spacing.gutterSm)
        ) {
            KlickText(
                text = stringResource(R.string.grid_split_square_n_label),
                style = KlickTextStyle.TitleMedium,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            KlickText(
                text = stringResource(R.string.grid_split_square_summary, squareGridN, totalSlices),
                style = KlickTextStyle.LabelMedium,
                color = colors.primary
            )
        }

        StepperRow(
            value = squareGridN,
            min = 2,
            max = 8,
            label = "${squareGridN}x${squareGridN}",
            onValueChange = onNChanged
        )
    }
}

@Composable
private fun CustomModeControls(
    rows: Int,
    cols: Int,
    totalSlices: Int,
    onRowsChanged: (Int) -> Unit,
    onColsChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickSurface(
                modifier = Modifier.weight(1f),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    KlickText(
                        text = stringResource(R.string.grid_split_custom_rows_label),
                        style = KlickTextStyle.LabelMedium,
                        muted = true
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    StepperRow(
                        value = rows,
                        min = 2,
                        max = 8,
                        label = "$rows",
                        onValueChange = onRowsChanged
                    )
                }
            }

            KlickSurface(
                modifier = Modifier.weight(1f),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    KlickText(
                        text = stringResource(R.string.grid_split_custom_cols_label),
                        style = KlickTextStyle.LabelMedium,
                        muted = true
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    StepperRow(
                        value = cols,
                        min = 2,
                        max = 8,
                        label = "$cols",
                        onValueChange = onColsChanged
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        KlickText(
            text = stringResource(R.string.grid_split_custom_summary, rows, cols, totalSlices),
            style = KlickTextStyle.LabelMedium,
            color = colors.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun StepperRow(
    value: Int,
    min: Int,
    max: Int,
    label: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        KlickIconButton(
            icon = Icons.Rounded.Remove,
            contentDescription = stringResource(R.string.grid_split_decrease),
            enabled = value > min,
            size = 36.dp,
            iconSize = 18.dp,
            onClick = { if (value > min) onValueChange(value - 1) }
        )

        KlickText(
            text = label,
            style = KlickTextStyle.TitleMedium,
            color = colors.primary,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        KlickIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.grid_split_increase),
            enabled = value < max,
            size = 36.dp,
            iconSize = 18.dp,
            onClick = { if (value < max) onValueChange(value + 1) }
        )
    }
}

private fun resolveGridSplitToastTone(context: Context, message: String): KlickToastTone = when {
    message.startsWith(context.getString(R.string.grid_split_saved_success, 0).substringBefore("0")) -> {
        KlickToastTone.Success
    }
    message.startsWith(context.getString(R.string.grid_split_saved_partial, 0, 0).substringBefore("0")) ||
        message == context.getString(R.string.grid_split_no_image) -> {
        KlickToastTone.Warning
    }
    message.startsWith(context.getString(R.string.grid_split_saved_failed, "")) ||
        message.startsWith(context.getString(R.string.grid_split_load_failed, "")) ||
        message == context.getString(R.string.grid_split_invalid_format) ||
        message == context.getString(R.string.grid_split_decode_failed) -> {
        KlickToastTone.Error
    }
    else -> KlickToastTone.Default
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
