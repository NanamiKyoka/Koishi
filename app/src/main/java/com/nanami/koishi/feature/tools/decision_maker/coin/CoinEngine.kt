package com.nanami.koishi.feature.tools.decision_maker.coin

import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.random.Random

@Serializable
enum class CoinSide {
    HEADS,
    TAILS
}

@Serializable
enum class CoinStyle {
    GOLD,
    SILVER,
    BRONZE,
    OBSIDIAN
}

enum class CoinPowerTier(
    val minProgress: Float,
    val fullTurns: Int,
    val durationMs: Int,
    val apexHeightFraction: Float,
    val peakScaleBoost: Float
) {
    LIGHT(
        minProgress = 0f,
        fullTurns = 2,
        durationMs = 820,
        apexHeightFraction = 0.20f,
        peakScaleBoost = 0.08f
    ),
    MEDIUM(
        minProgress = 0.34f,
        fullTurns = 4,
        durationMs = 1220,
        apexHeightFraction = 0.36f,
        peakScaleBoost = 0.18f
    ),
    MAX_SKY(
        minProgress = 0.72f,
        fullTurns = 7,
        durationMs = 1660,
        apexHeightFraction = 0.54f,
        peakScaleBoost = 0.30f
    );

    companion object {
        fun fromCharge(progress: Float): CoinPowerTier {
            val clamped = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
            return when {
                clamped >= MAX_SKY.minProgress -> MAX_SKY
                clamped >= MEDIUM.minProgress -> MEDIUM
                else -> LIGHT
            }
        }
    }
}

enum class CoinPreset(val id: String) {
    HEADS_TAILS("heads_tails"),
    GO_STAY("go_stay"),
    BUY_SKIP("buy_skip"),
    EAT_SKIP("eat_skip");

    companion object {
        fun fromId(id: String?): CoinPreset? = entries.firstOrNull { it.id == id }
    }
}

object CoinTextSanitizer {
    const val MAX_LENGTH = 6

    fun sanitize(raw: String): String = raw.trim().take(MAX_LENGTH)
}

data class CoinSessionStats(
    val headsCount: Int = 0,
    val tailsCount: Int = 0,
    val currentStreakSide: CoinSide? = null,
    val currentStreakCount: Int = 0,
    val bestStreakSide: CoinSide? = null,
    val bestStreakCount: Int = 0
) {
    val totalCount: Int
        get() = headsCount + tailsCount

    val headsRatio: Float
        get() = if (totalCount == 0) 0.5f else headsCount.toFloat() / totalCount.toFloat()

    val tailsRatio: Float
        get() = if (totalCount == 0) 0.5f else tailsCount.toFloat() / totalCount.toFloat()

    val headsPercent: Int
        get() = if (totalCount == 0) 0 else ((headsCount * 100f) / totalCount).roundToInt()

    val tailsPercent: Int
        get() = if (totalCount == 0) 0 else 100 - headsPercent

    fun record(side: CoinSide): CoinSessionStats {
        val nextHeads = if (side == CoinSide.HEADS) headsCount + 1 else headsCount
        val nextTails = if (side == CoinSide.TAILS) tailsCount + 1 else tailsCount
        val nextStreakCount = if (currentStreakSide == side) currentStreakCount + 1 else 1
        val isNewBest = nextStreakCount > bestStreakCount
        return CoinSessionStats(
            headsCount = nextHeads,
            tailsCount = nextTails,
            currentStreakSide = side,
            currentStreakCount = nextStreakCount,
            bestStreakSide = if (isNewBest) side else bestStreakSide,
            bestStreakCount = if (isNewBest) nextStreakCount else bestStreakCount
        )
    }

    fun reset(): CoinSessionStats = CoinSessionStats()
}

object CoinFlipPhysics {

    fun pickSide(random: Random = Random.Default): CoinSide =
        if (random.nextBoolean()) CoinSide.HEADS else CoinSide.TAILS

    fun restingAngleFor(side: CoinSide): Float =
        if (side == CoinSide.HEADS) 0f else 180f

    fun computeTargetAngle(
        startAngleDeg: Float,
        targetSide: CoinSide,
        fullTurns: Int
    ): Float {
        val normalizedStart = ((startAngleDeg % 360f) + 360f) % 360f
        val targetMod = restingAngleFor(targetSide)
        val extraHalfTurn = ((targetMod - normalizedStart) + 360f) % 360f
        return startAngleDeg + fullTurns.coerceAtLeast(1) * 360f + extraHalfTurn
    }

    fun isHeadsVisible(angleDeg: Float): Boolean =
        cos(angleDeg * PI / 180.0) >= 0.0
}
