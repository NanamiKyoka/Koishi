package com.nanami.koishi.feature.tools.metal_detector.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.metal_detector.engine.MagneticFieldLevel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private const val GAUGE_START_ANGLE = 150f
private const val GAUGE_SWEEP_ANGLE = 240f

@Composable
fun MagneticGauge(
    magnitudeUt: Float,
    gaugeFraction: Float,
    thresholdFraction: Float,
    alertThresholdUt: Float,
    level: MagneticFieldLevel,
    hasReading: Boolean,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val elevation = KlickTheme.elevation

    val activeColor = if (hasReading) level.color() else colors.onSurfaceMuted
    val activeAccent = if (hasReading) level.accent() else KlickAccent.Primary
    val statusText = when {
        isPaused -> stringResource(R.string.metal_detector_status_paused)
        !hasReading -> stringResource(R.string.metal_detector_status_waiting)
        else -> stringResource(level.labelRes())
    }
    val statusBackground = when {
        isPaused || !hasReading -> colors.surfaceSubtle
        level == MagneticFieldLevel.ALERT -> colors.error
        else -> level.accent().resolve(colors)
    }
    val valueText = if (hasReading) {
        String.format(Locale.US, "%.1f", magnitudeUt)
    } else {
        "--"
    }

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = if (hasReading && level == MagneticFieldLevel.ALERT) colors.error else colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickStatusBadge(
                    text = statusText,
                    backgroundColor = statusBackground,
                    showDot = true
                )
                KlickStatusBadge(
                    text = stringResource(
                        R.string.metal_detector_threshold_badge,
                        alertThresholdUt.toInt()
                    ),
                    backgroundColor = colors.surfaceSubtle
                )
            }

            Box(
                modifier = Modifier
                    .widthIn(max = 264.dp)
                    .fillMaxWidth()
                    .aspectRatio(1.12f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                ) {
                    val stroke = size.minDimension * 0.095f
                    val borderPx = elevation.borderWidth.toPx()
                    val diameter = size.minDimension - stroke - borderPx * 2f
                    val topLeft = Offset(
                        (size.width - diameter) / 2f,
                        (size.height - diameter) / 2f + size.minDimension * 0.05f
                    )
                    val arcSize = Size(diameter, diameter)
                    val centerX = topLeft.x + diameter / 2f
                    val centerY = topLeft.y + diameter / 2f
                    val radius = diameter / 2f

                    drawArc(
                        color = colors.outline,
                        startAngle = GAUGE_START_ANGLE,
                        sweepAngle = GAUGE_SWEEP_ANGLE,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke + borderPx * 2f, cap = StrokeCap.Round)
                    )

                    drawArc(
                        color = colors.surfaceSubtle,
                        startAngle = GAUGE_START_ANGLE,
                        sweepAngle = GAUGE_SWEEP_ANGLE,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    if (hasReading && gaugeFraction > 0f) {
                        drawArc(
                            color = activeColor,
                            startAngle = GAUGE_START_ANGLE,
                            sweepAngle = GAUGE_SWEEP_ANGLE * gaugeFraction.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke * 0.72f, cap = StrokeCap.Round)
                        )
                    }

                    val tickCount = 10
                    for (i in 0..tickCount) {
                        val frac = i / tickCount.toFloat()
                        val angleRad = Math.toRadians((GAUGE_START_ANGLE + GAUGE_SWEEP_ANGLE * frac).toDouble())
                        val innerR = radius - stroke * 0.95f
                        val outerR = radius - stroke * 0.65f
                        drawLine(
                            color = colors.outline.copy(alpha = 0.45f),
                            start = Offset(
                                centerX + innerR * cos(angleRad).toFloat(),
                                centerY + innerR * sin(angleRad).toFloat()
                            ),
                            end = Offset(
                                centerX + outerR * cos(angleRad).toFloat(),
                                centerY + outerR * sin(angleRad).toFloat()
                            ),
                            strokeWidth = borderPx * 0.8f,
                            cap = StrokeCap.Round
                        )
                    }

                    val thresholdAngle = Math.toRadians(
                        (GAUGE_START_ANGLE + GAUGE_SWEEP_ANGLE * thresholdFraction.coerceIn(0f, 1f)).toDouble()
                    )
                    val markInner = radius - stroke * 0.72f
                    val markOuter = radius + stroke * 0.72f
                    drawLine(
                        color = colors.error,
                        start = Offset(
                            centerX + markInner * cos(thresholdAngle).toFloat(),
                            centerY + markInner * sin(thresholdAngle).toFloat()
                        ),
                        end = Offset(
                            centerX + markOuter * cos(thresholdAngle).toFloat(),
                            centerY + markOuter * sin(thresholdAngle).toFloat()
                        ),
                        strokeWidth = borderPx * 1.6f,
                        cap = StrokeCap.Round
                    )

                    val clampedFraction = if (hasReading) gaugeFraction.coerceIn(0f, 1f) else 0f
                    val markerAngle = Math.toRadians((GAUGE_START_ANGLE + GAUGE_SWEEP_ANGLE * clampedFraction).toDouble())
                    val markerCenter = Offset(
                        centerX + radius * cos(markerAngle).toFloat(),
                        centerY + radius * sin(markerAngle).toFloat()
                    )
                    val markerRadius = stroke * 0.56f
                    drawCircle(
                        color = if (hasReading) activeColor else colors.surface,
                        radius = markerRadius,
                        center = markerCenter
                    )
                    drawCircle(
                        color = colors.outline,
                        radius = markerRadius,
                        center = markerCenter,
                        style = Stroke(width = borderPx)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 18.dp)
                ) {
                    BasicText(
                        text = valueText,
                        style = KlickTheme.typography.headlineLarge.copy(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        ),
                        color = { if (hasReading) activeColor else colors.onSurfaceMuted }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    KlickText(
                        text = stringResource(R.string.metal_detector_unit_ut),
                        style = KlickTextStyle.TitleMedium,
                        muted = true
                    )
                }
            }

            KlickProgressBar(
                progress = if (hasReading) gaugeFraction else 0f,
                accent = activeAccent,
                segments = 5,
                height = 14.dp
            )
        }
    }
}
