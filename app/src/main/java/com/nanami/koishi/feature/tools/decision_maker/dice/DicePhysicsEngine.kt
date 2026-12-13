package com.nanami.koishi.feature.tools.decision_maker.dice

import java.security.SecureRandom
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

object DicePhysicsEngine {
    const val MIN_DICE_COUNT = 1
    const val MAX_DICE_COUNT = 6
    const val MAX_HISTORY_SIZE = DiceSessionStats.MAX_HISTORY_SIZE
    const val MIN_SLOT_DISTANCE = 0.25f

    private const val MIN_X = 0.16f
    private const val MAX_X = 0.84f
    private const val MIN_Y = 0.24f
    private const val MAX_Y = 0.78f
    private const val MAX_JITTER_RADIUS = 0.015f

    private val secureRandom = SecureRandom()

    fun clampCount(count: Int): Int = count.coerceIn(MIN_DICE_COUNT, MAX_DICE_COUNT)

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

    fun planRoll(
        type: DiceType,
        count: Int,
        chargePower: Float = 0.5f,
        customFaces: List<String> = emptyList(),
        nextIntBound: (Int) -> Int = { bound -> secureRandom.nextInt(bound) },
        nextFloat: () -> Float = { secureRandom.nextFloat() }
    ): DiceRollPlan {
        val safeCount = clampCount(count)
        val clampedPower = if (chargePower.isNaN()) 0.5f else chargePower.coerceIn(0f, 1f)
        val values = rollValues(type, safeCount, nextIntBound)
        val rawSlots = planSlots(safeCount, nextFloat = nextFloat).toMutableList()
        for (i in rawSlots.lastIndex downTo 1) {
            val swapIndex = nextIntBound(i + 1)
            val tmp = rawSlots[i]
            rawSlots[i] = rawSlots[swapIndex]
            rawSlots[swapIndex] = tmp
        }

        val keyframes = buildBounceKeyframes(clampedPower)
        val baseDuration = (880 + (clampedPower * 340f)).roundToInt()

        val dice = values.mapIndexed { index, value ->
            val target = rawSlots[index]
            val spreadAngle = (nextFloat() * 2f - 1f) * 0.16f
            val startX = (0.50f + (target.x - 0.50f) * 0.25f + spreadAngle).coerceIn(0.18f, 0.82f)
            val startY = (0.86f + nextFloat() * 0.08f).coerceIn(0.84f, 0.95f)
            val spinDirection = if (nextFloat() >= 0.5f) 1f else -1f
            val turns = 1.4f + clampedPower * 1.1f + nextFloat() * 0.6f
            val restingAngle = (nextFloat() * 2f - 1f) * 10f
            val delayFraction = if (safeCount == 1) 0f else (index.toFloat() / safeCount) * 0.08f
            val durationMs = baseDuration + (nextFloat() * 90f).roundToInt()
            val label = if (type.isCustom) {
                customFaces.getOrNull(value - 1)?.takeIf { it.isNotBlank() } ?: "$value"
            } else {
                null
            }

            DiceDieMotion(
                index = index,
                value = value,
                customLabel = label,
                startPosition = DicePoint(startX, startY),
                targetSlot = target,
                spinDegrees = spinDirection * turns * 360f + restingAngle,
                restingAngleDeg = restingAngle,
                peakLiftFactor = 0.72f + clampedPower * 0.35f + nextFloat() * 0.12f,
                bounceKeyframes = keyframes,
                delayFraction = delayFraction,
                durationMs = durationMs
            )
        }

        val total = if (type.isNumeric) values.sum() else 0
        val combo = evaluateCombo(type, values)
        val maxDurationMs = dice.maxOfOrNull { it.durationMs } ?: baseDuration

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
        val clampedGlobal = globalProgress.coerceIn(0f, 1f)
        val local = if (motion.delayFraction <= 0f) {
            clampedGlobal
        } else {
            ((clampedGlobal - motion.delayFraction) / (1f - motion.delayFraction)).coerceIn(0f, 1f)
        }

        val travelEase = 1f - (1f - local).pow(2.5f)
        val x = motion.startPosition.x + (motion.targetSlot.x - motion.startPosition.x) * travelEase
        val y = motion.startPosition.y + (motion.targetSlot.y - motion.startPosition.y) * travelEase

        val (heightNorm, scale) = sampleKeyframes(motion.bounceKeyframes, local)
        val spinEase = 1f - (1f - local).pow(2.2f)
        val rotationDeg = motion.spinDegrees * spinEase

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
