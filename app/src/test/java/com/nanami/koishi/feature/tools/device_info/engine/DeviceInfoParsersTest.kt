package com.nanami.koishi.feature.tools.device_info.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceInfoParsersTest {

    @Test
    fun `parses Hardware field from proc cpuinfo`() {
        val sample = """
            processor	: 0
            BogoMIPS	: 38.40
            Features	: fp asimd evtstrm aes pmull sha1 sha2 crc32
            CPU implementer	: 0x41
            CPU architecture: 8
            Hardware	: Qualcomm Technologies, Inc. SM8650
        """.trimIndent()

        assertEquals("Qualcomm Technologies, Inc. SM8650", DeviceInfoParsers.parseCpuInfoSoc(sample))
    }

    @Test
    fun `falls back to model name or processor when Hardware is absent`() {
        val modelNameSample = """
            processor	: 0
            model name	: ARMv8 Processor rev 4 (v8l)
            BogoMIPS	: 52.00
        """.trimIndent()

        assertEquals("ARMv8 Processor rev 4 (v8l)", DeviceInfoParsers.parseCpuInfoSoc(modelNameSample))

        val processorOnlySample = """
            processor	: 0
            Processor	: AArch64 Processor rev 0 (aarch64)
        """.trimIndent()

        assertEquals("AArch64 Processor rev 0 (aarch64)", DeviceInfoParsers.parseCpuInfoSoc(processorOnlySample))
    }

    @Test
    fun `returns null when proc cpuinfo is blank or unknown`() {
        assertNull(DeviceInfoParsers.parseCpuInfoSoc(""))
        assertNull(DeviceInfoParsers.parseCpuInfoSoc("processor : 0\nHardware : unknown\n"))
    }

    @Test
    fun `parses and formats cpu frequencies in kHz`() {
        assertEquals(2_400_000L, DeviceInfoParsers.parseCpuFreqKhz("2400000\n"))
        assertNull(DeviceInfoParsers.parseCpuFreqKhz("0"))
        assertNull(DeviceInfoParsers.parseCpuFreqKhz("invalid"))

        assertEquals("2.40 GHz", DeviceInfoParsers.formatFrequencyKhz(2_400_000L))
        assertEquals("800 MHz", DeviceInfoParsers.formatFrequencyKhz(800_000L))
        assertEquals("0 MHz", DeviceInfoParsers.formatFrequencyKhz(0L))
    }

    @Test
    fun `normalizes battery current across microampere and milliampere units and signs`() {
        // Device reporting µA with negative charging sign -> normalized to positive +mA
        assertEquals(
            1850.0,
            DeviceInfoParsers.parseBatteryCurrentMa(
                rawCurrentNow = -1_850_000,
                isCharging = true,
                isDischarging = false
            )!!,
            1e-6
        )

        // Device reporting mA with positive discharging sign -> normalized to negative -mA
        assertEquals(
            -420.0,
            DeviceInfoParsers.parseBatteryCurrentMa(
                rawCurrentNow = 420,
                isCharging = false,
                isDischarging = true
            )!!,
            1e-6
        )

        // Device reporting µA discharging with negative sign -> remains negative -mA
        assertEquals(
            -350.0,
            DeviceInfoParsers.parseBatteryCurrentMa(
                rawCurrentNow = -350_000,
                isCharging = false,
                isDischarging = true
            )!!,
            1e-6
        )

        assertNull(
            DeviceInfoParsers.parseBatteryCurrentMa(
                rawCurrentNow = Int.MIN_VALUE,
                isCharging = false,
                isDischarging = true
            )
        )
        assertEquals(
            0.0,
            DeviceInfoParsers.parseBatteryCurrentMa(
                rawCurrentNow = 0,
                isCharging = false,
                isDischarging = false
            )!!,
            1e-6
        )
    }

    @Test
    fun `formats battery current string with explicit sign`() {
        assertEquals("+1250 mA", DeviceInfoParsers.formatBatteryCurrentMa(1250.4))
        assertEquals("-420 mA", DeviceInfoParsers.formatBatteryCurrentMa(-420.2))
        assertEquals("0 mA", DeviceInfoParsers.formatBatteryCurrentMa(0.0))
        assertNull(DeviceInfoParsers.formatBatteryCurrentMa(null))
    }

    @Test
    fun `formats memory binary bytes and storage decimal bytes`() {
        assertEquals("0 B", DeviceInfoParsers.formatMemoryBytes(0L))
        assertEquals("512 B", DeviceInfoParsers.formatMemoryBytes(512L))
        assertEquals("1.00 MB", DeviceInfoParsers.formatMemoryBytes(1024L * 1024L))
        assertEquals("8.00 GB", DeviceInfoParsers.formatMemoryBytes(8L * 1024L * 1024L * 1024L))

        assertEquals("128.00 GB", DeviceInfoParsers.formatStorageBytes(128_000_000_000L))
        assertEquals("256.00 MB", DeviceInfoParsers.formatStorageBytes(256_000_000L))
    }

    @Test
    fun `formats uptime with and without days`() {
        assertEquals("00:00:00", DeviceInfoParsers.formatUptime(0L))
        assertEquals("01:02:03", DeviceInfoParsers.formatUptime((3600 + 120 + 3) * 1000L))
        assertEquals("2d 05:06:07", DeviceInfoParsers.formatUptime((2 * 86_400 + 5 * 3_600 + 6 * 60 + 7) * 1000L))
    }

    @Test
    fun `formats display aspect ratio and supported modes`() {
        assertEquals("20:9 (2.22:1)", DeviceInfoParsers.formatAspectRatio(1080, 2400))
        assertEquals("16:9 (1.78:1)", DeviceInfoParsers.formatAspectRatio(1920, 1080))
        assertEquals("--", DeviceInfoParsers.formatAspectRatio(0, 1080))

        val modes = listOf(
            DisplayModeInfo(1080, 2400, 60f),
            DisplayModeInfo(1080, 2400, 120f),
            DisplayModeInfo(1440, 3200, 120f)
        )
        assertEquals(
            "1080×2400 @ 60Hz/120Hz; 1440×3200 @ 120Hz",
            DeviceInfoParsers.formatSupportedModesSummary(modes)
        )
    }

    @Test
    fun `calculates usage percentage safely and clamps bounds`() {
        assertEquals(0f, DeviceInfoParsers.calculateUsagePercent(500L, 0L), 1e-4f)
        assertEquals(0f, DeviceInfoParsers.calculateUsagePercent(-10L, 100L), 1e-4f)
        assertEquals(50f, DeviceInfoParsers.calculateUsagePercent(50L, 100L), 1e-4f)
        assertEquals(100f, DeviceInfoParsers.calculateUsagePercent(150L, 100L), 1e-4f)
    }

    @Test
    fun `filters sensors by name vendor or type case-insensitively`() {
        val sensors = listOf(
            SensorInfoItem("ICM42607 Accelerometer", "TDK-InvenSense", 1, "accelerometer", 0.25f, 0.001f),
            SensorInfoItem("AK09918 Magnetometer", "AKM", 2, "magnetic_field", 1.1f, 0.15f),
            SensorInfoItem("Light Sensor", "AMS", 5, "light", 0.1f, 1.0f)
        )

        assertEquals(3, DeviceInfoParsers.filterSensors(sensors, "").size)
        assertEquals(1, DeviceInfoParsers.filterSensors(sensors, "akm").size)
        assertEquals(1, DeviceInfoParsers.filterSensors(sensors, "MAGNETIC_FIELD").size)
        assertEquals(1, DeviceInfoParsers.filterSensors(sensors, "icm42607").size)
        assertEquals(0, DeviceInfoParsers.filterSensors(sensors, "gyroscope").size)
    }
}
