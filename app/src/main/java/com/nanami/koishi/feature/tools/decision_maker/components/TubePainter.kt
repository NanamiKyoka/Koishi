package com.nanami.koishi.feature.tools.decision_maker.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import com.nanami.klickui.theme.KlickTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class TubePalette(
    val bodyFill: Color,
    val bodyHighlight: Color,
    val bodyShade: Color,
    val rimFill: Color,
    val rimHighlight: Color,
    val rimShade: Color,
    val bandFill: Color,
    val cavityFill: Color,
    val stroke: Color,
    val shadow: Color,
    val plaqueFill: Color,
    val plaqueAccent: Color,
    val plaqueInk: Color,
    val stickBody: Color,
    val stickHighlight: Color,
    val stickTip: Color,
    val stickInk: Color
)

@Composable
internal fun rememberTubePalette(): TubePalette {
    val colors = KlickTheme.colors
    return remember(colors) {
        val dark = colors.isDark
        TubePalette(
            bodyFill = if (dark) Color(0xFFE35A47) else Color(0xFFD94936),
            bodyHighlight = if (dark) Color(0xFFEF7A69) else Color(0xFFEA6B5A),
            bodyShade = if (dark) Color(0xFFB73B2A) else Color(0xFFB33423),
            rimFill = if (dark) Color(0xFFEBB83A) else Color(0xFFF7C744),
            rimHighlight = if (dark) Color(0xFFF6D06B) else Color(0xFFFCE07E),
            rimShade = if (dark) Color(0xFFC49222) else Color(0xFFD9A626),
            bandFill = if (dark) Color(0xFF2D1812) else Color(0xFF3E2219),
            cavityFill = Color(0xFF23120D),
            stroke = if (dark) Color(0xFF100E0D) else Color(0xFF1A1614),
            shadow = if (dark) Color(0xFF070606) else Color(0xFF1A1614),
            plaqueFill = Color(0xFFFFF7E4),
            plaqueAccent = if (dark) Color(0xFFE35A47) else Color(0xFFD94936),
            plaqueInk = Color(0xFF8F2418),
            stickBody = if (dark) Color(0xFFF2DFB8) else Color(0xFFF6E7C8),
            stickHighlight = Color(0xFFFFF6E2),
            stickTip = if (dark) Color(0xFFE35A47) else Color(0xFFD94936),
            stickInk = Color(0xFF2B1B14)
        )
    }
}

internal fun DrawScope.drawStageDotGrid(
    dotColor: Color,
    spacingPx: Float,
    radiusPx: Float
) {
    if (spacingPx <= 1f) return
    val cols = (size.width / spacingPx).toInt()
    val rows = (size.height / spacingPx).toInt()
    val startX = (size.width - cols * spacingPx) * 0.5f + spacingPx * 0.5f
    val startY = (size.height - rows * spacingPx) * 0.5f + spacingPx * 0.5f
    var y = startY
    while (y < size.height) {
        var x = startX
        while (x < size.width) {
            drawCircle(
                color = dotColor,
                radius = radiusPx,
                center = Offset(x, y)
            )
            x += spacingPx
        }
        y += spacingPx
    }
}

internal fun DrawScope.drawTubeBack(
    geometry: FlatTubeGeometry,
    palette: TubePalette,
    strokeWidthPx: Float,
    shadowOffsetPx: Float
) {
    val rimRadius = CornerRadius(8.dp.toPx() * geometry.scale, 8.dp.toPx() * geometry.scale)
    val bodyRadius = CornerRadius(14.dp.toPx() * geometry.scale, 14.dp.toPx() * geometry.scale)
    val footRadius = CornerRadius(8.dp.toPx() * geometry.scale, 8.dp.toPx() * geometry.scale)
    val mouthRadius = CornerRadius(geometry.mouthHeight * 0.5f, geometry.mouthHeight * 0.5f)

    translate(left = shadowOffsetPx, top = shadowOffsetPx) {
        drawRoundRect(
            color = palette.shadow,
            topLeft = Offset(geometry.rimLeft, geometry.rimTop),
            size = Size(geometry.rimWidth, geometry.rimHeight),
            cornerRadius = rimRadius
        )
        drawRoundRect(
            color = palette.shadow,
            topLeft = Offset(geometry.bodyLeft, geometry.bodyTop),
            size = Size(geometry.bodyWidth, geometry.bodyHeight),
            cornerRadius = bodyRadius
        )
        drawRoundRect(
            color = palette.shadow,
            topLeft = Offset(geometry.footLeft, geometry.footTop),
            size = Size(geometry.footWidth, geometry.footHeight),
            cornerRadius = footRadius
        )
    }

    drawRoundRect(
        color = palette.cavityFill,
        topLeft = Offset(geometry.mouthLeft, geometry.mouthTop),
        size = Size(geometry.mouthWidth, geometry.mouthHeight + strokeWidthPx),
        cornerRadius = mouthRadius
    )
    drawRoundRect(
        color = palette.stroke,
        topLeft = Offset(geometry.mouthLeft, geometry.mouthTop),
        size = Size(geometry.mouthWidth, geometry.mouthHeight + strokeWidthPx),
        cornerRadius = mouthRadius,
        style = Stroke(width = strokeWidthPx)
    )
}

