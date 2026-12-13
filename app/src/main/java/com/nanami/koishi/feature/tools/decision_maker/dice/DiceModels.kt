package com.nanami.koishi.feature.tools.decision_maker.dice

import kotlinx.serialization.Serializable
import kotlin.math.hypot

@Serializable
enum class DiceType(val sides: Int) {
    D4(4),
    D6(6),
    D8(8),
    D10(10),
    D12(12),
    D20(20),
    CUSTOM(6);

    val isCustom: Boolean
        get() = this == CUSTOM

    val isNumeric: Boolean
        get() = this != CUSTOM
}

@Serializable
enum class DiceTheme {
    IVORY,
    OBSIDIAN,
    CELADON,
    CRIMSON
}

enum class DiceComboKind {
    NAT_20,
    NAT_1,
    ALL_MAX,
    ALL_SAME,
    STRAIGHT
}

object DiceFaceSanitizer {
    const val MAX_FACE_LENGTH = 8
    const val CUSTOM_FACE_COUNT = 6

    fun sanitize(raw: String): String = raw.trim().take(MAX_FACE_LENGTH)

    fun normalizeFaces(raw: List<String>, defaults: List<String>): List<String> {
        return List(CUSTOM_FACE_COUNT) { index ->
            val candidate = raw.getOrNull(index)?.let(::sanitize).orEmpty()
            candidate.ifBlank {
                defaults.getOrNull(index)?.let(::sanitize).orEmpty().ifBlank { "${index + 1}" }
            }
        }
    }
}

data class DicePoint(
    val x: Float,
    val y: Float
) {
    fun distanceTo(other: DicePoint): Float = hypot(x - other.x, y - other.y)
}

data class DiceBounceKeyframe(
    val fraction: Float,
    val heightFactor: Float,
    val scale: Float
)

data class DiceBodyState(
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val rotationDeg: Float = 0f,
    val angularVelocityDeg: Float = 0f
)

data class DiceDragStepResult(
    val bodies: List<DiceBodyState>,
    val collidedIndices: Set<Int>
)

data class DiceIdleStepResult(
    val bodies: List<DiceBodyState>,
    val isSettled: Boolean,
    val collidedIndices: Set<Int>
)

data class DiceDieMotion(
    val index: Int,
    val value: Int,
    val startValue: Int = value,
    val customLabel: String? = null,
    val startPosition: DicePoint,
    val targetSlot: DicePoint,
    val spinDegrees: Float,
    val restingAngleDeg: Float,
    val peakLiftFactor: Float,
    val bounceKeyframes: List<DiceBounceKeyframe>,
    val delayFraction: Float,
    val durationMs: Int,
    val startAngleDeg: Float = 0f,
    val locked: Boolean = false,
    val isStationary: Boolean = locked,
    val spinAxis: DiceVec3 = DiceVec3(0.4f, 0.9f, 0.2f),
    val wholeTurns: Int = 2,
    val spinDirection: Float = 1f,
    val trajectory: List<DicePoint> = emptyList()
)

data class DiceFrameState(
    val x: Float,
    val y: Float,
    val liftHeightFactor: Float,
    val scale: Float,
    val rotationDeg: Float,
    val displayValue: Int,
    val settled: Boolean
)

data class DiceRollPlan(
    val type: DiceType,
    val dice: List<DiceDieMotion>,
    val total: Int,
    val combo: DiceComboKind?,
    val chargePower: Float,
    val maxDurationMs: Int
)

data class DiceRollRecord(
    val id: Long,
    val timestampMs: Long,
    val type: DiceType,
    val values: List<Int>,
    val customLabels: List<String> = emptyList(),
    val total: Int,
    val combo: DiceComboKind? = null
)

data class DiceSessionStats(
    val history: List<DiceRollRecord> = emptyList(),
    val totalRolls: Int = 0,
    val comboCount: Int = 0
) {
    val latestRecord: DiceRollRecord?
        get() = history.firstOrNull()

    fun record(
        entry: DiceRollRecord,
        maxHistory: Int = MAX_HISTORY_SIZE
    ): DiceSessionStats = copy(
        history = DicePhysicsEngine.appendHistory(history, entry, maxHistory),
        totalRolls = totalRolls + 1,
        comboCount = comboCount + if (entry.combo != null) 1 else 0
    )

    fun clear(): DiceSessionStats = DiceSessionStats()

    companion object {
        const val MAX_HISTORY_SIZE = 20
    }
}
