package com.nanami.koishi.feature.tools.app_manager

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.app_manager.engine.AppFilterType
import com.nanami.koishi.feature.tools.app_manager.engine.AppPackageLogic
import com.nanami.koishi.feature.tools.app_manager.engine.AppPackageRepository
import com.nanami.koishi.feature.tools.app_manager.engine.AppSortOrder
import com.nanami.koishi.feature.tools.app_manager.engine.InstalledAppInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppManagerViewModel(
    private val repository: AppPackageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppManagerUiState())
    val uiState: StateFlow<AppManagerUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<AppManagerEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<AppManagerEffect> = _effects.asSharedFlow()

    private var loadJob: Job? = null
    private var detailJob: Job? = null
    private var exportJob: Job? = null

    init {
        refreshApps()
    }

    fun onEvent(event: AppManagerUiEvent) {
        when (event) {
            AppManagerUiEvent.OnRefresh -> refreshApps()

            is AppManagerUiEvent.OnQueryChange -> {
                _uiState.update { state ->
                    state.copy(
                        query = event.query,
                        filteredApps = AppPackageLogic.filterAndSort(
                            apps = state.allApps,
                            query = event.query,
                            filterType = state.filterType,
                            sortOrder = state.sortOrder
                        )
                    )
                }
            }

            is AppManagerUiEvent.OnFilterChange -> updateFilter(event.filterType)

            is AppManagerUiEvent.OnSortChange -> updateSort(event.sortOrder)

            is AppManagerUiEvent.OnSelectApp -> selectApp(event.app)

            AppManagerUiEvent.OnDismissDetail -> {
                detailJob?.cancel()
                detailJob = null
                _uiState.update {
                    it.copy(
                        selectedApp = null,
                        selectedDetail = null,
                        isLoadingDetail = false
                    )
                }
            }

            is AppManagerUiEvent.OnExportApk -> exportApk(event.app)

            is AppManagerUiEvent.OnShareApk -> shareApk(event.app)
        }
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? =
        repository.loadAppIcon(packageName)

    private fun refreshApps() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val apps = runCatching { repository.loadInstalledApps() }.getOrElse { emptyList() }
            _uiState.update { state ->
                val updatedSelected = state.selectedApp?.let { selected ->
                    apps.find { it.packageName == selected.packageName }
                }
                state.copy(
                    isLoading = false,
                    allApps = apps,
                    filteredApps = AppPackageLogic.filterAndSort(
                        apps = apps,
                        query = state.query,
                        filterType = state.filterType,
                        sortOrder = state.sortOrder
                    ),
                    selectedApp = updatedSelected
                )
            }
        }
    }

    private fun updateFilter(filterType: AppFilterType) {
        _uiState.update { state ->
            state.copy(
                filterType = filterType,
                filteredApps = AppPackageLogic.filterAndSort(
                    apps = state.allApps,
                    query = state.query,
                    filterType = filterType,
                    sortOrder = state.sortOrder
                )
            )
        }
    }

    private fun updateSort(sortOrder: AppSortOrder) {
        _uiState.update { state ->
            state.copy(
                sortOrder = sortOrder,
                filteredApps = AppPackageLogic.filterAndSort(
                    apps = state.allApps,
                    query = state.query,
                    filterType = state.filterType,
                    sortOrder = sortOrder
                )
            )
        }
    }

    private fun selectApp(app: InstalledAppInfo) {
        detailJob?.cancel()
        _uiState.update {
            it.copy(
                selectedApp = app,
                selectedDetail = null,
                isLoadingDetail = true
            )
        }
        detailJob = viewModelScope.launch {
            val detail = runCatching { repository.loadAppDetail(app) }.getOrNull()
            _uiState.update { state ->
                if (state.selectedApp?.packageName == app.packageName) {
                    state.copy(
                        selectedDetail = detail,
                        isLoadingDetail = false
                    )
                } else {
                    state
                }
            }
        }
    }

    private fun exportApk(app: InstalledAppInfo) {
        if (_uiState.value.isExporting) return
        exportJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExporting = true,
                    exportProgress = 0f,
                    exportingLabelRes = R.string.app_manager_exporting
                )
            }
            val result = repository.exportApkToDownloads(app) { progress ->
                _uiState.update { it.copy(exportProgress = progress) }
            }
            _uiState.update {
                it.copy(
                    isExporting = false,
                    exportProgress = 0f,
                    exportingLabelRes = null
                )
            }
            result.fold(
                onSuccess = { saved ->
                    _effects.tryEmit(
                        AppManagerEffect.ShowToast(
                            messageRes = R.string.app_manager_export_success,
                            arg = saved.relativePath,
                            isError = false
                        )
                    )
                },
                onFailure = {
                    _effects.tryEmit(
                        AppManagerEffect.ShowToast(
                            messageRes = R.string.app_manager_export_failed,
                            isError = true
                        )
                    )
                }
            )
        }
    }

    private fun shareApk(app: InstalledAppInfo) {
        if (_uiState.value.isExporting) return
        exportJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExporting = true,
                    exportProgress = 0f,
                    exportingLabelRes = R.string.app_manager_preparing_share
                )
            }
            val result = repository.prepareApkForShare(app) { progress ->
                _uiState.update { it.copy(exportProgress = progress) }
            }
            _uiState.update {
                it.copy(
                    isExporting = false,
                    exportProgress = 0f,
                    exportingLabelRes = null
                )
            }
            result.fold(
                onSuccess = { share ->
                    _effects.tryEmit(
                        AppManagerEffect.ShareFile(
                            file = share.file,
                            mimeType = share.mimeType,
                            fileName = share.fileName
                        )
                    )
                },
                onFailure = {
                    _effects.tryEmit(
                        AppManagerEffect.ShowToast(
                            messageRes = R.string.app_manager_share_failed,
                            isError = true
                        )
                    )
                }
            )
        }
    }
}