internal fun DrawScope.drawBambooSticks(
    geometry: FlatTubeGeometry,
    palette: TubePalette,
    slots: List<StickSlotSpec>,
    targetSlotIndex: Int,
    liftProgress: Float,
    wobbleDeg: Float,
    energy: Float,
    stickNumberLayout: TextLayoutResult?,
    strokeWidthPx: Float,
    ejectAngleOverrideDeg: Float? = null,
    dragRattleIntensity: Float = 0f,
    rattlePhaseDeg: Float = 0f
) {
    val densityScale = geometry.scale
    val clipBottom = geometry.rimTop + geometry.rimHeight * 0.55f
    val effectiveRattle = maxOf(energy, dragRattleIntensity)
    val activePhaseDeg = wobbleDeg + rattlePhaseDeg

    clipRect(
        left = -size.width,
        top = -size.height,
        right = size.width * 2f,
        bottom = clipBottom
    ) {
        val drawOrder = buildList {
            slots.forEach { if (it.index != targetSlotIndex) add(it) }
            slots.getOrNull(targetSlotIndex)?.let { add(it) }
        }

        drawOrder.forEach { slot ->
            val isTarget = slot.index == targetSlotIndex && liftProgress > 0.001f
            val baseX = geometry.centerX + slot.offsetXRatio * geometry.mouthWidth
            val peekPx = slot.basePeekDp.dp.toPx() * densityScale
            val baseTopY = geometry.rimTop - peekPx

            val stickPhaseX = (activePhaseDeg * 1.45f + slot.index * 67f) * PI.toFloat() / 180f
            val stickPhaseY = (activePhaseDeg * 1.85f + slot.index * 43f) * PI.toFloat() / 180f
            val jitterX = sin(stickPhaseX) * effectiveRattle * 3.1.dp.toPx() * densityScale
            val hopY = cos(stickPhaseY) * effectiveRattle * 2.5.dp.toPx() * densityScale

            val targetEjectAngle = ejectAngleOverrideDeg ?: slot.ejectAngleDeg
            val angleDeg = if (slot.index == targetSlotIndex) {
                slot.baseAngleDeg + (targetEjectAngle - slot.baseAngleDeg) * liftProgress.coerceIn(0f, 1f) +
                    sin(stickPhaseX) * effectiveRattle * 1.6f
            } else {
                slot.baseAngleDeg + sin(stickPhaseX) * effectiveRattle * 2.8f
            }

            val liftDistance = if (isTarget) geometry.maxLiftPx * liftProgress else 0f
            val angleRad = angleDeg * PI.toFloat() / 180f
            val travelX = sin(angleRad) * liftDistance
            val travelY = -cos(angleRad) * liftDistance

            val pivot = Offset(baseX + jitterX + travelX, baseTopY + hopY + travelY)
            val stickCorner = CornerRadius(3.5.dp.toPx() * densityScale, 3.5.dp.toPx() * densityScale)
            val stickTopLeft = Offset(pivot.x - geometry.stickWidth * 0.5f, pivot.y)
            val stickSize = Size(geometry.stickWidth, geometry.stickLength)

            withTransform({
                rotate(degrees = angleDeg, pivot = pivot)
            }) {
                if (isTarget) {
                    val stickShadowOffset = 2.dp.toPx() * densityScale
                    drawRoundRect(
                        color = palette.shadow,
                        topLeft = stickTopLeft + Offset(stickShadowOffset, stickShadowOffset),
                        size = stickSize,
                        cornerRadius = stickCorner
                    )
                }

                val stickPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(stickTopLeft, stickSize),
                            cornerRadius = stickCorner
                        )
                    )
                }
                clipRect(
                    left = stickTopLeft.x,
                    top = stickTopLeft.y,
                    right = stickTopLeft.x + stickSize.width,
                    bottom = stickTopLeft.y + stickSize.height
                ) {
                    drawPath(path = stickPath, color = palette.stickBody)
                    drawRect(
                        color = palette.stickHighlight,
                        topLeft = stickTopLeft,
                        size = Size(stickSize.width * 0.28f, stickSize.height)
                    )
                    drawRect(
                        color = palette.stickTip,
                        topLeft = stickTopLeft,
                        size = Size(stickSize.width, geometry.stickTipHeight)
                    )
                    drawLine(
                        color = palette.stroke,
                        start = Offset(stickTopLeft.x, stickTopLeft.y + geometry.stickTipHeight),
                        end = Offset(stickTopLeft.x + stickSize.width, stickTopLeft.y + geometry.stickTipHeight),
                        strokeWidth = strokeWidthPx * 0.72f
                    )
                }
                drawRoundRect(
                    color = palette.stroke,
                    topLeft = stickTopLeft,
                    size = stickSize,
                    cornerRadius = stickCorner,
                    style = Stroke(width = strokeWidthPx * 0.85f)
                )

                if (isTarget && stickNumberLayout != null && liftProgress > 0.22f) {
                    val labelX = pivot.x + stickNumberLayout.size.height * 0.5f
                    val labelY = stickTopLeft.y + geometry.stickTipHeight + 8.dp.toPx() * densityScale
                    withTransform({
                        translate(left = labelX, top = labelY)
                        rotate(degrees = 90f, pivot = Offset.Zero)
                    }) {
                        drawText(
                            textLayoutResult = stickNumberLayout,
                            color = palette.stickInk,
                            topLeft = Offset.Zero
                        )
                    }
                }
            }
        }
    }
}

