package com.nanami.koishi.feature.tools.bmi_calculator.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.feature.tools.bmi_calculator.engine.BmiCategory

@Composable
fun BmiScaleGauge(
    fraction: Float,
    category: BmiCategory,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val elevation = KlickTheme.elevation
    val bandColors = rememberBmiBandColors()

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val categories = BmiCategory.entries
            val gapPx = 4.dp.toPx()
            val barHeightPx = 12.dp.toPx()
            val barTopPx = (size.height - barHeightPx) / 2f
            val cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            val borderStroke = Stroke(width = elevation.borderWidth.toPx())
            val segmentWidth = ((size.width - gapPx * (categories.size - 1)) / categories.size)
                .coerceAtLeast(1f)

            categories.forEachIndexed { index, item ->
                val left = index * (segmentWidth + gapPx)
                val bandColor = bandColors.of(item)
                drawRoundRect(
                    color = bandColor.copy(alpha = 0.42f),
                    topLeft = Offset(left, barTopPx),
                    size = Size(segmentWidth, barHeightPx),
                    cornerRadius = cornerRadius
                )
                drawRoundRect(
                    color = colors.outline,
                    topLeft = Offset(left, barTopPx),
                    size = Size(segmentWidth, barHeightPx),
                    cornerRadius = cornerRadius,
                    style = borderStroke
                )
            }

            val thumbRadius = 9.dp.toPx()
            val thumbCenterX = (size.width * fraction).coerceIn(thumbRadius, (size.width - thumbRadius).coerceAtLeast(thumbRadius))
            val thumbCenter = Offset(thumbCenterX, size.height / 2f)

            drawCircle(
                color = colors.surface,
                radius = thumbRadius,
                center = thumbCenter
            )
            drawCircle(
                color = bandColors.of(category),
                radius = thumbRadius - 2.dp.toPx(),
                center = thumbCenter,
                style = Stroke(width = 3.5.dp.toPx())
            )
            drawCircle(
                color = colors.outline,
                radius = thumbRadius,
                center = thumbCenter,
                style = borderStroke
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BmiCategory.entries.forEach { item ->
                KlickText(
                    text = stringResource(item.labelRes),
                    style = KlickTextStyle.LabelSmall,
                    color = if (item == category) colors.onSurface else colors.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
