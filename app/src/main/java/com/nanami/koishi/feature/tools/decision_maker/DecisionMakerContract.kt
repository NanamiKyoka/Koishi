package com.nanami.koishi.feature.tools.decision_maker

import android.net.Uri
import androidx.annotation.StringRes
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinPowerTier
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinPreset
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinSessionStats
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinSide
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinStyle
import com.nanami.koishi.feature.tools.decision_maker.dice.DicePhysicsEngine
import com.nanami.koishi.feature.tools.decision_maker.dice.DicePoint
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceRollPlan
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceSessionStats
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceTheme
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceType
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionMode
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionOption
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionPhase
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionTopic
import com.nanami.koishi.feature.tools.decision_maker.engine.FortuneDrawPool
import com.nanami.koishi.feature.tools.decision_maker.engine.playableOptions

data class CoinUiState(
    val style: CoinStyle = CoinStyle.GOLD,
    val presetId: String? = CoinPreset.HEADS_TAILS.id,
    val customHeadsText: String = "",
    val customTailsText: String = "",
    val isCharging: Boolean = false,
    val chargeProgress: Float = 0f,
    val chargeTier: CoinPowerTier = CoinPowerTier.LIGHT,
    val activeTier: CoinPowerTier = CoinPowerTier.MEDIUM,
    val lastResult: CoinSide? = null,
    val currentFace: CoinSide = CoinSide.HEADS,
    val flipToken: Long = 0L,
    val stats: CoinSessionStats = CoinSessionStats(),
    val showConfigDialog: Boolean = false
)

data class DiceUiState(
    val type: DiceType = DiceType.D6,
    val count: Int = DicePhysicsEngine.MIN_DICE_COUNT,
    val theme: DiceTheme = DiceTheme.IVORY,
    val customFaces: List<String> = emptyList(),
    val isCharging: Boolean = false,
    val chargeProgress: Float = 0f,
    val currentPlan: DiceRollPlan? = null,
    val lockedIndices: Set<Int> = emptySet(),
    val dicePositions: List<DicePoint> = emptyList(),
    val diceAngles: List<Float> = emptyList(),
    val stageWallMarginX: Float = DicePhysicsEngine.DEFAULT_WALL_MARGIN,
    val stageWallMarginY: Float = DicePhysicsEngine.DEFAULT_WALL_MARGIN,
    val stageMinSeparation: Float = DicePhysicsEngine.DEFAULT_MIN_SEPARATION,
    val stageAspectRatio: Float = 1f,
    val rollToken: Long = 0L,
    val stats: DiceSessionStats = DiceSessionStats(),
    val showHistorySheet: Boolean = false,
    val showCustomFacesDialog: Boolean = false
)

data class DecisionMakerUiState(
    val topics: List<DecisionTopic> = emptyList(),
    val currentTopic: DecisionTopic? = null,
    val mode: DecisionMode = DecisionMode.WHEEL,
    val phase: DecisionPhase = DecisionPhase.IDLE,
    val shakeEnergy: Float = 0f,
    val result: DecisionOption? = null,
    val resultStickNumber: Int? = null,
    val drawnSlotIndex: Int = 0,
    val noReplacement: Boolean = false,
    val drawnOptionIds: Set<String> = emptySet(),
    val isAutoShaking: Boolean = false,
    val isHoldCharging: Boolean = false,
    val animationToken: Long = 0L,
    val hapticsEnabled: Boolean = true,
    val showTopicManager: Boolean = false,
    val showOptionEditor: Boolean = false,
    val showHelpDialog: Boolean = false,
    val coinState: CoinUiState = CoinUiState(),
    val diceState: DiceUiState = DiceUiState(),
    @StringRes val userMessageRes: Int? = null,
    val userMessageArg: String? = null
) {
    val playableOptionCount: Int
        get() = currentTopic?.options?.count { it.text.isNotBlank() } ?: 0

    val remainingOptionCount: Int
        get() = FortuneDrawPool.availableOptions(
            options = currentTopic?.playableOptions.orEmpty(),
            drawnOptionIds = drawnOptionIds,
            noReplacement = noReplacement
        ).size

    val isPoolExhausted: Boolean
        get() = mode == DecisionMode.FORTUNE_STICK &&
            FortuneDrawPool.isExhausted(
                options = currentTopic?.playableOptions.orEmpty(),
                drawnOptionIds = drawnOptionIds,
                noReplacement = noReplacement
            )

    val canPlay: Boolean
        get() = playableOptionCount >= MIN_PLAYABLE_OPTIONS

    val isBusy: Boolean
        get() = phase == DecisionPhase.SPINNING ||
            phase == DecisionPhase.DRAWING ||
            phase == DecisionPhase.FLIPPING ||
            phase == DecisionPhase.ROLLING ||
            isAutoShaking

    val hasResult: Boolean
        get() = phase == DecisionPhase.RESULT &&
            (result != null ||
                (mode == DecisionMode.COIN && coinState.lastResult != null) ||
                (mode == DecisionMode.DICE && diceState.currentPlan != null))

    companion object {
        const val MIN_PLAYABLE_OPTIONS = 2
    }
}

