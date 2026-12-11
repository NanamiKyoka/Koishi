package com.nanami.koishi.feature.tools.screen_test.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.screen_test.engine.BorderGridStyle
import kotlin.math.min
import kotlinx.coroutines.delay

@Composable
fun BorderGridTestCanvas(
    style: BorderGridStyle,
    onNextStyle: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHint by remember { mutableStateOf(true) }
    val latestOnNext by rememberUpdatedState(onNextStyle)
    val latestOnExit by rememberUpdatedState(onExit)

    LaunchedEffect(style) {
        showHint = true
        delay(1700L)
        showHint = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { latestOnNext() },
                    onDoubleTap = { latestOnExit() }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val isLightBg = style == BorderGridStyle.WHITE_GRID_DIAGONAL
            val bgColor = if (isLightBg) Color.White else Color(0xFF06080C)
            val gridColor = if (isLightBg) Color(0x55000000) else Color(0x55FFFFFF)
            val diagonalColor = if (isLightBg) Color(0xFF2962FF) else Color(0xFF00E5FF)
            val outerBorderColor = if (isLightBg) Color(0xFFFF1744) else Color.White
            val innerColorA = if (isLightBg) Color(0xFF00C853) else Color(0xFF00E5FF)
            val innerColorB = if (isLightBg) Color(0xFF000000) else Color(0xFFFFD740)

            drawRect(color = bgColor)

            val w = size.width
            val h = size.height

            if (style != BorderGridStyle.EDGE_RULER_ONLY) {
                val cellSize = (min(w, h) / 10f).coerceAtLeast(36f)
                var x = cellSize
                while (x < w) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f
                    )
                    x += cellSize
                }
                var y = cellSize
                while (y < h) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                    y += cellSize
                }

                drawLine(
                    color = diagonalColor,
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                    strokeWidth = 1.5f
                )
                drawLine(
                    color = diagonalColor,
                    start = Offset(w, 0f),
                    end = Offset(0f, h),
                    strokeWidth = 1.5f
                )
            }

            val center = Offset(w / 2f, h / 2f)
            val minDim = min(w, h)
            drawCircle(
                color = diagonalColor,
                radius = minDim * 0.16f,
                center = center,
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = diagonalColor.copy(alpha = 0.7f),
                radius = minDim * 0.32f,
                center = center,
                style = Stroke(width = 1.5f)
            )
            drawLine(
                color = diagonalColor,
                start = Offset(center.x - 24f, center.y),
                end = Offset(center.x + 24f, center.y),
                strokeWidth = 2f
            )
            drawLine(
                color = diagonalColor,
                start = Offset(center.x, center.y - 24f),
                end = Offset(center.x, center.y + 24f),
                strokeWidth = 2f
            )

            if (w > 2f && h > 2f) {
                drawRect(
                    color = outerBorderColor,
                    topLeft = Offset(0.5f, 0.5f),
                    size = Size(w - 1f, h - 1f),
                    style = Stroke(width = 1f)
                )
            }
            if (w > 8f && h > 8f) {
                drawRect(
                    color = innerColorA,
                    topLeft = Offset(3.5f, 3.5f),
                    size = Size(w - 7f, h - 7f),
                    style = Stroke(width = 1.5f)
                )
            }
            if (w > 16f && h > 16f) {
                drawRect(
                    color = innerColorB,
                    topLeft = Offset(7.5f, 7.5f),
                    size = Size(w - 15f, h - 15f),
                    style = Stroke(width = 1.5f)
                )
            }

            val tickLen = 28.dp.toPx()
            val cornerInset = 10f
            val cornerStroke = 3f
            drawLine(outerBorderColor, Offset(cornerInset, cornerInset), Offset(cornerInset + tickLen, cornerInset), cornerStroke)
            drawLine(outerBorderColor, Offset(cornerInset, cornerInset), Offset(cornerInset, cornerInset + tickLen), cornerStroke)

            drawLine(outerBorderColor, Offset(w - cornerInset, cornerInset), Offset(w - cornerInset - tickLen, cornerInset), cornerStroke)
            drawLine(outerBorderColor, Offset(w - cornerInset, cornerInset), Offset(w - cornerInset, cornerInset + tickLen), cornerStroke)

            drawLine(outerBorderColor, Offset(cornerInset, h - cornerInset), Offset(cornerInset + tickLen, h - cornerInset), cornerStroke)
            drawLine(outerBorderColor, Offset(cornerInset, h - cornerInset), Offset(cornerInset, h - cornerInset - tickLen), cornerStroke)

            drawLine(outerBorderColor, Offset(w - cornerInset, h - cornerInset), Offset(w - cornerInset - tickLen, h - cornerInset), cornerStroke)
            drawLine(outerBorderColor, Offset(w - cornerInset, h - cornerInset), Offset(w - cornerInset, h - cornerInset - tickLen), cornerStroke)
        }

        AnimatedVisibility(
            visible = showHint,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 48.dp)
        ) {
            KlickSurface(
                shape = CircleShape,
                backgroundColor = Color(0xCC16181D),
                contentColor = Color.White,
                borderColor = Color.White.copy(alpha = 0.28f),
                shadowEnabled = false,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    KlickText(
                        text = stringResource(borderStyleLabelRes(style)),
                        style = KlickTextStyle.LabelLarge,
                        color = Color.White
                    )
                    KlickText(
                        text = stringResource(R.string.screen_test_grid_hint),
                        style = KlickTextStyle.LabelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

private fun borderStyleLabelRes(style: BorderGridStyle): Int = when (style) {
    BorderGridStyle.FULL_GRID_DIAGONAL -> R.string.screen_test_grid_style_dark
    BorderGridStyle.WHITE_GRID_DIAGONAL -> R.string.screen_test_grid_style_light
    BorderGridStyle.EDGE_RULER_ONLY -> R.string.screen_test_grid_style_edge_only
}
