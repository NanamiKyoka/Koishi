package com.nanami.koishi.feature.tools.device_info.engine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object DeviceInfoParsers {

    private const val MICROAMP_THRESHOLD = 10_000

    /**
     * Parses SoC / hardware identifier from `/proc/cpuinfo` text.
     * Prioritizes `Hardware`, then `model name`, then `Processor` (excluding generic ARMvX labels when possible).
     */
    fun parseCpuInfoSoc(cpuInfoContent: String): String? {
        if (cpuInfoContent.isBlank()) return null

        var hardware: String? = null
        var modelName: String? = null
        var processor: String? = null

        cpuInfoContent.lineSequence().forEach { rawLine ->
            val colonIndex = rawLine.indexOf(':')
            if (colonIndex <= 0) return@forEach

            val key = rawLine.substring(0, colonIndex).trim().lowercase(Locale.US)
            val value = rawLine.substring(colonIndex + 1).trim()
            if (value.isBlank() || value.equals("unknown", ignoreCase = true)) return@forEach

            when (key) {
                "hardware" -> if (hardware == null) hardware = value
                "model name" -> if (modelName == null) modelName = value
                "processor" -> {
                    // Skip numeric core index rows like "processor : 0"
                    if (value.toIntOrNull() == null && processor == null) {
                        processor = value
                    }
                }
            }
        }

        return hardware ?: modelName ?: processor
    }

    /**
     * Parses a sysfs cpufreq file string (in kHz) safely.
     */
    fun parseCpuFreqKhz(rawText: String?): Long? {
        val trimmed = rawText?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val khz = trimmed.toLongOrNull() ?: return null
        return khz.takeIf { it > 0L }
    }

    /**
     * Formats a frequency in kHz into MHz or GHz.
     */
    fun formatFrequencyKhz(freqKhz: Long): String {
        if (freqKhz <= 0L) return "0 MHz"
        return if (freqKhz >= 1_000_000L) {
            String.format(Locale.US, "%.2f GHz", freqKhz / 1_000_000.0)
        } else {
            val mhz = (freqKhz / 1000.0).roundToInt()
            "$mhz MHz"
        }
    }

    /**
     * Normalizes `BatteryManager.BATTERY_PROPERTY_CURRENT_NOW` into milliamperes (mA),
     * reconciling µA vs mA reporting differences and OEM sign inversions.
     *
     * Convention returned:
     * - Charging: positive (`+`)
     * - Discharging: negative (`-`)
     * - Full / Unknown: preserves converted sign
     */
    fun parseBatteryCurrentMa(
        rawCurrentNow: Int,
        isCharging: Boolean,
        isDischarging: Boolean
    ): Double? {
        if (rawCurrentNow == Int.MIN_VALUE) return null
        if (rawCurrentNow == 0) return 0.0

        val convertedMa = if (abs(rawCurrentNow.toLong()) >= MICROAMP_THRESHOLD) {
            rawCurrentNow / 1000.0
        } else {
            rawCurrentNow.toDouble()
        }

        return when {
            isCharging -> abs(convertedMa)
            isDischarging -> -abs(convertedMa)
            else -> convertedMa
        }
    }

    fun formatBatteryCurrentMa(currentMa: Double?): String? {
        val value = currentMa ?: return null
        val rounded = value.roundToInt()
        return when {
            rounded > 0 -> "+$rounded mA"
            rounded < 0 -> "$rounded mA"
            else -> "0 mA"
        }
    }

    fun formatMemoryBytes(bytes: Long): String = formatSize(bytes, base = 1024.0)

    fun formatStorageBytes(bytes: Long): String = formatSize(bytes, base = 1000.0)

    private fun formatSize(bytes: Long, base: Double): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unitIndex = 0
        while (value >= base && unitIndex < units.lastIndex) {
            value /= base
            unitIndex++
        }
        return if (unitIndex <= 1) {
            "${value.roundToInt()} ${units[unitIndex]}"
        } else {
            String.format(Locale.US, "%.2f %s", value, units[unitIndex])
        }
    }

    fun calculateUsagePercent(used: Long, total: Long): Float {
        if (total <= 0L || used <= 0L) return 0f
        return ((used.toDouble() / total.toDouble()) * 100.0)
            .toFloat()
            .coerceIn(0f, 100f)
    }

    fun formatUptime(elapsedMillis: Long): String {
        val totalSeconds = (elapsedMillis / 1000L).coerceAtLeast(0L)
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (days > 0L) {
            String.format(Locale.US, "%dd %02d:%02d:%02d", days, hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        }
    }

    fun formatAspectRatio(widthPx: Int, heightPx: Int): String {
        if (widthPx <= 0 || heightPx <= 0) return "--"
        val major = max(widthPx, heightPx)
        val minor = min(widthPx, heightPx)
        val divisor = gcd(major, minor)
        val ratioW = major / divisor
        val ratioH = minor / divisor
        val decimal = major.toDouble() / minor.toDouble()
        return if (ratioW <= 64 && ratioH <= 64) {
            String.format(Locale.US, "%d:%d (%.2f:1)", ratioW, ratioH, decimal)
        } else {
            String.format(Locale.US, "%.2f:1", decimal)
        }
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = abs(a)
        var y = abs(b)
        while (y != 0) {
            val t = x % y
            x = y
            y = t
        }
        return x.coerceAtLeast(1)
    }

    fun filterSensors(sensors: List<SensorInfoItem>, query: String): List<SensorInfoItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return sensors
        val lower = trimmed.lowercase(Locale.ROOT)
        return sensors.filter { sensor ->
            sensor.name.lowercase(Locale.ROOT).contains(lower) ||
                sensor.vendor.lowercase(Locale.ROOT).contains(lower) ||
                sensor.typeName.lowercase(Locale.ROOT).contains(lower)
        }
    }

    fun formatSupportedModesSummary(modes: List<DisplayModeInfo>): String {
        if (modes.isEmpty()) return "--"
        val ratesByRes = modes.groupBy { "${it.widthPx}×${it.heightPx}" }
        return ratesByRes.entries.joinToString("; ") { (res, list) ->
            val rates = list
                .map { it.refreshRateHz.roundToInt() }
                .distinct()
                .sorted()
                .joinToString("/") { "${it}Hz" }
            "$res @ $rates"
        }
    }
}
