package com.nanami.koishi.feature.tools.decision_maker.coin

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.feature.tools.decision_maker.components.performClockTickHaptic
import com.nanami.koishi.feature.tools.decision_maker.components.performConfirmHaptic
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val LONG_PRESS_CHARGE_DELAY_MS = 180L
private const val PEARL_COUNT = 28
private const val REEDING_HALF_STEPS = 8
private val FlipSpinEasing = CubicBezierEasing(0.18f, 0.72f, 0.24f, 1.0f)

@Immutable
internal data class CoinPalette(
    val faceBase: Color,
    val faceBezel: Color,
    val headsMedallion: Color,
    val tailsMedallion: Color,
    val rimDark: Color,
    val rimBase: Color,
    val rimHighlight: Color,
    val ink: Color,
    val emblem: Color,
    val stroke: Color,
    val shadow: Color,
    val sheen: Color,
    val ripple: Color
)

@Composable
internal fun rememberCoinPalette(style: CoinStyle): CoinPalette {
    val colors = KlickTheme.colors
    return remember(style, colors) {
        val dark = colors.isDark
        when (style) {
            CoinStyle.GOLD -> CoinPalette(
                faceBase = Color(0xFFFCD34D),
                faceBezel = Color(0xFFEAB308),
                headsMedallion = Color(0xFFFDE047),
                tailsMedallion = Color(0xFFF5C428),
                rimDark = Color(0xFFA16207),
                rimBase = Color(0xFFCA8A04),
                rimHighlight = Color(0xFFFEF08A),
                ink = Color(0xFF2B1B04),
                emblem = Color(0xFF925505),
                stroke = colors.outline,
                shadow = colors.shadow,
                sheen = Color(0xFFFFFBE6),
                ripple = colors.accents.yellow
            )

            CoinStyle.SILVER -> CoinPalette(
                faceBase = Color(0xFFE2E8F0),
                faceBezel = Color(0xFFCBD5E1),
                headsMedallion = Color(0xFFF1F5F9),
                tailsMedallion = Color(0xFFD5DEE9),
                rimDark = Color(0xFF64748B),
                rimBase = Color(0xFF94A3B8),
                rimHighlight = Color(0xFFF8FAFC),
                ink = Color(0xFF16202A),
                emblem = Color(0xFF475569),
                stroke = colors.outline,
                shadow = colors.shadow,
                sheen = Color(0xFFFFFFFF),
                ripple = colors.accents.blue
            )

            CoinStyle.BRONZE -> CoinPalette(
                faceBase = Color(0xFFDE955B),
                faceBezel = Color(0xFFC2783F),
                headsMedallion = Color(0xFFE7A976),
                tailsMedallion = Color(0xFFCF8349),
                rimDark = Color(0xFF6E3512),
                rimBase = Color(0xFF9A5224),
                rimHighlight = Color(0xFFF5C99E),
                ink = Color(0xFF261205),
                emblem = Color(0xFF6A3210),
                stroke = colors.outline,
                shadow = colors.shadow,
                sheen = Color(0xFFFFE7D1),
                ripple = colors.accents.coral
            )

            CoinStyle.OBSIDIAN -> CoinPalette(
                faceBase = Color(0xFF282B38),
                faceBezel = Color(0xFF1B1D27),
                headsMedallion = Color(0xFF333748),
                tailsMedallion = Color(0xFF212430),
                rimDark = Color(0xFF11131A),
                rimBase = Color(0xFF3D4258),
                rimHighlight = Color(0xFF9D8DF7),
                ink = Color(0xFFF4F5FA),
                emblem = Color(0xFFB3A5FA),
                stroke = if (dark) Color(0xFF8B93B2) else colors.outline,
                shadow = colors.shadow,
                sheen = Color(0xFFDCD6FE),
                ripple = colors.accents.electricPurple
            )
        }
    }
}

