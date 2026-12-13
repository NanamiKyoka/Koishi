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

    @Test
    fun planRoll_respectsWallMarginBoundsAndReadableAnglesAcrossFlings() {
        val random = Random(1234)
        val wallMargin = 0.16f
        val minSeparation = 0.24f
        val flings = listOf(
            null,
            DicePoint(3.5f, 0.2f),
            DicePoint(-3.5f, -2.5f),
            DicePoint(0.1f, 4.0f),
            DicePoint(-2.8f, 3.0f)
        )

        for (count in DicePhysicsEngine.MIN_DICE_COUNT..DicePhysicsEngine.MAX_DICE_COUNT) {
            for (fling in flings) {
                val plan = DicePhysicsEngine.planRoll(
                    type = DiceType.D20,
                    count = count,
                    chargePower = 0.9f,
                    throwVelocity = fling,
                    wallMargin = wallMargin,
                    minSeparation = minSeparation,
                    nextIntBound = { bound -> random.nextInt(bound) },
                    nextFloat = { random.nextFloat() }
                )
                assertEquals(count, plan.dice.size)
                plan.dice.forEach { die ->
                    assertTrue(
                        "Die x=${die.targetSlot.x} out of [$wallMargin, ${1f - wallMargin}]",
                        die.targetSlot.x in wallMargin..(1f - wallMargin)
                    )
                    assertTrue(
                        "Die y=${die.targetSlot.y} out of [$wallMargin, ${1f - wallMargin}]",
                        die.targetSlot.y in wallMargin..(1f - wallMargin)
                    )
                    assertTrue(
                        "Resting angle ${die.restingAngleDeg} outside readable range",
                        die.restingAngleDeg in -DicePhysicsEngine.MAX_READABLE_ANGLE_DEG..DicePhysicsEngine.MAX_READABLE_ANGLE_DEG
                    )
                    val settled = DicePhysicsEngine.sampleMotion(die, DiceType.D20, 1f)
                    val normalized = DicePhysicsEngine.normalizeSignedAngle(settled.rotationDeg)
                    assertTrue(
                        "Settled screen angle $normalized outside readable range",
                        normalized in -DicePhysicsEngine.MAX_READABLE_ANGLE_DEG..DicePhysicsEngine.MAX_READABLE_ANGLE_DEG
                    )
                }
            }
        }
    }

    @Test
    fun planRoll_multiDiceCollisionPreventsOverlapEvenFromClusteredStart() {
        val random = Random(77)
        val wallMargin = 0.14f
        val minSeparation = 0.24f

        for (count in 2..DicePhysicsEngine.MAX_DICE_COUNT) {
            val clusteredStart = List(count) { DicePoint(0.50f, 0.50f) }
            repeat(15) {
                val plan = DicePhysicsEngine.planRoll(
                    type = DiceType.D10,
                    count = count,
                    chargePower = 0.75f,
                    initialPositions = clusteredStart,
                    throwVelocity = DicePoint(2.2f, -1.8f),
                    wallMargin = wallMargin,
                    minSeparation = minSeparation,
                    nextIntBound = { bound -> random.nextInt(bound) },
                    nextFloat = { random.nextFloat() }
                )
                for (i in plan.dice.indices) {
                    for (j in i + 1 until plan.dice.size) {
                        val dist = plan.dice[i].targetSlot.distanceTo(plan.dice[j].targetSlot)
                        assertTrue(
                            "Overlap for count=$count: dist=$dist < $minSeparation",
                            dist >= minSeparation - 0.001f
                        )
                    }
                }
            }
        }
    }

    @Test
    fun dragStep_and_stepIdleBodies_pushCollidedDiceWithinBounds() {
        val wallMargin = 0.14f
        val minSeparation = 0.24f
        val initial = listOf(
            DiceBodyState(x = 0.30f, y = 0.50f),
            DiceBodyState(x = 0.56f, y = 0.50f)
        )

        val hit = DicePhysicsEngine.hitTest(
            point = DicePoint(0.32f, 0.51f),
            positions = initial.map { DicePoint(it.x, it.y) },
            hitRadius = 0.12f
        )
        assertEquals(0, hit)
        assertNull(
            DicePhysicsEngine.hitTest(
                point = DicePoint(0.90f, 0.90f),
                positions = initial.map { DicePoint(it.x, it.y) },
                hitRadius = 0.12f
            )
        )

        val dragResult = DicePhysicsEngine.dragStep(
            bodies = initial,
            draggedIndex = 0,
            targetPosition = DicePoint(0.50f, 0.50f),
            wallMargin = wallMargin,
            minSeparation = minSeparation
        )
        assertTrue(1 in dragResult.collidedIndices)
        assertTrue(dragResult.bodies[1].x > initial[1].x)
        val separatedDist = DicePoint(dragResult.bodies[0].x, dragResult.bodies[0].y)
            .distanceTo(DicePoint(dragResult.bodies[1].x, dragResult.bodies[1].y))
        assertTrue(separatedDist >= minSeparation - 0.001f)

        var current = dragResult.bodies
        repeat(60) {
            val step = DicePhysicsEngine.stepIdleBodies(
                bodies = current,
                wallMargin = wallMargin,
                minSeparation = minSeparation
            )
            current = step.bodies
        }
        current.forEach { body ->
            assertTrue(body.x in wallMargin..(1f - wallMargin))
            assertTrue(body.y in wallMargin..(1f - wallMargin))
        }
    }

    @Test
    fun planRoll_withLockedDice_preservesLockedValuesAndPositions() {
        val initialRandom = Random(11)
        val firstPlan = DicePhysicsEngine.planRoll(
            type = DiceType.D12,
            count = 4,
            chargePower = 0.5f,
            nextIntBound = { bound -> initialRandom.nextInt(bound) },
            nextFloat = { initialRandom.nextFloat() }
        )

        val locked = setOf(0, 2)
        val rerollRandom = Random(999)
        val secondPlan = DicePhysicsEngine.planRoll(
            type = DiceType.D12,
            count = 4,
            chargePower = 0.8f,
            existingDice = firstPlan.dice,
            lockedIndices = locked,
            throwVelocity = DicePoint(2.5f, -2.0f),
            nextIntBound = { bound -> rerollRandom.nextInt(bound) },
            nextFloat = { rerollRandom.nextFloat() }
        )

        assertTrue(secondPlan.dice[0].locked)
        assertTrue(secondPlan.dice[2].locked)
        assertFalse(secondPlan.dice[1].locked)
        assertFalse(secondPlan.dice[3].locked)

        assertEquals(firstPlan.dice[0].value, secondPlan.dice[0].value)
        assertEquals(firstPlan.dice[0].targetSlot, secondPlan.dice[0].targetSlot)
        assertEquals(firstPlan.dice[2].value, secondPlan.dice[2].value)
        assertEquals(firstPlan.dice[2].targetSlot, secondPlan.dice[2].targetSlot)
        assertEquals(secondPlan.dice.sumOf { it.value }, secondPlan.total)

        val lockedSample = DicePhysicsEngine.sampleMotion(secondPlan.dice[0], DiceType.D12, 0.25f)
        assertTrue(lockedSample.settled)
        assertEquals(firstPlan.dice[0].value, lockedSample.displayValue)

        for (i in secondPlan.dice.indices) {
            for (j in i + 1 until secondPlan.dice.size) {
                val dist = secondPlan.dice[i].targetSlot.distanceTo(secondPlan.dice[j].targetSlot)
                assertTrue(dist >= DicePhysicsEngine.DEFAULT_MIN_SEPARATION - 0.001f)
            }
        }
    }

    @Test
    fun planRoll_whenAllDiceLocked_autoUnlocksAllAndRerolls() {
        val random = Random(2026)
        val firstPlan = DicePhysicsEngine.planRoll(
            type = DiceType.D6,
            count = 3,
            chargePower = 0.5f,
            nextIntBound = { bound -> random.nextInt(bound) },
            nextFloat = { random.nextFloat() }
        )

        val allLocked = setOf(0, 1, 2)
        val rerollPlan = DicePhysicsEngine.planRoll(
            type = DiceType.D6,
            count = 3,
            chargePower = 0.7f,
            existingDice = firstPlan.dice,
            lockedIndices = allLocked,
            nextIntBound = { bound -> random.nextInt(bound) },
            nextFloat = { random.nextFloat() }
        )

        assertTrue(rerollPlan.dice.none { it.locked })
        assertTrue(rerollPlan.dice.all { it.trajectory.size >= 2 })
    }

    @Test
    fun planRoll_withRollingSubset_onlyRollsCollidedIndicesAndPreservesRest() {
        val random = Random(314)
        val initialPlan = DicePhysicsEngine.planRoll(
            type = DiceType.D8,
            count = 4,
            chargePower = 0.6f,
            nextIntBound = { bound -> random.nextInt(bound) },
            nextFloat = { random.nextFloat() }
        )

        val subsetPlan = DicePhysicsEngine.planRoll(
            type = DiceType.D8,
            count = 4,
            chargePower = 0.7f,
            existingDice = initialPlan.dice,
            lockedIndices = setOf(3),
            rollingIndices = setOf(0, 2, 3),
            throwVelocity = DicePoint(1.8f, -1.2f),
            nextIntBound = { bound -> random.nextInt(bound) },
            nextFloat = { random.nextFloat() }
        )

        assertFalse(subsetPlan.dice[0].isStationary)
        assertTrue(subsetPlan.dice[1].isStationary)
        assertFalse(subsetPlan.dice[1].locked)
        assertFalse(subsetPlan.dice[2].isStationary)
        assertTrue(subsetPlan.dice[3].isStationary)
        assertTrue(subsetPlan.dice[3].locked)

        assertEquals(initialPlan.dice[1].value, subsetPlan.dice[1].value)
        assertEquals(initialPlan.dice[1].targetSlot, subsetPlan.dice[1].targetSlot)
        assertEquals(initialPlan.dice[3].value, subsetPlan.dice[3].value)
        assertEquals(initialPlan.dice[3].targetSlot, subsetPlan.dice[3].targetSlot)
        assertEquals(subsetPlan.dice.sumOf { it.value }, subsetPlan.total)
    }

    @Test
    fun meshCatalog_restingOrientation_alignsTargetFaceNormalToCamera() {
        DiceType.entries.forEach { type ->
            val mesh = Dice3DMeshCatalog.meshFor(type)
            for (value in 1..type.sides) {
                val face = mesh.primaryFace(value)
                assertEquals(value, face.value)
                val q = mesh.restingOrientation(value, twistDeg = 0f)
                val n = q.rotate(face.normal)
                val u = q.rotate(face.uAxis)
                val v = q.rotate(face.vAxis)
                assertEquals("Failed normal Z for $type value=$value", 1f, n.z, 0.01f)
                assertEquals("Failed uAxis X for $type value=$value", 1f, u.x, 0.01f)
                assertEquals("Failed vAxis Y for $type value=$value", 1f, v.y, 0.01f)
            }
        }
    }
}
