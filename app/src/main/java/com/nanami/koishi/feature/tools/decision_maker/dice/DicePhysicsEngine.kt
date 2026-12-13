package com.nanami.koishi.feature.tools.decision_maker.dice

import java.security.SecureRandom
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

object DicePhysicsEngine {
    const val MIN_DICE_COUNT = 1
    const val MAX_DICE_COUNT = 6
    const val MAX_HISTORY_SIZE = DiceSessionStats.MAX_HISTORY_SIZE
    const val MIN_SLOT_DISTANCE = 0.25f
    const val DEFAULT_WALL_MARGIN = 0.14f
    const val DEFAULT_MIN_SEPARATION = 0.24f
    const val MAX_READABLE_ANGLE_DEG = 35f

    private const val MIN_X = 0.16f
    private const val MAX_X = 0.84f
    private const val MIN_Y = 0.24f
    private const val MAX_Y = 0.78f
    private const val MAX_JITTER_RADIUS = 0.015f
    private const val SETTLED_ANGLE_RANGE_DEG = 28f
    private const val PHYSICS_DT = 1f / 60f
    private const val ROLL_VELOCITY_DAMPING = 0.945f
    private const val IDLE_VELOCITY_DAMPING = 0.87f
    private const val WALL_RESTITUTION = 0.68f
    private const val DIE_RESTITUTION = 0.74f
    private const val DRAG_RESTITUTION = 0.78f
    private const val IDLE_SPEED_THRESHOLD = 0.008f
    private const val IDLE_ANGULAR_THRESHOLD = 1.5f
    private const val MAX_DRAG_ANGULAR_VEL = 140f

    private val secureRandom = SecureRandom()

    fun clampCount(count: Int): Int = count.coerceIn(MIN_DICE_COUNT, MAX_DICE_COUNT)

    fun normalizeSignedAngle(angleDeg: Float): Float {
        var angle = angleDeg % 360f
        if (angle > 180f) angle -= 360f
        if (angle <= -180f) angle += 360f
        return angle
    }

    fun clampReadableAngle(
        angleDeg: Float,
        maxAbsDeg: Float = MAX_READABLE_ANGLE_DEG
    ): Float = normalizeSignedAngle(angleDeg).coerceIn(-maxAbsDeg, maxAbsDeg)

    fun resolveEffectiveLockedIndices(
        count: Int,
        lockedIndices: Set<Int>,
        hasExistingRoll: Boolean
    ): Set<Int> {
        if (!hasExistingRoll) return emptySet()
        val safeCount = clampCount(count)
        val valid = lockedIndices.filter { it in 0 until safeCount }.toSet()
        return if (valid.size >= safeCount) emptySet() else valid
    }

    fun rollSingleValue(
        type: DiceType,
        nextIntBound: (Int) -> Int = { bound -> secureRandom.nextInt(bound) }
    ): Int = nextIntBound(type.sides) + 1

    fun rollValues(
        type: DiceType,
        count: Int,
        nextIntBound: (Int) -> Int = { bound -> secureRandom.nextInt(bound) }
    ): List<Int> {
        val safeCount = clampCount(count)
        return List(safeCount) { rollSingleValue(type, nextIntBound) }
    }

    fun evaluateCombo(type: DiceType, values: List<Int>): DiceComboKind? {
        if (type.isCustom || values.isEmpty()) return null

        if (type == DiceType.D20 && values.size == 1) {
            return when (values.first()) {
                20 -> DiceComboKind.NAT_20
                1 -> DiceComboKind.NAT_1
                else -> null
            }
        }

        if (values.size >= 2) {
            if (values.all { it == type.sides }) {
                return DiceComboKind.ALL_MAX
            }
            if (values.distinct().size == 1) {
                return DiceComboKind.ALL_SAME
            }
        }

        if (values.size >= 3) {
            val sorted = values.sorted()
            val isConsecutive = (1 until sorted.size).all { sorted[it] == sorted[it - 1] + 1 }
            if (isConsecutive) {
                return DiceComboKind.STRAIGHT
            }
        }

        return null
    }

    fun planSlots(
        count: Int,
        jitterRadius: Float = 0.012f,
        nextFloat: () -> Float = { secureRandom.nextFloat() }
    ): List<DicePoint> {
        val safeCount = clampCount(count)
        val baseSlots = baseSlotsFor(safeCount)
        val clampedJitter = jitterRadius.coerceIn(0f, MAX_JITTER_RADIUS)
        if (clampedJitter == 0f) return baseSlots

        val planned = ArrayList<DicePoint>(safeCount)
        for (base in baseSlots) {
            val angle = nextFloat() * (2.0 * PI).toFloat()
            val radius = nextFloat() * clampedJitter
            val candidate = DicePoint(
                x = (base.x + cos(angle) * radius).coerceIn(MIN_X, MAX_X),
                y = (base.y + sin(angle) * radius).coerceIn(MIN_Y, MAX_Y)
            )
            val valid = planned.all { it.distanceTo(candidate) >= MIN_SLOT_DISTANCE }
            planned.add(if (valid) candidate else base)
        }
        return planned
    }

