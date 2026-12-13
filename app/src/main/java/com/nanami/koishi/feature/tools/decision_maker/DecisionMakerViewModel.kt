package com.nanami.koishi.feature.tools.decision_maker

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinFlipPhysics
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinPowerTier
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinStyle
import com.nanami.koishi.feature.tools.decision_maker.coin.CoinTextSanitizer
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceFaceSanitizer
import com.nanami.koishi.feature.tools.decision_maker.dice.DicePhysicsEngine
import com.nanami.koishi.feature.tools.decision_maker.dice.DicePoint
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceRollRecord
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceTheme
import com.nanami.koishi.feature.tools.decision_maker.dice.DiceType
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionArchiveStore
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionIds
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionMode
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionPhase
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionRepository
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionTopic
import com.nanami.koishi.feature.tools.decision_maker.engine.FortuneDrawPool
import com.nanami.koishi.feature.tools.decision_maker.engine.TopicImportResult
import com.nanami.koishi.feature.tools.decision_maker.engine.WeightedPicker
import com.nanami.koishi.feature.tools.decision_maker.engine.playableOptions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot

class DecisionMakerViewModel(
    application: Application,
    private val repository: DecisionRepository,
    private val archiveStore: DecisionArchiveStore
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(DecisionMakerUiState())
    val uiState: StateFlow<DecisionMakerUiState> = _uiState.asStateFlow()

    private var energyJob: Job? = null
    private var autoShakeJob: Job? = null
    private var holdChargeJob: Job? = null
    private var coinChargeJob: Job? = null
    private var diceChargeJob: Job? = null
    private var animationToken = 0L

    init {
        viewModelScope.launch {
            var lastTopics: List<DecisionTopic>? = null
            repository.state.collect { store ->
                _uiState.update { state ->
                    val clearedDrawn = if (state.noReplacement && !store.noReplacement) {
                        emptySet()
                    } else {
                        state.drawnOptionIds
                    }
                    state.copy(
                        mode = store.mode,
                        hapticsEnabled = store.hapticsEnabled,
                        noReplacement = store.noReplacement,
                        drawnOptionIds = clearedDrawn,
                        coinState = state.coinState.copy(
                            style = store.coinStyle,
                            presetId = store.coinPresetId.ifBlank { null },
                            customHeadsText = store.coinHeadsText,
                            customTailsText = store.coinTailsText
                        ),
                        diceState = state.diceState.copy(
                            type = store.diceType,
                            count = DicePhysicsEngine.clampCount(store.diceCount),
                            theme = store.diceTheme,
                            customFaces = store.diceCustomFaces
                        )
                    )
                }
                val topics = repository.effectiveTopics(store)
                if (topics != lastTopics) {
                    lastTopics = topics
                    applyTopics(store.selectedTopicId, topics)
                }
            }
        }
    }

    fun onEvent(event: DecisionMakerUiEvent) {
        when (event) {
            is DecisionMakerUiEvent.OnSelectMode -> selectMode(event.mode)
            is DecisionMakerUiEvent.OnStartSpin -> startSpin()
            is DecisionMakerUiEvent.OnSpinFinished -> settle(DecisionPhase.RESULT)
            is DecisionMakerUiEvent.OnShakeProgress -> accumulateEnergy(event.delta)
            is DecisionMakerUiEvent.OnShakeImpulse -> accumulateEnergy(SHAKE_IMPULSE_ENERGY)
            is DecisionMakerUiEvent.OnStartHoldCharge -> startHoldCharge()
            is DecisionMakerUiEvent.OnReleaseCharge -> releaseCharge()
            is DecisionMakerUiEvent.OnCancelCharge -> cancelCharge()
            is DecisionMakerUiEvent.OnFlingDraw -> flingDraw()
            is DecisionMakerUiEvent.OnStartAutoDraw -> startAutoDraw()
            is DecisionMakerUiEvent.OnDrawFinished -> settle(DecisionPhase.RESULT)
            is DecisionMakerUiEvent.OnToggleNoReplacement -> toggleNoReplacement(event.enabled)
            is DecisionMakerUiEvent.OnResetDrawPool -> resetDrawPool()
            is DecisionMakerUiEvent.OnExhaustedAttempt -> notifyPoolExhausted()
            is DecisionMakerUiEvent.OnResetRound -> resetRound()
            is DecisionMakerUiEvent.OnSelectTopic -> selectTopic(event.topicId)
            is DecisionMakerUiEvent.OnShowTopicManager -> {
                _uiState.update { it.copy(showTopicManager = event.show) }
            }
            is DecisionMakerUiEvent.OnShowOptionEditor -> {
                _uiState.update { it.copy(showOptionEditor = event.show) }
            }
            is DecisionMakerUiEvent.OnShowHelpDialog -> {
                _uiState.update { it.copy(showHelpDialog = event.show) }
            }
            is DecisionMakerUiEvent.OnSaveTopic -> saveTopic(event.topic)
            is DecisionMakerUiEvent.OnDeleteTopic -> deleteTopic(event.topicId)
            is DecisionMakerUiEvent.OnRestoreBuiltInPresets -> restoreBuiltIns()
            is DecisionMakerUiEvent.OnCreateTopic -> createTopic()
            is DecisionMakerUiEvent.OnImportFrom -> importFrom(event.uri)
            is DecisionMakerUiEvent.OnExportTo -> exportTo(event.uri)
            is DecisionMakerUiEvent.OnHapticsEnabledChange -> setHapticsEnabled(event.enabled)
            is DecisionMakerUiEvent.OnCoinTapFlip -> launchCoinFlip(CoinPowerTier.MEDIUM)
            is DecisionMakerUiEvent.OnCoinShakeFlip -> launchCoinFlip(CoinPowerTier.MEDIUM)
            is DecisionMakerUiEvent.OnStartCoinCharge -> startCoinCharge()
            is DecisionMakerUiEvent.OnReleaseCoinCharge -> releaseCoinCharge()
            is DecisionMakerUiEvent.OnCancelCoinCharge -> cancelCoinCharge()
            is DecisionMakerUiEvent.OnCoinFlipFinished -> finishCoinFlip()
            is DecisionMakerUiEvent.OnSelectCoinStyle -> selectCoinStyle(event.style)
            is DecisionMakerUiEvent.OnApplyCoinFaces -> applyCoinFaces(
                presetId = event.presetId,
                headsText = event.headsText,
                tailsText = event.tailsText
            )
            is DecisionMakerUiEvent.OnResetCoinStats -> resetCoinStats()
            is DecisionMakerUiEvent.OnShowCoinConfigDialog -> {
                _uiState.update {
                    it.copy(coinState = it.coinState.copy(showConfigDialog = event.show))
                }
            }
            is DecisionMakerUiEvent.OnSelectDiceType -> selectDiceType(event.type)
            is DecisionMakerUiEvent.OnSelectDiceCount -> selectDiceCount(event.count)
            is DecisionMakerUiEvent.OnSelectDiceTheme -> selectDiceTheme(event.theme)
            is DecisionMakerUiEvent.OnDiceTapRoll -> launchDiceRoll(DICE_DEFAULT_POWER)
            is DecisionMakerUiEvent.OnDiceShakeRoll -> launchDiceShakeRoll(
                dirX = event.dirX,
                dirY = event.dirY,
                power = event.power
            )
            is DecisionMakerUiEvent.OnDiceFlingRoll -> launchDiceRoll(
                chargePower = event.power,
                throwVelocity = DicePoint(event.velocityX, event.velocityY)
            )
            is DecisionMakerUiEvent.OnDiceSubsetRoll -> launchDiceRoll(
                chargePower = event.power,
                throwVelocity = DicePoint(event.velocityX, event.velocityY),
                rollingIndices = event.rollingIndices
            )
            is DecisionMakerUiEvent.OnToggleDiceLock -> toggleDiceLock(event.index)
            is DecisionMakerUiEvent.OnUpdateDicePositions -> updateDicePositions(
                positions = event.positions,
                angles = event.angles
            )
            is DecisionMakerUiEvent.OnUpdateDiceStageMetrics -> updateDiceStageMetrics(
                wallMarginX = event.wallMarginX,
                wallMarginY = event.wallMarginY,
                minSeparation = event.minSeparation,
                aspectRatio = event.aspectRatio
            )
            is DecisionMakerUiEvent.OnStartDiceCharge -> startDiceCharge()
            is DecisionMakerUiEvent.OnReleaseDiceCharge -> releaseDiceCharge()
            is DecisionMakerUiEvent.OnCancelDiceCharge -> cancelDiceCharge()
            is DecisionMakerUiEvent.OnDiceRollFinished -> finishDiceRoll()
            is DecisionMakerUiEvent.OnApplyDiceCustomFaces -> applyDiceCustomFaces(event.faces)
            is DecisionMakerUiEvent.OnResetDiceHistory -> resetDiceHistory()
            is DecisionMakerUiEvent.OnShowDiceHistorySheet -> {
                _uiState.update {
                    it.copy(diceState = it.diceState.copy(showHistorySheet = event.show))
                }
            }
            is DecisionMakerUiEvent.OnShowDiceCustomFacesDialog -> {
                _uiState.update {
                    it.copy(diceState = it.diceState.copy(showCustomFacesDialog = event.show))
                }
            }
            is DecisionMakerUiEvent.OnDismissMessage -> {
                _uiState.update { it.copy(userMessageRes = null, userMessageArg = null) }
            }
        }
    }

    private fun applyTopics(selectedTopicId: String, topics: List<DecisionTopic>) {
        val previousTopicId = _uiState.value.currentTopic?.id
        val targetId = previousTopicId ?: selectedTopicId
        val current = topics.firstOrNull { it.id == targetId } ?: topics.firstOrNull()
        if (current != null && current.id != selectedTopicId) {
            viewModelScope.launch { repository.selectTopic(current.id) }
        }
        stopAllShakeJobs()
        _uiState.update { state ->
            val nextDrawn = if (current?.id != previousTopicId) {
                emptySet()
            } else {
                FortuneDrawPool.pruneDrawnIds(
                    options = current?.playableOptions.orEmpty(),
                    drawnOptionIds = state.drawnOptionIds
                )
            }
            state.copy(
                topics = topics,
                currentTopic = current,
                phase = DecisionPhase.IDLE,
                shakeEnergy = 0f,
                result = null,
                resultStickNumber = null,
                drawnOptionIds = nextDrawn,
                isAutoShaking = false,
                isHoldCharging = false
            )
        }
    }

    private fun selectMode(mode: DecisionMode) {
        resetRound()
        _uiState.update { it.copy(mode = mode) }
        viewModelScope.launch { repository.setMode(mode) }
    }

    private fun selectTopic(topicId: String) {
        viewModelScope.launch {
            val topic = repository.findTopic(topicId) ?: return@launch
            repository.selectTopic(topicId)
            stopAllShakeJobs()
            _uiState.update {
                it.copy(
                    currentTopic = topic,
                    showTopicManager = false,
                    phase = DecisionPhase.IDLE,
                    shakeEnergy = 0f,
                    result = null,
                    resultStickNumber = null,
                    drawnOptionIds = emptySet(),
                    isAutoShaking = false,
                    isHoldCharging = false
                )
            }
        }
    }

    private fun startSpin() {
        val state = _uiState.value
        if (state.isBusy) return
        if (!state.canPlay) {
            message(R.string.decision_need_two_options)
            return
        }
        launchDraw(DecisionPhase.SPINNING)
    }

    private fun accumulateEnergy(delta: Float) {
        val state = _uiState.value
        if (state.mode != DecisionMode.FORTUNE_STICK) return
        if (state.isBusy) return
        if (!state.canPlay) return
        if (state.isPoolExhausted) {
            notifyPoolExhausted()
            return
        }

        if (state.phase == DecisionPhase.RESULT) {
            stopEnergyTicker()
            _uiState.update {
                it.copy(
                    phase = DecisionPhase.IDLE,
                    shakeEnergy = 0f,
                    result = null,
                    resultStickNumber = null
                )
            }
        }

        val next = (_uiState.value.shakeEnergy + delta).coerceIn(0f, 1f)
        if (next >= 1f) {
            launchDraw(DecisionPhase.DRAWING)
            return
        }
        _uiState.update { it.copy(shakeEnergy = next, phase = DecisionPhase.SHAKING) }
        startEnergyTicker()
    }

    private fun startHoldCharge() {
        val state = _uiState.value
        if (state.mode != DecisionMode.FORTUNE_STICK || state.isBusy) return
        if (!state.canPlay) {
            message(R.string.decision_need_two_options)
            return
        }
        if (state.isPoolExhausted) {
            notifyPoolExhausted()
            return
        }

        stopAllShakeJobs()
        _uiState.update {
            it.copy(
                phase = DecisionPhase.SHAKING,
                shakeEnergy = HOLD_CHARGE_START_ENERGY,
                result = null,
                resultStickNumber = null,
                isAutoShaking = false,
                isHoldCharging = true
            )
        }

        holdChargeJob = viewModelScope.launch {
            var elapsedMs = 0L
            while (isActive) {
                delay(HOLD_CHARGE_TICK_MS)
                elapsedMs += HOLD_CHARGE_TICK_MS
                val progress = HOLD_CHARGE_START_ENERGY +
                    (1f - HOLD_CHARGE_START_ENERGY) * (elapsedMs.toFloat() / HOLD_CHARGE_FULL_MS)
                _uiState.update { current ->
                    if (!current.isHoldCharging || current.phase != DecisionPhase.SHAKING) {
                        return@update current
                    }
                    current.copy(shakeEnergy = progress.coerceIn(0f, 1f))
                }
                if (progress >= 1f) break
            }
        }
    }

    private fun releaseCharge() {
        val state = _uiState.value
        if (state.mode != DecisionMode.FORTUNE_STICK) return
        if (state.phase != DecisionPhase.SHAKING || state.isAutoShaking) return
        launchDraw(DecisionPhase.DRAWING)
    }

    private fun cancelCharge() {
        val state = _uiState.value
        if (state.mode != DecisionMode.FORTUNE_STICK) return
        holdChargeJob?.cancel()
        holdChargeJob = null
        stopEnergyTicker()
        _uiState.update {
            if (it.phase == DecisionPhase.SHAKING && !it.isAutoShaking) {
                it.copy(
                    phase = DecisionPhase.IDLE,
                    shakeEnergy = 0f,
                    isHoldCharging = false
                )
            } else {
                it.copy(isHoldCharging = false)
            }
        }
    }

    private fun flingDraw() {
        val state = _uiState.value
        if (state.mode != DecisionMode.FORTUNE_STICK || state.isBusy) return
        if (!state.canPlay) {
            message(R.string.decision_need_two_options)
            return
        }
        if (state.isPoolExhausted) {
            notifyPoolExhausted()
            return
        }
        launchDraw(DecisionPhase.DRAWING)
    }

    private fun startAutoDraw() {
        val state = _uiState.value
        if (state.mode != DecisionMode.FORTUNE_STICK || state.isBusy) return
        if (!state.canPlay) {
            message(R.string.decision_need_two_options)
            return
        }
        if (state.isPoolExhausted) {
            notifyPoolExhausted()
            return
        }

        stopAllShakeJobs()
        _uiState.update {
            it.copy(
                phase = DecisionPhase.SHAKING,
                shakeEnergy = AUTO_SHAKE_START_ENERGY,
                result = null,
                resultStickNumber = null,
                isAutoShaking = true
            )
        }

        autoShakeJob = viewModelScope.launch {
            val stepDelay = AUTO_SHAKE_DURATION_MS / AUTO_SHAKE_STEPS
            for (step in 1..AUTO_SHAKE_STEPS) {
                delay(stepDelay)
                val progress = AUTO_SHAKE_START_ENERGY +
                    (1f - AUTO_SHAKE_START_ENERGY) * (step.toFloat() / AUTO_SHAKE_STEPS)
                _uiState.update { it.copy(shakeEnergy = progress.coerceAtMost(1f)) }
            }
            _uiState.update { it.copy(isAutoShaking = false) }
            launchDraw(DecisionPhase.DRAWING)
        }
    }

    private fun launchDraw(phase: DecisionPhase) {
        val state = _uiState.value
        val topic = state.currentTopic ?: return
        val playable = topic.playableOptions
        val excludedIds = if (phase == DecisionPhase.DRAWING && state.noReplacement) {
            state.drawnOptionIds
        } else {
            emptySet()
        }
        val picked = WeightedPicker.pick(playable, excludedIds = excludedIds)
        if (picked == null) {
            if (phase == DecisionPhase.DRAWING && state.noReplacement && state.canPlay) {
                notifyPoolExhausted()
            } else {
                message(R.string.decision_need_two_options)
            }
            return
        }

        stopAllShakeJobs()
        animationToken++
        val isStickDraw = phase == DecisionPhase.DRAWING
        val stickNumber = if (isStickDraw) {
            FortuneDrawPool.stickNumber(playable, picked.id)
        } else {
            null
        }
        val slotIndex = if (isStickDraw) {
            FortuneDrawPool.nextSlotIndex(previousSlot = state.drawnSlotIndex)
        } else {
            state.drawnSlotIndex
        }
        val nextDrawnIds = if (isStickDraw) {
            FortuneDrawPool.recordDrawn(state.drawnOptionIds, picked.id, state.noReplacement)
        } else {
            state.drawnOptionIds
        }

        _uiState.update {
            it.copy(
                phase = phase,
                result = picked,
                resultStickNumber = stickNumber,
                drawnSlotIndex = slotIndex,
                drawnOptionIds = nextDrawnIds,
                isAutoShaking = false,
                isHoldCharging = false,
                shakeEnergy = if (isStickDraw) 1f else it.shakeEnergy,
                animationToken = animationToken
            )
        }
    }

    private fun settle(target: DecisionPhase) {
        var settledFromStick = false
        _uiState.update { state ->
            if ((state.phase == DecisionPhase.SPINNING || state.phase == DecisionPhase.DRAWING) && state.result != null) {
                settledFromStick = state.phase == DecisionPhase.DRAWING
                state.copy(phase = target, shakeEnergy = 0f, isAutoShaking = false, isHoldCharging = false)
            } else {
                state
            }
        }
        if (settledFromStick && _uiState.value.isPoolExhausted) {
            message(R.string.decision_pool_exhausted)
        }
    }

    private fun toggleNoReplacement(enabled: Boolean) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(noReplacement = enabled, drawnOptionIds = emptySet()) }
        viewModelScope.launch { repository.setNoReplacement(enabled) }
    }

    private fun resetDrawPool() {
        stopAllShakeJobs()
        _uiState.update {
            it.copy(
                phase = DecisionPhase.IDLE,
                shakeEnergy = 0f,
                result = null,
                resultStickNumber = null,
                drawnOptionIds = emptySet(),
                isAutoShaking = false,
                isHoldCharging = false
            )
        }
        message(R.string.decision_pool_reset)
    }

    private fun notifyPoolExhausted() {
        if (_uiState.value.userMessageRes == null) {
            message(R.string.decision_pool_exhausted)
        }
    }

    private fun resetRound() {
        stopAllShakeJobs()
        _uiState.update {
            it.copy(
                phase = DecisionPhase.IDLE,
                shakeEnergy = 0f,
                result = null,
                resultStickNumber = null,
                isAutoShaking = false,
                isHoldCharging = false,
                animationToken = 0L,
                coinState = it.coinState.copy(
                    isCharging = false,
                    chargeProgress = 0f,
                    chargeTier = CoinPowerTier.LIGHT,
                    lastResult = null
                ),
                diceState = it.diceState.copy(
                    isCharging = false,
                    chargeProgress = 0f,
                    currentPlan = null,
                    lockedIndices = emptySet(),
                    dicePositions = emptyList(),
                    diceAngles = emptyList()
                )
            )
        }
    }

    private fun saveTopic(topic: DecisionTopic) {
        viewModelScope.launch {
            val saved = repository.saveTopic(topic)
            stopAllShakeJobs()
            _uiState.update {
                it.copy(
                    currentTopic = saved,
                    showOptionEditor = false,
                    phase = DecisionPhase.IDLE,
                    shakeEnergy = 0f,
                    result = null,
                    resultStickNumber = null,
                    drawnOptionIds = FortuneDrawPool.pruneDrawnIds(
                        options = saved.playableOptions,
                        drawnOptionIds = it.drawnOptionIds
                    ),
                    isAutoShaking = false,
                    isHoldCharging = false
                )
            }
        }
    }

    private fun deleteTopic(topicId: String) {
        viewModelScope.launch {
            val target = repository.findTopic(topicId) ?: return@launch
            repository.deleteTopic(topicId)
            message(R.string.decision_topic_deleted, target.title)
        }
    }

    private fun restoreBuiltIns() {
        viewModelScope.launch {
            repository.restoreBuiltIns()
            message(R.string.decision_builtin_restored_all)
        }
    }

    private fun createTopic() {
        viewModelScope.launch {
            val topic = DecisionTopic(
                id = DecisionIds.newTopicId(),
                title = getApplication<Application>().getString(R.string.decision_new_topic_title)
            )
            repository.saveTopic(topic)
            _uiState.update {
                it.copy(
                    currentTopic = repository.findTopic(topic.id),
                    showTopicManager = false,
                    showOptionEditor = true
                )
            }
        }
    }

    private fun importFrom(uri: Uri) {
        viewModelScope.launch {
            val raw = archiveStore.read(uri)
            val result = raw?.let { repository.importJson(it) }
            val messageRes = when (result) {
                is TopicImportResult.Success -> R.string.decision_import_success
                is TopicImportResult.Empty -> R.string.decision_import_empty
                is TopicImportResult.Malformed -> R.string.decision_import_failed
                null -> R.string.decision_import_failed
            }
            _uiState.update {
                it.copy(showTopicManager = false, userMessageRes = messageRes, userMessageArg = null)
            }
        }
    }

    private fun exportTo(uri: Uri) {
        viewModelScope.launch {
            val success = archiveStore.write(uri, repository.exportJson())
            message(
                if (success) R.string.decision_export_success else R.string.decision_export_failed
            )
        }
    }

    private fun setHapticsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(hapticsEnabled = enabled) }
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    private fun startCoinCharge() {
        val state = _uiState.value
        if (state.mode != DecisionMode.COIN || state.isBusy) return
        coinChargeJob?.cancel()
        _uiState.update {
            it.copy(
                phase = DecisionPhase.IDLE,
                coinState = it.coinState.copy(
                    isCharging = true,
                    chargeProgress = 0f,
                    chargeTier = CoinPowerTier.LIGHT
                )
            )
        }
        coinChargeJob = viewModelScope.launch {
            var elapsedMs = 0L
            while (isActive) {
                delay(COIN_CHARGE_TICK_MS)
                elapsedMs += COIN_CHARGE_TICK_MS
                val progress = (elapsedMs.toFloat() / COIN_CHARGE_FULL_MS).coerceIn(0f, 1f)
                val tier = CoinPowerTier.fromCharge(progress)
                _uiState.update { current ->
                    if (!current.coinState.isCharging) return@update current
                    current.copy(
                        coinState = current.coinState.copy(
                            chargeProgress = progress,
                            chargeTier = tier
                        )
                    )
                }
                if (progress >= 1f) break
            }
        }
    }

    private fun releaseCoinCharge() {
        val state = _uiState.value
        if (state.mode != DecisionMode.COIN || !state.coinState.isCharging) return
        val tier = CoinPowerTier.fromCharge(state.coinState.chargeProgress)
        launchCoinFlip(tier)
    }

    private fun cancelCoinCharge() {
        coinChargeJob?.cancel()
        coinChargeJob = null
        _uiState.update {
            it.copy(
                coinState = it.coinState.copy(
                    isCharging = false,
                    chargeProgress = 0f,
                    chargeTier = CoinPowerTier.LIGHT
                )
            )
        }
    }

    private fun launchCoinFlip(tier: CoinPowerTier) {
        val state = _uiState.value
        if (state.mode != DecisionMode.COIN || state.isBusy) return
        coinChargeJob?.cancel()
        coinChargeJob = null
        val targetSide = CoinFlipPhysics.pickSide()
        animationToken++
        _uiState.update {
            it.copy(
                phase = DecisionPhase.FLIPPING,
                animationToken = animationToken,
                coinState = it.coinState.copy(
                    isCharging = false,
                    chargeProgress = 0f,
                    chargeTier = CoinPowerTier.LIGHT,
                    activeTier = tier,
                    lastResult = targetSide,
                    flipToken = animationToken
                )
            )
        }
    }

    private fun finishCoinFlip() {
        _uiState.update { state ->
            val result = state.coinState.lastResult
            if (state.phase == DecisionPhase.FLIPPING && result != null) {
                state.copy(
                    phase = DecisionPhase.RESULT,
                    coinState = state.coinState.copy(
                        currentFace = result,
                        stats = state.coinState.stats.record(result)
                    )
                )
            } else {
                state
            }
        }
    }

    private fun selectCoinStyle(style: CoinStyle) {
        _uiState.update { it.copy(coinState = it.coinState.copy(style = style)) }
        viewModelScope.launch { repository.setCoinStyle(style) }
    }

    private fun applyCoinFaces(presetId: String?, headsText: String, tailsText: String) {
        val sanitizedHeads = CoinTextSanitizer.sanitize(headsText)
        val sanitizedTails = CoinTextSanitizer.sanitize(tailsText)
        _uiState.update {
            it.copy(
                coinState = it.coinState.copy(
                    presetId = presetId,
                    customHeadsText = if (presetId != null) "" else sanitizedHeads,
                    customTailsText = if (presetId != null) "" else sanitizedTails,
                    showConfigDialog = false
                )
            )
        }
        viewModelScope.launch {
            repository.setCoinFaces(presetId, sanitizedHeads, sanitizedTails)
        }
    }

    private fun resetCoinStats() {
        _uiState.update {
            it.copy(coinState = it.coinState.copy(stats = it.coinState.stats.reset()))
        }
        message(R.string.decision_coin_stats_reset)
    }

    private fun selectDiceType(type: DiceType) {
        val state = _uiState.value
        if (state.isBusy || state.diceState.isCharging) return
        val changed = state.diceState.type != type
        _uiState.update {
            it.copy(
                phase = if (it.mode == DecisionMode.DICE && changed) DecisionPhase.IDLE else it.phase,
                diceState = it.diceState.copy(
                    type = type,
                    currentPlan = if (changed) null else it.diceState.currentPlan,
                    lockedIndices = if (changed) emptySet() else it.diceState.lockedIndices,
                    dicePositions = if (changed) emptyList() else it.diceState.dicePositions,
                    diceAngles = if (changed) emptyList() else it.diceState.diceAngles
                )
            )
        }
        viewModelScope.launch { repository.setDiceType(type) }
    }

    private fun selectDiceCount(count: Int) {
        val state = _uiState.value
        if (state.isBusy || state.diceState.isCharging) return
        val clamped = DicePhysicsEngine.clampCount(count)
        val changed = state.diceState.count != clamped
        _uiState.update {
            it.copy(
                phase = if (it.mode == DecisionMode.DICE && changed) DecisionPhase.IDLE else it.phase,
                diceState = it.diceState.copy(
                    count = clamped,
                    currentPlan = if (changed) null else it.diceState.currentPlan,
                    lockedIndices = if (changed) emptySet() else it.diceState.lockedIndices,
                    dicePositions = if (changed) emptyList() else it.diceState.dicePositions,
                    diceAngles = if (changed) emptyList() else it.diceState.diceAngles
                )
            )
        }
        viewModelScope.launch { repository.setDiceCount(clamped) }
    }

    private fun selectDiceTheme(theme: DiceTheme) {
        _uiState.update { it.copy(diceState = it.diceState.copy(theme = theme)) }
        viewModelScope.launch { repository.setDiceTheme(theme) }
    }

    private fun startDiceCharge() {
        val state = _uiState.value
        if (state.mode != DecisionMode.DICE || state.isBusy) return
        diceChargeJob?.cancel()
        _uiState.update {
            it.copy(
                diceState = it.diceState.copy(
                    isCharging = true,
                    chargeProgress = DICE_CHARGE_START_PROGRESS
                )
            )
        }
        diceChargeJob = viewModelScope.launch {
            var elapsedMs = 0L
            while (isActive) {
                delay(DICE_CHARGE_TICK_MS)
                elapsedMs += DICE_CHARGE_TICK_MS
                val progress = DICE_CHARGE_START_PROGRESS +
                    (1f - DICE_CHARGE_START_PROGRESS) * (elapsedMs.toFloat() / DICE_CHARGE_FULL_MS)
                val clamped = progress.coerceIn(0f, 1f)
                _uiState.update { current ->
                    if (!current.diceState.isCharging) return@update current
                    current.copy(
                        diceState = current.diceState.copy(chargeProgress = clamped)
                    )
                }
                if (clamped >= 1f) break
            }
        }
    }

    private fun releaseDiceCharge() {
        val state = _uiState.value
        if (state.mode != DecisionMode.DICE || !state.diceState.isCharging) return
        val power = state.diceState.chargeProgress.coerceIn(0.25f, 1f)
        launchDiceRoll(power)
    }

    private fun cancelDiceCharge() {
        diceChargeJob?.cancel()
        diceChargeJob = null
        _uiState.update {
            it.copy(
                diceState = it.diceState.copy(
                    isCharging = false,
                    chargeProgress = 0f
                )
            )
        }
    }

    private fun toggleDiceLock(index: Int) {
        val state = _uiState.value
        if (state.mode != DecisionMode.DICE || state.isBusy || state.diceState.isCharging) return
        if (state.diceState.currentPlan == null) return
        if (index !in 0 until state.diceState.count) return
        _uiState.update { current ->
            val currentLocks = current.diceState.lockedIndices
            val nextLocks = if (index in currentLocks) {
                currentLocks - index
            } else {
                currentLocks + index
            }
            current.copy(
                diceState = current.diceState.copy(lockedIndices = nextLocks)
            )
        }
    }

    private fun updateDicePositions(positions: List<DicePoint>, angles: List<Float>) {
        val state = _uiState.value
        if (state.isBusy) return
        if (positions.size != state.diceState.count || angles.size != state.diceState.count) return
        _uiState.update { current ->
            val existingPlan = current.diceState.currentPlan
            val updatedPlan = if (existingPlan != null && existingPlan.dice.size == positions.size) {
                existingPlan.copy(
                    dice = existingPlan.dice.mapIndexed { idx, motion ->
                        motion.copy(
                            targetSlot = positions[idx],
                            restingAngleDeg = angles[idx]
                        )
                    }
                )
            } else {
                existingPlan
            }
            current.copy(
                diceState = current.diceState.copy(
                    currentPlan = updatedPlan,
                    dicePositions = positions,
                    diceAngles = angles
                )
            )
        }
    }

    private fun updateDiceStageMetrics(
        wallMarginX: Float,
        wallMarginY: Float,
        minSeparation: Float,
        aspectRatio: Float
    ) {
        _uiState.update { current ->
            val ds = current.diceState
            if (
                ds.stageWallMarginX == wallMarginX &&
                ds.stageWallMarginY == wallMarginY &&
                ds.stageMinSeparation == minSeparation &&
                ds.stageAspectRatio == aspectRatio
            ) {
                return@update current
            }
            current.copy(
                diceState = ds.copy(
                    stageWallMarginX = wallMarginX,
                    stageWallMarginY = wallMarginY,
                    stageMinSeparation = minSeparation,
                    stageAspectRatio = aspectRatio
                )
            )
        }
    }

    private fun launchDiceShakeRoll(dirX: Float, dirY: Float, power: Float) {
        val mag = hypot(dirX, dirY)
        val clampedPower = power.coerceIn(0.45f, 1f)
        val throwVel = if (mag > 0.05f) {
            val speed = 1.85f + clampedPower * 1.45f
            DicePoint((dirX / mag) * speed, (dirY / mag) * speed)
        } else {
            null
        }
        launchDiceRoll(chargePower = clampedPower, throwVelocity = throwVel)
    }

    private fun launchDiceRoll(
        chargePower: Float,
        throwVelocity: DicePoint? = null,
        rollingIndices: Set<Int>? = null
    ) {
        val state = _uiState.value
        if (state.mode != DecisionMode.DICE || state.isBusy) return
        diceChargeJob?.cancel()
        diceChargeJob = null
        val diceState = state.diceState
        val resolvedFaces = if (diceState.type.isCustom) {
            DiceFaceSanitizer.normalizeFaces(diceState.customFaces, defaultDiceCustomFaces())
        } else {
            emptyList()
        }
        val existingPlan = diceState.currentPlan?.takeIf {
            it.type == diceState.type && it.dice.size == diceState.count
        }
        val effectiveLocked = if (rollingIndices != null) {
            if (existingPlan != null) {
                diceState.lockedIndices.filter { it in 0 until diceState.count }.toSet()
            } else {
                emptySet()
            }
        } else {
            DicePhysicsEngine.resolveEffectiveLockedIndices(
                count = diceState.count,
                lockedIndices = diceState.lockedIndices,
                hasExistingRoll = existingPlan != null
            )
        }
        val plan = DicePhysicsEngine.planRoll(
            type = diceState.type,
            count = diceState.count,
            chargePower = chargePower,
            customFaces = resolvedFaces,
            existingDice = existingPlan?.dice,
            lockedIndices = effectiveLocked,
            rollingIndices = rollingIndices,
            initialPositions = diceState.dicePositions.takeIf { it.size == diceState.count },
            initialAngles = diceState.diceAngles.takeIf { it.size == diceState.count },
            throwVelocity = throwVelocity,
            wallMarginX = diceState.stageWallMarginX,
            wallMarginY = diceState.stageWallMarginY,
            minSeparation = diceState.stageMinSeparation,
            aspectRatio = diceState.stageAspectRatio
        )
        animationToken++
        _uiState.update {
            it.copy(
                phase = DecisionPhase.ROLLING,
                animationToken = animationToken,
                diceState = it.diceState.copy(
                    isCharging = false,
                    chargeProgress = 0f,
                    currentPlan = plan,
                    lockedIndices = effectiveLocked,
                    dicePositions = plan.dice.map { die -> die.targetSlot },
                    diceAngles = plan.dice.map { die -> die.restingAngleDeg },
                    rollToken = animationToken
                )
            )
        }
    }

    private fun finishDiceRoll() {
        _uiState.update { state ->
            val plan = state.diceState.currentPlan
            if (state.phase == DecisionPhase.ROLLING && plan != null) {
                val entry = DiceRollRecord(
                    id = state.diceState.rollToken,
                    timestampMs = System.currentTimeMillis(),
                    type = plan.type,
                    values = plan.dice.map { it.value },
                    customLabels = plan.dice.mapNotNull { it.customLabel },
                    total = plan.total,
                    combo = plan.combo
                )
                state.copy(
                    phase = DecisionPhase.RESULT,
                    diceState = state.diceState.copy(
                        stats = state.diceState.stats.record(entry)
                    )
                )
            } else {
                state
            }
        }
    }

    private fun applyDiceCustomFaces(faces: List<String>) {
        val normalized = DiceFaceSanitizer.normalizeFaces(faces, defaultDiceCustomFaces())
        _uiState.update { state ->
            val resetPlan = state.diceState.type.isCustom && state.phase == DecisionPhase.RESULT
            state.copy(
                phase = if (resetPlan) DecisionPhase.IDLE else state.phase,
                diceState = state.diceState.copy(
                    customFaces = normalized,
                    showCustomFacesDialog = false,
                    currentPlan = if (resetPlan) null else state.diceState.currentPlan,
                    lockedIndices = if (resetPlan) emptySet() else state.diceState.lockedIndices
                )
            )
        }
        viewModelScope.launch { repository.setDiceCustomFaces(normalized) }
        message(R.string.decision_dice_custom_saved)
    }

    private fun resetDiceHistory() {
        _uiState.update {
            it.copy(diceState = it.diceState.copy(stats = it.diceState.stats.clear()))
        }
        message(R.string.decision_dice_history_cleared)
    }

    private fun defaultDiceCustomFaces(): List<String> {
        val app = getApplication<Application>()
        return listOf(
            app.getString(R.string.decision_dice_custom_default_1),
            app.getString(R.string.decision_dice_custom_default_2),
            app.getString(R.string.decision_dice_custom_default_3),
            app.getString(R.string.decision_dice_custom_default_4),
            app.getString(R.string.decision_dice_custom_default_5),
            app.getString(R.string.decision_dice_custom_default_6)
        )
    }

    private fun message(@StringRes res: Int, arg: String? = null) {
        _uiState.update { it.copy(userMessageRes = res, userMessageArg = arg) }
    }

    private fun startEnergyTicker() {
        if (energyJob?.isActive == true) return
        energyJob = viewModelScope.launch {
            while (isActive) {
                delay(ENERGY_TICK_MS)
                val state = _uiState.value
                if (state.phase != DecisionPhase.SHAKING) break
                val decayed = (state.shakeEnergy - ENERGY_DECAY_STEP).coerceAtLeast(0f)
                _uiState.update {
                    it.copy(
                        shakeEnergy = decayed,
                        phase = if (decayed <= 0f) DecisionPhase.IDLE else DecisionPhase.SHAKING,
                        isHoldCharging = if (decayed <= 0f) false else it.isHoldCharging
                    )
                }
                if (decayed <= 0f) break
            }
        }
    }

    private fun stopEnergyTicker() {
        energyJob?.cancel()
        energyJob = null
    }

    private fun stopAllShakeJobs() {
        stopEnergyTicker()
        autoShakeJob?.cancel()
        autoShakeJob = null
        holdChargeJob?.cancel()
        holdChargeJob = null
        coinChargeJob?.cancel()
        coinChargeJob = null
        diceChargeJob?.cancel()
        diceChargeJob = null
    }

    override fun onCleared() {
        stopAllShakeJobs()
        super.onCleared()
    }

    private companion object {
        const val SHAKE_IMPULSE_ENERGY = 0.13f
        const val HOLD_CHARGE_START_ENERGY = 0.06f
        const val HOLD_CHARGE_TICK_MS = 24L
        const val HOLD_CHARGE_FULL_MS = 900L
        const val AUTO_SHAKE_DURATION_MS = 850L
        const val AUTO_SHAKE_STEPS = 17
        const val AUTO_SHAKE_START_ENERGY = 0.08f
        const val ENERGY_DECAY_STEP = 0.008f
        const val ENERGY_TICK_MS = 120L
        const val COIN_CHARGE_TICK_MS = 24L
        const val COIN_CHARGE_FULL_MS = 1150L
        const val DICE_CHARGE_TICK_MS = 24L
        const val DICE_CHARGE_FULL_MS = 1320L
        const val DICE_CHARGE_START_PROGRESS = 0.06f
        const val DICE_DEFAULT_POWER = 0.50f
        const val DICE_SHAKE_POWER = 0.78f
    }
}
