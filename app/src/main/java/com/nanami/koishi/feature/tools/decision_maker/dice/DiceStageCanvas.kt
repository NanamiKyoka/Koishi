package com.nanami.koishi.feature.tools.decision_maker.dice

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.feature.tools.decision_maker.components.performClockTickHaptic
import com.nanami.koishi.feature.tools.decision_maker.components.performConfirmHaptic
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val LONG_PRESS_CHARGE_DELAY_MS = 180L
private const val FLING_SPEED_THRESHOLD_DP = 420f
private const val COLLISION_HAPTIC_COOLDOWN_MS = 65L

@Immutable
internal data class DicePalette(
    val face: Color,
    val faceBevel: Color,
    val ink: Color,
    val pip: Color,
    val pipOneFill: Color,
    val pipOneHalo: Color,
    val facetLine: Color,
    val stroke: Color,
    val shadow: Color,
    val accentGlow: Color
)

@Composable
internal fun rememberDicePalette(theme: DiceTheme): DicePalette {
    val colors = KlickTheme.colors
    return remember(theme, colors) {
        val dark = colors.isDark
        when (theme) {
            DiceTheme.IVORY -> DicePalette(
                face = Color(0xFFFFFCF2),
                faceBevel = Color(0xFFEDE4CC),
                ink = Color(0xFF1A1614),
                pip = Color(0xFF1A1614),
                pipOneFill = Color(0xFFDC2626),
                pipOneHalo = Color(0xFFFEE2E2),
                facetLine = Color(0x381A1614),
                stroke = colors.outline,
                shadow = colors.shadow,
                accentGlow = colors.accents.yellow
            )

            DiceTheme.OBSIDIAN -> DicePalette(
                face = Color(0xFF252A38),
                faceBevel = Color(0xFF1A1D28),
                ink = Color(0xFFF5F7FC),
                pip = Color(0xFFF5F7FC),
                pipOneFill = Color(0xFFF43F5E),
                pipOneHalo = Color(0xFF3F1D2B),
                facetLine = Color(0x45A5B4FC),
                stroke = if (dark) Color(0xFF94A3B8) else colors.outline,
                shadow = colors.shadow,
                accentGlow = colors.accents.electricPurple
            )

            DiceTheme.CELADON -> DicePalette(
                face = Color(0xFFB5E8D0),
                faceBevel = Color(0xFF8BD4B2),
                ink = Color(0xFF0F2D1F),
                pip = Color(0xFF0F2D1F),
                pipOneFill = Color(0xFFE11D48),
                pipOneHalo = Color(0xFFFFE4E6),
                facetLine = Color(0x380F2D1F),
                stroke = colors.outline,
                shadow = colors.shadow,
                accentGlow = colors.accents.mint
            )

            DiceTheme.CRIMSON -> DicePalette(
                face = Color(0xFFD94436),
                faceBevel = Color(0xFFB32D20),
                ink = Color(0xFFFFF8EE),
                pip = Color(0xFFFFF8EE),
                pipOneFill = Color(0xFFEF4444),
                pipOneHalo = Color(0xFFFDE047),
                facetLine = Color(0x45FFF8EE),
                stroke = colors.outline,
                shadow = colors.shadow,
                accentGlow = colors.accents.yellow
            )
        }
    }
}

