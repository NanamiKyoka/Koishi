package com.nanami.koishi.feature.tools.decision_maker.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FortuneDrawPoolTest {

    private val options = listOf(
        DecisionOption("a", "上上签", 2),
        DecisionOption("b", "中吉", 1),
        DecisionOption("blank", "   ", 5),
        DecisionOption("c", "小吉", 3)
    )

    @Test
    fun availableOptions_filtersBlankAndDrawnWhenNoReplacementEnabled() {
        val poolWithReplacement = FortuneDrawPool.availableOptions(
            options = options,
            drawnOptionIds = setOf("a"),
            noReplacement = false
        )
        assertEquals(listOf("a", "b", "c"), poolWithReplacement.map { it.id })

        val poolWithoutReplacement = FortuneDrawPool.availableOptions(
            options = options,
            drawnOptionIds = setOf("a", "c"),
            noReplacement = true
        )
        assertEquals(listOf("b"), poolWithoutReplacement.map { it.id })
    }

    @Test
    fun sequentialDrawWithoutReplacement_neverRepeatsAndExhaustsPool() {
        val random = Random(42)
        var drawnIds = emptySet<String>()
        val pickedIds = mutableListOf<String>()

        repeat(3) {
            assertFalse(FortuneDrawPool.isExhausted(options, drawnIds, noReplacement = true))
            val picked = WeightedPicker.pick(options, random = random, excludedIds = drawnIds)
            assertTrue(picked != null && picked.id !in drawnIds)
            pickedIds.add(picked!!.id)
            drawnIds = FortuneDrawPool.recordDrawn(drawnIds, picked.id, noReplacement = true)
        }

        assertEquals(setOf("a", "b", "c"), pickedIds.toSet())
        assertTrue(FortuneDrawPool.isExhausted(options, drawnIds, noReplacement = true))
        assertNull(WeightedPicker.pick(options, random = random, excludedIds = drawnIds))

        val resetPool = FortuneDrawPool.availableOptions(options, emptySet(), noReplacement = true)
        assertEquals(3, resetPool.size)
        assertFalse(FortuneDrawPool.isExhausted(options, emptySet(), noReplacement = true))
    }

    @Test
    fun pruneDrawnIds_removesDeletedOrBlankOptions() {
        val pruned = FortuneDrawPool.pruneDrawnIds(
            options = options,
            drawnOptionIds = setOf("a", "blank", "deleted_id")
        )
        assertEquals(setOf("a"), pruned)
    }

    @Test
    fun stickNumber_returnsOneBasedIndexAmongPlayableOptions() {
        assertEquals(1, FortuneDrawPool.stickNumber(options, "a"))
        assertEquals(2, FortuneDrawPool.stickNumber(options, "b"))
        assertEquals(3, FortuneDrawPool.stickNumber(options, "c"))
        assertNull(FortuneDrawPool.stickNumber(options, "blank"))
        assertNull(FortuneDrawPool.stickNumber(options, "missing"))
    }

    @Test
    fun nextSlotIndex_staysInBoundsAndAvoidsImmediateRepeat() {
        val random = Random(7)
        var prev: Int? = null
        repeat(24) {
            val next = FortuneDrawPool.nextSlotIndex(slotCount = 8, previousSlot = prev, random = random)
            assertTrue(next in 0 until 8)
            if (prev != null) {
                assertNotEquals(prev, next)
            }
            prev = next
        }
    }
}