    fun buildBounceKeyframes(chargePower: Float): List<DiceBounceKeyframe> {
        val power = if (chargePower.isNaN()) 0.5f else chargePower.coerceIn(0f, 1f)
        val peakScale = 1.14f + power * 0.10f
        return listOf(
            DiceBounceKeyframe(fraction = 0.00f, heightFactor = 0.14f, scale = 0.92f),
            DiceBounceKeyframe(fraction = 0.27f, heightFactor = 1.00f, scale = peakScale),
            DiceBounceKeyframe(fraction = 0.56f, heightFactor = 0.00f, scale = 0.90f),
            DiceBounceKeyframe(fraction = 0.70f, heightFactor = 0.34f, scale = 1.05f),
            DiceBounceKeyframe(fraction = 0.82f, heightFactor = 0.00f, scale = 0.96f),
            DiceBounceKeyframe(fraction = 0.91f, heightFactor = 0.10f, scale = 1.01f),
            DiceBounceKeyframe(fraction = 1.00f, heightFactor = 0.00f, scale = 1.00f)
        )
    }

    fun hitTest(
        point: DicePoint,
        positions: List<DicePoint>,
        hitRadius: Float,
        aspectRatio: Float = 1f
    ): Int? {
        if (positions.isEmpty() || hitRadius <= 0f) return null
        val safeAspect = aspectRatio.coerceIn(0.4f, 2.5f)
        val scaleX = max(1f, safeAspect)
        val scaleY = max(1f, 1f / safeAspect)

        var bestIndex: Int? = null
        var bestDist = Float.MAX_VALUE
        for (i in positions.indices.reversed()) {
            val pos = positions[i]
            val dist = hypot((point.x - pos.x) * scaleX, (point.y - pos.y) * scaleY)
            if (dist <= hitRadius && dist < bestDist) {
                bestDist = dist
                bestIndex = i
            }
        }
        return bestIndex
    }

    fun dragStep(
        bodies: List<DiceBodyState>,
        draggedIndex: Int,
        targetPosition: DicePoint,
        wallMargin: Float = DEFAULT_WALL_MARGIN,
        wallMarginX: Float = wallMargin,
        wallMarginY: Float = wallMargin,
        minSeparation: Float = DEFAULT_MIN_SEPARATION,
        aspectRatio: Float = 1f,
        dt: Float = PHYSICS_DT
    ): DiceDragStepResult {
        if (bodies.isEmpty() || draggedIndex !in bodies.indices) {
            return DiceDragStepResult(bodies = bodies, collidedIndices = emptySet())
        }

        val safeMarginX = wallMarginX.coerceIn(0.05f, 0.42f)
        val safeMarginY = wallMarginY.coerceIn(0.05f, 0.42f)
        val safeAspect = aspectRatio.coerceIn(0.4f, 2.5f)
        val safeDt = dt.coerceIn(0.004f, 0.05f)

        val mutable = bodies.toMutableList()
        val prev = mutable[draggedIndex]
        val clampedX = targetPosition.x.coerceIn(safeMarginX, 1f - safeMarginX)
        val clampedY = targetPosition.y.coerceIn(safeMarginY, 1f - safeMarginY)
        val dragVx = ((clampedX - prev.x) / safeDt).coerceIn(-4.5f, 4.5f)
        val dragVy = ((clampedY - prev.y) / safeDt).coerceIn(-4.5f, 4.5f)

        mutable[draggedIndex] = prev.copy(
            x = clampedX,
            y = clampedY,
            vx = dragVx,
            vy = dragVy,
            angularVelocityDeg = 0f
        )

        val collided = resolvePairCollisions(
            bodies = mutable,
            immovableIndices = setOf(draggedIndex),
            minSeparation = minSeparation,
            aspectRatio = safeAspect,
            restitution = DRAG_RESTITUTION,
            wallMarginX = safeMarginX,
            wallMarginY = safeMarginY
        )

        mutable[draggedIndex] = mutable[draggedIndex].copy(vx = 0f, vy = 0f)
        return DiceDragStepResult(
            bodies = mutable,
            collidedIndices = collided - draggedIndex
        )
    }

