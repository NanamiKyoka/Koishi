package com.nanami.koishi.feature.tools.app_manager

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.nanami.koishi.feature.tools.app_manager.engine.AppDetailInfo
import com.nanami.koishi.feature.tools.app_manager.engine.AppFilterType
import com.nanami.koishi.feature.tools.app_manager.engine.AppSortOrder
import com.nanami.koishi.feature.tools.app_manager.engine.InstalledAppInfo
import java.io.File

@Immutable
data class AppManagerUiState(
    val isLoading: Boolean = true,
    val allApps: List<InstalledAppInfo> = emptyList(),
    val filteredApps: List<InstalledAppInfo> = emptyList(),
    val query: String = "",
    val filterType: AppFilterType = AppFilterType.USER,
    val sortOrder: AppSortOrder = AppSortOrder.NAME,
    val selectedApp: InstalledAppInfo? = null,
    val selectedDetail: AppDetailInfo? = null,
    val isLoadingDetail: Boolean = false,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    @StringRes val exportingLabelRes: Int? = null
)

sealed interface AppManagerUiEvent {
    data object OnRefresh : AppManagerUiEvent
    data class OnQueryChange(val query: String) : AppManagerUiEvent
    data class OnFilterChange(val filterType: AppFilterType) : AppManagerUiEvent
    data class OnSortChange(val sortOrder: AppSortOrder) : AppManagerUiEvent
    data class OnSelectApp(val app: InstalledAppInfo) : AppManagerUiEvent
    data object OnDismissDetail : AppManagerUiEvent
    data class OnExportApk(val app: InstalledAppInfo) : AppManagerUiEvent
    data class OnShareApk(val app: InstalledAppInfo) : AppManagerUiEvent
}

sealed interface AppManagerEffect {
    data class ShowToast(
        @StringRes val messageRes: Int,
        val arg: String? = null,
        val isError: Boolean = false
    ) : AppManagerEffect

    data class ShareFile(
        val file: File,
        val mimeType: String,
        val fileName: String
    ) : AppManagerEffect
}
