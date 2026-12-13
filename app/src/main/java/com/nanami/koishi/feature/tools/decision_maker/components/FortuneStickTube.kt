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
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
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
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DRAG_ENERGY_DIVISOR_DP = 560f
private const val DRAG_TICK_DISTANCE_DP = 24f
private const val MIN_DRAG_HAPTIC_INTERVAL_MS = 45L
private const val LONG_PRESS_CHARGE_DELAY_MS = 180L
private const val HAPTIC_INTERVAL_MS = 120L

@Composable
fun FortuneStickTube(
    topicId: String,
    phase: DecisionPhase,
    energy: Float,
    isAutoShaking: Boolean,
    isHoldCharging: Boolean,
    drawnSlotIndex: Int,
    stickNumber: Int?,
    animationToken: Long,
    isPoolExhausted: Boolean,
    hapticsEnabled: Boolean,
    onShakeProgress: (Float) -> Unit,
    onStartHoldCharge: () -> Unit,
    onReleaseCharge: () -> Unit,
    onCancelCharge: () -> Unit,
    onTapDraw: () -> Unit,
    onFlingDraw: () -> Unit,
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

    val dragOffsetX = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    val dragTilt = remember { Animatable(0f) }
    val dragRattle = remember { Animatable(0f) }
    val tubeRecoilY = remember { Animatable(0f) }
    val liftProgress = remember { Animatable(0f) }
    val rattlePhaseDeg = remember { mutableFloatStateOf(0f) }
    val lastFlingEjectAngleDeg = remember { mutableStateOf<Float?>(null) }
    val lastFlingInitialLiftVel = remember { mutableFloatStateOf(0f) }

    val wobble = rememberInfiniteTransition(label = "tubeWobble")
        .animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing)),
            label = "tubeWobblePhase"
        )

    val phaseState = rememberUpdatedState(phase)
    val energyState = rememberUpdatedState(energy)
    val interactiveState = rememberUpdatedState(
        !isAutoShaking && (phase == DecisionPhase.IDLE || phase == DecisionPhase.SHAKING || phase == DecisionPhase.RESULT)
    )
    val exhaustedState = rememberUpdatedState(isPoolExhausted)
    val hapticsState = rememberUpdatedState(hapticsEnabled)
    val progressState = rememberUpdatedState(onShakeProgress)
    val startHoldChargeState = rememberUpdatedState(onStartHoldCharge)
    val releaseState = rememberUpdatedState(onReleaseCharge)
    val cancelChargeState = rememberUpdatedState(onCancelCharge)
    val tapDrawState = rememberUpdatedState(onTapDraw)
    val flingDrawState = rememberUpdatedState(onFlingDraw)
    val exhaustedAttemptState = rememberUpdatedState(onExhaustedAttempt)
    val drawFinishedState = rememberUpdatedState(onDrawFinished)

    LaunchedEffect(isAutoShaking, isHoldCharging, hapticsEnabled) {
        if (!isAutoShaking && !isHoldCharging) return@LaunchedEffect
        if (isHoldCharging) {
            view.performClockTickHaptic(hapticsState.value)
        }
        while (isActive) {
            val intervalMs = if (isHoldCharging) {
                (145L - (energyState.value * 75f).roundToInt()).coerceAtLeast(65L)
            } else {
                HAPTIC_INTERVAL_MS
            }
            delay(intervalMs)
            view.performClockTickHaptic(hapticsState.value)
        }
    }

    LaunchedEffect(phase, animationToken) {
        when (phase) {
            DecisionPhase.DRAWING -> {
                val flingVel = lastFlingInitialLiftVel.floatValue
                val isFlingDraw = flingVel > 0.1f
                liftProgress.snapTo(0f)
                view.performConfirmHaptic(hapticsEnabled)
                coroutineScope {
                    launch {
                        tubeRecoilY.snapTo(with(density) { (if (isFlingDraw) 8f else 6f).dp.toPx() })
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
                                dampingRatio = if (isFlingDraw) 0.48f else 0.56f,
                                stiffness = Spring.StiffnessMedium,
                                visibilityThreshold = 0.005f
                            ),
                            initialVelocity = flingVel
                        )
                    }
                }
                drawFinishedState.value()
            }
            DecisionPhase.RESULT -> {
                liftProgress.snapTo(1f)
            }
            DecisionPhase.IDLE, DecisionPhase.SHAKING -> {
                lastFlingEjectAngleDeg.value = null
                lastFlingInitialLiftVel.floatValue = 0f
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
        val dragBounds = remember(geometry, stageWidthPx, stageHeightPx, density.density, shadowOffsetPx) {
            resolveTubeDragBounds(
                geometry = geometry,
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                density = density.density,
                shadowOffsetPx = shadowOffsetPx
            )
        }
        val dragBoundsState = rememberUpdatedState(dragBounds)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(topicId) {
                    val touchSlopPx = viewConfiguration.touchSlop
                    val velocityTracker = VelocityTracker()
                    val settleSpec = spring<Float>(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    var dragSettleJob: Job? = null

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (exhaustedState.value) {
                            exhaustedAttemptState.value()
                            waitForUpOrCancellation()
                            return@awaitEachGesture
                        }
                        if (!interactiveState.value) return@awaitEachGesture

                        dragSettleJob?.cancel()
                        velocityTracker.resetTracking()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        var hasDragged = false
                        var didEnterHoldCharge = false
                        var totalDragDistanceDp = 0f
                        var tickAccumulatorDp = 0f
                        var lastHapticTimeMs = 0L
                        var lastMoveTimeMs = down.uptimeMillis
                        var smoothVxDp = 0f
                        var smoothVyDp = 0f
                        var cancelled = false
                        var completedNormally = false

                        val holdChargeJob: Job = scope.launch {
                            delay(LONG_PRESS_CHARGE_DELAY_MS)
                            if (!hasDragged && interactiveState.value && !exhaustedState.value) {
                                didEnterHoldCharge = true
                                startHoldChargeState.value()
                            }
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val activeChanges = event.changes.filter { it.pressed }
                                if (activeChanges.isEmpty()) {
                                    val primaryUp = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    cancelled = primaryUp == null || !primaryUp.changedToUp()
                                    completedNormally = true
                                    break
                                }

                                val primary = event.changes.firstOrNull { it.id == down.id } ?: activeChanges.first()
                                velocityTracker.addPosition(primary.uptimeMillis, primary.position)

                                val distFromDownPx = (primary.position - down.position).getDistance()
                                if (!hasDragged && distFromDownPx > touchSlopPx) {
                                    hasDragged = true
                                    if (!didEnterHoldCharge) {
                                        holdChargeJob.cancel()
                                    }
                                }

                                val delta = primary.positionChange()
                                if (hasDragged && delta != Offset.Zero && interactiveState.value) {
                                    primary.consume()
                                    val dtMs = (primary.uptimeMillis - lastMoveTimeMs).coerceIn(1L, 64L)
                                    lastMoveTimeMs = primary.uptimeMillis
                                    val dtSec = dtMs / 1000f
                                    val dxDp = delta.x / density.density
                                    val dyDp = delta.y / density.density
                                    val instVxDp = dxDp / dtSec
                                    val instVyDp = dyDp / dtSec
                                    smoothVxDp = smoothVxDp * 0.65f + instVxDp * 0.35f
                                    smoothVyDp = smoothVyDp * 0.65f + instVyDp * 0.35f
                                    val speedDp = hypot(smoothVxDp, smoothVyDp)

                                    val bounds = dragBoundsState.value
                                    val nextX = bounds.clampX(dragOffsetX.value + delta.x)
                                    val nextY = bounds.clampY(dragOffsetY.value + delta.y)
                                    val targetTilt = resolveDragTiltDegrees(
                                        velocityXdpPerSec = smoothVxDp,
                                        velocityYdpPerSec = smoothVyDp,
                                        offsetXdp = nextX / density.density
                                    )
                                    val rattleTarget = (speedDp / 900f).coerceIn(0f, 1f)
                                    rattlePhaseDeg.floatValue =
                                        (rattlePhaseDeg.floatValue + speedDp * dtSec * 0.9f) % 36000f

                                    scope.launch {
                                        dragOffsetX.snapTo(nextX)
                                        dragOffsetY.snapTo(nextY)
                                        dragTilt.snapTo(dragTilt.value + (targetTilt - dragTilt.value) * 0.42f)
                                        dragRattle.snapTo(rattleTarget)
                                    }

                                    val stepDistDp = hypot(dxDp, dyDp)
                                    totalDragDistanceDp += stepDistDp
                                    tickAccumulatorDp += stepDistDp
                                    if (tickAccumulatorDp >= DRAG_TICK_DISTANCE_DP) {
                                        tickAccumulatorDp %= DRAG_TICK_DISTANCE_DP
                                        val now = primary.uptimeMillis
                                        if (now - lastHapticTimeMs >= MIN_DRAG_HAPTIC_INTERVAL_MS) {
                                            lastHapticTimeMs = now
                                            view.performClockTickHaptic(hapticsState.value)
                                        }
                                    }

                                    val speedBoost = 1f + (speedDp / 1100f).coerceIn(0f, 1.15f)
                                    progressState.value((stepDistDp * speedBoost) / DRAG_ENERGY_DIVISOR_DP)
                                }
                            }
                        } finally {
                            holdChargeJob.cancel()
                            val releaseVelocity = velocityTracker.calculateVelocity()
                            val vxDp = releaseVelocity.x / density.density
                            val vyDp = releaseVelocity.y / density.density
                            val releaseSpeedDp = hypot(vxDp, vyDp)
                            val isFling = completedNormally && !cancelled && hasDragged &&
                                shouldFlingDraw(
                                    speedDpPerSec = releaseSpeedDp,
                                    dragDistanceDp = totalDragDistanceDp
                                )

                            if (isFling && interactiveState.value && !exhaustedState.value) {
                                val targetSlot = slots.getOrNull(targetSlotIndex)
                                lastFlingEjectAngleDeg.value = resolveFlingEjectAngleDeg(
                                    baseEjectAngleDeg = targetSlot?.ejectAngleDeg ?: 10f,
                                    flingVxDpPerSec = vxDp
                                )
                                lastFlingInitialLiftVel.floatValue = (releaseSpeedDp / 140f).coerceIn(4f, 12f)
                            } else if (!isFling && phaseState.value != DecisionPhase.DRAWING) {
                                lastFlingEjectAngleDeg.value = null
                                lastFlingInitialLiftVel.floatValue = 0f
                            }

                            dragSettleJob = scope.launch {
                                launch {
                                    dragOffsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = settleSpec,
                                        initialVelocity = if (completedNormally && !cancelled) {
                                            releaseVelocity.x.coerceIn(-2400f, 2400f)
                                        } else {
                                            0f
                                        }
                                    )
                                }
                                launch {
                                    dragOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = settleSpec,
                                        initialVelocity = if (completedNormally && !cancelled) {
                                            releaseVelocity.y.coerceIn(-2400f, 2400f)
                                        } else {
                                            0f
                                        }
                                    )
                                }
                                launch { dragTilt.animateTo(0f, settleSpec) }
                                launch { dragRattle.animateTo(0f, tween(180)) }
                            }

                            if (!completedNormally || cancelled) {
                                if (didEnterHoldCharge || phaseState.value == DecisionPhase.SHAKING) {
                                    cancelChargeState.value()
                                }
                            } else if (!exhaustedState.value) {
                                when {
                                    phaseState.value == DecisionPhase.DRAWING -> Unit
                                    isFling -> flingDrawState.value()
                                    didEnterHoldCharge -> releaseState.value()
                                    !hasDragged && interactiveState.value -> tapDrawState.value()
                                    phaseState.value == DecisionPhase.SHAKING -> cancelChargeState.value()
                                }
                            }
                        }
                    }
                }
                .graphicsLayer {
                    val wobbleRad = wobble.value * PI.toFloat() / 180f
                    val shakeTiltAmp = if (isAutoShaking) 9.5f else 5.5f
                    val shakeHopAmp = with(density) { (if (isAutoShaking) 5.5f else 3.2f).dp.toPx() }
                    rotationZ = dragTilt.value + sin(wobbleRad) * energy * shakeTiltAmp
                    translationX = dragOffsetX.value
                    translationY = dragOffsetY.value + tubeRecoilY.value + cos(wobbleRad * 1.4f) * energy * shakeHopAmp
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
                strokeWidthPx = strokeWidthPx,
                ejectAngleOverrideDeg = lastFlingEjectAngleDeg.value,
                dragRattleIntensity = dragRattle.value,
                rattlePhaseDeg = rattlePhaseDeg.floatValue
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