@Composable
fun DiceStageCanvas(
    type: DiceType,
    count: Int,
    theme: DiceTheme,
    customFaces: List<String>,
    phase: DecisionPhase,
    rollPlan: DiceRollPlan?,
    rollToken: Long,
    lockedIndices: Set<Int>,
    dicePositions: List<DicePoint>,
    diceAngles: List<Float>,
    isCharging: Boolean,
    chargeProgress: Float,
    hapticsEnabled: Boolean,
    onTapRoll: () -> Unit,
    onFlingRoll: (vx: Float, vy: Float, power: Float) -> Unit,
    onToggleLock: (Int) -> Unit,
    onUpdateDicePositions: (List<DicePoint>, List<Float>) -> Unit,
    onStageMetricsChanged: (wallMarginX: Float, wallMarginY: Float, minSeparation: Float, aspectRatio: Float) -> Unit,
    onStartCharge: () -> Unit,
    onReleaseCharge: () -> Unit,
    onCancelCharge: () -> Unit,
    onRollFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberDicePalette(theme)
    val colors = KlickTheme.colors
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()
    val baseTypography = KlickTheme.typography

    val rollProgress = remember { Animatable(1f) }
    val impactShake = remember { Animatable(0f) }
    val landingRipple = remember { Animatable(0f) }
    val landingGlow = remember { Animatable(0f) }

    val tremblePhase by rememberInfiniteTransition(label = "diceTremble").animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 82, easing = LinearEasing)),
        label = "diceTrembleAngle"
    )

    val safeCount = DicePhysicsEngine.clampCount(count)
    val restingSlots = remember(safeCount) {
        DicePhysicsEngine.planSlots(safeCount, jitterRadius = 0f)
    }

    val boardBodies = remember { mutableStateListOf<DiceBodyState>() }
    var draggedDieIndex by remember { mutableStateOf<Int?>(null) }
    var isIdlePhysicsActive by remember { mutableStateOf(false) }

    val phaseState = rememberUpdatedState(phase)
    val hapticsState = rememberUpdatedState(hapticsEnabled)
    val hasPlanState = rememberUpdatedState(
        rollPlan != null && rollPlan.type == type && rollPlan.dice.size == safeCount
    )
    val onTapState = rememberUpdatedState(onTapRoll)
    val onFlingRollState = rememberUpdatedState(onFlingRoll)
    val onToggleLockState = rememberUpdatedState(onToggleLock)
    val onUpdateDicePositionsState = rememberUpdatedState(onUpdateDicePositions)
    val onStartChargeState = rememberUpdatedState(onStartCharge)
    val onReleaseChargeState = rememberUpdatedState(onReleaseCharge)
    val onCancelChargeState = rememberUpdatedState(onCancelCharge)
    val onRollFinishedState = rememberUpdatedState(onRollFinished)

    LaunchedEffect(safeCount, type, rollToken, phase, dicePositions, diceAngles) {
        if (phase == DecisionPhase.ROLLING || draggedDieIndex != null || isIdlePhysicsActive) {
            return@LaunchedEffect
        }
        val active = rollPlan?.takeIf { it.type == type && it.dice.size == safeCount }
        val targetBodies = when {
            dicePositions.size == safeCount -> List(safeCount) { idx ->
                DiceBodyState(
                    x = dicePositions[idx].x,
                    y = dicePositions[idx].y,
                    rotationDeg = diceAngles.getOrElse(idx) {
                        active?.dice?.getOrNull(idx)?.restingAngleDeg ?: 0f
                    }
                )
            }
            active != null -> active.dice.map { die ->
                DiceBodyState(
                    x = die.targetSlot.x,
                    y = die.targetSlot.y,
                    rotationDeg = die.restingAngleDeg
                )
            }
            else -> restingSlots.mapIndexed { index, slot ->
                DiceBodyState(
                    x = slot.x,
                    y = slot.y,
                    rotationDeg = if (safeCount == 1) 0f else ((index % 2) * 2 - 1) * 4f
                )
            }
        }
        if (boardBodies.size != targetBodies.size || boardBodies.toList() != targetBodies) {
            boardBodies.clear()
            boardBodies.addAll(targetBodies)
        }
    }

    LaunchedEffect(rollToken) {
        if (rollToken == 0L || phase != DecisionPhase.ROLLING || rollPlan == null) return@LaunchedEffect

        isIdlePhysicsActive = false
        draggedDieIndex = null
        rollProgress.snapTo(0f)
        landingRipple.snapTo(0f)
        landingGlow.snapTo(0f)
        impactShake.snapTo(0f)
        view.performClockTickHaptic(hapticsState.value)

        var firstBounceFired = false
        var secondBounceFired = false

        coroutineScope {
            val bounceWatcher = launch {
                snapshotFlow { rollProgress.value }
                    .distinctUntilChanged()
                    .filter { it > 0.5f }
                    .collect { progress ->
                        if (!firstBounceFired && progress >= 0.56f) {
                            firstBounceFired = true
                            view.performClockTickHaptic(hapticsState.value)
                            launch {
                                impactShake.snapTo(1f)
                                impactShake.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessHigh)
                                )
                            }
                        } else if (!secondBounceFired && progress >= 0.82f) {
                            secondBounceFired = true
                            view.performClockTickHaptic(hapticsState.value)
                            launch {
                                impactShake.snapTo(0.55f)
                                impactShake.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessHigh)
                                )
                            }
                        }
                    }
            }

            rollProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = rollPlan.maxDurationMs,
                    easing = LinearEasing
                )
            )
            bounceWatcher.cancel()
        }

        boardBodies.clear()
        boardBodies.addAll(
            rollPlan.dice.map { die ->
                DiceBodyState(
                    x = die.targetSlot.x,
                    y = die.targetSlot.y,
                    rotationDeg = die.restingAngleDeg
                )
            }
        )

        onRollFinishedState.value()
        view.performConfirmHaptic(hapticsState.value)

        coroutineScope {
            launch {
                impactShake.snapTo(0.75f)
                impactShake.animateTo(
                    0f,
                    spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                landingRipple.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
                landingRipple.snapTo(0f)
            }
            launch {
                landingGlow.snapTo(1f)
                landingGlow.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val topInsetPx = with(density) { 46.dp.toPx() }
        val bottomInsetPx = with(density) { 26.dp.toPx() }
        val strokePx = with(density) { 2.2.dp.toPx() }
        val shadowOffsetPx = with(density) { 3.5.dp.toPx() }

        val stageW = constraints.maxWidth.toFloat().coerceAtLeast(120f)
        val stageH = (constraints.maxHeight.toFloat() - topInsetPx - bottomInsetPx).coerceAtLeast(120f)
        val minDim = min(stageW, stageH)
        val dieSizePx = when {
            safeCount == 1 -> (minDim * 0.36f).coerceIn(
                with(density) { 84.dp.toPx() },
                with(density) { 126.dp.toPx() }
            )
            safeCount <= 3 -> min(minDim * 0.25f, stageW * 0.24f).coerceIn(
                with(density) { 64.dp.toPx() },
                with(density) { 96.dp.toPx() }
            )
            else -> min(minDim * 0.21f, stageW * 0.21f).coerceIn(
                with(density) { 52.dp.toPx() },
                with(density) { 80.dp.toPx() }
            )
        }
        val halfExtentPx = dieSizePx * 0.58f + shadowOffsetPx
        val wallMarginX = (halfExtentPx / stageW).coerceIn(0.08f, 0.36f)
        val wallMarginY = (halfExtentPx / stageH).coerceIn(0.08f, 0.36f)
        val minSeparation = ((dieSizePx * 1.16f) / minDim).coerceIn(0.18f, 0.42f)
        val aspectRatio = (stageW / stageH).coerceIn(0.5f, 2.2f)
        val hitRadius = ((dieSizePx * 0.62f) / minDim).coerceIn(0.09f, 0.28f)

        val stageWState = rememberUpdatedState(stageW)
        val stageHState = rememberUpdatedState(stageH)
        val wallMarginXState = rememberUpdatedState(wallMarginX)
        val wallMarginYState = rememberUpdatedState(wallMarginY)
        val minSeparationState = rememberUpdatedState(minSeparation)
        val aspectRatioState = rememberUpdatedState(aspectRatio)
        val hitRadiusState = rememberUpdatedState(hitRadius)

        LaunchedEffect(wallMarginX, wallMarginY, minSeparation, aspectRatio) {
            onStageMetricsChanged(wallMarginX, wallMarginY, minSeparation, aspectRatio)
        }

        LaunchedEffect(isIdlePhysicsActive, phase) {
            if (!isIdlePhysicsActive || phase == DecisionPhase.ROLLING) return@LaunchedEffect
            var lastCollisionHapticMs = 0L
            while (isActive) {
                delay(16L)
                val result = DicePhysicsEngine.stepIdleBodies(
                    bodies = boardBodies.toList(),
                    pinnedIndex = draggedDieIndex,
                    wallMarginX = wallMarginXState.value,
                    wallMarginY = wallMarginYState.value,
                    minSeparation = minSeparationState.value,
                    aspectRatio = aspectRatioState.value
                )
                for (i in result.bodies.indices) {
                    if (i < boardBodies.size) {
                        boardBodies[i] = result.bodies[i]
                    }
                }
                if (result.collidedIndices.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    if (now - lastCollisionHapticMs >= COLLISION_HAPTIC_COOLDOWN_MS) {
                        lastCollisionHapticMs = now
                        view.performClockTickHaptic(hapticsState.value)
                    }
                }
                if (result.isSettled && draggedDieIndex == null) {
                    isIdlePhysicsActive = false
                    onUpdateDicePositionsState.value(
                        boardBodies.map { DicePoint(it.x, it.y) },
                        boardBodies.map { it.rotationDeg }
                    )
                    break
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(safeCount, type) {
                    val touchSlopPx = viewConfiguration.touchSlop
                    val velocityTracker = VelocityTracker()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (phaseState.value == DecisionPhase.ROLLING) return@awaitEachGesture

                        val currentBodies = if (boardBodies.size == safeCount) {
                            boardBodies.toList()
                        } else {
                            restingSlots.map { DiceBodyState(it.x, it.y) }
                        }
                        if (boardBodies.size != currentBodies.size) {
                            boardBodies.clear()
                            boardBodies.addAll(currentBodies)
                        }

                        val downNorm = DicePoint(
                            x = (down.position.x / stageWState.value).coerceIn(0f, 1f),
                            y = ((down.position.y - topInsetPx) / stageHState.value).coerceIn(0f, 1f)
                        )
                        val hitIndex = DicePhysicsEngine.hitTest(
                            point = downNorm,
                            positions = currentBodies.map { DicePoint(it.x, it.y) },
                            hitRadius = hitRadiusState.value,
                            aspectRatio = aspectRatioState.value
                        )

                        if (hitIndex != null) {
                            down.consume()
                            var hasDragged = false
                            var lastCollisionHapticMs = 0L
                            val grabOffsetX = currentBodies[hitIndex].x - downNorm.x
                            val grabOffsetY = currentBodies[hitIndex].y - downNorm.y
                            var cancelled = false

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val active = event.changes.filter { it.pressed }
                                    if (active.isEmpty()) {
                                        val upChange = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        cancelled = upChange == null || !upChange.changedToUpIgnoreConsumed()
                                        break
                                    }
                                    val primary = event.changes.firstOrNull { it.id == down.id }
                                        ?: active.first()
                                    val distPx = (primary.position - down.position).getDistance()
                                    if (!hasDragged && distPx > touchSlopPx) {
                                        hasDragged = true
                                        draggedDieIndex = hitIndex
                                    }
                                    if (hasDragged) {
                                        primary.consume()
                                        val pointerNormX = primary.position.x / stageWState.value
                                        val pointerNormY =
                                            (primary.position.y - topInsetPx) / stageHState.value
                                        val dragResult = DicePhysicsEngine.dragStep(
                                            bodies = boardBodies.toList(),
                                            draggedIndex = hitIndex,
                                            targetPosition = DicePoint(
                                                x = pointerNormX + grabOffsetX,
                                                y = pointerNormY + grabOffsetY
                                            ),
                                            wallMarginX = wallMarginXState.value,
                                            wallMarginY = wallMarginYState.value,
                                            minSeparation = minSeparationState.value,
                                            aspectRatio = aspectRatioState.value
                                        )
                                        for (i in dragResult.bodies.indices) {
                                            if (i < boardBodies.size) {
                                                boardBodies[i] = dragResult.bodies[i]
                                            }
                                        }
                                        if (dragResult.collidedIndices.isNotEmpty()) {
                                            isIdlePhysicsActive = true
                                            val now = System.currentTimeMillis()
                                            if (now - lastCollisionHapticMs >= COLLISION_HAPTIC_COOLDOWN_MS) {
                                                lastCollisionHapticMs = now
                                                view.performClockTickHaptic(hapticsState.value)
                                            }
                                        }
                                    }
                                }
                            } finally {
                                draggedDieIndex = null
                            }

                            if (!cancelled) {
                                if (hasDragged) {
                                    if (!isIdlePhysicsActive) {
                                        onUpdateDicePositionsState.value(
                                            boardBodies.map { DicePoint(it.x, it.y) },
                                            boardBodies.map { it.rotationDeg }
                                        )
                                    }
                                } else if (phaseState.value != DecisionPhase.ROLLING) {
                                    if (hasPlanState.value) {
                                        view.performClockTickHaptic(hapticsState.value)
                                        onToggleLockState.value(hitIndex)
                                    } else {
                                        onTapState.value()
                                    }
                                }
                            }
                        } else {
                            down.consume()
                            velocityTracker.resetTracking()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)
                            var didCharge = false
                            var hasSwiped = false
                            var cancelled = false
                            val chargeTriggerJob: Job = scope.launch {
                                delay(LONG_PRESS_CHARGE_DELAY_MS)
                                if (!hasSwiped && phaseState.value != DecisionPhase.ROLLING) {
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
                                            ?: event.changes.firstOrNull()
                                        cancelled = upChange == null ||
                                            (!upChange.changedToUpIgnoreConsumed() && upChange.isConsumed)
                                        break
                                    }
                                    val primary = event.changes.firstOrNull { it.id == down.id }
                                        ?: active.first()
                                    velocityTracker.addPosition(primary.uptimeMillis, primary.position)
                                    val distPx = (primary.position - down.position).getDistance()
                                    if (!hasSwiped && distPx > touchSlopPx) {
                                        hasSwiped = true
                                        if (!didCharge) {
                                            chargeTriggerJob.cancel()
                                        }
                                    }
                                    if (hasSwiped && !didCharge) {
                                        primary.consume()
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
                            } else if (!cancelled && phaseState.value != DecisionPhase.ROLLING) {
                                if (hasSwiped) {
                                    val velPx = velocityTracker.calculateVelocity()
                                    val speedDp = hypot(velPx.x, velPx.y) / density.density
                                    if (speedDp >= FLING_SPEED_THRESHOLD_DP) {
                                        val vxNorm = (velPx.x / stageWState.value).coerceIn(-5f, 5f)
                                        val vyNorm = (velPx.y / stageHState.value).coerceIn(-5f, 5f)
                                        val power =
                                            ((speedDp - FLING_SPEED_THRESHOLD_DP) / 1800f)
                                                .coerceIn(0.35f, 1f)
                                        onFlingRollState.value(vxNorm, vyNorm, power)
                                    }
                                } else {
                                    onTapState.value()
                                }
                            }
                        }
                    }
                }
        ) {
            val liftMaxPx = (stageH * 0.24f).coerceIn(28.dp.toPx(), 78.dp.toPx())
            val stageShakeX = sin(impactShake.value * 24f) * impactShake.value * 3.5.dp.toPx()
            val stageShakeY = cos(impactShake.value * 20f) * impactShake.value * 2.5.dp.toPx()

            if (isCharging) {
                val center = Offset(stageW * 0.5f, topInsetPx + stageH * 0.52f)
                val pulseRadius =
                    minDim * (0.24f + 0.06f * sin(tremblePhase * 0.5f) + chargeProgress * 0.08f)
                drawCircle(
                    color = palette.accentGlow.copy(alpha = 0.22f + chargeProgress * 0.24f),
                    radius = pulseRadius,
                    center = center,
                    style = Stroke(width = (2.5.dp + 1.5.dp * chargeProgress).toPx())
                )
            }

            val activePlan = rollPlan?.takeIf {
                it.type == type && it.dice.size == safeCount
            }
            val rollingPlan = activePlan?.takeIf { phase == DecisionPhase.ROLLING }
            val isRolling = rollingPlan != null
            val showPlan = activePlan != null &&
                (phase == DecisionPhase.ROLLING || phase == DecisionPhase.RESULT)

            val frames: List<Triple<DiceDieMotion?, DiceFrameState, String?>> = if (rollingPlan != null) {
                val elapsedMs = rollProgress.value * rollingPlan.maxDurationMs
                rollingPlan.dice.map { motion ->
                    val dieProgress = if (motion.locked) {
                        1f
                    } else {
                        (elapsedMs / motion.durationMs.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    }
                    val sampled = DicePhysicsEngine.sampleMotion(
                        motion = motion,
                        type = rollingPlan.type,
                        globalProgress = dieProgress
                    )
                    val label = if (rollingPlan.type.isCustom) {
                        customFaces.getOrNull(sampled.displayValue - 1)?.takeIf { it.isNotBlank() }
                            ?: motion.customLabel
                            ?: sampled.displayValue.toString()
                    } else {
                        null
                    }
                    Triple(motion, sampled, label)
                }
            } else {
                val liveBodies = if (boardBodies.size == safeCount) {
                    boardBodies
                } else {
                    restingSlots.mapIndexed { index, slot ->
                        DiceBodyState(
                            x = slot.x,
                            y = slot.y,
                            rotationDeg = if (safeCount == 1) 0f else ((index % 2) * 2 - 1) * 4f
                        )
                    }
                }
                List(safeCount) { index ->
                    val body = liveBodies[index]
                    val planDie = activePlan?.dice?.getOrNull(index)
                    val displayValue = planDie?.value ?: when {
                        type.isCustom -> (index % DiceFaceSanitizer.CUSTOM_FACE_COUNT) + 1
                        safeCount == 1 -> type.sides
                        else -> (index % type.sides) + 1
                    }
                    val customLabel = if (type.isCustom) {
                        customFaces.getOrNull(displayValue - 1)?.takeIf { it.isNotBlank() }
                            ?: planDie?.customLabel
                            ?: displayValue.toString()
                    } else {
                        null
                    }
                    val frame = DiceFrameState(
                        x = body.x,
                        y = body.y,
                        liftHeightFactor = 0f,
                        scale = if (draggedDieIndex == index) 1.07f else 1f,
                        rotationDeg = body.rotationDeg,
                        displayValue = displayValue,
                        settled = true
                    )
                    Triple(planDie, frame, customLabel)
                }
            }

            val comboAccentColor = when (activePlan?.combo) {
                DiceComboKind.NAT_20, DiceComboKind.ALL_MAX -> colors.accents.yellow
                DiceComboKind.NAT_1 -> colors.accents.coral
                DiceComboKind.ALL_SAME -> colors.accents.mint
                DiceComboKind.STRAIGHT -> colors.accents.blue
                null -> palette.accentGlow
            }
            val lockBadgeFill = colors.accents.blue
            val lockBadgeInk = colors.contentColorFor(lockBadgeFill)

            val ripple = landingRipple.value
            if (ripple > 0.001f && showPlan) {
                val fade = (1f - ripple).coerceIn(0f, 1f)
                frames.forEachIndexed { idx, (motion, frame, _) ->
                    val isLocked = (motion?.locked == true) || (idx in lockedIndices)
                    if (!isLocked) {
                        val cx = frame.x * stageW
                        val cy = topInsetPx + frame.y * stageH
                        drawCircle(
                            color = comboAccentColor.copy(alpha = 0.45f * fade),
                            radius = dieSizePx * (0.55f + ripple * 0.55f),
                            center = Offset(cx, cy),
                            style = Stroke(width = (2.6.dp.toPx() * fade).coerceAtLeast(1f))
                        )
                    }
                }
            }

            frames.forEachIndexed { idx, (motion, frame, customLabel) ->
                val isLocked = activePlan != null &&
                    ((isRolling && motion?.locked == true) || (!isRolling && idx in lockedIndices))
                val applyChargeMotion = isCharging && !isLocked

                val gatherFactor = if (applyChargeMotion) 0.14f + 0.12f * chargeProgress else 0f
                val gx = frame.x + (0.5f - frame.x) * gatherFactor
                val gy = frame.y + (0.52f - frame.y) * gatherFactor

                val trembleX = if (applyChargeMotion) {
                    sin(tremblePhase + idx * 1.4f) * (1.5f + chargeProgress * 3.5f).dp.toPx()
                } else {
                    0f
                }
                val trembleY = if (applyChargeMotion) {
                    cos(tremblePhase * 1.2f + idx * 0.9f) * (1.2f + chargeProgress * 3.0f).dp.toPx()
                } else {
                    0f
                }
                val trembleRot = if (applyChargeMotion) {
                    sin(tremblePhase * 0.9f + idx) * (3f + chargeProgress * 10f)
                } else {
                    0f
                }

                val centerX = gx * stageW + stageShakeX + trembleX
                val groundY = topInsetPx + gy * stageH + stageShakeY + trembleY
                val liftY = -frame.liftHeightFactor * liftMaxPx
                val dieCenter = Offset(centerX, groundY + liftY)

                val groundShadowScale = (1f - frame.liftHeightFactor * 0.36f).coerceIn(0.45f, 1f)
                val groundShadowAlpha =
                    (0.18f - frame.liftHeightFactor * 0.11f).coerceAtLeast(0.05f)
                drawOval(
                    color = palette.shadow.copy(alpha = groundShadowAlpha),
                    topLeft = Offset(
                        x = centerX - dieSizePx * 0.42f * groundShadowScale,
                        y = groundY + dieSizePx * 0.38f
                    ),
                    size = Size(
                        width = dieSizePx * 0.84f * groundShadowScale,
                        height = dieSizePx * 0.18f * groundShadowScale
                    )
                )

                val highlightAlpha = when {
                    phase == DecisionPhase.RESULT && activePlan?.combo != null ->
                        0.28f + landingGlow.value * 0.45f
                    phase == DecisionPhase.RESULT ->
                        landingGlow.value * 0.55f
                    else -> 0f
                }

                drawDie(
                    type = type,
                    center = dieCenter,
                    sizePx = dieSizePx * frame.scale,
                    rotationDeg = frame.rotationDeg + trembleRot,
                    value = frame.displayValue,
                    customLabel = customLabel,
                    settled = frame.settled && !applyChargeMotion,
                    isLocked = isLocked,
                    lockBadgeFill = lockBadgeFill,
                    lockBadgeInk = lockBadgeInk,
                    palette = palette,
                    strokeWidthPx = strokePx,
                    shadowOffsetPx = shadowOffsetPx * (1f - frame.liftHeightFactor * 0.4f).coerceAtLeast(0.4f),
                    highlightAlpha = highlightAlpha,
                    highlightColor = comboAccentColor,
                    textMeasurer = textMeasurer,
                    baseTextStyle = baseTypography.titleMedium
                )
            }
        }
    }
}

private fun DrawScope.drawDie(
    type: DiceType,
    center: Offset,
    sizePx: Float,
    rotationDeg: Float,
    value: Int,
    customLabel: String?,
    settled: Boolean,
    isLocked: Boolean,
    lockBadgeFill: Color,
    lockBadgeInk: Color,
    palette: DicePalette,
    strokeWidthPx: Float,
    shadowOffsetPx: Float,
    highlightAlpha: Float,
    highlightColor: Color,
    textMeasurer: TextMeasurer,
    baseTextStyle: TextStyle
) {
    val radius = sizePx * 0.5f
    val textCounterRotation = if (settled) {
        val norm = DicePhysicsEngine.normalizeSignedAngle(rotationDeg)
        DicePhysicsEngine.clampReadableAngle(norm) - norm
    } else {
        0f
    }

    withTransform({
        rotate(degrees = rotationDeg, pivot = center)
    }) {
        if (type == DiceType.D6 || type == DiceType.CUSTOM) {
            val topLeft = Offset(center.x - radius, center.y - radius)
            val boxSize = Size(sizePx, sizePx)
            val corner = CornerRadius(sizePx * 0.18f, sizePx * 0.18f)

            if (highlightAlpha > 0.01f) {
                val pad = 4.dp.toPx()
                drawRoundRect(
                    color = highlightColor.copy(alpha = highlightAlpha),
                    topLeft = Offset(topLeft.x - pad, topLeft.y - pad),
                    size = Size(boxSize.width + pad * 2f, boxSize.height + pad * 2f),
                    cornerRadius = CornerRadius(corner.x + pad, corner.y + pad)
                )
            }

            if (isLocked) {
                val lockPad = 3.2.dp.toPx()
                drawRoundRect(
                    color = lockBadgeFill,
                    topLeft = Offset(topLeft.x - lockPad, topLeft.y - lockPad),
                    size = Size(boxSize.width + lockPad * 2f, boxSize.height + lockPad * 2f),
                    cornerRadius = CornerRadius(corner.x + lockPad, corner.y + lockPad),
                    style = Stroke(width = 2.6.dp.toPx())
                )
            }

            drawRoundRect(
                color = palette.shadow,
                topLeft = Offset(topLeft.x + shadowOffsetPx, topLeft.y + shadowOffsetPx),
                size = boxSize,
                cornerRadius = corner
            )
            drawRoundRect(
                color = palette.face,
                topLeft = topLeft,
                size = boxSize,
                cornerRadius = corner
            )

            val bevelInset = sizePx * 0.09f
            drawRoundRect(
                color = palette.faceBevel.copy(alpha = if (type == DiceType.CUSTOM) 0.55f else 0.35f),
                topLeft = Offset(topLeft.x + bevelInset, topLeft.y + bevelInset),
                size = Size(boxSize.width - bevelInset * 2f, boxSize.height - bevelInset * 2f),
                cornerRadius = CornerRadius(corner.x * 0.72f, corner.y * 0.72f),
                style = Stroke(width = (strokeWidthPx * 0.55f).coerceAtLeast(1f))
            )

            drawRoundRect(
                color = if (isLocked) lockBadgeFill else palette.stroke,
                topLeft = topLeft,
                size = boxSize,
                cornerRadius = corner,
                style = Stroke(width = strokeWidthPx)
            )

            if (type == DiceType.D6) {
                drawD6Pips(
                    center = center,
                    sizePx = sizePx,
                    value = value.coerceIn(1, 6),
                    palette = palette
                )
            } else {
                withTransform({
                    if (textCounterRotation != 0f) {
                        rotate(degrees = textCounterRotation, pivot = center)
                    }
                }) {
                    drawDieText(
                        label = customLabel ?: value.toString(),
                        center = center,
                        maxWidthPx = sizePx * 0.80f,
                        color = palette.ink,
                        textMeasurer = textMeasurer,
                        baseTextStyle = baseTextStyle,
                        isCustomLabel = true,
                        showSixNineUnderline = false
                    )
                }
            }
        } else {
            val outerPath = buildPolyhedronPath(type, center, radius)
            val shadowPath = Path().apply {
                addPath(outerPath)
                translate(Offset(shadowOffsetPx, shadowOffsetPx))
            }

            if (highlightAlpha > 0.01f) {
                val glowPath = buildPolyhedronPath(type, center, radius + 4.dp.toPx())
                drawPath(
                    path = glowPath,
                    color = highlightColor.copy(alpha = highlightAlpha)
                )
            }

            if (isLocked) {
                val lockPath = buildPolyhedronPath(type, center, radius + 3.2.dp.toPx())
                drawPath(
                    path = lockPath,
                    color = lockBadgeFill,
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            drawPath(path = shadowPath, color = palette.shadow)
            drawPath(path = outerPath, color = palette.face)
            drawPolyhedronFacets(
                type = type,
                center = center,
                radius = radius,
                facetColor = palette.facetLine,
                strokeWidth = (strokeWidthPx * 0.55f).coerceAtLeast(1f)
            )
            drawPath(
                path = outerPath,
                color = if (isLocked) lockBadgeFill else palette.stroke,
                style = Stroke(
                    width = strokeWidthPx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            val textCenter = if (type == DiceType.D4) {
                Offset(center.x, center.y + radius * 0.16f)
            } else {
                center
            }
            val labelText = value.toString()
            withTransform({
                if (textCounterRotation != 0f) {
                    rotate(degrees = textCounterRotation, pivot = textCenter)
                }
            }) {
                drawDieText(
                    label = labelText,
                    center = textCenter,
                    maxWidthPx = sizePx * 0.66f,
                    color = palette.ink,
                    textMeasurer = textMeasurer,
                    baseTextStyle = baseTextStyle,
                    isCustomLabel = false,
                    showSixNineUnderline = labelText == "6" || labelText == "9"
                )
            }
        }
    }

    if (isLocked) {
        drawLockBadge(
            center = Offset(
                x = center.x + radius * 0.72f,
                y = center.y - radius * 0.72f
            ),
            badgeRadius = (sizePx * 0.16f).coerceIn(8.dp.toPx(), 11.5.dp.toPx()),
            fillColor = lockBadgeFill,
            borderColor = palette.stroke,
            iconColor = lockBadgeInk
        )
    }
}

private fun DrawScope.drawLockBadge(
    center: Offset,
    badgeRadius: Float,
    fillColor: Color,
    borderColor: Color,
    iconColor: Color
) {
    drawCircle(
        color = borderColor,
        radius = badgeRadius,
        center = Offset(center.x + 1.2.dp.toPx(), center.y + 1.2.dp.toPx())
    )
    drawCircle(
        color = fillColor,
        radius = badgeRadius,
        center = center
    )
    drawCircle(
        color = borderColor,
        radius = badgeRadius,
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )

    val bodyW = badgeRadius * 0.92f
    val bodyH = badgeRadius * 0.68f
    val bodyTop = center.y - bodyH * 0.10f
    val bodyLeft = center.x - bodyW * 0.5f
    drawRoundRect(
        color = iconColor,
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(badgeRadius * 0.18f, badgeRadius * 0.18f)
    )

    val shackleW = bodyW * 0.62f
    val shackleH = badgeRadius * 0.66f
    drawArc(
        color = iconColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - shackleW * 0.5f, bodyTop - shackleH * 0.58f),
        size = Size(shackleW, shackleH),
        style = Stroke(width = (badgeRadius * 0.22f).coerceAtLeast(1.3.dp.toPx()), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawD6Pips(
    center: Offset,
    sizePx: Float,
    value: Int,
    palette: DicePalette
) {
    val step = sizePx * 0.25f
    val pipRadius = sizePx * 0.088f

    if (value == 1) {
        val oneRadius = pipRadius * 1.48f
        drawCircle(
            color = palette.pipOneHalo,
            radius = oneRadius + 2.dp.toPx(),
            center = center
        )
        drawCircle(
            color = palette.pipOneFill,
            radius = oneRadius,
            center = center
        )
        drawCircle(
            color = palette.stroke,
            radius = oneRadius,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
        return
    }

    val tl = Offset(center.x - step, center.y - step)
    val tr = Offset(center.x + step, center.y - step)
    val ml = Offset(center.x - step, center.y)
    val mr = Offset(center.x + step, center.y)
    val bl = Offset(center.x - step, center.y + step)
    val br = Offset(center.x + step, center.y + step)

    val positions = when (value) {
        2 -> listOf(tr, bl)
        3 -> listOf(tl, center, br)
        4 -> listOf(tl, tr, bl, br)
        5 -> listOf(tl, tr, center, bl, br)
        else -> listOf(tl, tr, ml, mr, bl, br)
    }

    positions.forEach { pos ->
        drawCircle(
            color = palette.pip,
            radius = pipRadius,
            center = pos
        )
    }
}

private fun buildPolyhedronPath(
    type: DiceType,
    center: Offset,
    radius: Float
): Path {
    val points: List<Offset> = when (type) {
        DiceType.D4 -> regularPolygonPoints(center, radius * 1.08f, sides = 3, startAngleDeg = -90f)
        DiceType.D8 -> listOf(
            Offset(center.x, center.y - radius * 1.06f),
            Offset(center.x + radius * 0.88f, center.y),
            Offset(center.x, center.y + radius * 1.06f),
            Offset(center.x - radius * 0.88f, center.y)
        )
        DiceType.D10 -> listOf(
            Offset(center.x, center.y - radius * 1.06f),
            Offset(center.x + radius * 0.92f, center.y - radius * 0.16f),
            Offset(center.x + radius * 0.60f, center.y + radius * 0.56f),
            Offset(center.x, center.y + radius * 1.02f),
            Offset(center.x - radius * 0.60f, center.y + radius * 0.56f),
            Offset(center.x - radius * 0.92f, center.y - radius * 0.16f)
        )
        DiceType.D12 -> regularPolygonPoints(center, radius * 1.02f, sides = 5, startAngleDeg = -90f)
        DiceType.D20 -> regularPolygonPoints(center, radius * 1.04f, sides = 6, startAngleDeg = -90f)
        else -> emptyList()
    }

    return Path().apply {
        if (points.isNotEmpty()) {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
            close()
        } else {
            addRoundRect(
                RoundRect(
                    rect = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius),
                    cornerRadius = CornerRadius(radius * 0.36f, radius * 0.36f)
                )
            )
        }
    }
}

private fun DrawScope.drawPolyhedronFacets(
    type: DiceType,
    center: Offset,
    radius: Float,
    facetColor: Color,
    strokeWidth: Float
) {
    when (type) {
        DiceType.D4 -> {
            val outer = regularPolygonPoints(center, radius * 1.08f, sides = 3, startAngleDeg = -90f)
            val inner = regularPolygonPoints(center, radius * 0.42f, sides = 3, startAngleDeg = 90f)
            for (i in 0 until 3) {
                drawLine(facetColor, outer[i], inner[(i + 1) % 3], strokeWidth)
            }
        }

        DiceType.D8 -> {
            val top = Offset(center.x, center.y - radius * 1.06f)
            val right = Offset(center.x + radius * 0.88f, center.y)
            val bottom = Offset(center.x, center.y + radius * 1.06f)
            val left = Offset(center.x - radius * 0.88f, center.y)
            val innerLeft = Offset(center.x - radius * 0.42f, center.y)
            val innerRight = Offset(center.x + radius * 0.42f, center.y)
            drawLine(facetColor, left, innerLeft, strokeWidth)
            drawLine(facetColor, right, innerRight, strokeWidth)
            drawLine(facetColor, top, innerLeft, strokeWidth)
            drawLine(facetColor, top, innerRight, strokeWidth)
            drawLine(facetColor, bottom, innerLeft, strokeWidth)
            drawLine(facetColor, bottom, innerRight, strokeWidth)
        }

        DiceType.D10 -> {
            val top = Offset(center.x, center.y - radius * 1.06f)
            val rUpper = Offset(center.x + radius * 0.92f, center.y - radius * 0.16f)
            val rLower = Offset(center.x + radius * 0.60f, center.y + radius * 0.56f)
            val bottom = Offset(center.x, center.y + radius * 1.02f)
            val lLower = Offset(center.x - radius * 0.60f, center.y + radius * 0.56f)
            val lUpper = Offset(center.x - radius * 0.92f, center.y - radius * 0.16f)
            val kTop = Offset(center.x, center.y - radius * 0.52f)
            val kLeft = Offset(center.x - radius * 0.48f, center.y + radius * 0.18f)
            val kRight = Offset(center.x + radius * 0.48f, center.y + radius * 0.18f)
            drawLine(facetColor, top, kTop, strokeWidth)
            drawLine(facetColor, lUpper, kLeft, strokeWidth)
            drawLine(facetColor, rUpper, kRight, strokeWidth)
            drawLine(facetColor, lLower, kLeft, strokeWidth)
            drawLine(facetColor, rLower, kRight, strokeWidth)
            drawLine(facetColor, kLeft, kRight, strokeWidth)
            drawLine(facetColor, kTop, kLeft, strokeWidth)
            drawLine(facetColor, kTop, kRight, strokeWidth)
            drawLine(facetColor, bottom, kLeft, strokeWidth)
            drawLine(facetColor, bottom, kRight, strokeWidth)
        }

        DiceType.D12 -> {
            val outer = regularPolygonPoints(center, radius * 1.02f, sides = 5, startAngleDeg = -90f)
            val inner = regularPolygonPoints(center, radius * 0.56f, sides = 5, startAngleDeg = -90f)
            val path = Path().apply {
                moveTo(inner.first().x, inner.first().y)
                for (i in 1 until inner.size) lineTo(inner[i].x, inner[i].y)
                close()
            }
            drawPath(path = path, color = facetColor, style = Stroke(width = strokeWidth))
            for (i in 0 until 5) {
                drawLine(facetColor, outer[i], inner[i], strokeWidth)
            }
        }

        DiceType.D20 -> {
            val outer = regularPolygonPoints(center, radius * 1.04f, sides = 6, startAngleDeg = -90f)
            val inner = regularPolygonPoints(center, radius * 0.54f, sides = 3, startAngleDeg = -90f)
            val tri = Path().apply {
                moveTo(inner[0].x, inner[0].y)
                lineTo(inner[1].x, inner[1].y)
                lineTo(inner[2].x, inner[2].y)
                close()
            }
            drawPath(path = tri, color = facetColor, style = Stroke(width = strokeWidth))
            drawLine(facetColor, outer[0], inner[0], strokeWidth)
            drawLine(facetColor, outer[1], inner[0], strokeWidth)
            drawLine(facetColor, outer[1], inner[1], strokeWidth)
            drawLine(facetColor, outer[2], inner[1], strokeWidth)
            drawLine(facetColor, outer[3], inner[1], strokeWidth)
            drawLine(facetColor, outer[3], inner[2], strokeWidth)
            drawLine(facetColor, outer[4], inner[2], strokeWidth)
            drawLine(facetColor, outer[5], inner[2], strokeWidth)
            drawLine(facetColor, outer[5], inner[0], strokeWidth)
        }

        else -> Unit
    }
}

private fun regularPolygonPoints(
    center: Offset,
    radius: Float,
    sides: Int,
    startAngleDeg: Float
): List<Offset> = List(sides) { idx ->
    val rad = (startAngleDeg + idx * (360f / sides)) * (PI.toFloat() / 180f)
    Offset(
        x = center.x + cos(rad) * radius,
        y = center.y + sin(rad) * radius
    )
}

private fun DrawScope.drawDieText(
    label: String,
    center: Offset,
    maxWidthPx: Float,
    color: Color,
    textMeasurer: TextMeasurer,
    baseTextStyle: TextStyle,
    isCustomLabel: Boolean,
    showSixNineUnderline: Boolean
) {
    if (label.isBlank()) return
    val baseSp = if (isCustomLabel) {
        when {
            label.length <= 2 -> (maxWidthPx / density) * 0.24f
            label.length <= 4 -> (maxWidthPx / density) * 0.20f
            else -> (maxWidthPx / density) * 0.16f
        }.coerceIn(9.5f, 15.5f)
    } else {
        (maxWidthPx / density) * (if (label.length >= 2) 0.34f else 0.40f)
    }.coerceIn(9.5f, 24f)

    val style = baseTextStyle.copy(
        color = color,
        fontSize = baseSp.sp,
        lineHeight = (baseSp * 1.15f).sp,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = if (isCustomLabel) baseTextStyle.fontFamily else FontFamily.Monospace,
        fontFeatureSettings = if (isCustomLabel) null else "tnum",
        textAlign = TextAlign.Center
    )
    val measured = textMeasurer.measure(
        text = label,
        style = style,
        maxLines = if (isCustomLabel) 2 else 1,
        overflow = TextOverflow.Ellipsis,
        constraints = Constraints(maxWidth = maxWidthPx.roundToInt().coerceAtLeast(16))
    )
    val topLeft = Offset(
        x = center.x - measured.size.width * 0.5f,
        y = center.y - measured.size.height * 0.5f
    )
    drawText(
        textLayoutResult = measured,
        topLeft = topLeft
    )

    if (showSixNineUnderline) {
        val barWidth = measured.size.width * 0.68f
        val barThickness = (baseSp * density * 0.11f).coerceIn(1.5.dp.toPx(), 2.5.dp.toPx())
        val barY = (topLeft.y + measured.lastBaseline + barThickness * 1.25f)
            .coerceAtMost(center.y + measured.size.height * 0.5f + barThickness * 0.5f)
        drawLine(
            color = color,
            start = Offset(center.x - barWidth * 0.5f, barY),
            end = Offset(center.x + barWidth * 0.5f, barY),
            strokeWidth = barThickness,
            cap = StrokeCap.Round
        )
    }
}