    fun stepIdleBodies(
        bodies: List<DiceBodyState>,
        pinnedIndex: Int? = null,
        wallMargin: Float = DEFAULT_WALL_MARGIN,
        wallMarginX: Float = wallMargin,
        wallMarginY: Float = wallMargin,
        minSeparation: Float = DEFAULT_MIN_SEPARATION,
        aspectRatio: Float = 1f,
        dt: Float = PHYSICS_DT
    ): DiceIdleStepResult {
        if (bodies.isEmpty()) {
            return DiceIdleStepResult(bodies = bodies, isSettled = true, collidedIndices = emptySet())
        }

        val safeMarginX = wallMarginX.coerceIn(0.05f, 0.42f)
        val safeMarginY = wallMarginY.coerceIn(0.05f, 0.42f)
        val safeAspect = aspectRatio.coerceIn(0.4f, 2.5f)
        val safeDt = dt.coerceIn(0.004f, 0.05f)
        val immovable = if (pinnedIndex != null && pinnedIndex in bodies.indices) {
            setOf(pinnedIndex)
        } else {
            emptySet()
        }

        val mutable = bodies.toMutableList()
        for (i in mutable.indices) {
            if (i in immovable) continue
            val b = mutable[i]
            val nextX = b.x + b.vx * safeDt
            val nextY = b.y + b.vy * safeDt
            val nextRot = b.rotationDeg + b.angularVelocityDeg * safeDt
            val dampedVx = b.vx * IDLE_VELOCITY_DAMPING
            val dampedVy = b.vy * IDLE_VELOCITY_DAMPING
            val dampedAng = (b.angularVelocityDeg * IDLE_VELOCITY_DAMPING)
                .coerceIn(-MAX_DRAG_ANGULAR_VEL, MAX_DRAG_ANGULAR_VEL)
            mutable[i] = bounceBodyOffWalls(
                body = b.copy(
                    x = nextX,
                    y = nextY,
                    vx = dampedVx,
                    vy = dampedVy,
                    rotationDeg = nextRot,
                    angularVelocityDeg = dampedAng
                ),
                wallMarginX = safeMarginX,
                wallMarginY = safeMarginY
            )
        }

        val collided = resolvePairCollisions(
            bodies = mutable,
            immovableIndices = immovable,
            minSeparation = minSeparation,
            aspectRatio = safeAspect,
            restitution = DRAG_RESTITUTION,
            wallMarginX = safeMarginX,
            wallMarginY = safeMarginY
        )

        var allSettled = true
        for (i in mutable.indices) {
            val b = mutable[i]
            val speed = hypot(b.vx, b.vy)
            val angSpeed = abs(b.angularVelocityDeg)
            if (i !in immovable && (speed > IDLE_SPEED_THRESHOLD || angSpeed > IDLE_ANGULAR_THRESHOLD)) {
                allSettled = false
            } else if (speed <= IDLE_SPEED_THRESHOLD && angSpeed <= IDLE_ANGULAR_THRESHOLD) {
                mutable[i] = b.copy(vx = 0f, vy = 0f, angularVelocityDeg = 0f)
            }
        }

        return DiceIdleStepResult(
            bodies = mutable,
            isSettled = allSettled,
            collidedIndices = collided
        )
    }