sealed interface DecisionMakerUiEvent {
    data class OnSelectMode(val mode: DecisionMode) : DecisionMakerUiEvent
    data object OnStartSpin : DecisionMakerUiEvent
    data object OnSpinFinished : DecisionMakerUiEvent
    data class OnShakeProgress(val delta: Float) : DecisionMakerUiEvent
    data object OnShakeImpulse : DecisionMakerUiEvent
    data object OnStartHoldCharge : DecisionMakerUiEvent
    data object OnReleaseCharge : DecisionMakerUiEvent
    data object OnCancelCharge : DecisionMakerUiEvent
    data object OnFlingDraw : DecisionMakerUiEvent
    data object OnStartAutoDraw : DecisionMakerUiEvent
    data object OnDrawFinished : DecisionMakerUiEvent
    data class OnToggleNoReplacement(val enabled: Boolean) : DecisionMakerUiEvent
    data object OnResetDrawPool : DecisionMakerUiEvent
    data object OnExhaustedAttempt : DecisionMakerUiEvent
    data object OnResetRound : DecisionMakerUiEvent
    data class OnSelectTopic(val topicId: String) : DecisionMakerUiEvent
    data class OnShowTopicManager(val show: Boolean) : DecisionMakerUiEvent
    data class OnShowOptionEditor(val show: Boolean) : DecisionMakerUiEvent
    data class OnShowHelpDialog(val show: Boolean) : DecisionMakerUiEvent
    data class OnSaveTopic(val topic: DecisionTopic) : DecisionMakerUiEvent
    data class OnDeleteTopic(val topicId: String) : DecisionMakerUiEvent
    data object OnRestoreBuiltInPresets : DecisionMakerUiEvent
    data object OnCreateTopic : DecisionMakerUiEvent
    data class OnImportFrom(val uri: Uri) : DecisionMakerUiEvent
    data class OnExportTo(val uri: Uri) : DecisionMakerUiEvent
    data class OnHapticsEnabledChange(val enabled: Boolean) : DecisionMakerUiEvent
    data object OnCoinTapFlip : DecisionMakerUiEvent
    data object OnCoinShakeFlip : DecisionMakerUiEvent
    data object OnStartCoinCharge : DecisionMakerUiEvent
    data object OnReleaseCoinCharge : DecisionMakerUiEvent
    data object OnCancelCoinCharge : DecisionMakerUiEvent
    data object OnCoinFlipFinished : DecisionMakerUiEvent
    data class OnSelectCoinStyle(val style: CoinStyle) : DecisionMakerUiEvent
    data class OnApplyCoinFaces(
        val presetId: String?,
        val headsText: String,
        val tailsText: String
    ) : DecisionMakerUiEvent
    data object OnResetCoinStats : DecisionMakerUiEvent
    data class OnShowCoinConfigDialog(val show: Boolean) : DecisionMakerUiEvent
    data class OnSelectDiceType(val type: DiceType) : DecisionMakerUiEvent
    data class OnSelectDiceCount(val count: Int) : DecisionMakerUiEvent
    data class OnSelectDiceTheme(val theme: DiceTheme) : DecisionMakerUiEvent
    data object OnDiceTapRoll : DecisionMakerUiEvent
    data class OnDiceShakeRoll(
        val dirX: Float = 0f,
        val dirY: Float = 0f,
        val power: Float = 0.78f
    ) : DecisionMakerUiEvent
    data class OnDiceFlingRoll(
        val velocityX: Float,
        val velocityY: Float,
        val power: Float
    ) : DecisionMakerUiEvent
    data class OnDiceSubsetRoll(
        val rollingIndices: Set<Int>,
        val velocityX: Float,
        val velocityY: Float,
        val power: Float
    ) : DecisionMakerUiEvent
    data class OnToggleDiceLock(val index: Int) : DecisionMakerUiEvent
    data class OnUpdateDicePositions(
        val positions: List<DicePoint>,
        val angles: List<Float>
    ) : DecisionMakerUiEvent
    data class OnUpdateDiceStageMetrics(
        val wallMarginX: Float,
        val wallMarginY: Float,
        val minSeparation: Float,
        val aspectRatio: Float
    ) : DecisionMakerUiEvent
    data object OnStartDiceCharge : DecisionMakerUiEvent
    data object OnReleaseDiceCharge : DecisionMakerUiEvent
    data object OnCancelDiceCharge : DecisionMakerUiEvent
    data object OnDiceRollFinished : DecisionMakerUiEvent
    data class OnApplyDiceCustomFaces(val faces: List<String>) : DecisionMakerUiEvent
    data object OnResetDiceHistory : DecisionMakerUiEvent
    data class OnShowDiceHistorySheet(val show: Boolean) : DecisionMakerUiEvent
    data class OnShowDiceCustomFacesDialog(val show: Boolean) : DecisionMakerUiEvent
    data object OnDismissMessage : DecisionMakerUiEvent
}
