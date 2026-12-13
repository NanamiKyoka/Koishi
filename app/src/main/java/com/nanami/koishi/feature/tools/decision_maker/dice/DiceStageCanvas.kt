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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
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
import kotlin.math.sin

private const val LONG_PRESS_CHARGE_DELAY_MS = 180L
private const val FLING_SPEED_THRESHOLD_DP = 420f
private const val DIE_SLIDE_FLING_THRESHOLD_DP = 220f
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
    onSubsetRoll: (rollingIndices: Set<Int>, vx: Float, vy: Float, power: Float) -> Unit,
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
    val renderer = remember { Dice3DRenderer() }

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
    var pendingFlickSourceIndex by remember { mutableStateOf<Int?>(null) }
    var pendingFlickPower by remember { mutableStateOf(0.6f) }
    val slideChainIndices = remember { mutableSetOf<Int>() }

    val phaseState = rememberUpdatedState(phase)
    val hapticsState = rememberUpdatedState(hapticsEnabled)
    val lockedIndicesState = rememberUpdatedState(lockedIndices)
    val hasPlanState = rememberUpdatedState(
        rollPlan != null && rollPlan.type == type && rollPlan.dice.size == safeCount
    )
    val onTapState = rememberUpdatedState(onTapRoll)
    val onFlingRollState = rememberUpdatedState(onFlingRoll)
    val onSubsetRollState = rememberUpdatedState(onSubsetRoll)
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
        pendingFlickSourceIndex = null
        slideChainIndices.clear()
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
                    if (draggedDieIndex != null) {
                        slideChainIndices.addAll(result.collidedIndices)
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastCollisionHapticMs >= COLLISION_HAPTIC_COOLDOWN_MS) {
                        lastCollisionHapticMs = now
                        view.performClockTickHaptic(hapticsState.value)
                    }
                    val flickSrc = pendingFlickSourceIndex
                    if (flickSrc != null && draggedDieIndex == null && flickSrc in result.collidedIndices) {
                        val subset = (result.collidedIndices + flickSrc) - lockedIndicesState.value
                        if (subset.isNotEmpty()) {
                            val srcBody = result.bodies.getOrNull(flickSrc)
                            val vx = srcBody?.vx ?: 0f
                            val vy = srcBody?.vy ?: 0f
                            val power = pendingFlickPower
                            pendingFlickSourceIndex = null
                            isIdlePhysicsActive = false
                            onUpdateDicePositionsState.value(
                                boardBodies.map { DicePoint(it.x, it.y) },
                                boardBodies.map { it.rotationDeg }
                            )
                            onSubsetRollState.value(subset, vx, vy, power)
                            break
                        }
                    }
                }
                if (result.isSettled && draggedDieIndex == null) {
                    isIdlePhysicsActive = false
                    pendingFlickSourceIndex = null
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

                        pendingFlickSourceIndex = null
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
                            velocityTracker.resetTracking()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)
                            slideChainIndices.clear()
                            var hasDragged = false
                            var lastCollisionHapticMs = 0L
                            var lastDeltaX = 0f
                            var lastDeltaY = 0f
                            val grabOffsetX = currentBodies[hitIndex].x - downNorm.x
                            val grabOffsetY = currentBodies[hitIndex].y - downNorm.y
                            var prevPointerPos = down.position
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
                                    velocityTracker.addPosition(primary.uptimeMillis, primary.position)
                                    val distPx = (primary.position - down.position).getDistance()
                                    if (!hasDragged && distPx > touchSlopPx) {
                                        hasDragged = true
                                        draggedDieIndex = hitIndex
                                    }
                                    if (hasDragged) {
                                        primary.consume()
                                        val dxPx = primary.position.x - prevPointerPos.x
                                        val dyPx = primary.position.y - prevPointerPos.y
                                        if (hypot(dxPx, dyPx) > 0.5f) {
                                            lastDeltaX = dxPx
                                            lastDeltaY = dyPx
                                        }
                                        prevPointerPos = primary.position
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
                                            slideChainIndices.add(hitIndex)
                                            slideChainIndices.addAll(dragResult.collidedIndices)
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
                                    val velPx = velocityTracker.calculateVelocity()
                                    val speedDp = hypot(velPx.x, velPx.y) / density.density
                                    val collidedGroup = slideChainIndices.toSet()
                                    if (collidedGroup.size >= 2) {
                                        val subset = collidedGroup - lockedIndicesState.value
                                        val (vxNorm, vyNorm) = if (speedDp >= 120f) {
                                            (velPx.x / stageWState.value).coerceIn(-4.5f, 4.5f) to
                                                (velPx.y / stageHState.value).coerceIn(-4.5f, 4.5f)
                                        } else {
                                            val others = collidedGroup - hitIndex
                                            val draggedBody = boardBodies[hitIndex]
                                            val avgX = others.map { boardBodies[it].x }.average().toFloat()
                                            val avgY = others.map { boardBodies[it].y }.average().toFloat()
                                            val dirX = (avgX - draggedBody.x).takeIf {
                                                hypot(avgX - draggedBody.x, avgY - draggedBody.y) > 0.01f
                                            } ?: lastDeltaX
                                            val dirY = (avgY - draggedBody.y).takeIf {
                                                hypot(avgX - draggedBody.x, avgY - draggedBody.y) > 0.01f
                                            } ?: lastDeltaY
                                            val dLen = hypot(dirX, dirY).coerceAtLeast(1e-4f)
                                            ((dirX / dLen) * 1.9f) to ((dirY / dLen) * 1.9f)
                                        }
                                        val power = ((speedDp - 140f) / 1600f).coerceIn(0.44f, 0.95f)
                                        slideChainIndices.clear()
                                        if (subset.isNotEmpty()) {
                                            isIdlePhysicsActive = false
                                            onUpdateDicePositionsState.value(
                                                boardBodies.map { DicePoint(it.x, it.y) },
                                                boardBodies.map { it.rotationDeg }
                                            )
                                            onSubsetRollState.value(subset, vxNorm, vyNorm, power)
                                        } else if (!isIdlePhysicsActive) {
                                            onUpdateDicePositionsState.value(
                                                boardBodies.map { DicePoint(it.x, it.y) },
                                                boardBodies.map { it.rotationDeg }
                                            )
                                        }
                                    } else if (speedDp >= DIE_SLIDE_FLING_THRESHOLD_DP) {
                                        val vxNorm = (velPx.x / stageWState.value).coerceIn(-4.2f, 4.2f)
                                        val vyNorm = (velPx.y / stageHState.value).coerceIn(-4.2f, 4.2f)
                                        val cur = boardBodies[hitIndex]
                                        boardBodies[hitIndex] = cur.copy(vx = vxNorm, vy = vyNorm)
                                        pendingFlickSourceIndex = hitIndex
                                        pendingFlickPower =
                                            ((speedDp - DIE_SLIDE_FLING_THRESHOLD_DP) / 1600f)
                                                .coerceIn(0.42f, 0.95f)
                                        isIdlePhysicsActive = true
                                    } else if (!isIdlePhysicsActive) {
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
                            } else {
                                slideChainIndices.clear()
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

            val renderEntries = if (rollingPlan != null) {
                val elapsedMs = rollProgress.value * rollingPlan.maxDurationMs
                val mesh = Dice3DMeshCatalog.meshFor(rollingPlan.type)
                rollingPlan.dice.map { motion ->
                    val dieProgress = if (motion.isStationary || motion.locked) {
                        1f
                    } else {
                        (elapsedMs / motion.durationMs.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    }
                    val sampled = DicePhysicsEngine.sampleMotion(
                        motion = motion,
                        type = rollingPlan.type,
                        globalProgress = dieProgress
                    )
                    val quat = if (motion.isStationary || motion.locked) {
                        mesh.restingOrientation(
                            sampled.displayValue,
                            DicePhysicsEngine.clampReadableAngle(motion.restingAngleDeg)
                        )
                    } else {
                        val local = if (motion.delayFraction <= 0f) {
                            dieProgress
                        } else {
                            ((dieProgress - motion.delayFraction) / (1f - motion.delayFraction))
                                .coerceIn(0f, 1f)
                        }
                        val startQuat = mesh.restingOrientation(
                            motion.startValue,
                            DicePhysicsEngine.clampReadableAngle(motion.startAngleDeg)
                        )
                        mesh.sampleRollOrientation(
                            startOrientation = startQuat,
                            targetValue = motion.value,
                            targetTwistDeg = motion.restingAngleDeg,
                            spinAxis = motion.spinAxis,
                            wholeTurns = motion.wholeTurns,
                            spinDirection = motion.spinDirection,
                            progress = local
                        )
                    }
                    Triple(motion, sampled, quat)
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
                val mesh = Dice3DMeshCatalog.meshFor(type)
                List(safeCount) { index ->
                    val body = liveBodies[index]
                    val planDie = activePlan?.dice?.getOrNull(index)
                    val displayValue = planDie?.value ?: when {
                        type.isCustom -> (index % DiceFaceSanitizer.CUSTOM_FACE_COUNT) + 1
                        safeCount == 1 -> type.sides
                        else -> (index % type.sides) + 1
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
                    val quat = mesh.restingOrientation(
                        displayValue,
                        DicePhysicsEngine.clampReadableAngle(body.rotationDeg)
                    )
                    Triple(planDie, frame, quat)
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
                renderEntries.forEachIndexed { idx, (motion, frame, _) ->
                    val isStationary = (motion?.isStationary == true) ||
                        (motion?.locked == true) ||
                        (idx in lockedIndices)
                    if (!isStationary) {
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

            val drawOrder = renderEntries.indices.sortedBy { idx ->
                val lift = renderEntries[idx].second.liftHeightFactor
                lift + if (draggedDieIndex == idx) 2f else 0f
            }

            drawOrder.forEach { idx ->
                val (motion, frame, baseQuat) = renderEntries[idx]
                val isLocked = activePlan != null &&
                    ((isRolling && motion?.locked == true) || (!isRolling && idx in lockedIndices))
                val isStationary = (motion?.isStationary == true) ||
                    (motion?.locked == true) ||
                    isLocked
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

                val orientation = if (applyChargeMotion) {
                    val wobbleAxis = DiceVec3(
                        x = cos(tremblePhase * 0.8f + idx * 1.1f),
                        y = sin(tremblePhase * 0.9f + idx * 0.7f),
                        z = 0.35f
                    ).normalized()
                    val wobbleAngle = 0.14f + chargeProgress * 0.24f
                    (DiceQuat.fromAxisAngle(wobbleAxis, wobbleAngle) * baseQuat).normalized()
                } else {
                    baseQuat
                }

                val shakeX = if (isStationary) 0f else stageShakeX
                val shakeY = if (isStationary) 0f else stageShakeY
                val centerX = gx * stageW + shakeX + trembleX
                val groundY = topInsetPx + gy * stageH + shakeY + trembleY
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
                        if (isStationary) 0.28f else 0.28f + landingGlow.value * 0.45f
                    phase == DecisionPhase.RESULT && !isStationary ->
                        landingGlow.value * 0.55f
                    else -> 0f
                }

                val scaledSizePx = dieSizePx * frame.scale
                with(renderer) {
                    drawDie3D(
                        type = type,
                        center = dieCenter,
                        sizePx = scaledSizePx,
                        orientation = orientation,
                        customFaces = customFaces,
                        palette = palette,
                        strokeWidthPx = strokePx,
                        shadowOffsetPx = shadowOffsetPx * (1f - frame.liftHeightFactor * 0.4f).coerceAtLeast(0.4f),
                        isLocked = isLocked,
                        lockColor = lockBadgeFill,
                        highlightAlpha = highlightAlpha,
                        highlightColor = comboAccentColor
                    )
                }

                if (isLocked) {
                    val radius = scaledSizePx * 0.5f
                    drawLockBadge(
                        center = Offset(
                            x = dieCenter.x + radius * 0.72f,
                            y = dieCenter.y - radius * 0.72f
                        ),
                        badgeRadius = (scaledSizePx * 0.16f).coerceIn(8.dp.toPx(), 11.5.dp.toPx()),
                        fillColor = lockBadgeFill,
                        borderColor = palette.stroke,
                        iconColor = lockBadgeInk
                    )
                }
            }
        }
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
        style = Stroke(
            width = (badgeRadius * 0.22f).coerceAtLeast(1.3.dp.toPx()),
            cap = StrokeCap.Round
        )
    )
}
