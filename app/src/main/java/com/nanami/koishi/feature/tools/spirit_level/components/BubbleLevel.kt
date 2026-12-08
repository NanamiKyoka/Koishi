package com.nanami.koishi.feature.tools.spirit_level.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.feature.tools.spirit_level.LevelStatus
import com.nanami.koishi.feature.tools.spirit_level.SpiritLevelUiState

@Composable
fun BubbleLevel(
    state: SpiritLevelUiState,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val surface = colors.surface
    val outline = colors.outline
    val levelColor = colors.accents.mint
    val nearColor = colors.accents.yellow
    val offColor = colors.accents.coral

    Canvas(modifier = modifier.fillMaxWidth().aspectRatio(1f)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f - 20.dp.toPx()
        val bubbleRadius = 22.dp.toPx()
        val travel = radius - bubbleRadius - 18.dp.toPx()

        drawCircle(
            color = surface,
            radius = radius,
            center = center
        )
        listOf(0.33f, 0.66f, 1f).forEach { fraction ->
            drawCircle(
                color = if (fraction == 1f) outline else outline.copy(alpha = 0.5f),
                radius = radius * fraction,
                center = center,
                style = Stroke(width = if (fraction == 1f) 2.dp.toPx() else 1.dp.toPx())
            )
        }
        drawLine(
            color = outline.copy(alpha = 0.5f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = outline.copy(alpha = 0.5f),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.dp.toPx()
        )
        drawCircle(
            color = levelColor.copy(alpha = 0.35f),
            radius = radius * 0.12f,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        val bubbleCenter = Offset(
            x = center.x + state.bubbleX * travel,
            y = center.y + state.bubbleY * travel
        )
        val bubbleColor = when (state.status) {
            LevelStatus.LEVEL -> levelColor
            LevelStatus.NEAR -> nearColor
            LevelStatus.OFF -> offColor
        }
        drawCircle(
            color = bubbleColor.copy(alpha = 0.22f),
            radius = bubbleRadius * 1.45f,
            center = bubbleCenter
        )
        drawCircle(
            color = bubbleColor,
            radius = bubbleRadius,
            center = bubbleCenter
        )
        drawCircle(
            color = outline,
            radius = bubbleRadius,
            center = bubbleCenter,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}