    fun planRoll(
        type: DiceType,
        count: Int,
        chargePower: Float = 0.5f,
        customFaces: List<String> = emptyList(),
        existingDice: List<DiceDieMotion>? = null,
        lockedIndices: Set<Int> = emptySet(),
        rollingIndices: Set<Int>? = null,
        initialPositions: List<DicePoint>? = null,
        initialAngles: List<Float>? = null,
        throwVelocity: DicePoint? = null,
        wallMargin: Float = DEFAULT_WALL_MARGIN,
        wallMarginX: Float = wallMargin,
        wallMarginY: Float = wallMargin,
        minSeparation: Float = DEFAULT_MIN_SEPARATION,
        aspectRatio: Float = 1f,
        nextIntBound: (Int) -> Int = { bound -> secureRandom.nextInt(bound) },
        nextFloat: () -> Float = { secureRandom.nextFloat() }
    ): DiceRollPlan {
        val safeCount = clampCount(count)
        val clampedPower = if (chargePower.isNaN()) 0.5f else chargePower.coerceIn(0f, 1f)
        val safeMarginX = wallMarginX.coerceIn(0.06f, 0.42f)
        val safeMarginY = wallMarginY.coerceIn(0.06f, 0.42f)
        val safeAspect = aspectRatio.coerceIn(0.4f, 2.5f)
        val validExisting = existingDice?.takeIf { it.size == safeCount }
        val effectiveLocked: Set<Int>
        val stationaryIndices: Set<Int>
        if (rollingIndices != null) {
            effectiveLocked = if (validExisting != null) {
                lockedIndices.filter { it in 0 until safeCount }.toSet()
            } else {
                emptySet()
            }
            val activeRolling = rollingIndices
                .filter { it in 0 until safeCount && it !in effectiveLocked }
                .toSet()
            stationaryIndices = if (activeRolling.isEmpty()) {
                effectiveLocked
            } else {
                (0 until safeCount).toSet() - activeRolling
            }
        } else {
            effectiveLocked = resolveEffectiveLockedIndices(safeCount, lockedIndices, validExisting != null)
            stationaryIndices = effectiveLocked
        }

        val values = List(safeCount) { index ->
            if (index in stationaryIndices) {
                if (validExisting != null) {
                    validExisting[index].value.coerceIn(1, type.sides)
                } else {
                    when {
                        type.isCustom -> (index % DiceFaceSanitizer.CUSTOM_FACE_COUNT) + 1
                        safeCount == 1 -> type.sides
                        else -> (index % type.sides) + 1
                    }
                }
            } else {
                rollSingleValue(type, nextIntBound)
            }
        }

        val fallbackSlots = planSlots(safeCount, nextFloat = nextFloat)
        val startPositions = List(safeCount) { index ->
            val raw = when {
                initialPositions != null && initialPositions.size == safeCount -> initialPositions[index]
                validExisting != null -> validExisting[index].targetSlot
                throwVelocity != null -> fallbackSlots[index]
                else -> {
                    val spread = (nextFloat() * 2f - 1f) * 0.14f
                    val base = fallbackSlots[index]
                    DicePoint(
                        x = (0.50f + (base.x - 0.50f) * 0.45f + spread),
                        y = (0.76f + nextFloat() * 0.08f)
                    )
                }
            }
            clampToWall(raw, safeMarginX, safeMarginY)
        }

        val startAngles = List(safeCount) { index ->
            when {
                initialAngles != null && initialAngles.size == safeCount -> initialAngles[index]
                validExisting != null -> validExisting[index].restingAngleDeg
                else -> 0f
            }
        }

        val rawFlingSpeed = throwVelocity?.let { hypot(it.x, it.y) } ?: 0f
        val activeThrow = throwVelocity?.takeIf { rawFlingSpeed >= 0.05f }
        val flingBaseAngle = activeThrow?.let {
            kotlin.math.atan2(it.y.toDouble(), it.x.toDouble()).toFloat()
        } ?: 0f
        val flingBaseSpeed = rawFlingSpeed.coerceIn(1.25f, 3.60f)

        val launchAngles = FloatArray(safeCount)
        val bodies = MutableList(safeCount) { index ->
            val start = startPositions[index]
            if (index in stationaryIndices) {
                DiceBodyState(x = start.x, y = start.y, rotationDeg = startAngles[index])
            } else {
                val launchAngle: Float
                val launchSpeed: Float
                if (activeThrow != null) {
                    val angleSpread = (nextFloat() * 2f - 1f) * 0.24f
                    launchAngle = flingBaseAngle + angleSpread
                    launchSpeed = flingBaseSpeed * (0.86f + nextFloat() * 0.28f)
                } else {
                    launchAngle = if (start.y > 0.68f) {
                        -PI.toFloat() * (0.16f + nextFloat() * 0.68f)
                    } else {
                        nextFloat() * (2f * PI.toFloat())
                    }
                    launchSpeed = (1.20f + clampedPower * 2.10f) * (0.85f + nextFloat() * 0.30f)
                }
                launchAngles[index] = launchAngle
                DiceBodyState(
                    x = start.x,
                    y = start.y,
                    vx = cos(launchAngle) * launchSpeed,
                    vy = sin(launchAngle) * launchSpeed,
                    rotationDeg = startAngles[index]
                )
            }
        }

        val simSteps = (52 + (clampedPower * 26f).roundToInt()).coerceIn(48, 84)
        val trajectories = List(safeCount) { index ->
            ArrayList<DicePoint>(simSteps + 1).apply {
                add(startPositions[index])
            }
        }

        for (step in 1..simSteps) {
            for (i in bodies.indices) {
                if (i in stationaryIndices) continue
                val b = bodies[i]
                val stepped = b.copy(
                    x = b.x + b.vx * PHYSICS_DT,
                    y = b.y + b.vy * PHYSICS_DT,
                    vx = b.vx * ROLL_VELOCITY_DAMPING,
                    vy = b.vy * ROLL_VELOCITY_DAMPING
                )
                bodies[i] = bounceBodyOffWalls(stepped, safeMarginX, safeMarginY)
            }

            resolvePairCollisions(
                bodies = bodies,
                immovableIndices = stationaryIndices,
                minSeparation = minSeparation,
                aspectRatio = safeAspect,
                restitution = DIE_RESTITUTION,
                wallMarginX = safeMarginX,
                wallMarginY = safeMarginY
            )

            for (i in bodies.indices) {
                if (i in stationaryIndices) {
                    trajectories[i].add(startPositions[i])
                } else {
                    trajectories[i].add(DicePoint(bodies[i].x, bodies[i].y))
                }
            }
        }

        enforceSeparationAndBounds(
            bodies = bodies,
            lockedIndices = stationaryIndices,
            wallMarginX = safeMarginX,
            wallMarginY = safeMarginY,
            minSeparation = minSeparation,
            aspectRatio = safeAspect
        )

        for (i in bodies.indices) {
            if (i in stationaryIndices) continue
            val traj = trajectories[i]
            val finalPos = DicePoint(bodies[i].x, bodies[i].y)
            val prevLast = traj.last()
            val dx = finalPos.x - prevLast.x
            val dy = finalPos.y - prevLast.y
            val tailCount = minOf(8, traj.size)
            for (k in 0 until tailCount) {
                val idx = traj.size - tailCount + k
                val w = (k + 1).toFloat() / tailCount.toFloat()
                traj[idx] = clampToWall(
                    DicePoint(traj[idx].x + dx * w, traj[idx].y + dy * w),
                    safeMarginX,
                    safeMarginY
                )
            }
            traj[traj.lastIndex] = finalPos
        }

        val keyframes = buildBounceKeyframes(clampedPower)
        val baseDuration = (840 + (clampedPower * 340f)).roundToInt()

        val dice = values.mapIndexed { index, value ->
            val startPos = startPositions[index]
            val finalPos = DicePoint(bodies[index].x, bodies[index].y)
            val prevValue = validExisting?.getOrNull(index)?.value?.coerceIn(1, type.sides) ?: value
            val label = if (type.isCustom) {
                customFaces.getOrNull(value - 1)?.takeIf { it.isNotBlank() } ?: "$value"
            } else {
                null
            }

            if (index in stationaryIndices) {
                val stationaryAngle = clampReadableAngle(startAngles[index])
                DiceDieMotion(
                    index = index,
                    value = value,
                    startValue = value,
                    customLabel = label,
                    startPosition = finalPos,
                    targetSlot = finalPos,
                    spinDegrees = 0f,
                    restingAngleDeg = stationaryAngle,
                    peakLiftFactor = 0f,
                    bounceKeyframes = keyframes,
                    delayFraction = 0f,
                    durationMs = 0,
                    startAngleDeg = stationaryAngle,
                    locked = index in effectiveLocked,
                    isStationary = true,
                    spinAxis = DiceVec3.UNIT_Z,
                    wholeTurns = 0,
                    spinDirection = 1f,
                    trajectory = emptyList()
                )
            } else {
                val spinDirection = if (nextFloat() >= 0.5f) 1f else -1f
                val wholeTurns = (2 + (clampedPower * 2f + nextFloat() * 1.4f).roundToInt()).coerceAtLeast(1)
                val restingAngle = (nextFloat() * 2f - 1f) * SETTLED_ANGLE_RANGE_DEG
                val startAngle = startAngles[index]
                val spinDegrees = spinDirection * wholeTurns * 360f + (restingAngle - startAngle)
                val delayFraction = if (safeCount == 1) 0f else (index.toFloat() / safeCount) * 0.06f
                val durationMs = baseDuration + (nextFloat() * 90f).roundToInt()
                val rollAngle = launchAngles[index]
                val spinAxis = DiceVec3(
                    x = sin(rollAngle),
                    y = cos(rollAngle),
                    z = (nextFloat() * 2f - 1f) * 0.42f
                ).normalized()

                DiceDieMotion(
                    index = index,
                    value = value,
                    startValue = prevValue,
                    customLabel = label,
                    startPosition = startPos,
                    targetSlot = finalPos,
                    spinDegrees = spinDegrees,
                    restingAngleDeg = restingAngle,
                    peakLiftFactor = 0.72f + clampedPower * 0.35f + nextFloat() * 0.12f,
                    bounceKeyframes = keyframes,
                    delayFraction = delayFraction,
                    durationMs = durationMs,
                    startAngleDeg = startAngle,
                    locked = false,
                    isStationary = false,
                    spinAxis = spinAxis,
                    wholeTurns = wholeTurns,
                    spinDirection = spinDirection,
                    trajectory = trajectories[index]
                )
            }
        }

        val total = if (type.isNumeric) values.sum() else 0
        val combo = evaluateCombo(type, values)
        val maxDurationMs = dice.filter { !it.isStationary }.maxOfOrNull { it.durationMs } ?: baseDuration

        return DiceRollPlan(
            type = type,
            dice = dice,
            total = total,
            combo = combo,
            chargePower = clampedPower,
            maxDurationMs = maxDurationMs
        )
    }

