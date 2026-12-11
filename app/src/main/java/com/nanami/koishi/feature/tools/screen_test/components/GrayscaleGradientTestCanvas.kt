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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.screen_test.engine.ColorPatternGenerator
import com.nanami.koishi.feature.tools.screen_test.engine.GrayscalePattern
import com.nanami.koishi.feature.tools.screen_test.engine.RgbChannel
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlinx.coroutines.delay

@Composable
fun GrayscaleGradientTestCanvas(
    pattern: GrayscalePattern,
    onNextPattern: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHint by remember { mutableStateOf(true) }
    val latestOnNext by rememberUpdatedState(onNextPattern)
    val latestOnExit by rememberUpdatedState(onExit)

    LaunchedEffect(pattern) {
        showHint = true
        delay(1700L)
        showHint = false
    }

    val grayscale16 = remember { ColorPatternGenerator.generateGrayscaleSteps(16).map { Color(it) } }
    val grayscale32 = remember { ColorPatternGenerator.generateGrayscaleSteps(32).map { Color(it) } }
    val rgbStops = remember {
        listOf(
            ColorPatternGenerator.generateChannelGradientStops(RgbChannel.RED),
            ColorPatternGenerator.generateChannelGradientStops(RgbChannel.GREEN),
            ColorPatternGenerator.generateChannelGradientStops(RgbChannel.BLUE)
        ).map { (start, end) -> Color(start) to Color(end) }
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
            when (pattern) {
                GrayscalePattern.GRAYSCALE_16 -> drawGrayscaleBands(grayscale16)
                GrayscalePattern.GRAYSCALE_32 -> drawGrayscaleBands(grayscale32)
                GrayscalePattern.RGB_GRADIENT -> {
                    val bandCount = rgbStops.size
                    rgbStops.forEachIndexed { index, (startColor, endColor) ->
                        val top = floor(index * size.height / bandCount)
                        val bottom = floor((index + 1) * size.height / bandCount)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(startColor, endColor),
                                startX = 0f,
                                endX = size.width
                            ),
                            topLeft = Offset(0f, top),
                            size = Size(size.width, (bottom - top).coerceAtLeast(1f))
                        )
                    }
                }
                GrayscalePattern.CHECKERBOARD -> {
                    val cellSize = (min(size.width, size.height) / 12f).coerceAtLeast(16f)
                    val cols = ceil(size.width / cellSize).toInt()
                    val rows = ceil(size.height / cellSize).toInt()
                    for (row in 0 until rows) {
                        val top = floor(row * cellSize)
                        val bottom = floor((row + 1) * cellSize).coerceAtMost(size.height)
                        val h = (bottom - top).coerceAtLeast(1f)
                        for (col in 0 until cols) {
                            val left = floor(col * cellSize)
                            val right = floor((col + 1) * cellSize).coerceAtMost(size.width)
                            val w = (right - left).coerceAtLeast(1f)
                            drawRect(
                                color = Color(ColorPatternGenerator.checkerboardCellColor(row, col)),
                                topLeft = Offset(left, top),
                                size = Size(w, h)
                            )
                        }
                    }
                }
            }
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
                        text = stringResource(patternLabelRes(pattern)),
                        style = KlickTextStyle.LabelLarge,
                        color = Color.White
                    )
                    KlickText(
                        text = stringResource(R.string.screen_test_grayscale_hint),
                        style = KlickTextStyle.LabelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGrayscaleBands(colors: List<Color>) {
    val count = colors.size
    if (count == 0) return
    colors.forEachIndexed { index, bandColor ->
        val top = floor(index * size.height / count)
        val bottom = floor((index + 1) * size.height / count)
        drawRect(
            color = bandColor,
            topLeft = Offset(0f, top),
            size = Size(size.width, (bottom - top).coerceAtLeast(1f))
        )
    }
}

private fun patternLabelRes(pattern: GrayscalePattern): Int = when (pattern) {
    GrayscalePattern.GRAYSCALE_16 -> R.string.screen_test_pattern_grayscale_16
    GrayscalePattern.GRAYSCALE_32 -> R.string.screen_test_pattern_grayscale_32
    GrayscalePattern.RGB_GRADIENT -> R.string.screen_test_pattern_rgb_gradient
    GrayscalePattern.CHECKERBOARD -> R.string.screen_test_pattern_checkerboard
}
