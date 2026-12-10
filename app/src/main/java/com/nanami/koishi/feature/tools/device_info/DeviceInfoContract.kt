package com.nanami.koishi.feature.tools.device_info

import androidx.annotation.StringRes
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.device_info.engine.DeviceInfoParsers
import com.nanami.koishi.feature.tools.device_info.engine.DynamicDeviceMetrics
import com.nanami.koishi.feature.tools.device_info.engine.SensorInfoItem
import com.nanami.koishi.feature.tools.device_info.engine.StaticDeviceInfo

enum class DeviceInfoSection(@StringRes val labelRes: Int) {
    ALL(R.string.device_info_section_all),
    SYSTEM(R.string.device_info_section_system),
    HARDWARE(R.string.device_info_section_hardware),
    MEMORY_STORAGE(R.string.device_info_section_memory),
    BATTERY(R.string.device_info_section_battery),
    DISPLAY(R.string.device_info_section_display),
    SENSORS(R.string.device_info_section_sensors)
}

data class DeviceInfoUiState(
    val selectedSection: DeviceInfoSection = DeviceInfoSection.ALL,
    val sensorQuery: String = "",
    val isLoading: Boolean = true,
    val staticInfo: StaticDeviceInfo = StaticDeviceInfo(),
    val dynamicMetrics: DynamicDeviceMetrics = DynamicDeviceMetrics()
) {
    val filteredSensors: List<SensorInfoItem>
        get() = DeviceInfoParsers.filterSensors(staticInfo.sensors, sensorQuery)

    val showSystem: Boolean
        get() = selectedSection == DeviceInfoSection.ALL || selectedSection == DeviceInfoSection.SYSTEM

    val showHardware: Boolean
        get() = selectedSection == DeviceInfoSection.ALL || selectedSection == DeviceInfoSection.HARDWARE

    val showMemoryStorage: Boolean
        get() = selectedSection == DeviceInfoSection.ALL || selectedSection == DeviceInfoSection.MEMORY_STORAGE

    val showBattery: Boolean
        get() = selectedSection == DeviceInfoSection.ALL || selectedSection == DeviceInfoSection.BATTERY

    val showDisplay: Boolean
        get() = selectedSection == DeviceInfoSection.ALL || selectedSection == DeviceInfoSection.DISPLAY

    val showSensors: Boolean
        get() = selectedSection == DeviceInfoSection.ALL || selectedSection == DeviceInfoSection.SENSORS
}

sealed interface DeviceInfoUiEvent {
    data object OnStart : DeviceInfoUiEvent
    data object OnStop : DeviceInfoUiEvent
    data object OnRefresh : DeviceInfoUiEvent
    data class OnSelectSection(val section: DeviceInfoSection) : DeviceInfoUiEvent
    data class OnSensorQueryChange(val query: String) : DeviceInfoUiEvent
}