    fun sampleMotion(
        motion: DiceDieMotion,
        type: DiceType,
        globalProgress: Float
    ): DiceFrameState {
        if (motion.locked || motion.isStationary) {
            return DiceFrameState(
                x = motion.targetSlot.x,
                y = motion.targetSlot.y,
                liftHeightFactor = 0f,
                scale = 1f,
                rotationDeg = motion.restingAngleDeg,
                displayValue = motion.value,
                settled = true
            )
        }

        val clampedGlobal = globalProgress.coerceIn(0f, 1f)
        val local = if (motion.delayFraction <= 0f) {
            clampedGlobal
        } else {
            ((clampedGlobal - motion.delayFraction) / (1f - motion.delayFraction)).coerceIn(0f, 1f)
        }

        val (x, y) = if (motion.trajectory.size >= 2) {
            val scaledIndex = local * (motion.trajectory.size - 1)
            val low = scaledIndex.toInt().coerceIn(0, motion.trajectory.lastIndex)
            val high = (low + 1).coerceAtMost(motion.trajectory.lastIndex)
            val frac = scaledIndex - low
            val a = motion.trajectory[low]
            val b = motion.trajectory[high]
            (a.x + (b.x - a.x) * frac) to (a.y + (b.y - a.y) * frac)
        } else {
            val travelEase = 1f - (1f - local).pow(2.5f)
            val px = motion.startPosition.x + (motion.targetSlot.x - motion.startPosition.x) * travelEase
            val py = motion.startPosition.y + (motion.targetSlot.y - motion.startPosition.y) * travelEase
            px to py
        }

        val (heightNorm, scale) = sampleKeyframes(motion.bounceKeyframes, local)
        val spinEase = 1f - (1f - local).pow(2.2f)
        val rotationDeg = motion.startAngleDeg + motion.spinDegrees * spinEase

        val displayValue = if (local >= 0.78f) {
            motion.value
        } else {
            val step = (local * 14f).toInt()
            ((motion.value - 1 + motion.index * 3 + step) % type.sides) + 1
        }

        return DiceFrameState(
            x = x,
            y = y,
            liftHeightFactor = heightNorm * motion.peakLiftFactor,
            scale = scale,
            rotationDeg = rotationDeg,
            displayValue = displayValue,
            settled = local >= 0.999f
        )
    }