@Composable
fun CoinStageCanvas(
    headsText: String,
    tailsText: String,
    style: CoinStyle,
    phase: DecisionPhase,
    activeTier: CoinPowerTier,
    targetSide: CoinSide?,
    currentFace: CoinSide,
    flipToken: Long,
    isCharging: Boolean,
    chargeProgress: Float,
    hapticsEnabled: Boolean,
    onTapFlip: () -> Unit,
    onStartCharge: () -> Unit,
    onReleaseCharge: () -> Unit,
    onCancelCharge: () -> Unit,
    onFlipFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberCoinPalette(style)
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()
    val baseTypography = KlickTheme.typography

    val angleDeg = remember { Animatable(CoinFlipPhysics.restingAngleFor(currentFace)) }
    val flightProgress = remember { Animatable(0f) }
    val landingBounceY = remember { Animatable(0f) }
    val landingSquash = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    val sheenSweep = remember { Animatable(-0.6f) }

    val tremblePhase by rememberInfiniteTransition(label = "coinTremble").animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 88, easing = LinearEasing)),
        label = "coinTrembleAngle"
    )

    val phaseState = rememberUpdatedState(phase)
    val hapticsState = rememberUpdatedState(hapticsEnabled)
    val onTapState = rememberUpdatedState(onTapFlip)
    val onStartChargeState = rememberUpdatedState(onStartCharge)
    val onReleaseChargeState = rememberUpdatedState(onReleaseCharge)
    val onCancelChargeState = rememberUpdatedState(onCancelCharge)
    val onFlipFinishedState = rememberUpdatedState(onFlipFinished)

    LaunchedEffect(phase, currentFace) {
        if (phase == DecisionPhase.IDLE && !isCharging) {
            angleDeg.snapTo(CoinFlipPhysics.restingAngleFor(currentFace))
        }
    }

    LaunchedEffect(flipToken) {
        if (flipToken == 0L || phase != DecisionPhase.FLIPPING || targetSide == null) return@LaunchedEffect

        rippleProgress.snapTo(0f)
        landingBounceY.snapTo(0f)
        landingSquash.snapTo(0f)
        flightProgress.snapTo(0f)

        view.performClockTickHaptic(hapticsState.value)

        val startAngle = angleDeg.value
        val targetAngle = CoinFlipPhysics.computeTargetAngle(
            startAngleDeg = startAngle,
            targetSide = targetSide,
            fullTurns = activeTier.fullTurns
        )

        coroutineScope {
            launch {
                angleDeg.animateTo(
                    targetValue = targetAngle,
                    animationSpec = tween(
                        durationMillis = activeTier.durationMs,
                        easing = FlipSpinEasing
                    )
                )
            }
            launch {
                flightProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = activeTier.durationMs,
                        easing = LinearEasing
                    )
                )
            }
        }

        angleDeg.snapTo(CoinFlipPhysics.restingAngleFor(targetSide))
        flightProgress.snapTo(0f)
        onFlipFinishedState.value()
        view.performConfirmHaptic(hapticsState.value)

        coroutineScope {
            launch {
                landingBounceY.snapTo(with(density) { 8.dp.toPx() })
                landingBounceY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.44f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                landingSquash.snapTo(0.08f)
                landingSquash.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.52f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                rippleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
                rippleProgress.snapTo(0f)
            }
            launch {
                sheenSweep.snapTo(-0.55f)
                sheenSweep.animateTo(
                    targetValue = 1.65f,
                    animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (phaseState.value == DecisionPhase.FLIPPING) return@awaitEachGesture

                    var didCharge = false
                    var cancelled = false
                    val chargeTriggerJob: Job = scope.launch {
                        delay(LONG_PRESS_CHARGE_DELAY_MS)
                        if (phaseState.value != DecisionPhase.FLIPPING) {
                            didCharge = true
                            onStartChargeState.value()
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.filter { it.pressed }
                            if (active.isEmpty()) {
                                val upChange = event.changes.firstOrNull { it.id == down.id }
                                cancelled = upChange != null && !upChange.changedToUpIgnoreConsumed() && upChange.isConsumed
                                break
                            }
                        }
                    } finally {
                        chargeTriggerJob.cancel()
                    }

                    if (didCharge) {
                        if (cancelled) {
                            onCancelChargeState.value()
                        } else {
                            onReleaseChargeState.value()
                        }
                    } else if (!cancelled && phaseState.value != DecisionPhase.FLIPPING) {
                        onTapState.value()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val stageWidthPx = with(density) { maxWidth.toPx() }
        val stageHeightPx = with(density) { maxHeight.toPx() }
        val coinDiameterPx = min(stageWidthPx * 0.44f, stageHeightPx * 0.42f)
            .coerceIn(with(density) { 112.dp.toPx() }, with(density) { 166.dp.toPx() })
        val coinRadiusPx = coinDiameterPx * 0.5f
        val coinBoxDp = with(density) { coinDiameterPx.toDp() }
        val restCenterOffsetY = stageHeightPx * 0.13f

        val topMarginPx = with(density) { 26.dp.toPx() }
        val maxAirTravelPx = (
            (stageHeightPx * 0.5f + restCenterOffsetY) -
                coinRadiusPx * (1f + CoinPowerTier.MAX_SKY.peakScaleBoost) -
                topMarginPx
            ).coerceAtLeast(coinDiameterPx * 0.35f)

        val t = flightProgress.value
        val parabola = 4f * t * (1f - t)
        val tierFraction = activeTier.apexHeightFraction / CoinPowerTier.MAX_SKY.apexHeightFraction
        val liftY = -parabola * maxAirTravelPx * tierFraction
        val flightScale = 1f + parabola * activeTier.peakScaleBoost

        val chargeLift = if (isCharging) with(density) { (10f * chargeProgress).dp.toPx() } else 0f
        val trembleX = if (isCharging) {
            sin(tremblePhase) * with(density) { (1.0f + chargeProgress * 2.2f).dp.toPx() }
        } else {
            0f
        }
        val trembleRotZ = if (isCharging) {
            cos(tremblePhase * 1.3f) * (0.7f + chargeProgress * 2.3f)
        } else {
            0f
        }
        val chargeScaleX = if (isCharging) 1f + chargeProgress * 0.045f else 1f + landingSquash.value
        val chargeScaleY = if (isCharging) 1f - chargeProgress * 0.055f else 1f - landingSquash.value * 0.85f

        val totalY = restCenterOffsetY + liftY + chargeLift + landingBounceY.value
        val totalScaleX = flightScale * chargeScaleX
        val totalScaleY = flightScale * chargeScaleY

        val currentAngle = angleDeg.value
        val angleRad = currentAngle * (PI.toFloat() / 180f)
        val cosA = cos(angleRad)
        val sinA = sin(angleRad)
        val thicknessPx = with(density) { 11.dp.toPx() }
        val edgeY = thicknessPx * sinA * (if (cosA >= 0f) 1f else -1f)
        val showHeads = cosA >= 0f

        val strokePx = with(density) { 2.5.dp.toPx() }
        val innerStrokePx = with(density) { 1.5.dp.toPx() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width * 0.5f
            val restCenterY = size.height * 0.5f + restCenterOffsetY

            val shadowWidth = coinDiameterPx * (0.86f - parabola * 0.42f)
            val shadowHeight = (coinDiameterPx * 0.16f) * (1f - parabola * 0.35f)
            val shadowAlpha = (0.22f * (1f - parabola * 0.65f)).coerceAtLeast(0.04f)
            drawOval(
                color = palette.shadow.copy(alpha = shadowAlpha),
                topLeft = Offset(
                    x = centerX - shadowWidth * 0.5f,
                    y = restCenterY + coinRadiusPx + 8.dp.toPx() - shadowHeight * 0.5f
                ),
                size = Size(shadowWidth, shadowHeight)
            )

            val ripple = rippleProgress.value
            if (ripple > 0.001f) {
                val outerRadius = coinRadiusPx * (0.95f + ripple * 0.92f)
                val innerRadius = coinRadiusPx * (0.85f + ripple * 0.58f)
                val fade = (1f - ripple).coerceIn(0f, 1f)
                drawCircle(
                    color = palette.ripple.copy(alpha = 0.55f * fade),
                    radius = outerRadius,
                    center = Offset(centerX, restCenterY),
                    style = Stroke(width = (3.dp.toPx() * fade).coerceAtLeast(1f))
                )
                drawCircle(
                    color = palette.stroke.copy(alpha = 0.32f * fade),
                    radius = innerRadius,
                    center = Offset(centerX, restCenterY),
                    style = Stroke(width = (1.8.dp.toPx() * fade).coerceAtLeast(0.8f))
                )
            }
        }

        Canvas(
            modifier = Modifier
                .size(coinBoxDp + 28.dp)
                .graphicsLayer {
                    translationX = trembleX
                    translationY = totalY
                    scaleX = totalScaleX
                    scaleY = totalScaleY
                    rotationZ = trembleRotZ
                }
        ) {
            drawCoinThicknessRim(
                radius = coinRadiusPx,
                cosA = cosA,
                edgeY = edgeY,
                palette = palette,
                strokeWidth = strokePx
            )
        }

        Canvas(
            modifier = Modifier
                .size(coinBoxDp + 28.dp)
                .graphicsLayer {
                    rotationX = currentAngle
                    cameraDistance = 20f * density.density
                    translationX = trembleX
                    translationY = totalY - edgeY * 0.5f
                    scaleX = totalScaleX
                    scaleY = totalScaleY
                    rotationZ = trembleRotZ
                }
        ) {
            val activeText = if (showHeads) headsText else tailsText
            val dynamicGlint = if (phase == DecisionPhase.FLIPPING) {
                0.5f + sinA * 0.75f
            } else {
                sheenSweep.value
            }

            withTransform({
                if (!showHeads) {
                    scale(scaleX = 1f, scaleY = -1f, pivot = center)
                }
            }) {
                drawCoinFace(
                    radius = coinRadiusPx,
                    isHeads = showHeads,
                    text = activeText,
                    palette = palette,
                    strokeWidth = strokePx,
                    innerStrokeWidth = innerStrokePx,
                    sheenPosition = dynamicGlint,
                    textMeasurer = textMeasurer,
                    baseStyle = baseTypography.headlineMedium
                )
            }
        }
    }
}

private fun DrawScope.drawCoinThicknessRim(
    radius: Float,
    cosA: Float,
    edgeY: Float,
    palette: CoinPalette,
    strokeWidth: Float
) {
    if (abs(edgeY) < 0.75f) return

    val ry = (radius * abs(cosA)).coerceAtLeast(0.5f)
    val frontY = center.y - edgeY * 0.5f
    val backY = center.y + edgeY * 0.5f
    val left = center.x - radius
    val right = center.x + radius

    val rimPath = Path().apply {
        if (edgeY > 0f) {
            moveTo(left, frontY)
            arcTo(
                rect = Rect(left, frontY - ry, right, frontY + ry),
                startAngleDegrees = 180f,
                sweepAngleDegrees = -180f,
                forceMoveTo = false
            )
            lineTo(right, backY)
            arcTo(
                rect = Rect(left, backY - ry, right, backY + ry),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            close()
        } else {
            moveTo(left, frontY)
            arcTo(
                rect = Rect(left, frontY - ry, right, frontY + ry),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            lineTo(right, backY)
            arcTo(
                rect = Rect(left, backY - ry, right, backY + ry),
                startAngleDegrees = 0f,
                sweepAngleDegrees = -180f,
                forceMoveTo = false
            )
            close()
        }
    }

    drawPath(
        path = rimPath,
        brush = Brush.horizontalGradient(
            colors = listOf(
                palette.rimDark,
                palette.rimBase,
                palette.rimHighlight,
                palette.rimBase,
                palette.rimDark
            ),
            startX = left,
            endX = right
        )
    )

    clipPath(rimPath) {
        val grooveWidth = 1.2.dp.toPx()
        for (i in -REEDING_HALF_STEPS..REEDING_HALF_STEPS) {
            val phi = (i.toFloat() / (REEDING_HALF_STEPS + 0.6f)) * (PI.toFloat() * 0.5f)
            val gx = center.x + radius * sin(phi)
            val grooveColor = if (i % 2 == 0) {
                palette.rimDark.copy(alpha = 0.55f)
            } else {
                palette.rimHighlight.copy(alpha = 0.45f)
            }
            drawLine(
                color = grooveColor,
                start = Offset(gx, min(frontY, backY) - ry),
                end = Offset(gx, maxOf(frontY, backY) + ry),
                strokeWidth = grooveWidth
            )
        }
    }

    drawPath(
        path = rimPath,
        color = palette.stroke,
        style = Stroke(width = strokeWidth)
    )
}

private fun DrawScope.drawCoinFace(
    radius: Float,
    isHeads: Boolean,
    text: String,
    palette: CoinPalette,
    strokeWidth: Float,
    innerStrokeWidth: Float,
    sheenPosition: Float,
    textMeasurer: TextMeasurer,
    baseStyle: TextStyle
) {
    val coinCircle = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }

    drawCircle(
        color = palette.faceBase,
        radius = radius,
        center = center
    )

    val bezelRadius = radius * 0.87f
    drawCircle(
        color = palette.faceBezel,
        radius = bezelRadius,
        center = center
    )

    val pearlOrbit = radius * 0.935f
    val pearlRadius = (radius * 0.024f).coerceAtLeast(1.3.dp.toPx())
    for (i in 0 until PEARL_COUNT) {
        val angle = (i.toFloat() / PEARL_COUNT) * (2f * PI.toFloat())
        val px = center.x + cos(angle) * pearlOrbit
        val py = center.y + sin(angle) * pearlOrbit
        drawCircle(
            color = palette.emblem.copy(alpha = 0.68f),
            radius = pearlRadius,
            center = Offset(px, py)
        )
    }

    val medallionRadius = radius * 0.77f
    val medallionColor = if (isHeads) palette.headsMedallion else palette.tailsMedallion
    drawCircle(
        color = medallionColor,
        radius = medallionRadius,
        center = center
    )

    drawCircle(
        color = palette.stroke.copy(alpha = 0.55f),
        radius = medallionRadius,
        center = center,
        style = Stroke(width = innerStrokeWidth)
    )

    if (isHeads) {
        drawArc(
            color = palette.sheen.copy(alpha = 0.42f),
            startAngle = 200f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(center.x - medallionRadius * 0.9f, center.y - medallionRadius * 0.9f),
            size = Size(medallionRadius * 1.8f, medallionRadius * 1.8f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawStarOrnament(
            cx = center.x,
            cy = center.y - medallionRadius * 0.56f,
            outerR = radius * 0.085f,
            color = palette.emblem
        )
        drawStarOrnament(
            cx = center.x,
            cy = center.y + medallionRadius * 0.56f,
            outerR = radius * 0.065f,
            color = palette.emblem.copy(alpha = 0.75f)
        )
    } else {
        drawCircle(
            color = palette.emblem.copy(alpha = 0.25f),
            radius = medallionRadius * 0.84f,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
        drawDiamondOrnament(
            cx = center.x,
            cy = center.y - medallionRadius * 0.56f,
            halfSize = radius * 0.075f,
            color = palette.emblem
        )
        drawDiamondOrnament(
            cx = center.x,
            cy = center.y + medallionRadius * 0.56f,
            halfSize = radius * 0.06f,
            color = palette.emblem.copy(alpha = 0.75f)
        )
    }

    val safeText = text.ifBlank { if (isHeads) "HEADS" else "TAILS" }
    val maxTextWidth = medallionRadius * 1.56f
    val initialSp = when {
        safeText.length <= 1 -> 34f
        safeText.length == 2 -> 28f
        safeText.length <= 4 -> 22f
        else -> 17.5f
    }
    var resolvedSp = initialSp
    var textLayout = textMeasurer.measure(
        text = safeText,
        style = baseStyle.copy(
            fontSize = resolvedSp.sp,
            fontWeight = FontWeight.Black,
            color = palette.ink
        ),
        maxLines = 1
    )
    while (textLayout.size.width > maxTextWidth && resolvedSp > 11f) {
        resolvedSp -= 1.5f
        textLayout = textMeasurer.measure(
            text = safeText,
            style = baseStyle.copy(
                fontSize = resolvedSp.sp,
                fontWeight = FontWeight.Black,
                color = palette.ink
            ),
            maxLines = 1
        )
    }
    drawText(
        textLayoutResult = textLayout,
        topLeft = Offset(
            x = center.x - textLayout.size.width * 0.5f,
            y = center.y - textLayout.size.height * 0.5f
        )
    )

    if (sheenPosition in -0.5f..1.6f) {
        clipPath(coinCircle) {
            val bandHalfWidth = radius * 0.36f
            val sweepCenter = center.x - radius + (sheenPosition * radius * 2f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.sheen.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    start = Offset(sweepCenter - bandHalfWidth, center.y - radius),
                    end = Offset(sweepCenter + bandHalfWidth, center.y + radius)
                ),
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f)
            )
        }
    }

    drawCircle(
        color = palette.stroke,
        radius = radius,
        center = center,
        style = Stroke(width = strokeWidth)
    )
}

private fun DrawScope.drawStarOrnament(
    cx: Float,
    cy: Float,
    outerR: Float,
    color: Color
) {
    val innerR = outerR * 0.42f
    val path = Path().apply {
        moveTo(cx, cy - outerR)
        lineTo(cx + innerR, cy - innerR)
        lineTo(cx + outerR, cy)
        lineTo(cx + innerR, cy + innerR)
        lineTo(cx, cy + outerR)
        lineTo(cx - innerR, cy + innerR)
        lineTo(cx - outerR, cy)
        lineTo(cx - innerR, cy - innerR)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawDiamondOrnament(
    cx: Float,
    cy: Float,
    halfSize: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(cx, cy - halfSize)
        lineTo(cx + halfSize, cy)
        lineTo(cx, cy + halfSize)
        lineTo(cx - halfSize, cy)
        close()
    }
    drawPath(path = path, color = color)
}