internal fun DrawScope.drawTubeFront(
    geometry: FlatTubeGeometry,
    palette: TubePalette,
    strokeWidthPx: Float,
    sealTextLayout: TextLayoutResult
) {
    val scale = geometry.scale
    val footCorner = CornerRadius(8.dp.toPx() * scale, 8.dp.toPx() * scale)
    val bodyCorner = CornerRadius(14.dp.toPx() * scale, 14.dp.toPx() * scale)
    val rimCorner = CornerRadius(8.dp.toPx() * scale, 8.dp.toPx() * scale)

    val footRect = Rect(
        offset = Offset(geometry.footLeft, geometry.footTop),
        size = Size(geometry.footWidth, geometry.footHeight)
    )
    drawRectInsideRoundedBox(footRect, footCorner) {
        drawRect(color = palette.rimFill, topLeft = footRect.topLeft, size = footRect.size)
        drawRect(
            color = palette.rimHighlight,
            topLeft = footRect.topLeft,
            size = Size(footRect.width * 0.14f, footRect.height)
        )
        drawRect(
            color = palette.rimShade,
            topLeft = Offset(footRect.right - footRect.width * 0.16f, footRect.top),
            size = Size(footRect.width * 0.16f, footRect.height)
        )
    }
    drawRoundRect(
        color = palette.stroke,
        topLeft = footRect.topLeft,
        size = footRect.size,
        cornerRadius = footCorner,
        style = Stroke(width = strokeWidthPx)
    )

    val bodyRect = Rect(
        offset = Offset(geometry.bodyLeft, geometry.bodyTop),
        size = Size(geometry.bodyWidth, geometry.bodyHeight)
    )
    drawRectInsideRoundedBox(bodyRect, bodyCorner) {
        drawRect(color = palette.bodyFill, topLeft = bodyRect.topLeft, size = bodyRect.size)
        drawRect(
            color = palette.bodyHighlight,
            topLeft = bodyRect.topLeft,
            size = Size(bodyRect.width * 0.14f, bodyRect.height)
        )
        drawRect(
            color = palette.bodyShade,
            topLeft = Offset(bodyRect.right - bodyRect.width * 0.18f, bodyRect.top),
            size = Size(bodyRect.width * 0.18f, bodyRect.height)
        )
        val bandHeight = 11.dp.toPx() * scale
        val bandTop = bodyRect.bottom - bandHeight - 10.dp.toPx() * scale
        drawRect(
            color = palette.bandFill,
            topLeft = Offset(bodyRect.left, bandTop),
            size = Size(bodyRect.width, bandHeight)
        )
        drawLine(
            color = palette.stroke,
            start = Offset(bodyRect.left, bandTop),
            end = Offset(bodyRect.right, bandTop),
            strokeWidth = strokeWidthPx * 0.8f
        )
        drawLine(
            color = palette.stroke,
            start = Offset(bodyRect.left, bandTop + bandHeight),
            end = Offset(bodyRect.right, bandTop + bandHeight),
            strokeWidth = strokeWidthPx * 0.8f
        )
    }
    drawRoundRect(
        color = palette.stroke,
        topLeft = bodyRect.topLeft,
        size = bodyRect.size,
        cornerRadius = bodyCorner,
        style = Stroke(width = strokeWidthPx)
    )

    val rimRect = Rect(
        offset = Offset(geometry.rimLeft, geometry.rimTop),
        size = Size(geometry.rimWidth, geometry.rimHeight)
    )
    drawRectInsideRoundedBox(rimRect, rimCorner) {
        drawRect(color = palette.rimFill, topLeft = rimRect.topLeft, size = rimRect.size)
        drawRect(
            color = palette.rimHighlight,
            topLeft = rimRect.topLeft,
            size = Size(rimRect.width * 0.15f, rimRect.height)
        )
        drawRect(
            color = palette.rimShade,
            topLeft = Offset(rimRect.right - rimRect.width * 0.16f, rimRect.top),
            size = Size(rimRect.width * 0.16f, rimRect.height)
        )
        drawRect(
            color = palette.rimHighlight.copy(alpha = 0.7f),
            topLeft = rimRect.topLeft,
            size = Size(rimRect.width, 3.dp.toPx() * scale)
        )
    }
    drawRoundRect(
        color = palette.stroke,
        topLeft = rimRect.topLeft,
        size = rimRect.size,
        cornerRadius = rimCorner,
        style = Stroke(width = strokeWidthPx)
    )

    drawCenterPlaque(
        center = geometry.plaqueCenter,
        sizePx = geometry.plaqueSize,
        scale = scale,
        palette = palette,
        strokeWidthPx = strokeWidthPx,
        sealTextLayout = sealTextLayout
    )
}