    fun appendHistory(
        history: List<DiceRollRecord>,
        record: DiceRollRecord,
        maxSize: Int = MAX_HISTORY_SIZE
    ): List<DiceRollRecord> {
        val limit = maxSize.coerceAtLeast(1)
        return (listOf(record) + history).take(limit)
    }

    private fun clampToWall(
        point: DicePoint,
        wallMarginX: Float,
        wallMarginY: Float
    ): DicePoint = DicePoint(
        x = point.x.coerceIn(wallMarginX, 1f - wallMarginX),
        y = point.y.coerceIn(wallMarginY, 1f - wallMarginY)
    )

    private fun bounceBodyOffWalls(
        body: DiceBodyState,
        wallMarginX: Float,
        wallMarginY: Float
    ): DiceBodyState {
        var x = body.x
        var y = body.y
        var vx = body.vx
        var vy = body.vy
        var angVel = body.angularVelocityDeg
        val minX = wallMarginX
        val maxX = 1f - wallMarginX
        val minY = wallMarginY
        val maxY = 1f - wallMarginY

        if (x < minX) {
            x = minX
            if (vx < 0f) {
                vx = -vx * WALL_RESTITUTION
                angVel += vy * 45f
            }
        } else if (x > maxX) {
            x = maxX
            if (vx > 0f) {
                vx = -vx * WALL_RESTITUTION
                angVel -= vy * 45f
            }
        }

        if (y < minY) {
            y = minY
            if (vy < 0f) {
                vy = -vy * WALL_RESTITUTION
                angVel -= vx * 45f
            }
        } else if (y > maxY) {
            y = maxY
            if (vy > 0f) {
                vy = -vy * WALL_RESTITUTION
                angVel += vx * 45f
            }
        }

        return body.copy(
            x = x,
            y = y,
            vx = vx,
            vy = vy,
            angularVelocityDeg = angVel.coerceIn(-MAX_DRAG_ANGULAR_VEL, MAX_DRAG_ANGULAR_VEL)
        )
    }

