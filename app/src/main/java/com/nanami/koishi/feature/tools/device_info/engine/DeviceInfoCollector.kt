package com.nanami.koishi.feature.tools.device_info.engine

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.system.Os
import android.view.Display
import android.view.WindowManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.File

class DeviceInfoCollector(
    private val context: Context
) {

    fun collectStaticInfo(): StaticDeviceInfo {
        return StaticDeviceInfo(
            system = collectSystemBuildInfo(),
            hardware = collectHardwareCpuInfo(),
            storage = collectStorageSnapshot(),
            display = collectDisplayInfo(),
            sensors = collectSensors()
        )
    }

    fun collectDynamicMetrics(): DynamicDeviceMetrics {
        return DynamicDeviceMetrics(
            uptimeMillis = SystemClock.elapsedRealtime(),
            coreFrequencies = collectCpuCoreFrequencies(),
            memory = collectMemorySnapshot(),
            battery = collectBatterySnapshot()
        )
    }

    fun observeBatteryChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        try {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (_: Exception) {
            // Fall back gracefully to timer polling if broadcast registration fails.
        }
        awaitClose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
                // Ignore if already unregistered.
            }
        }
    }

    private fun collectSystemBuildInfo(): SystemBuildInfo {
        val kernel = try {
            val uname = Os.uname()
            listOf(uname.sysname, uname.release, uname.machine)
                .filter { it.isNotBlank() }
                .joinToString(" ")
        } catch (_: Exception) {
            System.getProperty("os.version").orEmpty()
        }

        val securityPatch = try {
            Build.VERSION.SECURITY_PATCH.orEmpty()
        } catch (_: Exception) {
            ""
        }

        return SystemBuildInfo(
            brand = Build.BRAND.orEmpty(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            deviceCodename = Build.DEVICE.orEmpty(),
            board = Build.BOARD.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            apiLevel = Build.VERSION.SDK_INT,
            securityPatch = securityPatch,
            kernelVersion = kernel,
            buildNumber = Build.DISPLAY.orEmpty().ifBlank { Build.ID.orEmpty() },
            fingerprint = Build.FINGERPRINT.orEmpty()
        )
    }

    private fun collectHardwareCpuInfo(): HardwareCpuInfo {
        val socFromBuild = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL
                .takeIf { it.isNotBlank() && !it.equals(Build.UNKNOWN, ignoreCase = true) }
        } else {
            null
        }
        val socManufacturer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MANUFACTURER
                .takeIf { it.isNotBlank() && !it.equals(Build.UNKNOWN, ignoreCase = true) }
                .orEmpty()
        } else {
            ""
        }

        val cpuInfoText = readTextSafe(File("/proc/cpuinfo"))
        val socModel = socFromBuild
            ?: cpuInfoText?.let(DeviceInfoParsers::parseCpuInfoSoc)
            ?: Build.HARDWARE.orEmpty().takeIf { !it.equals(Build.UNKNOWN, ignoreCase = true) }
            ?: ""

        val sysCpuDirs = listCpuCoreIndices()
        val coreCount = sysCpuDirs.size.takeIf { it > 0 } ?: Runtime.getRuntime().availableProcessors()

        return HardwareCpuInfo(
            socModel = socModel,
            socManufacturer = socManufacturer,
            coreCount = coreCount,
            supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        )
    }

    private fun listCpuCoreIndices(): List<Int> {
        return try {
            val cpuRoot = File("/sys/devices/system/cpu")
            val dirs = cpuRoot.listFiles { file ->
                file.isDirectory && CPU_CORE_DIR_REGEX.matches(file.name)
            } ?: return emptyList()
            dirs.mapNotNull { it.name.removePrefix("cpu").toIntOrNull() }.sorted()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun collectCpuCoreFrequencies(): List<CpuCoreFrequency> {
        val indices = listCpuCoreIndices()
        if (indices.isEmpty()) return emptyList()

        val result = indices.mapNotNull { coreIndex ->
            val cpufreqDir = File("/sys/devices/system/cpu/cpu$coreIndex/cpufreq")
            if (!cpufreqDir.exists() || !cpufreqDir.isDirectory) return@mapNotNull null

            val curKhz = DeviceInfoParsers.parseCpuFreqKhz(
                readTextSafe(File(cpufreqDir, "scaling_cur_freq"))
            )
            val minKhz = DeviceInfoParsers.parseCpuFreqKhz(
                readTextSafe(File(cpufreqDir, "cpuinfo_min_freq"))
                    ?: readTextSafe(File(cpufreqDir, "scaling_min_freq"))
            )
            val maxKhz = DeviceInfoParsers.parseCpuFreqKhz(
                readTextSafe(File(cpufreqDir, "cpuinfo_max_freq"))
                    ?: readTextSafe(File(cpufreqDir, "scaling_max_freq"))
            )

            if (curKhz == null && minKhz == null && maxKhz == null) {
                null
            } else {
                CpuCoreFrequency(
                    coreIndex = coreIndex,
                    currentKhz = curKhz,
                    minKhz = minKhz,
                    maxKhz = maxKhz
                )
            }
        }
        return result
    }

    private fun collectMemorySnapshot(): MemorySnapshot {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return MemorySnapshot()
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            MemorySnapshot(
                totalBytes = memInfo.totalMem.coerceAtLeast(0L),
                availableBytes = memInfo.availMem.coerceAtLeast(0L)
            )
        } catch (_: Exception) {
            MemorySnapshot()
        }
    }

    private fun collectStorageSnapshot(): StorageSnapshot {
        return try {
            val stat = StatFs(Environment.getDataDirectory().absolutePath)
            StorageSnapshot(
                totalBytes = stat.totalBytes.coerceAtLeast(0L),
                availableBytes = stat.availableBytes.coerceAtLeast(0L)
            )
        } catch (_: Exception) {
            StorageSnapshot()
        }
    }

    private fun collectBatterySnapshot(): BatterySnapshot {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val levelPercent = if (level >= 0 && scale > 0) {
                ((level * 100f) / scale).toInt().coerceIn(0, 100)
            } else {
                batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    ?.takeIf { it in 0..100 }
            }

            val rawStatus = intent?.getIntExtra(
                BatteryManager.EXTRA_STATUS,
                BatteryManager.BATTERY_STATUS_UNKNOWN
            ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
            val status = when (rawStatus) {
                BatteryManager.BATTERY_STATUS_CHARGING -> BatteryChargeStatus.CHARGING
                BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryChargeStatus.DISCHARGING
                BatteryManager.BATTERY_STATUS_FULL -> BatteryChargeStatus.FULL
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryChargeStatus.NOT_CHARGING
                else -> BatteryChargeStatus.UNKNOWN
            }

            val rawPlugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
            val plugSource = when (rawPlugged) {
                0 -> BatteryPlugSource.UNPLUGGED
                BatteryManager.BATTERY_PLUGGED_AC -> BatteryPlugSource.AC
                BatteryManager.BATTERY_PLUGGED_USB -> BatteryPlugSource.USB
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> BatteryPlugSource.WIRELESS
                8 -> BatteryPlugSource.DOCK // BatteryManager.BATTERY_PLUGGED_DOCK (API 33+)
                else -> BatteryPlugSource.UNKNOWN
            }

            val rawHealth = intent?.getIntExtra(
                BatteryManager.EXTRA_HEALTH,
                BatteryManager.BATTERY_HEALTH_UNKNOWN
            ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
            val health = when (rawHealth) {
                BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealthStatus.GOOD
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealthStatus.OVERHEAT
                BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealthStatus.DEAD
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealthStatus.OVER_VOLTAGE
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealthStatus.UNSPECIFIED_FAILURE
                BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealthStatus.COLD
                else -> BatteryHealthStatus.UNKNOWN
            }

            val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                ?: Int.MIN_VALUE
            val tempC = if (rawTemp != Int.MIN_VALUE && rawTemp > -2730) rawTemp / 10f else null

            val rawVoltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
            val voltageMv = rawVoltage.takeIf { it > 0 }

            val rawCurrentNow = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                ?: Int.MIN_VALUE
            val currentMa = DeviceInfoParsers.parseBatteryCurrentMa(
                rawCurrentNow = rawCurrentNow,
                isCharging = status == BatteryChargeStatus.CHARGING,
                isDischarging = status == BatteryChargeStatus.DISCHARGING
            )

            BatterySnapshot(
                levelPercent = levelPercent,
                status = status,
                plugSource = plugSource,
                health = health,
                temperatureCelsius = tempC,
                voltageMv = voltageMv,
                currentMa = currentMa
            )
        } catch (_: Exception) {
            BatterySnapshot()
        }
    }

    private fun collectDisplayInfo(): DisplayInfoSnapshot {
        return try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            val metrics = context.resources.displayMetrics

            val activeMode = display?.mode
            val (widthPx, heightPx) = when {
                activeMode != null -> activeMode.physicalWidth to activeMode.physicalHeight
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                    val bounds = wm?.maximumWindowMetrics?.bounds
                    if (bounds != null) bounds.width() to bounds.height() else metrics.widthPixels to metrics.heightPixels
                }
                else -> metrics.widthPixels to metrics.heightPixels
            }

            val supportedModes = display?.supportedModes
                ?.map { mode ->
                    DisplayModeInfo(
                        widthPx = mode.physicalWidth,
                        heightPx = mode.physicalHeight,
                        refreshRateHz = mode.refreshRate
                    )
                }
                ?.distinct()
                ?.sortedWith(compareBy({ it.widthPx }, { it.heightPx }, { it.refreshRateHz }))
                .orEmpty()

            @Suppress("DEPRECATION")
            val hdrTypes = display?.hdrCapabilities?.supportedHdrTypes
                ?.toList()
                ?.mapNotNull { type ->
                    when (type) {
                        Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> HdrCapabilityType.DOLBY_VISION
                        Display.HdrCapabilities.HDR_TYPE_HDR10 -> HdrCapabilityType.HDR10
                        Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> HdrCapabilityType.HDR10_PLUS
                        Display.HdrCapabilities.HDR_TYPE_HLG -> HdrCapabilityType.HLG
                        else -> null
                    }
                }
                ?.distinct()
                .orEmpty()

            DisplayInfoSnapshot(
                widthPx = widthPx,
                heightPx = heightPx,
                densityDpi = metrics.densityDpi,
                densityScale = metrics.density,
                refreshRateHz = display?.refreshRate ?: 0f,
                supportedModes = supportedModes,
                hdrCapabilities = hdrTypes
            )
        } catch (_: Exception) {
            DisplayInfoSnapshot()
        }
    }

    private fun collectSensors(): List<SensorInfoItem> {
        return try {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
                ?: return emptyList()
            sm.getSensorList(Sensor.TYPE_ALL).map { sensor ->
                SensorInfoItem(
                    name = sensor.name.orEmpty(),
                    vendor = sensor.vendor.orEmpty(),
                    type = sensor.type,
                    typeName = formatSensorTypeName(sensor),
                    powerMa = sensor.power,
                    resolution = sensor.resolution
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun formatSensorTypeName(sensor: Sensor): String {
        val raw = sensor.stringType.orEmpty()
        if (raw.isNotBlank()) {
            return raw.removePrefix("android.sensor.")
        }
        return "type_${sensor.type}"
    }

    private fun readTextSafe(file: File): String? {
        return try {
            if (!file.exists() || !file.canRead()) null else file.readText()
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        val CPU_CORE_DIR_REGEX = Regex("^cpu\\d+$")
    }
}
