package com.nanami.koishi.feature.tools.exif_cleaner

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifCleanResultInfo
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifCleanerEngine
import com.nanami.koishi.feature.tools.exif_cleaner.engine.InspectedExifImage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ExifCleanerViewModel(
    private val engine: ExifCleanerEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExifCleanerUiState())
    val uiState: StateFlow<ExifCleanerUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ExifCleanerEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<ExifCleanerEffect> = _effects.asSharedFlow()

    private var cleanJob: Job? = null

    fun onEvent(event: ExifCleanerUiEvent) {
        when (event) {
            is ExifCleanerUiEvent.OnAddImages -> addImages(event.uris)

            is ExifCleanerUiEvent.OnSelectItem -> {
                _uiState.update { state ->
                    if (state.items.any { it.id == event.id }) {
                        state.copy(selectedItemId = event.id)
                    } else {
                        state
                    }
                }
            }

            is ExifCleanerUiEvent.OnRemoveItem -> {
                _uiState.update { state ->
                    if (state.isProcessing) return@update state
                    val remaining = state.items.filterNot { it.id == event.id }
                    val nextSelected = if (state.selectedItemId == event.id) {
                        remaining.firstOrNull()?.id
                    } else {
                        state.selectedItemId
                    }
                    state.copy(
                        items = remaining,
                        selectedItemId = nextSelected,
                        batchSummary = null
                    )
                }
            }

            ExifCleanerUiEvent.OnClearImages -> {
                if (_uiState.value.isProcessing) return
                _uiState.update {
                    it.copy(
                        items = emptyList(),
                        selectedItemId = null,
                        batchSummary = null
                    )
                }
            }

            is ExifCleanerUiEvent.OnCleanModeChange -> {
                _uiState.update { state ->
                    if (state.isProcessing) return@update state
                    state.copy(
                        cleanMode = event.mode,
                        batchSummary = null
                    )
                }
            }

            ExifCleanerUiEvent.OnStartClean -> startClean()
        }
    }

    private fun addImages(uris: List<Uri>) {
        if (uris.isEmpty() || _uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isInspecting = true) }
            try {
                val inspected = engine.inspectPickedImages(uris)
                _uiState.update { state ->
                    val newItems = inspected.map { it.toUiItem() }
                    val merged = state.items + newItems
                    val selectedId = state.selectedItemId
                        ?.takeIf { id -> merged.any { it.id == id } }
                        ?: newItems.firstOrNull()?.id
                        ?: merged.firstOrNull()?.id
                    state.copy(
                        items = merged,
                        selectedItemId = selectedId,
                        isInspecting = false,
                        batchSummary = null
                    )
                }
            } catch (_: Throwable) {
                _uiState.update { it.copy(isInspecting = false) }
                _effects.tryEmit(
                    ExifCleanerEffect.ShowToast(
                        messageRes = R.string.exif_cleaner_inspect_failed_toast,
                        isError = true
                    )
                )
            }
        }
    }

    private fun startClean() {
        val snapshot = _uiState.value
        if (!snapshot.canClean) return

        val mode = snapshot.cleanMode
        val targetItems = snapshot.items

        cleanJob?.cancel()
        cleanJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isProcessing = true,
                    processedCount = 0,
                    totalCount = targetItems.size,
                    batchSummary = null,
                    items = state.items.map {
                        it.copy(status = ExifCleanItemStatus.IDLE, cleanResult = null)
                    }
                )
            }

            var successCount = 0
            var failedCount = 0
            var totalBefore = 0
            var totalAfter = 0
            var lastPathOrUri: String? = null

            targetItems.forEachIndexed { index, item ->
                _uiState.update { state ->
                    state.copy(
                        items = state.items.map {
                            if (it.id == item.id) it.copy(status = ExifCleanItemStatus.PROCESSING) else it
                        }
                    )
                }

                val outcome = engine.cleanAndSave(
                    item = item.toEngineModel(),
                    index = index,
                    mode = mode
                )

                if (outcome.success) {
                    successCount += 1
                    totalBefore += outcome.beforeSensitiveCount
                    totalAfter += outcome.afterSensitiveCount
                    lastPathOrUri = outcome.outputPathOrUri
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
                                    status = ExifCleanItemStatus.DONE,
                                    cleanResult = ExifCleanResultInfo(
                                        beforeSensitiveCount = outcome.beforeSensitiveCount,
                                        afterSensitiveCount = outcome.afterSensitiveCount,
                                        outputFileName = outcome.outputFileName.orEmpty(),
                                        outputPathOrUri = outcome.outputPathOrUri.orEmpty(),
                                        outputBytes = outcome.outputBytes,
                                        usedStrategy = outcome.usedStrategy
                                    )
                                )
                            } else {
                                existing.copy(status = ExifCleanItemStatus.FAILED)
                            }
                        }
                    )
                }
            }

            val summary = ExifBatchSummary(
                successCount = successCount,
                failedCount = failedCount,
                totalBeforeSensitiveCount = totalBefore,
                totalAfterSensitiveCount = totalAfter,
                folderPath = ExifCleanerEngine.PICTURES_RELATIVE_DIR,
                lastOutputPathOrUri = lastPathOrUri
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
                        ExifCleanerEffect.ShowToast(
                            messageRes = R.string.exif_cleaner_saved_toast,
                            arg = successCount.toString(),
                            isError = false
                        )
                    )
                }

                successCount > 0 && failedCount > 0 -> {
                    _effects.tryEmit(
                        ExifCleanerEffect.ShowToast(
                            messageRes = R.string.exif_cleaner_partial_toast,
                            arg = "$successCount/${targetItems.size}",
                            isError = false
                        )
                    )
                }

                else -> {
                    _effects.tryEmit(
                        ExifCleanerEffect.ShowToast(
                            messageRes = R.string.exif_cleaner_failed_toast,
                            isError = true
                        )
                    )
                }
            }
        }
    }

    private fun InspectedExifImage.toUiItem(): ExifImageItem = ExifImageItem(
        id = id,
        uriString = uri.toString(),
        displayName = displayName,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        parsedData = parsedData
    )

    private fun ExifImageItem.toEngineModel(): InspectedExifImage = InspectedExifImage(
        id = id,
        uri = Uri.parse(uriString),
        displayName = displayName,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        parsedData = parsedData
    )
}
