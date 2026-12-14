package com.nanami.koishi.feature.tools.image_compress

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.nanami.koishi.feature.tools.image_compress.engine.CompressConfig
import com.nanami.koishi.feature.tools.image_compress.engine.CompressMode
import com.nanami.koishi.feature.tools.image_compress.engine.CompressOutputFormat
import com.nanami.koishi.feature.tools.image_compress.engine.DimensionLimitPreset
import com.nanami.koishi.feature.tools.image_compress.engine.ImageCompressMath
import com.nanami.koishi.feature.tools.image_compress.engine.TargetSizePreset

enum class CompressItemStatus {
    IDLE,
    PROCESSING,
    DONE,
    FAILED
}

@Immutable
data class CompressImageItem(
    val id: String,
    val uriString: String,
    val displayName: String,
    val width: Int,
    val height: Int,
    val originalBytes: Long,
    val estimatedWidth: Int = width,
    val estimatedHeight: Int = height,
    val estimatedBytes: Long = originalBytes,
    val compressedWidth: Int? = null,
    val compressedHeight: Int? = null,
    val compressedBytes: Long? = null,
    val outputFileName: String? = null,
    val status: CompressItemStatus = CompressItemStatus.IDLE,
    val reachedTarget: Boolean = true
) {
    val activeNewBytes: Long
        get() = compressedBytes ?: estimatedBytes

    val isActualResult: Boolean
        get() = status == CompressItemStatus.DONE && compressedBytes != null

    val savingsPercent: Int
        get() = ImageCompressMath.calculateSavingsPercent(originalBytes, activeNewBytes)
}

@Immutable
data class CompressBatchSummary(
    val successCount: Int,
    val failedCount: Int,
    val totalOriginalBytes: Long,
    val totalCompressedBytes: Long,
    val folderPath: String
) {
    val savedBytes: Long
        get() = totalOriginalBytes - totalCompressedBytes

    val savingsPercent: Int
        get() = ImageCompressMath.calculateSavingsPercent(totalOriginalBytes, totalCompressedBytes)
}

@Immutable
data class ImageCompressUiState(
    val items: List<CompressImageItem> = emptyList(),
    val outputFormat: CompressOutputFormat = CompressOutputFormat.JPEG,
    val compressMode: CompressMode = CompressMode.QUALITY,
    val qualityPercent: Int = DEFAULT_QUALITY_PERCENT,
    val targetSizePreset: TargetSizePreset = TargetSizePreset.KB_500,
    val customTargetKbInput: String = "",
    val dimensionPreset: DimensionLimitPreset = DimensionLimitPreset.ORIGINAL,
    val customMaxEdgeInput: String = "",
    val stripExif: Boolean = true,
    val isProcessing: Boolean = false,
    val processedCount: Int = 0,
    val totalCount: Int = 0,
    val batchSummary: CompressBatchSummary? = null
) {
    val effectiveTargetKb: Int?
        get() = when (targetSizePreset) {
            TargetSizePreset.CUSTOM -> ImageCompressMath.parsePositiveIntInput(
                raw = customTargetKbInput,
                min = ImageCompressMath.MIN_TARGET_SIZE_KB,
                max = ImageCompressMath.MAX_TARGET_SIZE_KB
            )
            else -> targetSizePreset.targetKb
        }

    val isTargetKbInvalid: Boolean
        get() = compressMode == CompressMode.TARGET_SIZE &&
            targetSizePreset == TargetSizePreset.CUSTOM &&
            effectiveTargetKb == null

    val effectiveMaxLongEdge: Int?
        get() = when (dimensionPreset) {
            DimensionLimitPreset.CUSTOM -> ImageCompressMath.parsePositiveIntInput(
                raw = customMaxEdgeInput,
                min = ImageCompressMath.MIN_DIMENSION_PX,
                max = ImageCompressMath.MAX_DIMENSION_PX
            )
            else -> dimensionPreset.maxLongEdgePx
        }

    val isMaxEdgeInvalid: Boolean
        get() = dimensionPreset == DimensionLimitPreset.CUSTOM && effectiveMaxLongEdge == null

    val canStartCompress: Boolean
        get() = items.isNotEmpty() && !isProcessing && !isTargetKbInvalid && !isMaxEdgeInvalid

    val progress: Float
        get() = if (totalCount > 0) (processedCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f

    val totalOriginalBytes: Long
        get() = items.sumOf { it.originalBytes }

    val totalActiveBytes: Long
        get() = items.sumOf { it.activeNewBytes }

    val totalSavingsPercent: Int
        get() = ImageCompressMath.calculateSavingsPercent(totalOriginalBytes, totalActiveBytes)

    val hasAllActualResults: Boolean
        get() = items.isNotEmpty() && items.all { it.isActualResult }

    fun toConfig(): CompressConfig = CompressConfig(
        outputFormat = outputFormat,
        compressMode = compressMode,
        qualityPercent = qualityPercent,
        targetSizeKb = if (compressMode == CompressMode.TARGET_SIZE) effectiveTargetKb else null,
        maxLongEdgePx = effectiveMaxLongEdge,
        stripExif = stripExif
    )

    companion object {
        const val DEFAULT_QUALITY_PERCENT = 80
    }
}

sealed interface ImageCompressUiEvent {
    data class OnAddImages(val uris: List<Uri>) : ImageCompressUiEvent
    data class OnRemoveImage(val id: String) : ImageCompressUiEvent
    data object OnClearImages : ImageCompressUiEvent
    data class OnFormatChange(val format: CompressOutputFormat) : ImageCompressUiEvent
    data class OnModeChange(val mode: CompressMode) : ImageCompressUiEvent
    data class OnQualityChange(val qualityPercent: Int) : ImageCompressUiEvent
    data class OnTargetSizePresetChange(val preset: TargetSizePreset) : ImageCompressUiEvent
    data class OnCustomTargetKbChange(val input: String) : ImageCompressUiEvent
    data class OnDimensionPresetChange(val preset: DimensionLimitPreset) : ImageCompressUiEvent
    data class OnCustomMaxEdgeChange(val input: String) : ImageCompressUiEvent
    data class OnStripExifChange(val stripExif: Boolean) : ImageCompressUiEvent
    data object OnResetParams : ImageCompressUiEvent
    data object OnStartCompress : ImageCompressUiEvent
}

sealed interface ImageCompressEffect {
    data class ShowToast(
        @StringRes val messageRes: Int,
        val arg: String? = null,
        val isError: Boolean = false
    ) : ImageCompressEffect
}
