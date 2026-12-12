package com.nanami.koishi.feature.tools.pdf_tool

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.nanami.koishi.feature.tools.pdf_tool.engine.GeneratedPdfResult
import com.nanami.koishi.feature.tools.pdf_tool.engine.LoadedPdfDocument
import com.nanami.koishi.feature.tools.pdf_tool.engine.PageRangeError
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfExportScope
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfImageExportResult
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfImageFormat
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfOpenError
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfPageMargin
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfPageSize
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfRenderScale
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfToolMath
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfToolMode
import com.nanami.koishi.feature.tools.pdf_tool.engine.PickedPdfImage
import java.io.File

@Immutable
data class PdfToolUiState(
    val mode: PdfToolMode = PdfToolMode.IMAGE_TO_PDF,
    val pickedImages: List<PickedPdfImage> = emptyList(),
    val pageSize: PdfPageSize = PdfPageSize.A4_PORTRAIT,
    val pageMargin: PdfPageMargin = PdfPageMargin.MEDIUM,
    val qualityPercent: Int = DEFAULT_QUALITY_PERCENT,
    val outputFileName: String = PdfToolMath.buildDefaultPdfName(),
    val isGeneratingPdf: Boolean = false,
    val generateCurrent: Int = 0,
    val generateTotal: Int = 0,
    val generatedPdf: GeneratedPdfResult? = null,
    val loadedPdf: LoadedPdfDocument? = null,
    val isInspectingPdf: Boolean = false,
    val pdfOpenError: PdfOpenError? = null,
    val exportScope: PdfExportScope = PdfExportScope.ALL,
    val customPageRangeInput: String = "",
    val parsedPageCount: Int = 0,
    val pageRangeError: PageRangeError? = null,
    val imageFormat: PdfImageFormat = PdfImageFormat.PNG,
    val renderScale: PdfRenderScale = PdfRenderScale.X2,
    val isExportingImages: Boolean = false,
    val exportImageCurrent: Int = 0,
    val exportImageTotal: Int = 0,
    val exportedImages: PdfImageExportResult? = null
) {
    val generateProgress: Float
        get() = if (generateTotal > 0) (generateCurrent.toFloat() / generateTotal).coerceIn(0f, 1f) else 0f

    val exportImageProgress: Float
        get() = if (exportImageTotal > 0) (exportImageCurrent.toFloat() / exportImageTotal).coerceIn(0f, 1f) else 0f

    companion object {
        const val DEFAULT_QUALITY_PERCENT = 85
        const val MIN_QUALITY_PERCENT = 60
        const val MAX_QUALITY_PERCENT = 100
    }
}

sealed interface PdfToolUiEvent {
    data class OnModeChange(val mode: PdfToolMode) : PdfToolUiEvent
    data class OnAddImages(val uris: List<Uri>) : PdfToolUiEvent
    data class OnMoveImageUp(val index: Int) : PdfToolUiEvent
    data class OnMoveImageDown(val index: Int) : PdfToolUiEvent
    data class OnRemoveImage(val index: Int) : PdfToolUiEvent
    data object OnClearImages : PdfToolUiEvent
    data class OnPageSizeChange(val pageSize: PdfPageSize) : PdfToolUiEvent
    data class OnPageMarginChange(val pageMargin: PdfPageMargin) : PdfToolUiEvent
    data class OnQualityChange(val qualityPercent: Int) : PdfToolUiEvent
    data class OnOutputFileNameChange(val name: String) : PdfToolUiEvent
    data object OnGeneratePdf : PdfToolUiEvent
    data class OnPickPdf(val uri: Uri) : PdfToolUiEvent
    data object OnClearPdf : PdfToolUiEvent
    data class OnExportScopeChange(val scope: PdfExportScope) : PdfToolUiEvent
    data class OnCustomPageRangeChange(val input: String) : PdfToolUiEvent
    data class OnImageFormatChange(val format: PdfImageFormat) : PdfToolUiEvent
    data class OnRenderScaleChange(val scale: PdfRenderScale) : PdfToolUiEvent
    data object OnExportPdfImages : PdfToolUiEvent
}

sealed interface PdfToolEffect {
    data class ShowToast(
        @StringRes val messageRes: Int,
        val arg: String? = null,
        val isError: Boolean = false
    ) : PdfToolEffect
}
