package com.nanami.koishi.feature.tools.decision_maker

import com.nanami.koishi.feature.tools.decision_maker.coin.CoinPowerTier
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinSide
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceComboKind
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceDieMotion
import com.nanami.koishi.feature.tools.decision_maker.dice.DicePoint
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceRollPlan
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceType
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionMode
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionOption
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionPhase
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionTopic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DecisionMakerContractTest {

    private val topic = DecisionTopic(
        id = "topic_test",
        title = "今天吃什么",
        options = listOf(
            DecisionOption("a", "麻辣烫", 2),
            DecisionOption("b", "火锅", 5),
            DecisionOption("c", "   ", 1)
        )
    )

    @Test
    fun defaultUiState_hasExpectedDefaults() {
        val state = DecisionMakerUiState()

        assertEquals(DecisionMode.WHEEL, state.mode)
        assertEquals(DecisionPhase.IDLE, state.phase)
        assertEquals(0f, state.shakeEnergy, 0.001f)
        assertNull(state.currentTopic)
        assertNull(state.result)
        assertEquals(0L, state.animationToken)
        assertTrue(state.hapticsEnabled)
        assertNull(state.userMessageRes)
        assertEquals(0, state.playableOptionCount)
        assertFalse(state.canPlay)
        assertFalse(state.isBusy)
        assertFalse(state.hasResult)
    }

    @Test
    fun playableOptionCount_ignoresBlankOptions() {
        val state = DecisionMakerUiState(currentTopic = topic)

        assertEquals(2, state.playableOptionCount)
        assertTrue(state.canPlay)
    }

    @Test
    fun canPlay_requiresTwoPlayableCandidates() {
        val singleOptionTopic = DecisionTopic(
            id = "solo",
            title = "唯一",
            options = listOf(DecisionOption("x", "回家"))
        )
        val blankOnlyTopic = DecisionTopic(
            id = "empty",
            title = "空",
            options = listOf(DecisionOption("y", "  "))
        )

        assertFalse(DecisionMakerUiState(currentTopic = singleOptionTopic).canPlay)
        assertFalse(DecisionMakerUiState(currentTopic = blankOnlyTopic).canPlay)
    }

    @Test
    fun busyAndResultFlags_followPhaseAndResult() {
        val spinning = DecisionMakerUiState(
            currentTopic = topic,
            phase = DecisionPhase.SPINNING,
            result = topic.options[0]
        )
        assertTrue(spinning.isBusy)
        assertFalse(spinning.hasResult)

        val settled = spinning.copy(phase = DecisionPhase.RESULT)
        assertTrue(settled.hasResult)
        assertFalse(settled.isBusy)

        val settledWithoutResult = spinning.copy(phase = DecisionPhase.RESULT, result = null)
        assertFalse(settledWithoutResult.hasResult)

        val shaking = spinning.copy(phase = DecisionPhase.SHAKING, result = null)
        assertFalse(shaking.isBusy)
        assertFalse(shaking.hasResult)

        val autoShaking = shaking.copy(isAutoShaking = true)
        assertTrue(autoShaking.isBusy)

        val holdCharging = shaking.copy(isHoldCharging = true)
        assertFalse(holdCharging.isBusy)
        assertFalse(holdCharging.hasResult)
    }

    @Test
    fun noReplacement_tracksRemainingCountAndExhaustion() {
        val initial = DecisionMakerUiState(
            currentTopic = topic,
            mode = DecisionMode.FORTUNE_STICK,
            noReplacement = true,
            drawnOptionIds = setOf("a")
        )
        assertEquals(1, initial.remainingOptionCount)
        assertFalse(initial.isPoolExhausted)

        val exhausted = initial.copy(drawnOptionIds = setOf("a", "b"))
        assertEquals(0, exhausted.remainingOptionCount)
        assertTrue(exhausted.isPoolExhausted)

        val wheelMode = exhausted.copy(mode = DecisionMode.WHEEL)
        assertFalse(wheelMode.isPoolExhausted)
    }

    @Test
    fun coinMode_tracksFlippingBusyAndResult() {
        val flipping = DecisionMakerUiState(
            mode = DecisionMode.COIN,
            phase = DecisionPhase.FLIPPING,
            coinState = CoinUiState(lastResult = CoinSide.TAILS, activeTier = CoinPowerTier.MAX_SKY)
        )
        assertTrue(flipping.isBusy)
        assertFalse(flipping.hasResult)

        val settled = flipping.copy(phase = DecisionPhase.RESULT)
        assertFalse(settled.isBusy)
        assertTrue(settled.hasResult)
    }

    @Test
    fun diceMode_tracksRollingBusyAndResult() {
        val plan = DiceRollPlan(
            type = DiceType.D20,
            dice = listOf(
                DiceDieMotion(
                    index = 0,
                    value = 20,
                    startPosition = DicePoint(0.5f, 0.9f),
                    targetSlot = DicePoint(0.5f, 0.5f),
                    spinDegrees = 720f,
                    restingAngleDeg = 0f,
                    peakLiftFactor = 0.8f,
                    bounceKeyframes = emptyList(),
                    delayFraction = 0f,
                    durationMs = 950
                )
            ),
            total = 20,
            combo = DiceComboKind.NAT_20,
            chargePower = 0.5f,
            maxDurationMs = 950
        )
        val rolling = DecisionMakerUiState(
            mode = DecisionMode.DICE,
            phase = DecisionPhase.ROLLING,
            diceState = DiceUiState(type = DiceType.D20, currentPlan = plan)
        )
        assertTrue(rolling.isBusy)
        assertFalse(rolling.hasResult)

        val settled = rolling.copy(phase = DecisionPhase.RESULT)
        assertFalse(settled.isBusy)
        assertTrue(settled.hasResult)
    }
}