    private fun resolvePairCollisions(
        bodies: MutableList<DiceBodyState>,
        immovableIndices: Set<Int>,
        minSeparation: Float,
        aspectRatio: Float,
        restitution: Float,
        wallMarginX: Float,
        wallMarginY: Float
    ): Set<Int> {
        if (bodies.size < 2) return emptySet()
        val scaleX = max(1f, aspectRatio)
        val scaleY = max(1f, 1f / aspectRatio)
        val collided = HashSet<Int>()

        for (i in 0 until bodies.lastIndex) {
            for (j in i + 1 until bodies.size) {
                val aLocked = i in immovableIndices
                val bLocked = j in immovableIndices
                if (aLocked && bLocked) continue

                val a = bodies[i]
                val b = bodies[j]
                val dx = (b.x - a.x) * scaleX
                val dy = (b.y - a.y) * scaleY
                val dist = hypot(dx, dy)

                if (dist < minSeparation) {
                    collided.add(i)
                    collided.add(j)

                    val (nx, ny) = if (dist > 1e-4f) {
                        (dx / dist) to (dy / dist)
                    } else {
                        val fallbackAngle = (i * 1.7f + j * 2.3f)
                        cos(fallbackAngle) to sin(fallbackAngle)
                    }

                    val overlap = minSeparation - dist
                    var nextAx = a.x
                    var nextAy = a.y
                    var nextBx = b.x
                    var nextBy = b.y

                    when {
                        aLocked && !bLocked -> {
                            nextBx += (nx * overlap) / scaleX
                            nextBy += (ny * overlap) / scaleY
                        }
                        !aLocked && bLocked -> {
                            nextAx -= (nx * overlap) / scaleX
                            nextAy -= (ny * overlap) / scaleY
                        }
                        else -> {
                            val half = overlap * 0.5f
                            nextAx -= (nx * half) / scaleX
                            nextAy -= (ny * half) / scaleY
                            nextBx += (nx * half) / scaleX
                            nextBy += (ny * half) / scaleY
                        }
                    }

                    val rvx = (b.vx - a.vx) * scaleX
                    val rvy = (b.vy - a.vy) * scaleY
                    val velAlongNormal = rvx * nx + rvy * ny
                    val tx = -ny
                    val ty = nx
                    val tangentSpeed = rvx * tx + rvy * ty

                    var nextAvx = a.vx
                    var nextAvy = a.vy
                    var nextBvx = b.vx
                    var nextBvy = b.vy
                    var nextAang = a.angularVelocityDeg
                    var nextBang = b.angularVelocityDeg

                    if (velAlongNormal < 0f) {
                        val impulse = -(1f + restitution) * velAlongNormal
                        when {
                            aLocked && !bLocked -> {
                                nextBvx += (impulse * nx) / scaleX
                                nextBvy += (impulse * ny) / scaleY
                                nextBang = (nextBang + tangentSpeed * 38f)
                                    .coerceIn(-MAX_DRAG_ANGULAR_VEL, MAX_DRAG_ANGULAR_VEL)
                            }
                            !aLocked && bLocked -> {
                                nextAvx -= (impulse * nx) / scaleX
                                nextAvy -= (impulse * ny) / scaleY
                                nextAang = (nextAang - tangentSpeed * 38f)
                                    .coerceIn(-MAX_DRAG_ANGULAR_VEL, MAX_DRAG_ANGULAR_VEL)
                            }
                            else -> {
                                val halfImp = impulse * 0.5f
                                nextAvx -= (halfImp * nx) / scaleX
                                nextAvy -= (halfImp * ny) / scaleY
                                nextBvx += (halfImp * nx) / scaleX
                                nextBvy += (halfImp * ny) / scaleY
                                nextAang = (nextAang - tangentSpeed * 24f)
                                    .coerceIn(-MAX_DRAG_ANGULAR_VEL, MAX_DRAG_ANGULAR_VEL)
                                nextBang = (nextBang + tangentSpeed * 24f)
                                    .coerceIn(-MAX_DRAG_ANGULAR_VEL, MAX_DRAG_ANGULAR_VEL)
                            }
                        }
                    } else if (aLocked && !bLocked) {
                        // Gently nudge b outward even if moving parallel when pushed by dragged die
                        val push = (overlap / PHYSICS_DT) * 0.16f
                        nextBvx += (nx * push) / scaleX
                        nextBvy += (ny * push) / scaleY
                        nextBang = (nextBang + (nx - ny) * 28f)
                            .coerceIn(-MAX_DRAG_ANGULAR_VEL, MAX_DRAG_ANGULAR_VEL)
                    }

                    if (!aLocked) {
                        bodies[i] = a.copy(
                            x = nextAx.coerceIn(wallMarginX, 1f - wallMarginX),
                            y = nextAy.coerceIn(wallMarginY, 1f - wallMarginY),
                            vx = nextAvx,
                            vy = nextAvy,
                            angularVelocityDeg = nextAang
                        )
                    }
                    if (!bLocked) {
                        bodies[j] = b.copy(
                            x = nextBx.coerceIn(wallMarginX, 1f - wallMarginX),
                            y = nextBy.coerceIn(wallMarginY, 1f - wallMarginY),
                            vx = nextBvx,
                            vy = nextBvy,
                            angularVelocityDeg = nextBang
                        )
                    }
                }
            }
        }
        return collided
    }

