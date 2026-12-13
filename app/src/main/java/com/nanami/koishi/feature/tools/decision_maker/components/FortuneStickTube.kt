package com.nanami.koishi.feature.tools.decision_maker.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.klickui.theme.KlickMotion
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionPhase
import com.nanami.koishi.feature.tools.decision_maker.engine.FortuneDrawPool
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private const val MAX_DRAG_TILT_DEGREES = 14f
private const val MAX_DRAG_PULL_DP = 18f
private const val DRAG_ENERGY_DIVISOR_DP = 750f
private const val DRAG_TICK_DISTANCE_DP = 28f
private const val HOLD_INITIAL_DELAY_MS = 90L
private const val HOLD_TICK_MS = 32L
private const val HOLD_ENERGY_STEP = 0.032f
private const val HAPTIC_INTERVAL_MS = 120L

@Composable
fun FortuneStickTube(
    topicId: String,
    phase: DecisionPhase,
    energy: Float,
    isAutoShaking: Boolean,
    drawnSlotIndex: Int,
    stickNumber: Int?,
    animationToken: Long,
    isPoolExhausted: Boolean,
    hapticsEnabled: Boolean,
    onShakeProgress: (Float) -> Unit,
    onReleaseCharge: () -> Unit,
    onExhaustedAttempt: () -> Unit,
    onDrawFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberTubePalette()
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()
    val sealText = stringResource(R.string.decision_tube_seal)
    val stickNumberText = stickNumber?.let { stringResource(R.string.decision_stick_number, it) }

    val slots = remember { buildStickSlots(FortuneDrawPool.STICK_SLOT_COUNT) }
    val targetSlotIndex = drawnSlotIndex.coerceIn(0, slots.lastIndex)

    val dragTilt = remember { Animatable(0f) }
    val dragPull = remember { Animatable(0f) }
    val tubeRecoilY = remember { Animatable(0f) }
    val liftProgress = remember { Animatable(0f) }

    val wobble = rememberInfiniteTransition(label = "tubeWobble")
        .animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing)),
            label = "tubeWobblePhase"
        )

    val phaseState = rememberUpdatedState(phase)
    val interactiveState = rememberUpdatedState(
        !isAutoShaking && (phase == DecisionPhase.IDLE || phase == DecisionPhase.SHAKING || phase == DecisionPhase.RESULT)
    )
    val exhaustedState = rememberUpdatedState(isPoolExhausted)
    val hapticsState = rememberUpdatedState(hapticsEnabled)
    val progressState = rememberUpdatedState(onShakeProgress)
    val releaseState = rememberUpdatedState(onReleaseCharge)
    val exhaustedAttemptState = rememberUpdatedState(onExhaustedAttempt)
    val drawFinishedState = rememberUpdatedState(onDrawFinished)

    LaunchedEffect(isAutoShaking, hapticsEnabled) {
        if (!isAutoShaking) return@LaunchedEffect
        while (isActive) {
            view.performClockTickHaptic(hapticsState.value)
            delay(HAPTIC_INTERVAL_MS)
        }
    }

    LaunchedEffect(phase, animationToken) {
        when (phase) {
            DecisionPhase.DRAWING -> {
                liftProgress.snapTo(0f)
                view.performConfirmHaptic(hapticsEnabled)
                coroutineScope {
                    launch {
                        tubeRecoilY.snapTo(with(density) { 6.dp.toPx() })
                        tubeRecoilY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                    launch {
                        liftProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = 0.56f,
                                stiffness = Spring.StiffnessMedium,
                                visibilityThreshold = 0.005f
                            )
                        )
                    }
                }
                drawFinishedState.value()
            }
            DecisionPhase.RESULT -> {
                liftProgress.snapTo(1f)
            }
            DecisionPhase.IDLE, DecisionPhase.SHAKING -> {
                liftProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 150, easing = KlickMotion.SnappyBrakeEasing)
                )
            }
            else -> Unit
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val stageWidthPx = with(density) { maxWidth.toPx() }
        val stageHeightPx = with(density) { maxHeight.toPx() }
        val geometry = remember(stageWidthPx, stageHeightPx, density.density) {
            buildFlatTubeGeometry(
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                density = density.density
            )
        }

        val sealStyle = KlickTheme.typography.titleMedium.copy(
            fontSize = (20f * geometry.scale).sp,
            fontWeight = FontWeight.Black
        )
        val sealTextLayout = remember(sealText, geometry.scale, sealStyle) {
            textMeasurer.measure(text = sealText, style = sealStyle)
        }
        val stickNumberStyle = KlickTheme.typography.labelSmall.copy(
            fontSize = (9.5f * geometry.scale).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            fontFeatureSettings = "tnum"
        )
        val stickNumberLayout = remember(stickNumberText, geometry.scale, stickNumberStyle) {
            stickNumberText?.let {
                textMeasurer.measure(text = it, style = stickNumberStyle, maxLines = 1)
            }
        }

        val strokeWidthPx = with(density) { (2f * geometry.scale).coerceAtLeast(1.5f).dp.toPx() }
        val shadowOffsetPx = with(density) { (4f * geometry.scale).coerceAtLeast(2.5f).dp.toPx() }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(topicId) {
                    val maxPullPx = MAX_DRAG_PULL_DP * density.density
                    val settleSpec = spring<Float>(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (exhaustedState.value) {
                            exhaustedAttemptState.value()
                            do {
                                val event = awaitPointerEvent()
                            } while (event.changes.any { it.pressed })
                            return@awaitEachGesture
                        }
                        if (!interactiveState.value) return@awaitEachGesture

                        var cancelled = false
                        var tickAccumulator = 0f
                        val holdChargeJob: Job = scope.launch {
                            delay(HOLD_INITIAL_DELAY_MS)
                            var hapticElapsed = HAPTIC_INTERVAL_MS
                            while (isActive && interactiveState.value && !exhaustedState.value) {
                                hapticElapsed += HOLD_TICK_MS
                                if (hapticElapsed >= HAPTIC_INTERVAL_MS) {
                                    hapticElapsed = 0L
                                    view.performClockTickHaptic(hapticsState.value)
                                }
                                progressState.value(HOLD_ENERGY_STEP)
                                delay(HOLD_TICK_MS)
                            }
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val activeChanges = event.changes.filter { it.pressed }
                                if (activeChanges.isEmpty()) {
                                    cancelled = event.changes.all { it.changedToUpIgnoreConsumed().not() && it.isConsumed }
                                    break
                                }
                                val primary = event.changes.firstOrNull { it.id == down.id } ?: activeChanges.first()
                                val delta = primary.positionChange()
                                if (delta != androidx.compose.ui.geometry.Offset.Zero && interactiveState.value) {
                                    primary.consume()
                                    val dxDp = delta.x / density.density
                                    val dyDp = delta.y / density.density
                                    scope.launch {
                                        dragTilt.snapTo(
                                            (dragTilt.value + dxDp * 0.45f)
                                                .coerceIn(-MAX_DRAG_TILT_DEGREES, MAX_DRAG_TILT_DEGREES)
                                        )
                                        dragPull.snapTo(
                                            (dragPull.value + delta.y * 0.3f)
                                                .coerceIn(-maxPullPx, maxPullPx)
                                        )
                                    }
                                    val distanceDp = hypot(dxDp, dyDp)
                                    tickAccumulator += distanceDp
                                    if (tickAccumulator >= DRAG_TICK_DISTANCE_DP) {
                                        tickAccumulator %= DRAG_TICK_DISTANCE_DP
                                        view.performClockTickHaptic(hapticsState.value)
                                    }
                                    progressState.value(distanceDp / DRAG_ENERGY_DIVISOR_DP)
                                }
                            }
                        } finally {
                            holdChargeJob.cancel()
                            scope.launch {
                                dragTilt.animateTo(0f, settleSpec)
                                dragPull.animateTo(0f, settleSpec)
                            }
                        }

                        if (!cancelled && phaseState.value == DecisionPhase.SHAKING && !exhaustedState.value) {
                            releaseState.value()
                        }
                    }
                }
                .graphicsLayer {
                    val wobbleRad = wobble.value * PI.toFloat() / 180f
                    val shakeTiltAmp = if (isAutoShaking) 9.5f else 5.5f
                    val shakeHopAmp = with(density) { (if (isAutoShaking) 5.5f else 3.2f).dp.toPx() }
                    rotationZ = dragTilt.value + sin(wobbleRad) * energy * shakeTiltAmp
                    translationY = dragPull.value + tubeRecoilY.value + cos(wobbleRad * 1.4f) * energy * shakeHopAmp
                    transformOrigin = TransformOrigin(0.5f, 0.85f)
                }
        ) {
            drawTubeBack(
                geometry = geometry,
                palette = palette,
                strokeWidthPx = strokeWidthPx,
                shadowOffsetPx = shadowOffsetPx
            )
            drawBambooSticks(
                geometry = geometry,
                palette = palette,
                slots = slots,
                targetSlotIndex = targetSlotIndex,
                liftProgress = liftProgress.value,
                wobbleDeg = wobble.value,
                energy = energy,
                stickNumberLayout = stickNumberLayout,
                strokeWidthPx = strokeWidthPx
            )
            drawTubeFront(
                geometry = geometry,
                palette = palette,
                strokeWidthPx = strokeWidthPx,
                sealTextLayout = sealTextLayout
            )
        }
    }
}
