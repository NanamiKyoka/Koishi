package com.nanami.koishi.feature.tools.pdf_tool

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.pdf_tool.engine.PageRangeParseResult
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfExportScope
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfOpenError
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfOpenException
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfToolEngine
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfToolMath
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PdfToolViewModel(
    private val engine: PdfToolEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(PdfToolUiState())
    val uiState: StateFlow<PdfToolUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<PdfToolEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<PdfToolEffect> = _effects.asSharedFlow()

    private var inspectJob: Job? = null
    private var generateJob: Job? = null
    private var exportJob: Job? = null

    fun onEvent(event: PdfToolUiEvent) {
        when (event) {
            is PdfToolUiEvent.OnModeChange -> {
                _uiState.update { it.copy(mode = event.mode) }
            }

            is PdfToolUiEvent.OnAddImages -> addImages(event.uris)

            is PdfToolUiEvent.OnMoveImageUp -> moveImage(event.index, event.index - 1)

            is PdfToolUiEvent.OnMoveImageDown -> moveImage(event.index, event.index + 1)

            is PdfToolUiEvent.OnRemoveImage -> removeImage(event.index)

            PdfToolUiEvent.OnClearImages -> {
                _uiState.update {
                    it.copy(
                        pickedImages = emptyList(),
                        generatedPdf = null
                    )
                }
            }

            is PdfToolUiEvent.OnPageSizeChange -> {
                _uiState.update { it.copy(pageSize = event.pageSize, generatedPdf = null) }
            }

            is PdfToolUiEvent.OnPageMarginChange -> {
                _uiState.update { it.copy(pageMargin = event.pageMargin, generatedPdf = null) }
            }

            is PdfToolUiEvent.OnQualityChange -> {
                val clamped = event.qualityPercent.coerceIn(
                    PdfToolUiState.MIN_QUALITY_PERCENT,
                    PdfToolUiState.MAX_QUALITY_PERCENT
                )
                _uiState.update { it.copy(qualityPercent = clamped, generatedPdf = null) }
            }

            is PdfToolUiEvent.OnOutputFileNameChange -> {
                _uiState.update { it.copy(outputFileName = event.name, generatedPdf = null) }
            }

            PdfToolUiEvent.OnGeneratePdf -> generatePdf()

            is PdfToolUiEvent.OnPickPdf -> inspectPdf(event.uri)

            PdfToolUiEvent.OnClearPdf -> {
                inspectJob?.cancel()
                _uiState.update {
                    it.copy(
                        loadedPdf = null,
                        isInspectingPdf = false,
                        pdfOpenError = null,
                        customPageRangeInput = "",
                        parsedPageCount = 0,
                        pageRangeError = null,
                        exportedImages = null
                    )
                }
            }

            is PdfToolUiEvent.OnExportScopeChange -> updateExportScope(event.scope)

            is PdfToolUiEvent.OnCustomPageRangeChange -> updateCustomPageRange(event.input)

            is PdfToolUiEvent.OnImageFormatChange -> {
                _uiState.update { it.copy(imageFormat = event.format, exportedImages = null) }
            }

            is PdfToolUiEvent.OnRenderScaleChange -> {
                _uiState.update { it.copy(renderScale = event.scale, exportedImages = null) }
            }

            PdfToolUiEvent.OnExportPdfImages -> exportPdfImages()
        }
    }

    private fun addImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val resolved = engine.resolvePickedImages(uris)
            _uiState.update { state ->
                state.copy(
                    pickedImages = state.pickedImages + resolved,
                    generatedPdf = null
                )
            }
        }
    }

    private fun moveImage(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val list = state.pickedImages
            if (fromIndex !in list.indices || toIndex !in list.indices) return@update state
            val mutable = list.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            state.copy(pickedImages = mutable, generatedPdf = null)
        }
    }

    private fun removeImage(index: Int) {
        _uiState.update { state ->
            if (index !in state.pickedImages.indices) return@update state
            val mutable = state.pickedImages.toMutableList().apply { removeAt(index) }
            state.copy(pickedImages = mutable, generatedPdf = null)
        }
    }

    private fun generatePdf() {
        val state = _uiState.value
        if (state.isGeneratingPdf || state.pickedImages.isEmpty()) return

        generateJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingPdf = true,
                    generateCurrent = 0,
                    generateTotal = state.pickedImages.size,
                    generatedPdf = null
                )
            }

            val result = engine.generatePdfFromImages(
                images = state.pickedImages,
                pageSize = state.pageSize,
                margin = state.pageMargin,
                qualityPercent = state.qualityPercent,
                outputFileName = state.outputFileName
            ) { current, total ->
                _uiState.update {
                    it.copy(generateCurrent = current, generateTotal = total)
                }
            }

            result.fold(
                onSuccess = { generated ->
                    _uiState.update {
                        it.copy(
                            isGeneratingPdf = false,
                            generatedPdf = generated
                        )
                    }
                    _effects.tryEmit(
                        PdfToolEffect.ShowToast(
                            messageRes = R.string.pdf_tool_generate_success,
                            arg = generated.relativePath,
                            isError = false
                        )
                    )
                },
                onFailure = {
                    _uiState.update { it.copy(isGeneratingPdf = false) }
                    _effects.tryEmit(
                        PdfToolEffect.ShowToast(
                            messageRes = R.string.pdf_tool_generate_failed,
                            isError = true
                        )
                    )
                }
            )
        }
    }

    private fun inspectPdf(uri: Uri) {
        inspectJob?.cancel()
        inspectJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isInspectingPdf = true,
                    pdfOpenError = null,
                    loadedPdf = null,
                    exportedImages = null
                )
            }
            val result = engine.inspectPdf(uri)
            result.fold(
                onSuccess = { loaded ->
                    val defaultRange = if (loaded.pageCount > 1) "1-${loaded.pageCount}" else "1"
                    _uiState.update { state ->
                        val activeRange = state.customPageRangeInput.ifBlank { defaultRange }
                        val parsed = PdfToolMath.parsePageRanges(activeRange, loaded.pageCount)
                        state.copy(
                            isInspectingPdf = false,
                            loadedPdf = loaded,
                            pdfOpenError = null,
                            customPageRangeInput = activeRange,
                            parsedPageCount = when {
                                state.exportScope == PdfExportScope.ALL -> loaded.pageCount
                                parsed is PageRangeParseResult.Valid -> parsed.pages.size
                                else -> 0
                            },
                            pageRangeError = if (state.exportScope == PdfExportScope.CUSTOM &&
                                parsed is PageRangeParseResult.Invalid
                            ) {
                                parsed.error
                            } else {
                                null
                            }
                        )
                    }
                },
                onFailure = { throwable ->
                    val openError = (throwable as? PdfOpenException)?.error ?: PdfOpenError.CORRUPTED
                    _uiState.update {
                        it.copy(
                            isInspectingPdf = false,
                            loadedPdf = null,
                            pdfOpenError = openError
                        )
                    }
                }
            )
        }
    }

    private fun updateExportScope(scope: PdfExportScope) {
        _uiState.update { state ->
            val total = state.loadedPdf?.pageCount ?: 0
            if (scope == PdfExportScope.ALL) {
                state.copy(
                    exportScope = scope,
                    parsedPageCount = total,
                    pageRangeError = null,
                    exportedImages = null
                )
            } else {
                val parsed = if (total > 0) {
                    PdfToolMath.parsePageRanges(state.customPageRangeInput, total)
                } else {
                    null
                }
                state.copy(
                    exportScope = scope,
                    parsedPageCount = (parsed as? PageRangeParseResult.Valid)?.pages?.size ?: 0,
                    pageRangeError = (parsed as? PageRangeParseResult.Invalid)?.error,
                    exportedImages = null
                )
            }
        }
    }

    private fun updateCustomPageRange(input: String) {
        _uiState.update { state ->
            val total = state.loadedPdf?.pageCount ?: 0
            val parsed = if (total > 0) {
                PdfToolMath.parsePageRanges(input, total)
            } else {
                null
            }
            state.copy(
                customPageRangeInput = input,
                parsedPageCount = (parsed as? PageRangeParseResult.Valid)?.pages?.size ?: 0,
                pageRangeError = if (state.exportScope == PdfExportScope.CUSTOM) {
                    (parsed as? PageRangeParseResult.Invalid)?.error
                } else {
                    null
                },
                exportedImages = null
            )
        }
    }

    private fun exportPdfImages() {
        val state = _uiState.value
        val loaded = state.loadedPdf ?: return
        if (state.isExportingImages) return

        val pages = when (state.exportScope) {
            PdfExportScope.ALL -> (1..loaded.pageCount).toList()
            PdfExportScope.CUSTOM -> {
                when (val parsed = PdfToolMath.parsePageRanges(state.customPageRangeInput, loaded.pageCount)) {
                    is PageRangeParseResult.Valid -> parsed.pages
                    is PageRangeParseResult.Invalid -> {
                        _uiState.update { it.copy(pageRangeError = parsed.error) }
                        return
                    }
                }
            }
        }

        exportJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExportingImages = true,
                    exportImageCurrent = 0,
                    exportImageTotal = pages.size,
                    exportedImages = null
                )
            }

            val result = engine.exportPdfToImages(
                uri = loaded.uri,
                baseName = loaded.fileName,
                pages = pages,
                format = state.imageFormat,
                scale = state.renderScale
            ) { current, total ->
                _uiState.update {
                    it.copy(exportImageCurrent = current, exportImageTotal = total)
                }
            }

            result.fold(
                onSuccess = { exported ->
                    _uiState.update {
                        it.copy(
                            isExportingImages = false,
                            exportedImages = exported
                        )
                    }
                    _effects.tryEmit(
                        PdfToolEffect.ShowToast(
                            messageRes = R.string.pdf_tool_export_images_success,
                            arg = exported.exportedCount.toString(),
                            isError = false
                        )
                    )
                },
                onFailure = {
                    _uiState.update { it.copy(isExportingImages = false) }
                    _effects.tryEmit(
                        PdfToolEffect.ShowToast(
                            messageRes = R.string.pdf_tool_export_images_failed,
                            isError = true
                        )
                    )
                }
            )
        }
    }
}
