package com.nanami.koishi.feature.tools.decision_maker.coin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CoinEngineTest {

    @Test
    fun coinSessionStats_startsEmptyWithBalancedRatio() {
        val stats = CoinSessionStats()

        assertEquals(0, stats.totalCount)
        assertEquals(0, stats.headsCount)
        assertEquals(0, stats.tailsCount)
        assertEquals(0.5f, stats.headsRatio, 0.001f)
        assertEquals(0.5f, stats.tailsRatio, 0.001f)
        assertEquals(0, stats.headsPercent)
        assertEquals(0, stats.tailsPercent)
        assertNull(stats.currentStreakSide)
        assertEquals(0, stats.currentStreakCount)
        assertNull(stats.bestStreakSide)
        assertEquals(0, stats.bestStreakCount)
    }

    @Test
    fun coinSessionStats_tracksCountsRatiosStreaksAndBestStreak() {
        val afterTwoHeads = CoinSessionStats()
            .record(CoinSide.HEADS)
            .record(CoinSide.HEADS)

        assertEquals(2, afterTwoHeads.totalCount)
        assertEquals(2, afterTwoHeads.headsCount)
        assertEquals(0, afterTwoHeads.tailsCount)
        assertEquals(100, afterTwoHeads.headsPercent)
        assertEquals(0, afterTwoHeads.tailsPercent)
        assertEquals(CoinSide.HEADS, afterTwoHeads.currentStreakSide)
        assertEquals(2, afterTwoHeads.currentStreakCount)
        assertEquals(CoinSide.HEADS, afterTwoHeads.bestStreakSide)
        assertEquals(2, afterTwoHeads.bestStreakCount)

        val afterTailsTie = afterTwoHeads
            .record(CoinSide.TAILS)
            .record(CoinSide.TAILS)

        assertEquals(4, afterTailsTie.totalCount)
        assertEquals(50, afterTailsTie.headsPercent)
        assertEquals(50, afterTailsTie.tailsPercent)
        assertEquals(CoinSide.TAILS, afterTailsTie.currentStreakSide)
        assertEquals(2, afterTailsTie.currentStreakCount)
        assertEquals(CoinSide.HEADS, afterTailsTie.bestStreakSide)
        assertEquals(2, afterTailsTie.bestStreakCount)

        val afterThirdTails = afterTailsTie.record(CoinSide.TAILS)

        assertEquals(5, afterThirdTails.totalCount)
        assertEquals(40, afterThirdTails.headsPercent)
        assertEquals(60, afterThirdTails.tailsPercent)
        assertEquals(CoinSide.TAILS, afterThirdTails.currentStreakSide)
        assertEquals(3, afterThirdTails.currentStreakCount)
        assertEquals(CoinSide.TAILS, afterThirdTails.bestStreakSide)
        assertEquals(3, afterThirdTails.bestStreakCount)
    }

    @Test
    fun coinSessionStats_resetClearsAllCountersAndStreaks() {
        val populated = CoinSessionStats()
            .record(CoinSide.HEADS)
            .record(CoinSide.HEADS)
            .record(CoinSide.TAILS)

        val reset = populated.reset()

        assertEquals(CoinSessionStats(), reset)
        assertEquals(0, reset.totalCount)
        assertNull(reset.currentStreakSide)
        assertEquals(0, reset.bestStreakCount)
    }

    @Test
    fun powerTierFromCharge_mapsThreeTiersAtThresholdsAndClampsInvalidValues() {
        assertEquals(CoinPowerTier.LIGHT, CoinPowerTier.fromCharge(-0.5f))
        assertEquals(CoinPowerTier.LIGHT, CoinPowerTier.fromCharge(0f))
        assertEquals(CoinPowerTier.LIGHT, CoinPowerTier.fromCharge(0.339f))
        assertEquals(CoinPowerTier.MEDIUM, CoinPowerTier.fromCharge(0.34f))
        assertEquals(CoinPowerTier.MEDIUM, CoinPowerTier.fromCharge(0.719f))
        assertEquals(CoinPowerTier.MAX_SKY, CoinPowerTier.fromCharge(0.72f))
        assertEquals(CoinPowerTier.MAX_SKY, CoinPowerTier.fromCharge(1f))
        assertEquals(CoinPowerTier.MAX_SKY, CoinPowerTier.fromCharge(1.8f))
        assertEquals(CoinPowerTier.LIGHT, CoinPowerTier.fromCharge(Float.NaN))
    }

    @Test
    fun powerTiers_scalePhysicsParametersStrictlyUpward() {
        val tiers = listOf(CoinPowerTier.LIGHT, CoinPowerTier.MEDIUM, CoinPowerTier.MAX_SKY)
        for (i in 0 until tiers.lastIndex) {
            val lower = tiers[i]
            val higher = tiers[i + 1]
            assertTrue(higher.fullTurns > lower.fullTurns)
            assertTrue(higher.durationMs > lower.durationMs)
            assertTrue(higher.apexHeightFraction > lower.apexHeightFraction)
            assertTrue(higher.peakScaleBoost > lower.peakScaleBoost)
        }
    }

    @Test
    fun coinTextSanitizer_trimsAndCapsAtSixCharacters() {
        assertEquals("正", CoinTextSanitizer.sanitize("  正  "))
        assertEquals("一二三四五六", CoinTextSanitizer.sanitize(" 一二三四五六七八 "))
        assertEquals("abcdef", CoinTextSanitizer.sanitize("abcdefgh"))
    }

    @Test
    fun coinFlipPhysics_computesConsistentLandingAngles() {
        val headsToHeads = CoinFlipPhysics.computeTargetAngle(0f, CoinSide.HEADS, fullTurns = 4)
        assertEquals(1440f, headsToHeads, 0.001f)
        assertTrue(CoinFlipPhysics.isHeadsVisible(headsToHeads))

        val headsToTails = CoinFlipPhysics.computeTargetAngle(0f, CoinSide.TAILS, fullTurns = 4)
        assertEquals(1620f, headsToTails, 0.001f)
        assertFalse(CoinFlipPhysics.isHeadsVisible(headsToTails))

        val tailsToHeads = CoinFlipPhysics.computeTargetAngle(180f, CoinSide.HEADS, fullTurns = 2)
        assertEquals(1080f, tailsToHeads, 0.001f)
        assertTrue(CoinFlipPhysics.isHeadsVisible(tailsToHeads))

        val tailsToTails = CoinFlipPhysics.computeTargetAngle(180f, CoinSide.TAILS, fullTurns = 2)
        assertEquals(900f, tailsToTails, 0.001f)
        assertFalse(CoinFlipPhysics.isHeadsVisible(tailsToTails))
    }

    @Test
    fun coinFlipPhysics_pickSideProducesBothOutcomes() {
        val random = Random(123)
        val outcomes = (1..30).map { CoinFlipPhysics.pickSide(random) }.toSet()
        assertEquals(setOf(CoinSide.HEADS, CoinSide.TAILS), outcomes)
    }
}
