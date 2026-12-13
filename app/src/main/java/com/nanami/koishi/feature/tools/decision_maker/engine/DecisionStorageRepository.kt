package com.nanami.koishi.feature.tools.decision_maker.engine

import com.nanami.koishi.core.data.storage.BaseToolRepository
import com.nanami.koishi.core.data.storage.ToolStorageDao
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinPreset
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinStyle
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinTextSanitizer
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceFaceSanitizer
import com.nanami.koishi.feature.tools.decision_maker.dice.DicePhysicsEngine
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceTheme
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceType
import kotlinx.serialization.Serializable

@Serializable
data class DecisionMakerStore(
    val storedTopics: List<DecisionTopic> = emptyList(),
    val hiddenBuiltInIds: Set<String> = emptySet(),
    val selectedTopicId: String = BuiltInPresets.defaultTopicId,
    val mode: DecisionMode = DecisionMode.WHEEL,
    val hapticsEnabled: Boolean = true,
    val noReplacement: Boolean = false,
    val coinStyle: CoinStyle = CoinStyle.GOLD,
    val coinPresetId: String = CoinPreset.HEADS_TAILS.id,
    val coinHeadsText: String = "",
    val coinTailsText: String = "",
    val diceType: DiceType = DiceType.D6,
    val diceCount: Int = DicePhysicsEngine.MIN_DICE_COUNT,
    val diceTheme: DiceTheme = DiceTheme.IVORY,
    val diceCustomFaces: List<String> = emptyList()
)

class DecisionStorageRepository(
    dao: ToolStorageDao
) : BaseToolRepository<DecisionMakerStore>(
    toolId = TOOL_ID,
    serializer = DecisionMakerStore.serializer(),
    dao = dao,
    defaultData = DecisionMakerStore()
) {

    suspend fun selectTopic(topicId: String): DecisionMakerStore =
        updateData { it.copy(selectedTopicId = topicId) }

    suspend fun setMode(mode: DecisionMode): DecisionMakerStore =
        updateData { it.copy(mode = mode) }

    suspend fun setHapticsEnabled(enabled: Boolean): DecisionMakerStore =
        updateData { it.copy(hapticsEnabled = enabled) }

    suspend fun setNoReplacement(enabled: Boolean): DecisionMakerStore =
        updateData { it.copy(noReplacement = enabled) }

    suspend fun setCoinStyle(style: CoinStyle): DecisionMakerStore =
        updateData { it.copy(coinStyle = style) }

    suspend fun setCoinFaces(
        presetId: String?,
        headsText: String,
        tailsText: String
    ): DecisionMakerStore = updateData {
        val resolvedPresetId = presetId?.trim().orEmpty()
        it.copy(
            coinPresetId = resolvedPresetId,
            coinHeadsText = if (resolvedPresetId.isNotEmpty()) "" else CoinTextSanitizer.sanitize(headsText),
            coinTailsText = if (resolvedPresetId.isNotEmpty()) "" else CoinTextSanitizer.sanitize(tailsText)
        )
    }

    suspend fun setDiceType(type: DiceType): DecisionMakerStore =
        updateData { it.copy(diceType = type) }

    suspend fun setDiceCount(count: Int): DecisionMakerStore =
        updateData { it.copy(diceCount = DicePhysicsEngine.clampCount(count)) }

    suspend fun setDiceTheme(theme: DiceTheme): DecisionMakerStore =
        updateData { it.copy(diceTheme = theme) }

    suspend fun setDiceCustomFaces(faces: List<String>): DecisionMakerStore =
        updateData {
            it.copy(
                diceCustomFaces = faces
                    .take(DiceFaceSanitizer.CUSTOM_FACE_COUNT)
                    .map(DiceFaceSanitizer::sanitize)
            )
        }

    companion object {
        const val TOOL_ID = "decision_maker"
    }
}
