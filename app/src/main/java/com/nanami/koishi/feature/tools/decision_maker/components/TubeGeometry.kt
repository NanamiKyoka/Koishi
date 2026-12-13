package com.nanami.koishi.feature.tools.decision_maker.components

import androidx.compose.ui.geometry.Offset
import com.nanami.koishi.feature.tools.decision_maker.engine.FortuneDrawPool
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random

internal const val FLING_DRAW_SPEED_DP_PER_SEC = 680f
internal const val MIN_FLING_DISTANCE_DP = 14f

internal data class TubeDragBounds(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float
) {
    fun clampX(value: Float): Float = value.coerceIn(minX, maxX)
    fun clampY(value: Float): Float = value.coerceIn(minY, maxY)
}

internal data class StickSlotSpec(
    val index: Int,
    val offsetXRatio: Float,
    val basePeekDp: Float,
    val baseAngleDeg: Float,
    val ejectAngleDeg: Float
)

internal data class FlatTubeGeometry(
    val centerX: Float,
    val scale: Float,
    val rimLeft: Float,
    val rimTop: Float,
    val rimWidth: Float,
    val rimHeight: Float,
    val bodyLeft: Float,
    val bodyTop: Float,
    val bodyWidth: Float,
    val bodyHeight: Float,
    val footLeft: Float,
    val footTop: Float,
    val footWidth: Float,
    val footHeight: Float,
    val mouthLeft: Float,
    val mouthTop: Float,
    val mouthWidth: Float,
    val mouthHeight: Float,
    val plaqueCenter: Offset,
    val plaqueSize: Float,
    val stickWidth: Float,
    val stickLength: Float,
    val stickTipHeight: Float,
    val maxLiftPx: Float
) {
    val rimBottom: Float get() = rimTop + rimHeight
    val bodyBottom: Float get() = bodyTop + bodyHeight
    val footBottom: Float get() = footTop + footHeight
    val stickAnchorY: Float get() = rimTop + rimHeight * 0.42f
}

internal fun buildFlatTubeGeometry(
    stageWidthPx: Float,
    stageHeightPx: Float,
    density: Float
): FlatTubeGeometry {
    val safeWidth = stageWidthPx.coerceAtLeast(1f)
    val safeHeight = stageHeightPx.coerceAtLeast(1f)

    val topClearanceDp = 44f
    val bottomClearanceDp = 38f
    val baseMaxLiftDp = 76f
    val basePeekDp = 34f
    val baseTubeHeightDp = 166f
    val baseTotalHeightDp = topClearanceDp + baseMaxLiftDp + basePeekDp + baseTubeHeightDp + bottomClearanceDp
    val baseTotalWidthDp = 210f

    val scaleH = safeHeight / (baseTotalHeightDp * density)
    val scaleW = safeWidth / (baseTotalWidthDp * density)
    val scale = minOf(scaleH, scaleW).coerceIn(0.55f, 1.18f)

    fun dp(value: Float): Float = value * density * scale

    val rimWidth = dp(142f)
    val rimHeight = dp(22f)
    val bodyWidth = dp(126f)
    val bodyHeight = dp(126f)
    val footWidth = dp(138f)
    val footHeight = dp(16f)
    val mouthWidth = dp(112f)
    val mouthHeight = dp(14f)

    val centerX = safeWidth * 0.5f
    val bottomPad = (bottomClearanceDp * density * scale).coerceAtLeast(18f * density)
    val footBottom = safeHeight - bottomPad
    val footTop = footBottom - footHeight
    val bodyBottom = footTop + dp(2f)
    val bodyTop = bodyBottom - bodyHeight
    val rimBottom = bodyTop + dp(3f)
    val rimTop = rimBottom - rimHeight
    val mouthTop = rimTop - dp(6.5f)

    val plaqueCenter = Offset(centerX, bodyTop + bodyHeight * 0.46f)
    val plaqueSize = dp(42f)

    return FlatTubeGeometry(
        centerX = centerX,
        scale = scale,
        rimLeft = centerX - rimWidth * 0.5f,
        rimTop = rimTop,
        rimWidth = rimWidth,
        rimHeight = rimHeight,
        bodyLeft = centerX - bodyWidth * 0.5f,
        bodyTop = bodyTop,
        bodyWidth = bodyWidth,
        bodyHeight = bodyHeight,
        footLeft = centerX - footWidth * 0.5f,
        footTop = footTop,
        footWidth = footWidth,
        footHeight = footHeight,
        mouthLeft = centerX - mouthWidth * 0.5f,
        mouthTop = mouthTop,
        mouthWidth = mouthWidth,
        mouthHeight = mouthHeight,
        plaqueCenter = plaqueCenter,
        plaqueSize = plaqueSize,
        stickWidth = dp(13f),
        stickLength = dp(128f),
        stickTipHeight = dp(13f),
        maxLiftPx = dp(baseMaxLiftDp)
    )
}

