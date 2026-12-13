package com.nanami.koishi.feature.tools.decision_maker.engine

import kotlin.random.Random

object FortuneDrawPool {
    const val STICK_SLOT_COUNT = 8

    fun availableOptions(
        options: List<DecisionOption>,
        drawnOptionIds: Set<String>,
        noReplacement: Boolean
    ): List<DecisionOption> {
        val playable = options.filter { it.text.isNotBlank() }
        if (!noReplacement || drawnOptionIds.isEmpty()) return playable
        return playable.filterNot { it.id in drawnOptionIds }
    }

    fun isExhausted(
        options: List<DecisionOption>,
        drawnOptionIds: Set<String>,
        noReplacement: Boolean
    ): Boolean {
        if (!noReplacement) return false
        val playable = options.filter { it.text.isNotBlank() }
        return playable.size >= 2 && availableOptions(playable, drawnOptionIds, true).isEmpty()
    }

    fun recordDrawn(
        drawnOptionIds: Set<String>,
        optionId: String,
        noReplacement: Boolean
    ): Set<String> = if (noReplacement) drawnOptionIds + optionId else drawnOptionIds

    fun pruneDrawnIds(
        options: List<DecisionOption>,
        drawnOptionIds: Set<String>
    ): Set<String> {
        if (drawnOptionIds.isEmpty()) return emptySet()
        val validIds = options.asSequence()
            .filter { it.text.isNotBlank() }
            .map { it.id }
            .toSet()
        return drawnOptionIds.intersect(validIds)
    }

    fun stickNumber(
        options: List<DecisionOption>,
        optionId: String
    ): Int? {
        val index = options
            .filter { it.text.isNotBlank() }
            .indexOfFirst { it.id == optionId }
        return if (index >= 0) index + 1 else null
    }

    fun nextSlotIndex(
        slotCount: Int = STICK_SLOT_COUNT,
        previousSlot: Int? = null,
        random: Random = Random.Default
    ): Int {
        if (slotCount <= 1) return 0
        val candidate = random.nextInt(slotCount)
        if (previousSlot == null || candidate != previousSlot) return candidate
        return (candidate + 1 + random.nextInt(slotCount - 1)) % slotCount
    }
}
