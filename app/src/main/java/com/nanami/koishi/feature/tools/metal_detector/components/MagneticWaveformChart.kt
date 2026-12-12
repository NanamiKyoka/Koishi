package com.nanami.koishi.feature.tools.metal_detector.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.metal_detector.engine.MagneticFieldLevel
import com.nanami.koishi.feature.tools.metal_detector.engine.MagneticFieldProcessor
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun MagneticWaveformChart(
    history: List<Float>,
    alertThresholdUt: Float,
    level: MagneticFieldLevel,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val elevation = KlickTheme.elevation
    val typography = KlickTheme.typography
    val textMeasurer = rememberTextMeasurer()

    val lineColor = if (history.isEmpty()) colors.onSurfaceMuted else level.color()
    val thresholdLabel = stringResource(
        R.string.metal_detector_threshold_line_label,
        alertThresholdUt.toInt()
    )

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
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
                    text = stringResource(R.string.metal_detector_waveform_title),
                    style = KlickTextStyle.TitleMedium
                )
                KlickStatusBadge(
                    text = stringResource(
                        R.string.metal_detector_waveform_samples,
                        history.size,
                        MagneticFieldProcessor.DEFAULT_HISTORY_SIZE
                    ),
                    backgroundColor = colors.surfaceSubtle
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
            ) {
                val borderPx = elevation.borderWidth.toPx()
                val cornerPx = 10.dp.toPx()
                val chartSize = Size(size.width, size.height)

                drawRoundRect(
                    color = colors.surfaceSubtle,
                    topLeft = Offset.Zero,
                    size = chartSize,
                    cornerRadius = CornerRadius(cornerPx, cornerPx)
                )

                val maxData = history.maxOrNull() ?: 0f
                val rawCeiling = max(max(alertThresholdUt * 1.3f, maxData * 1.15f), 120f)
                val yMax = (ceil(rawCeiling / 20.0) * 20.0).toFloat().coerceAtLeast(100f)

                val padX = 12.dp.toPx()
                val padY = 14.dp.toPx()
                val plotWidth = (size.width - padX * 2f).coerceAtLeast(1f)
                val plotHeight = (size.height - padY * 2f).coerceAtLeast(1f)

                val gridRows = 3
                for (i in 1..gridRows) {
                    val y = padY + plotHeight * (i / (gridRows + 1f))
                    drawLine(
                        color = colors.divider,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val thresholdRatio = (alertThresholdUt / yMax).coerceIn(0f, 1f)
                val thresholdY = padY + plotHeight * (1f - thresholdRatio)
                drawLine(
                    color = colors.error,
                    start = Offset(padX, thresholdY),
                    end = Offset(size.width - padX, thresholdY),
                    strokeWidth = borderPx,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )

                val labelResult = textMeasurer.measure(
                    text = thresholdLabel,
                    style = typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum"
                    )
                )
                val labelX = (size.width - padX - labelResult.size.width).coerceAtLeast(padX)
                val labelY = (thresholdY - labelResult.size.height - 4.dp.toPx())
                    .coerceIn(padY * 0.4f, size.height - labelResult.size.height - 4.dp.toPx())
                drawText(
                    textLayoutResult = labelResult,
                    color = colors.error,
                    topLeft = Offset(labelX, labelY)
                )

                if (history.isNotEmpty()) {
                    val maxCapacity = MagneticFieldProcessor.DEFAULT_HISTORY_SIZE
                    val stepX = if (maxCapacity > 1) plotWidth / (maxCapacity - 1) else plotWidth
                    val startIndexOffset = maxCapacity - history.size

                    val linePath = Path()
                    val fillPath = Path()
                    var lastPoint = Offset.Zero

                    history.forEachIndexed { index, value ->
                        val x = padX + (startIndexOffset + index) * stepX
                        val normY = (value / yMax).coerceIn(0f, 1f)
                        val y = padY + plotHeight * (1f - normY)
                        val point = Offset(x, y)
                        if (index == 0) {
                            linePath.moveTo(point.x, point.y)
                            fillPath.moveTo(point.x, padY + plotHeight)
                            fillPath.lineTo(point.x, point.y)
                        } else {
                            linePath.lineTo(point.x, point.y)
                            fillPath.lineTo(point.x, point.y)
                        }
                        lastPoint = point
                    }

                    fillPath.lineTo(lastPoint.x, padY + plotHeight)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        color = lineColor.copy(alpha = 0.22f)
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    val dotRadius = 4.5.dp.toPx()
                    drawCircle(
                        color = lineColor,
                        radius = dotRadius,
                        center = lastPoint
                    )
                    drawCircle(
                        color = colors.outline,
                        radius = dotRadius,
                        center = lastPoint,
                        style = Stroke(width = borderPx * 0.85f)
                    )
                }

                drawRoundRect(
                    color = colors.outline,
                    topLeft = Offset.Zero,
                    size = chartSize,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = borderPx)
                )
            }
        }
    }
}
