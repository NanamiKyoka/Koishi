package com.nanami.koishi.feature.tools.decision_maker.dice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DicePhysicsEngineTest {

    @Test
    fun rollValues_alwaysStayWithinTypeSidesAndClampedCount() {
        val random = Random(42)
        DiceType.entries.forEach { type ->
            listOf(0, 1, 3, 6, 9).forEach { requestedCount ->
                val values = DicePhysicsEngine.rollValues(
                    type = type,
                    count = requestedCount,
                    nextIntBound = { bound -> random.nextInt(bound) }
                )
                assertEquals(
                    requestedCount.coerceIn(
                        DicePhysicsEngine.MIN_DICE_COUNT,
                        DicePhysicsEngine.MAX_DICE_COUNT
                    ),
                    values.size
                )
                values.forEach { value ->
                    assertTrue(
                        "Value $value out of range 1..${type.sides} for $type",
                        value in 1..type.sides
                    )
                }
            }
        }
    }

    @Test
    fun planSlots_keepsMinimumDistanceForAllCountsWithoutOverlap() {
        val random = Random(99)
        for (count in DicePhysicsEngine.MIN_DICE_COUNT..DicePhysicsEngine.MAX_DICE_COUNT) {
            repeat(25) {
                val slots = DicePhysicsEngine.planSlots(
                    count = count,
                    jitterRadius = 0.015f,
                    nextFloat = { random.nextFloat() }
                )
                assertEquals(count, slots.size)
                for (i in slots.indices) {
                    for (j in i + 1 until slots.size) {
                        val distance = slots[i].distanceTo(slots[j])
                        assertTrue(
                            "Overlap risk for count=$count: distance=$distance < ${DicePhysicsEngine.MIN_SLOT_DISTANCE}",
                            distance >= DicePhysicsEngine.MIN_SLOT_DISTANCE
                        )
                    }
                }
            }
        }
    }

    @Test
    fun evaluateCombo_detectsAllFiveComboKindsAndIgnoresInvalidCases() {
        assertEquals(DiceComboKind.NAT_20, DicePhysicsEngine.evaluateCombo(DiceType.D20, listOf(20)))
        assertEquals(DiceComboKind.NAT_1, DicePhysicsEngine.evaluateCombo(DiceType.D20, listOf(1)))
        assertNull(DicePhysicsEngine.evaluateCombo(DiceType.D20, listOf(10)))
        assertNull(DicePhysicsEngine.evaluateCombo(DiceType.D6, listOf(6)))

        assertEquals(DiceComboKind.ALL_MAX, DicePhysicsEngine.evaluateCombo(DiceType.D6, listOf(6, 6)))
        assertEquals(DiceComboKind.ALL_MAX, DicePhysicsEngine.evaluateCombo(DiceType.D20, listOf(20, 20)))

        assertEquals(DiceComboKind.ALL_SAME, DicePhysicsEngine.evaluateCombo(DiceType.D6, listOf(4, 4, 4)))
        assertEquals(DiceComboKind.ALL_SAME, DicePhysicsEngine.evaluateCombo(DiceType.D8, listOf(3, 3)))

        assertEquals(DiceComboKind.STRAIGHT, DicePhysicsEngine.evaluateCombo(DiceType.D6, listOf(3, 1, 2)))
        assertEquals(DiceComboKind.STRAIGHT, DicePhysicsEngine.evaluateCombo(DiceType.D10, listOf(7, 5, 6, 8)))
        assertNull(DicePhysicsEngine.evaluateCombo(DiceType.D6, listOf(1, 2)))
        assertNull(DicePhysicsEngine.evaluateCombo(DiceType.D6, listOf(1, 2, 4)))

        assertNull(DicePhysicsEngine.evaluateCombo(DiceType.CUSTOM, listOf(6, 6, 6)))
        assertNull(DicePhysicsEngine.evaluateCombo(DiceType.D6, emptyList()))
    }

    @Test
    fun history_capsAtMaxHistorySizeKeepingNewestFirst() {
        var stats = DiceSessionStats()
        val totalToInsert = DiceSessionStats.MAX_HISTORY_SIZE + 7
        for (i in 1..totalToInsert) {
            val entry = DiceRollRecord(
                id = i.toLong(),
                timestampMs = i * 1000L,
                type = DiceType.D6,
                values = listOf(1, 2),
                total = 3,
                combo = if (i % 5 == 0) DiceComboKind.ALL_SAME else null
            )
            stats = stats.record(entry)
        }

        assertEquals(DiceSessionStats.MAX_HISTORY_SIZE, stats.history.size)
        assertEquals(totalToInsert, stats.totalRolls)
        assertEquals(totalToInsert.toLong(), stats.history.first().id)
        assertEquals(
            (totalToInsert - DiceSessionStats.MAX_HISTORY_SIZE + 1).toLong(),
            stats.history.last().id
        )

        val cleared = stats.clear()
        assertTrue(cleared.history.isEmpty())
        assertEquals(0, cleared.totalRolls)
        assertEquals(0, cleared.comboCount)
    }

    @Test
    fun planRoll_and_sampleMotion_computeTotalsLabelsAndSettledState() {
        val customFaces = listOf("A", "B", "C", "D", "E", "F")
        val seq = intArrayOf(0, 2, 5)
        var cursor = 0
        val customPlan = DicePhysicsEngine.planRoll(
            type = DiceType.CUSTOM,
            count = 3,
            chargePower = 0.8f,
            customFaces = customFaces,
            nextIntBound = { bound ->
                val raw = seq[cursor % seq.size]
                cursor++
                raw % bound
            },
            nextFloat = { 0.5f }
        )

        assertEquals(0, customPlan.total)
        assertNull(customPlan.combo)
        assertEquals(3, customPlan.dice.size)
        assertTrue(customPlan.dice.all { it.customLabel in customFaces })

        val start = DicePhysicsEngine.sampleMotion(customPlan.dice.first(), DiceType.CUSTOM, 0f)
        val end = DicePhysicsEngine.sampleMotion(customPlan.dice.first(), DiceType.CUSTOM, 1f)
        assertFalse(start.settled)
        assertTrue(end.settled)
        assertEquals(customPlan.dice.first().value, end.displayValue)
        assertEquals(customPlan.dice.first().targetSlot.x, end.x, 0.001f)
        assertEquals(customPlan.dice.first().targetSlot.y, end.y, 0.001f)
    }
}
