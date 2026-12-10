package com.nanami.koishi.feature.tools.device_info

import com.nanami.koishi.feature.tools.device_info.engine.CpuCoreFrequency
import com.nanami.koishi.feature.tools.device_info.engine.SensorInfoItem
import com.nanami.koishi.feature.tools.device_info.engine.StaticDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceInfoContractTest {

    @Test
    fun `section visibility reflects selected filter`() {
        val allState = DeviceInfoUiState(selectedSection = DeviceInfoSection.ALL)
        assertTrue(allState.showSystem)
        assertTrue(allState.showHardware)
        assertTrue(allState.showMemoryStorage)
        assertTrue(allState.showBattery)
        assertTrue(allState.showDisplay)
        assertTrue(allState.showSensors)

        val batteryOnly = DeviceInfoUiState(selectedSection = DeviceInfoSection.BATTERY)
        assertFalse(batteryOnly.showSystem)
        assertFalse(batteryOnly.showHardware)
        assertFalse(batteryOnly.showMemoryStorage)
        assertTrue(batteryOnly.showBattery)
        assertFalse(batteryOnly.showDisplay)
        assertFalse(batteryOnly.showSensors)
    }

    @Test
    fun `cpu core progress ratio handles min max range safely`() {
        val core = CpuCoreFrequency(coreIndex = 0, currentKhz = 1_500_000L, minKhz = 500_000L, maxKhz = 2_500_000L)
        assertEquals(0.5f, core.progressRatio, 1e-4f)

        val missingCurrent = CpuCoreFrequency(coreIndex = 1, currentKhz = null, minKhz = 500_000L, maxKhz = 2_500_000L)
        assertEquals(0f, missingCurrent.progressRatio, 1e-4f)
    }

    @Test
    fun `filteredSensors uses current query`() {
        val state = DeviceInfoUiState(
            sensorQuery = "gyro",
            staticInfo = StaticDeviceInfo(
                sensors = listOf(
                    SensorInfoItem("Gyroscope", "Bosch", 4, "gyroscope", 0.5f, 0.01f),
                    SensorInfoItem("Accelerometer", "Bosch", 1, "accelerometer", 0.2f, 0.01f)
                )
            )
        )
        assertEquals(1, state.filteredSensors.size)
        assertEquals("Gyroscope", state.filteredSensors.first().name)
    }
}
