package com.nanami.koishi.feature.tools.device_info

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nanami.koishi.feature.tools.device_info.engine.DeviceInfoCollector
import com.nanami.koishi.feature.tools.device_info.engine.DynamicDeviceMetrics
import com.nanami.koishi.feature.tools.device_info.engine.StaticDeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DeviceInfoViewModel(
    application: Application,
    private val collector: DeviceInfoCollector
) : AndroidViewModel(application) {

    private val _selectedSection = MutableStateFlow(DeviceInfoSection.ALL)
    private val _sensorQuery = MutableStateFlow("")
    private val _isLoading = MutableStateFlow(true)
    private val _staticInfo = MutableStateFlow(StaticDeviceInfo())
    private val _dynamicMetrics = MutableStateFlow(DynamicDeviceMetrics())
    private var pollingJob: Job? = null

    val uiState: StateFlow<DeviceInfoUiState> = combine(
        _selectedSection,
        _sensorQuery,
        _isLoading,
        _staticInfo,
        _dynamicMetrics
    ) { section, query, loading, staticInfo, dynamicMetrics ->
        DeviceInfoUiState(
            selectedSection = section,
            sensorQuery = query,
            isLoading = loading,
            staticInfo = staticInfo,
            dynamicMetrics = dynamicMetrics
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeviceInfoUiState()
    )

    init {
        loadAllSnapshots()
    }

    fun onEvent(event: DeviceInfoUiEvent) {
        when (event) {
            DeviceInfoUiEvent.OnStart -> startPolling()
            DeviceInfoUiEvent.OnStop -> stopPolling()
            DeviceInfoUiEvent.OnRefresh -> loadAllSnapshots()
            is DeviceInfoUiEvent.OnSelectSection -> _selectedSection.value = event.section
            is DeviceInfoUiEvent.OnSensorQueryChange -> _sensorQuery.value = event.query
        }
    }

    private fun loadAllSnapshots() {
        viewModelScope.launch {
            val (staticSnap, dynamicSnap) = withContext(Dispatchers.IO) {
                collector.collectStaticInfo() to collector.collectDynamicMetrics()
            }
            _staticInfo.value = staticSnap
            _dynamicMetrics.value = dynamicSnap
            _isLoading.value = false
        }
    }

    private fun startPolling() {
        if (pollingJob?.isActive == true) return
        pollingJob = viewModelScope.launch {
            val ticker = flow {
                while (true) {
                    emit(Unit)
                    delay(POLL_INTERVAL_MS)
                }
            }
            merge(ticker, collector.observeBatteryChanges()).collect {
                val snapshot = withContext(Dispatchers.IO) {
                    collector.collectDynamicMetrics()
                }
                _dynamicMetrics.value = snapshot
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }

    private companion object {
        const val POLL_INTERVAL_MS = 1500L
    }
}