    private fun enforceSeparationAndBounds(
        bodies: MutableList<DiceBodyState>,
        lockedIndices: Set<Int>,
        wallMarginX: Float,
        wallMarginY: Float,
        minSeparation: Float,
        aspectRatio: Float
    ) {
        if (bodies.isEmpty()) return
        val scaleX = max(1f, aspectRatio)
        val scaleY = max(1f, 1f / aspectRatio)

        repeat(28) {
            var anyMoved = false
            for (i in 0 until bodies.lastIndex) {
                for (j in i + 1 until bodies.size) {
                    val aLocked = i in lockedIndices
                    val bLocked = j in lockedIndices
                    if (aLocked && bLocked) continue

                    val a = bodies[i]
                    val b = bodies[j]
                    val dx = (b.x - a.x) * scaleX
                    val dy = (b.y - a.y) * scaleY
                    val dist = hypot(dx, dy)
                    if (dist < minSeparation) {
                        anyMoved = true
                        val (nx, ny) = if (dist > 1e-4f) {
                            (dx / dist) to (dy / dist)
                        } else {
                            val angle = (i * 1.9f + j * 2.7f)
                            cos(angle) to sin(angle)
                        }
                        val push = (minSeparation - dist) + 0.001f
                        when {
                            aLocked && !bLocked -> {
                                bodies[j] = b.copy(
                                    x = (b.x + (nx * push) / scaleX).coerceIn(wallMarginX, 1f - wallMarginX),
                                    y = (b.y + (ny * push) / scaleY).coerceIn(wallMarginY, 1f - wallMarginY)
                                )
                            }
                            !aLocked && bLocked -> {
                                bodies[i] = a.copy(
                                    x = (a.x - (nx * push) / scaleX).coerceIn(wallMarginX, 1f - wallMarginX),
                                    y = (a.y - (ny * push) / scaleY).coerceIn(wallMarginY, 1f - wallMarginY)
                                )
                            }
                            else -> {
                                val half = push * 0.5f
                                bodies[i] = a.copy(
                                    x = (a.x - (nx * half) / scaleX).coerceIn(wallMarginX, 1f - wallMarginX),
                                    y = (a.y - (ny * half) / scaleY).coerceIn(wallMarginY, 1f - wallMarginY)
                                )
                                bodies[j] = b.copy(
                                    x = (b.x + (nx * half) / scaleX).coerceIn(wallMarginX, 1f - wallMarginX),
                                    y = (b.y + (ny * half) / scaleY).coerceIn(wallMarginY, 1f - wallMarginY)
                                )
                            }
                        }
                    }
                }
            }
            for (i in bodies.indices) {
                if (i in lockedIndices) continue
                val b = bodies[i]
                bodies[i] = b.copy(
                    x = b.x.coerceIn(wallMarginX, 1f - wallMarginX),
                    y = b.y.coerceIn(wallMarginY, 1f - wallMarginY)
                )
            }
            if (!anyMoved) return
        }
    }

    private fun sampleKeyframes(
        keyframes: List<DiceBounceKeyframe>,
        t: Float
    ): Pair<Float, Float> {
        if (keyframes.isEmpty()) return 0f to 1f
        if (t <= keyframes.first().fraction) {
            return keyframes.first().heightFactor to keyframes.first().scale
        }
        if (t >= keyframes.last().fraction) {
            return keyframes.last().heightFactor to keyframes.last().scale
        }
        for (i in 0 until keyframes.lastIndex) {
            val a = keyframes[i]
            val b = keyframes[i + 1]
            if (t in a.fraction..b.fraction) {
                val span = (b.fraction - a.fraction).coerceAtLeast(0.0001f)
                val u = ((t - a.fraction) / span).coerceIn(0f, 1f)
                val smooth = (1f - cos(u * PI.toFloat())) * 0.5f
                val h = a.heightFactor + (b.heightFactor - a.heightFactor) * smooth
                val s = a.scale + (b.scale - a.scale) * smooth
                return h to s
            }
        }
        return keyframes.last().heightFactor to keyframes.last().scale
    }

    private fun baseSlotsFor(count: Int): List<DicePoint> = when (count) {
        1 -> listOf(
            DicePoint(0.50f, 0.52f)
        )
        2 -> listOf(
            DicePoint(0.32f, 0.52f),
            DicePoint(0.68f, 0.52f)
        )
        3 -> listOf(
            DicePoint(0.50f, 0.34f),
            DicePoint(0.30f, 0.66f),
            DicePoint(0.70f, 0.66f)
        )
        4 -> listOf(
            DicePoint(0.32f, 0.35f),
            DicePoint(0.68f, 0.35f),
            DicePoint(0.32f, 0.67f),
            DicePoint(0.68f, 0.67f)
        )
        5 -> listOf(
            DicePoint(0.23f, 0.31f),
            DicePoint(0.77f, 0.31f),
            DicePoint(0.50f, 0.51f),
            DicePoint(0.23f, 0.71f),
            DicePoint(0.77f, 0.71f)
        )
        else -> listOf(
            DicePoint(0.20f, 0.34f),
            DicePoint(0.50f, 0.34f),
            DicePoint(0.80f, 0.34f),
            DicePoint(0.20f, 0.68f),
            DicePoint(0.50f, 0.68f),
            DicePoint(0.80f, 0.68f)
        )
    }
}