internal fun resolveTubeDragBounds(
    geometry: FlatTubeGeometry,
    stageWidthPx: Float,
    stageHeightPx: Float,
    density: Float,
    shadowOffsetPx: Float
): TubeDragBounds {
    val horizontalPad = 14f * density
    val topSafePad = 40f * density
    val bottomSafePad = 14f * density
    val maxPeekPx = 33f * density * geometry.scale

    val minX = -(geometry.rimLeft - horizontalPad).coerceAtLeast(0f)
    val maxX = (stageWidthPx - horizontalPad - (geometry.rimLeft + geometry.rimWidth + shadowOffsetPx))
        .coerceAtLeast(0f)
    val minY = -(geometry.rimTop - maxPeekPx - topSafePad).coerceAtLeast(0f)
    val maxY = (stageHeightPx - bottomSafePad - (geometry.footBottom + shadowOffsetPx))
        .coerceAtLeast(0f)

    return TubeDragBounds(
        minX = minX,
        maxX = maxX,
        minY = minY,
        maxY = maxY
    )
}

internal fun resolveDragTiltDegrees(
    velocityXdpPerSec: Float,
    velocityYdpPerSec: Float,
    offsetXdp: Float,
    maxTiltDegrees: Float = 18f
): Float {
    val raw = velocityXdpPerSec * 0.015f + velocityYdpPerSec * 0.0035f + offsetXdp * 0.05f
    return raw.coerceIn(-maxTiltDegrees, maxTiltDegrees)
}

internal fun shouldFlingDraw(
    speedDpPerSec: Float,
    dragDistanceDp: Float
): Boolean = speedDpPerSec >= FLING_DRAW_SPEED_DP_PER_SEC && dragDistanceDp >= MIN_FLING_DISTANCE_DP

internal fun resolveFlingEjectAngleDeg(
    baseEjectAngleDeg: Float,
    flingVxDpPerSec: Float
): Float {
    if (abs(flingVxDpPerSec) < 220f) return baseEjectAngleDeg
    val mag = (abs(flingVxDpPerSec) / 110f).coerceIn(8.5f, 16f)
    return mag * flingVxDpPerSec.sign
}

internal fun buildStickSlots(count: Int = FortuneDrawPool.STICK_SLOT_COUNT): List<StickSlotSpec> {
    val random = Random(count * 7919)
    val half = count / 2f
    return List(count) { index ->
        val norm = if (count <= 1) 0f else (index / (count - 1).toFloat()) * 2f - 1f
        val jitter = (random.nextFloat() - 0.5f) * 0.04f
        val fanAngle = norm * 6.8f + (random.nextFloat() - 0.5f) * 1.4f
        val ejectMag = 8.6f + random.nextFloat() * 3.1f
        val ejectAngle = if (index < half) -ejectMag else ejectMag
        StickSlotSpec(
            index = index,
            offsetXRatio = (norm * 0.36f + jitter).coerceIn(-0.4f, 0.4f),
            basePeekDp = 22f + random.nextInt(0, 12),
            baseAngleDeg = fanAngle,
            ejectAngleDeg = ejectAngle
        )
    }
}
