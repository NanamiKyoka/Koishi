package com.nanami.koishi.feature.tools.exif_cleaner

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifCleanMode
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifCleanResultInfo
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifParsedData

enum class ExifCleanItemStatus {
    IDLE,
    PROCESSING,
    DONE,
    FAILED
}

@Immutable
data class ExifImageItem(
    val id: String,
    val uriString: String,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val parsedData: ExifParsedData,
    val status: ExifCleanItemStatus = ExifCleanItemStatus.IDLE,
    val cleanResult: ExifCleanResultInfo? = null
)

@Immutable
data class ExifBatchSummary(
    val successCount: Int,
    val failedCount: Int,
    val totalBeforeSensitiveCount: Int,
    val totalAfterSensitiveCount: Int,
    val folderPath: String,
    val lastOutputPathOrUri: String? = null
)

@Immutable
data class ExifCleanerUiState(
    val items: List<ExifImageItem> = emptyList(),
    val selectedItemId: String? = null,
    val cleanMode: ExifCleanMode = ExifCleanMode.STANDARD,
    val isInspecting: Boolean = false,
    val isProcessing: Boolean = false,
    val processedCount: Int = 0,
    val totalCount: Int = 0,
    val batchSummary: ExifBatchSummary? = null
) {
    val selectedItem: ExifImageItem?
        get() = items.firstOrNull { it.id == selectedItemId } ?: items.firstOrNull()

    val canClean: Boolean
        get() = items.isNotEmpty() && !isInspecting && !isProcessing

    val progress: Float
        get() = if (totalCount > 0) (processedCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f

    val highRiskCount: Int
        get() = items.count { it.parsedData.hasGps }

    val totalSensitiveFieldCount: Int
        get() = items.sumOf { it.parsedData.sensitiveFieldCount }
}

sealed interface ExifCleanerUiEvent {
    data class OnAddImages(val uris: List<Uri>) : ExifCleanerUiEvent
    data class OnSelectItem(val id: String) : ExifCleanerUiEvent
    data class OnRemoveItem(val id: String) : ExifCleanerUiEvent
    data object OnClearImages : ExifCleanerUiEvent
    data class OnCleanModeChange(val mode: ExifCleanMode) : ExifCleanerUiEvent
    data object OnStartClean : ExifCleanerUiEvent
}

sealed interface ExifCleanerEffect {
    data class ShowToast(
        @StringRes val messageRes: Int,
        val arg: String? = null,
        val isError: Boolean = false
    ) : ExifCleanerEffect
}