private fun DrawScope.drawCenterPlaque(
    center: Offset,
    sizePx: Float,
    scale: Float,
    palette: TubePalette,
    strokeWidthPx: Float,
    sealTextLayout: TextLayoutResult
) {
    val plaqueCorner = CornerRadius(6.dp.toPx() * scale, 6.dp.toPx() * scale)
    val plaqueTopLeft = Offset(center.x - sizePx * 0.5f, center.y - sizePx * 0.5f)
    val plaqueSize = Size(sizePx, sizePx)
    val plaqueShadow = 2.5.dp.toPx() * scale

    translate(left = plaqueShadow, top = plaqueShadow) {
        rotate(degrees = 45f, pivot = center) {
            drawRoundRect(
                color = palette.shadow,
                topLeft = plaqueTopLeft,
                size = plaqueSize,
                cornerRadius = plaqueCorner
            )
        }
    }

    rotate(degrees = 45f, pivot = center) {
        drawRoundRect(
            color = palette.plaqueFill,
            topLeft = plaqueTopLeft,
            size = plaqueSize,
            cornerRadius = plaqueCorner
        )
        drawRoundRect(
            color = palette.stroke,
            topLeft = plaqueTopLeft,
            size = plaqueSize,
            cornerRadius = plaqueCorner,
            style = Stroke(width = strokeWidthPx)
        )
        val inset = 4.5.dp.toPx() * scale
        drawRoundRect(
            color = palette.plaqueAccent,
            topLeft = Offset(plaqueTopLeft.x + inset, plaqueTopLeft.y + inset),
            size = Size(sizePx - inset * 2f, sizePx - inset * 2f),
            cornerRadius = CornerRadius(3.5.dp.toPx() * scale, 3.5.dp.toPx() * scale),
            style = Stroke(width = strokeWidthPx * 0.65f)
        )
    }

    drawText(
        textLayoutResult = sealTextLayout,
        color = palette.plaqueInk,
        topLeft = Offset(
            x = center.x - sealTextLayout.size.width * 0.5f,
            y = center.y - sealTextLayout.size.height * 0.5f
        )
    )
}

private inline fun DrawScope.drawRectInsideRoundedBox(
    rect: Rect,
    cornerRadius: CornerRadius,
    crossinline block: DrawScope.() -> Unit
) {
    val path = Path().apply {
        addRoundRect(RoundRect(rect = rect, cornerRadius = cornerRadius))
    }
    withTransform({ clipPath(path) }) {
        block()
    }
}
