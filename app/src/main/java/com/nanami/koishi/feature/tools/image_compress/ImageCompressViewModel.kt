package com.nanami.koishi.feature.tools.image_compress

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.image_compress.engine.ImageCompressEngine
import com.nanami.koishi.feature.tools.image_compress.engine.ImageCompressMath
import com.nanami.koishi.feature.tools.image_compress.engine.PickedCompressImageMeta
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ImageCompressViewModel(
    private val engine: ImageCompressEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImageCompressUiState())
    val uiState: StateFlow<ImageCompressUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ImageCompressEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<ImageCompressEffect> = _effects.asSharedFlow()

    private var compressJob: Job? = null

    fun onEvent(event: ImageCompressUiEvent) {
        when (event) {
            is ImageCompressUiEvent.OnAddImages -> addImages(event.uris)

            is ImageCompressUiEvent.OnRemoveImage -> {
                _uiState.update { state ->
                    if (state.isProcessing) return@update state
                    state.copy(
                        items = state.items.filterNot { it.id == event.id },
                        batchSummary = null
                    )
                }
            }

            ImageCompressUiEvent.OnClearImages -> {
                if (_uiState.value.isProcessing) return
                _uiState.update { it.copy(items = emptyList(), batchSummary = null) }
            }

            is ImageCompressUiEvent.OnFormatChange -> updateParams {
                it.copy(outputFormat = event.format)
            }

            is ImageCompressUiEvent.OnModeChange -> updateParams {
                it.copy(compressMode = event.mode)
            }

            is ImageCompressUiEvent.OnQualityChange -> updateParams {
                val clamped = event.qualityPercent.coerceIn(
                    ImageCompressMath.MIN_QUALITY_PERCENT,
                    ImageCompressMath.MAX_QUALITY_PERCENT
                )
                it.copy(qualityPercent = clamped)
            }

            is ImageCompressUiEvent.OnTargetSizePresetChange -> updateParams {
                it.copy(targetSizePreset = event.preset)
            }

            is ImageCompressUiEvent.OnCustomTargetKbChange -> updateParams {
                val filtered = event.input.filter(Char::isDigit).take(6)
                it.copy(customTargetKbInput = filtered)
            }

            is ImageCompressUiEvent.OnDimensionPresetChange -> updateParams {
                it.copy(dimensionPreset = event.preset)
            }

            is ImageCompressUiEvent.OnCustomMaxEdgeChange -> updateParams {
                val filtered = event.input.filter(Char::isDigit).take(5)
                it.copy(customMaxEdgeInput = filtered)
            }

            is ImageCompressUiEvent.OnStripExifChange -> updateParams {
                it.copy(stripExif = event.stripExif)
            }

            ImageCompressUiEvent.OnResetParams -> updateParams { state ->
                ImageCompressUiState(items = state.items)
            }

            ImageCompressUiEvent.OnStartCompress -> startCompress()
        }
    }

    private fun addImages(uris: List<Uri>) {
        if (uris.isEmpty() || _uiState.value.isProcessing) return
        viewModelScope.launch {
            val resolved = engine.resolvePickedImages(uris)
            _uiState.update { state ->
                val newItems = resolved.map { meta -> meta.toItemWithEstimate(state) }
                state.copy(
                    items = state.items + newItems,
                    batchSummary = null
                )
            }
        }
    }

    private fun updateParams(transform: (ImageCompressUiState) -> ImageCompressUiState) {
        _uiState.update { current ->
            if (current.isProcessing) return@update current
            val updated = transform(current)
            updated.copy(
                items = updated.items.map { item -> recalculateEstimate(item, updated) },
                batchSummary = null
            )
        }
    }

    private fun startCompress() {
        val snapshot = _uiState.value
        if (!snapshot.canStartCompress) return

        val config = snapshot.toConfig()
        val targetItems = snapshot.items

        compressJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isProcessing = true,
                    processedCount = 0,
                    totalCount = targetItems.size,
                    batchSummary = null,
                    items = state.items.map { item ->
                        item.copy(
                            status = CompressItemStatus.IDLE,
                            compressedBytes = null,
                            compressedWidth = null,
                            compressedHeight = null,
                            outputFileName = null,
                            reachedTarget = true
                        )
                    }
                )
            }

            var successCount = 0
            var failedCount = 0
            var totalOrigBytes = 0L
            var totalOutBytes = 0L

            targetItems.forEachIndexed { index, item ->
                _uiState.update { state ->
                    state.copy(
                        items = state.items.map {
                            if (it.id == item.id) it.copy(status = CompressItemStatus.PROCESSING) else it
                        }
                    )
                }

                val meta = PickedCompressImageMeta(
                    id = item.id,
                    uri = Uri.parse(item.uriString),
                    displayName = item.displayName,
                    width = item.width,
                    height = item.height,
                    sizeBytes = item.originalBytes
                )
                val outcome = engine.compressAndSave(meta, index, config)

                if (outcome.success) {
                    successCount += 1
                    totalOrigBytes += item.originalBytes
                    totalOutBytes += outcome.outputBytes
                } else {
                    failedCount += 1
                }

                _uiState.update { state ->
                    state.copy(
                        processedCount = index + 1,
                        items = state.items.map { existing ->
                            if (existing.id != item.id) {
                                existing
                            } else if (outcome.success) {
                                existing.copy(
                                    status = CompressItemStatus.DONE,
                                    compressedWidth = outcome.outputWidth,
                                    compressedHeight = outcome.outputHeight,
                                    compressedBytes = outcome.outputBytes,
                                    outputFileName = outcome.outputFileName,
                                    reachedTarget = outcome.reachedTarget
                                )
                            } else {
                                existing.copy(status = CompressItemStatus.FAILED)
                            }
                        }
                    )
                }
            }

            val summary = CompressBatchSummary(
                successCount = successCount,
                failedCount = failedCount,
                totalOriginalBytes = totalOrigBytes,
                totalCompressedBytes = totalOutBytes,
                folderPath = ImageCompressEngine.PICTURES_RELATIVE_DIR
            )

            _uiState.update { state ->
                state.copy(
                    isProcessing = false,
                    batchSummary = summary
                )
            }

            when {
                successCount > 0 && failedCount == 0 -> {
                    _effects.tryEmit(
                        ImageCompressEffect.ShowToast(
                            messageRes = R.string.image_compress_saved_toast,
                            arg = successCount.toString(),
                            isError = false
                        )
                    )
                }

                successCount > 0 && failedCount > 0 -> {
                    _effects.tryEmit(
                        ImageCompressEffect.ShowToast(
                            messageRes = R.string.image_compress_partial_toast,
                            arg = "$successCount/${targetItems.size}",
                            isError = false
                        )
                    )
                }

                else -> {
                    _effects.tryEmit(
                        ImageCompressEffect.ShowToast(
                            messageRes = R.string.image_compress_failed_toast,
                            isError = true
                        )
                    )
                }
            }
        }
    }

    private fun PickedCompressImageMeta.toItemWithEstimate(
        state: ImageCompressUiState
    ): CompressImageItem {
        val base = CompressImageItem(
            id = id,
            uriString = uri.toString(),
            displayName = displayName,
            width = width,
            height = height,
            originalBytes = sizeBytes
        )
        return recalculateEstimate(base, state)
    }

    private fun recalculateEstimate(
        item: CompressImageItem,
        state: ImageCompressUiState
    ): CompressImageItem {
        val (estW, estH) = if (item.width > 0 && item.height > 0) {
            ImageCompressMath.calculateTargetDimensions(
                srcWidth = item.width,
                srcHeight = item.height,
                maxLongEdge = state.effectiveMaxLongEdge
            )
        } else {
            item.width to item.height
        }

        val estBytes = ImageCompressMath.estimateCompressedBytes(
            originalBytes = item.originalBytes,
            srcWidth = item.width.coerceAtLeast(1),
            srcHeight = item.height.coerceAtLeast(1),
            targetWidth = estW.coerceAtLeast(1),
            targetHeight = estH.coerceAtLeast(1),
            format = state.outputFormat,
            mode = state.compressMode,
            qualityPercent = state.qualityPercent,
            targetSizeKb = state.effectiveTargetKb
        )

        return item.copy(
            estimatedWidth = estW,
            estimatedHeight = estH,
            estimatedBytes = estBytes,
            compressedWidth = null,
            compressedHeight = null,
            compressedBytes = null,
            outputFileName = null,
            status = CompressItemStatus.IDLE,
            reachedTarget = true
        )
    }
}
