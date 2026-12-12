package com.nanami.koishi.feature.tools.metal_detector

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nanami.koishi.feature.tools.metal_detector.engine.MagneticFieldEngine
import com.nanami.koishi.feature.tools.metal_detector.engine.MagneticFieldProcessor
import com.nanami.koishi.feature.tools.metal_detector.engine.MagneticSensorSignal
import com.nanami.koishi.feature.tools.metal_detector.engine.MetalDetectorSensorError
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MetalDetectorViewModel(
    application: Application,
    private val engine: MagneticFieldEngine
) : AndroidViewModel(application) {

    private val processor = MagneticFieldProcessor()
    private val _uiState = MutableStateFlow(MetalDetectorUiState())
    val uiState: StateFlow<MetalDetectorUiState> = _uiState.asStateFlow()

    private val _vibrationEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val vibrationEvents: SharedFlow<Unit> = _vibrationEvents.asSharedFlow()

    private var isForeground = false
    private var collectJob: Job? = null
    private var timeoutJob: Job? = null
    private var receivedInCurrentSession = false
    private var lastVibrationMs = -1L

    fun onEvent(event: MetalDetectorUiEvent) {
        when (event) {
            MetalDetectorUiEvent.OnLifecycleResume -> {
                isForeground = true
                syncCollectionState()
            }

            MetalDetectorUiEvent.OnLifecyclePause -> {
                isForeground = false
                stopCollecting()
            }

            MetalDetectorUiEvent.OnTogglePause -> {
                val nextPaused = !_uiState.value.isPaused
                _uiState.update { it.copy(isPaused = nextPaused) }
                if (nextPaused) {
                    stopCollecting()
                } else {
                    syncCollectionState()
                }
            }

            MetalDetectorUiEvent.OnResetPeak -> {
                val updated = processor.resetPeak()
                _uiState.update { state ->
                    state.copy(
                        snapshot = updated,
                        level = MagneticFieldProcessor.classifyLevel(
                            updated.magnitude,
                            state.alertThresholdUt
                        )
                    )
                }
            }

            is MetalDetectorUiEvent.OnThresholdChange -> {
                val clamped = event.thresholdUt.coerceIn(
                    MetalDetectorUiState.MIN_THRESHOLD_UT,
                    MetalDetectorUiState.MAX_THRESHOLD_UT
                )
                _uiState.update { state ->
                    state.copy(
                        alertThresholdUt = clamped,
                        level = if (state.hasReading) {
                            MagneticFieldProcessor.classifyLevel(
                                state.snapshot.magnitude,
                                clamped
                            )
                        } else {
                            state.level
                        }
                    )
                }
            }

            is MetalDetectorUiEvent.OnVibrationToggle -> {
                _uiState.update { it.copy(vibrationEnabled = event.enabled) }
            }

            MetalDetectorUiEvent.OnRetry -> {
                _uiState.update { it.copy(sensorError = null) }
                stopCollecting()
                syncCollectionState()
            }
        }
    }

    private fun syncCollectionState() {
        val state = _uiState.value
        if (!isForeground || state.isPaused || state.sensorError != null) {
            stopCollecting()
            return
        }
        if (collectJob != null) return
        startCollecting()
    }

    private fun startCollecting() {
        if (!engine.hasMagnetometer(getApplication())) {
            _uiState.update {
                it.copy(
                    isCollecting = false,
                    sensorError = MetalDetectorSensorError.NO_MAGNETOMETER
                )
            }
            return
        }

        receivedInCurrentSession = false
        _uiState.update { it.copy(isCollecting = true, sensorError = null) }

        timeoutJob?.cancel()
        timeoutJob = viewModelScope.launch {
            delay(MetalDetectorUiState.SENSOR_TIMEOUT_MS)
            if (!receivedInCurrentSession && _uiState.value.isCollecting) {
                stopCollecting()
                _uiState.update {
                    it.copy(sensorError = MetalDetectorSensorError.TIMEOUT)
                }
            }
        }

        collectJob = viewModelScope.launch {
            engine.observe(getApplication()).collect { signal ->
                when (signal) {
                    is MagneticSensorSignal.Reading -> handleReading(signal)
                    is MagneticSensorSignal.Error -> {
                        stopCollecting()
                        _uiState.update { it.copy(sensorError = signal.error) }
                    }
                }
            }
        }
    }

    private fun handleReading(reading: MagneticSensorSignal.Reading) {
        if (!receivedInCurrentSession) {
            receivedInCurrentSession = true
            timeoutJob?.cancel()
            timeoutJob = null
        }

        val snapshot = processor.onReading(reading.x, reading.y, reading.z)
        val currentState = _uiState.value
        val level = MagneticFieldProcessor.classifyLevel(
            snapshot.magnitude,
            currentState.alertThresholdUt
        )

        _uiState.update {
            it.copy(
                hasReading = true,
                snapshot = snapshot,
                level = level,
                sensorError = null
            )
        }

        val nowMs = SystemClock.elapsedRealtime()
        if (MagneticFieldProcessor.shouldTriggerAlertVibration(
                level = level,
                vibrationEnabled = currentState.vibrationEnabled,
                nowMs = nowMs,
                lastTriggeredMs = lastVibrationMs
            )
        ) {
            lastVibrationMs = nowMs
            _vibrationEvents.tryEmit(Unit)
        }
    }

    private fun stopCollecting() {
        timeoutJob?.cancel()
        timeoutJob = null
        collectJob?.cancel()
        collectJob = null
        _uiState.update { it.copy(isCollecting = false) }
    }

    override fun onCleared() {
        stopCollecting()
        super.onCleared()
    }
}
