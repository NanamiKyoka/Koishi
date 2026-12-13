package com.nanami.koishi.feature.tools.decision_maker

import android.net.Uri
import androidx.annotation.StringRes
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinPowerTier
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinPreset
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinSessionStats
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinSide
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinStyle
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
    val animationToken: Long = 0L,
    val hapticsEnabled: Boolean = true,
    val showTopicManager: Boolean = false,
    val showOptionEditor: Boolean = false,
    val showHelpDialog: Boolean = false,
    val coinState: CoinUiState = CoinUiState(),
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
            isAutoShaking

    val hasResult: Boolean
        get() = phase == DecisionPhase.RESULT &&
            (result != null || (mode == DecisionMode.COIN && coinState.lastResult != null))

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
    data object OnReleaseCharge : DecisionMakerUiEvent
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
    data object OnDismissMessage : DecisionMakerUiEvent
}
