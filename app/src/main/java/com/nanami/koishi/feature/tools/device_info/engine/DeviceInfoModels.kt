package com.nanami.koishi.feature.tools.device_info.engine

enum class BatteryChargeStatus {
    CHARGING,
    DISCHARGING,
    FULL,
    NOT_CHARGING,
    UNKNOWN
}

enum class BatteryPlugSource {
    UNPLUGGED,
    AC,
    USB,
    WIRELESS,
    DOCK,
    UNKNOWN
}

enum class BatteryHealthStatus {
    GOOD,
    OVERHEAT,
    DEAD,
    OVER_VOLTAGE,
    UNSPECIFIED_FAILURE,
    COLD,
    UNKNOWN
}

enum class HdrCapabilityType {
    DOLBY_VISION,
    HDR10,
    HDR10_PLUS,
    HLG
}

data class SystemBuildInfo(
    val brand: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val deviceCodename: String = "",
    val board: String = "",
    val androidVersion: String = "",
    val apiLevel: Int = 0,
    val securityPatch: String = "",
    val kernelVersion: String = "",
    val buildNumber: String = "",
    val fingerprint: String = ""
)

data class CpuCoreFrequency(
    val coreIndex: Int,
    val currentKhz: Long?,
    val minKhz: Long?,
    val maxKhz: Long?
) {
    val progressRatio: Float
        get() {
            val cur = currentKhz ?: return 0f
            val max = maxKhz?.takeIf { it > 0L } ?: return 0f
            val min = (minKhz ?: 0L).coerceAtLeast(0L)
            if (max <= min) return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
            return ((cur - min).toFloat() / (max - min).toFloat()).coerceIn(0f, 1f)
        }
}

data class HardwareCpuInfo(
    val socModel: String = "",
    val socManufacturer: String = "",
    val coreCount: Int = 0,
    val supportedAbis: List<String> = emptyList()
)

data class MemorySnapshot(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L
) {
    val usedBytes: Long
        get() = (totalBytes - availableBytes).coerceAtLeast(0L)

    val usedPercent: Float
        get() = DeviceInfoParsers.calculateUsagePercent(usedBytes, totalBytes)
}

data class StorageSnapshot(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L
) {
    val usedBytes: Long
        get() = (totalBytes - availableBytes).coerceAtLeast(0L)

    val usedPercent: Float
        get() = DeviceInfoParsers.calculateUsagePercent(usedBytes, totalBytes)
}

data class BatterySnapshot(
    val levelPercent: Int? = null,
    val status: BatteryChargeStatus = BatteryChargeStatus.UNKNOWN,
    val plugSource: BatteryPlugSource = BatteryPlugSource.UNKNOWN,
    val health: BatteryHealthStatus = BatteryHealthStatus.UNKNOWN,
    val temperatureCelsius: Float? = null,
    val voltageMv: Int? = null,
    val currentMa: Double? = null
)

data class DisplayModeInfo(
    val widthPx: Int,
    val heightPx: Int,
    val refreshRateHz: Float
)

data class DisplayInfoSnapshot(
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val densityDpi: Int = 0,
    val densityScale: Float = 0f,
    val refreshRateHz: Float = 0f,
    val supportedModes: List<DisplayModeInfo> = emptyList(),
    val hdrCapabilities: List<HdrCapabilityType> = emptyList()
) {
    val aspectRatioText: String
        get() = DeviceInfoParsers.formatAspectRatio(widthPx, heightPx)
}

data class SensorInfoItem(
    val name: String,
    val vendor: String,
    val type: Int,
    val typeName: String,
    val powerMa: Float,
    val resolution: Float
)

data class StaticDeviceInfo(
    val system: SystemBuildInfo = SystemBuildInfo(),
    val hardware: HardwareCpuInfo = HardwareCpuInfo(),
    val storage: StorageSnapshot = StorageSnapshot(),
    val display: DisplayInfoSnapshot = DisplayInfoSnapshot(),
    val sensors: List<SensorInfoItem> = emptyList()
)

data class DynamicDeviceMetrics(
    val uptimeMillis: Long = 0L,
    val coreFrequencies: List<CpuCoreFrequency> = emptyList(),
    val memory: MemorySnapshot = MemorySnapshot(),
    val battery: BatterySnapshot = BatterySnapshot()
)
