package com.nanami.koishi.feature.tools.device_info

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickKeyValueRow
import com.nanami.klickui.components.display.KlickKeyValueTable
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickIcon
import com.nanami.klickui.components.foundation.KlickSectionHeader
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.device_info.components.CpuCoreFrequencyCard
import com.nanami.koishi.feature.tools.device_info.components.DeviceOverviewCard
import com.nanami.koishi.feature.tools.device_info.components.MemoryStorageSection
import com.nanami.koishi.feature.tools.device_info.components.SensorListItem
import com.nanami.koishi.feature.tools.device_info.engine.BatteryChargeStatus
import com.nanami.koishi.feature.tools.device_info.engine.BatteryHealthStatus
import com.nanami.koishi.feature.tools.device_info.engine.BatteryPlugSource
import com.nanami.koishi.feature.tools.device_info.engine.DeviceInfoParsers
import com.nanami.koishi.feature.tools.device_info.engine.HdrCapabilityType
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DeviceInfoRoute(
    viewModel: DeviceInfoViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onEvent(DeviceInfoUiEvent.OnStart)
                Lifecycle.Event.ON_STOP -> viewModel.onEvent(DeviceInfoUiEvent.OnStop)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.onEvent(DeviceInfoUiEvent.OnStart)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onEvent(DeviceInfoUiEvent.OnStop)
        }
    }

    val copyToClipboard: (String) -> Unit = { text ->
        if (text.isNotBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Koishi Device Info", text))
            coroutineScope.launch {
                toastHost?.showToast(
                    message = context.getString(R.string.device_info_copied),
                    tone = KlickToastTone.Success
                )
            }
        }
    }

    DeviceInfoScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onCopySummary = { copyToClipboard(buildSummaryText(context, uiState)) },
        onCopyText = copyToClipboard,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun DeviceInfoScreen(
    state: DeviceInfoUiState,
    onEvent: (DeviceInfoUiEvent) -> Unit,
    onCopySummary: () -> Unit,
    onCopyText: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val unknownText = stringResource(R.string.device_info_unknown)
    val unavailableText = stringResource(R.string.device_info_unavailable)

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_device_info_name),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.device_info_refresh),
                        onClick = { onEvent(DeviceInfoUiEvent.OnRefresh) }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 720.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (state.isLoading) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    KlickLoadingIndicator(accent = KlickAccent.Purple)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = spacing.pageMargin,
                        end = spacing.pageMargin + shadowOffset,
                        top = spacing.gutterMd,
                        bottom = spacing.gutterXl + shadowOffset + navBarsBottom
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
                ) {
                    item(key = "overview") {
                        DeviceOverviewCard(
                            state = state,
                            onCopySummary = onCopySummary
                        )
                    }

                    item(key = "section_chips") {
                        SectionSelectorRow(
                            selectedSection = state.selectedSection,
                            onSelectSection = { onEvent(DeviceInfoUiEvent.OnSelectSection(it)) }
                        )
                    }

                    if (state.showSystem) {
                        item(key = "system_build") {
                            val system = state.staticInfo.system
                            val uptimeText = DeviceInfoParsers.formatUptime(state.dynamicMetrics.uptimeMillis)
                            val codename = buildString {
                                append(system.deviceCodename.ifBlank { unknownText })
                                if (system.board.isNotBlank() && system.board != system.deviceCodename) {
                                    append(" (${system.board})")
                                }
                            }
                            KlickKeyValueTable(
                                title = stringResource(R.string.device_info_system_title),
                                rows = listOf(
                                    copyableRow(
                                        key = stringResource(R.string.device_info_brand),
                                        value = system.brand.ifBlank { unknownText },
                                        monospace = false,
                                        onCopy = onCopyText
                                    ),
                                    copyableRow(
                                        key = stringResource(R.string.device_info_manufacturer),
                                        value = system.manufacturer.ifBlank { unknownText },
                                        monospace = false,
                                        onCopy = onCopyText
                                    ),
                                    copyableRow(
                                        key = stringResource(R.string.device_info_model),
                                        value = system.model.ifBlank { unknownText },
                                        onCopy = onCopyText
                                    ),
                                    copyableRow(
                                        key = stringResource(R.string.device_info_codename),
                                        value = codename,
                                        onCopy = onCopyText
                                    ),
                                    copyableRow(
                                        key = stringResource(R.string.device_info_android_version),
                                        value = stringResource(
                                            R.string.device_info_api_format,
                                            system.androidVersion.ifBlank { unknownText },
                                            system.apiLevel
                                        ),
                                        onCopy = onCopyText
                                    ),
                                    copyableRow(
                                        key = stringResource(R.string.device_info_security_patch),
                                        value = system.securityPatch.ifBlank { unknownText },
                                        onCopy = onCopyText
                                    ),
                                    copyableRow(
                                        key = stringResource(R.string.device_info_kernel),
                                        value = system.kernelVersion.ifBlank { unknownText },
                                        stacked = true,
                                        onCopy = onCopyText
                                    ),
                                    copyableRow(
                                        key = stringResource(R.string.device_info_build_number),
                                        value = system.buildNumber.ifBlank { unknownText },
                                        stacked = true,
                                        onCopy = onCopyText
                                    ),
                                    copyableRow(
                                        key = stringResource(R.string.device_info_fingerprint),
                                        value = system.fingerprint.ifBlank { unknownText },
                                        stacked = true,
                                        onCopy = onCopyText
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_uptime),
                                        value = uptimeText
                                    )
                                )
                            )
                        }
                    }

                    if (state.showHardware) {
                        item(key = "hardware_summary") {
                            val hardware = state.staticInfo.hardware
                            val socDisplay = listOf(hardware.socManufacturer, hardware.socModel)
                                .filter { it.isNotBlank() }
                                .distinct()
                                .joinToString(" ")
                                .ifBlank { unknownText }
                            val abiDisplay = hardware.supportedAbis.joinToString(", ").ifBlank { unknownText }
                            KlickKeyValueTable(
                                title = stringResource(R.string.device_info_hardware_title),
                                rows = listOf(
                                    copyableRow(
                                        key = stringResource(R.string.device_info_soc_model),
                                        value = socDisplay,
                                        onCopy = onCopyText
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_cpu_cores),
                                        value = stringResource(
                                            R.string.device_info_cpu_cores_format,
                                            hardware.coreCount
                                        )
                                    ),
                                    copyableRow(
                                        key = stringResource(R.string.device_info_abis),
                                        value = abiDisplay,
                                        stacked = true,
                                        onCopy = onCopyText
                                    )
                                )
                            )
                        }

                        if (state.dynamicMetrics.coreFrequencies.isNotEmpty()) {
                            item(key = "cpu_core_frequencies") {
                                CpuCoreFrequencyCard(cores = state.dynamicMetrics.coreFrequencies)
                            }
                        }
                    }

                    if (state.showMemoryStorage) {
                        item(key = "memory_storage") {
                            MemoryStorageSection(
                                memory = state.dynamicMetrics.memory,
                                storage = state.staticInfo.storage,
                                onCopyRow = onCopyText
                            )
                        }
                    }

                    if (state.showBattery) {
                        item(key = "battery") {
                            val battery = state.dynamicMetrics.battery
                            val levelText = battery.levelPercent?.let { "$it%" } ?: unavailableText
                            val tempText = battery.temperatureCelsius?.let {
                                String.format(Locale.US, "%.1f °C", it)
                            } ?: unavailableText
                            val voltageText = battery.voltageMv?.let { "$it mV" } ?: unavailableText
                            val currentText = DeviceInfoParsers.formatBatteryCurrentMa(battery.currentMa)
                                ?: unavailableText
                            KlickKeyValueTable(
                                title = stringResource(R.string.device_info_battery_title),
                                rows = listOf(
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_battery_level),
                                        value = levelText
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_battery_status),
                                        value = stringResource(battery.status.labelRes()),
                                        monospaceValue = false
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_battery_plug),
                                        value = stringResource(battery.plugSource.labelRes()),
                                        monospaceValue = false
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_battery_health),
                                        value = stringResource(battery.health.labelRes()),
                                        monospaceValue = false
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_battery_temp),
                                        value = tempText
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_battery_voltage),
                                        value = voltageText
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_battery_current),
                                        value = currentText
                                    )
                                )
                            )
                        }
                    }

                    if (state.showDisplay) {
                        item(key = "display") {
                            val display = state.staticInfo.display
                            val resolutionText = if (display.widthPx > 0 && display.heightPx > 0) {
                                "${display.widthPx} × ${display.heightPx} px"
                            } else {
                                unknownText
                            }
                            val densityText = if (display.densityDpi > 0) {
                                String.format(
                                    Locale.US,
                                    "%d dpi (%.2fx)",
                                    display.densityDpi,
                                    display.densityScale
                                )
                            } else {
                                unknownText
                            }
                            val refreshText = if (display.refreshRateHz > 0f) {
                                "${display.refreshRateHz.roundToInt()} Hz"
                            } else {
                                unknownText
                            }
                            val modesText = DeviceInfoParsers.formatSupportedModesSummary(display.supportedModes)
                            val hdrText = if (display.hdrCapabilities.isEmpty()) {
                                stringResource(R.string.device_info_hdr_none)
                            } else {
                                display.hdrCapabilities.joinToString(", ") { it.displayName() }
                            }
                            KlickKeyValueTable(
                                title = stringResource(R.string.device_info_display_title),
                                rows = listOf(
                                    copyableRow(
                                        key = stringResource(R.string.device_info_resolution),
                                        value = resolutionText,
                                        onCopy = onCopyText
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_density),
                                        value = densityText
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_refresh_rate),
                                        value = refreshText
                                    ),
                                    copyableRow(
                                        key = stringResource(R.string.device_info_supported_modes),
                                        value = modesText,
                                        stacked = true,
                                        onCopy = onCopyText
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_hdr),
                                        value = hdrText,
                                        monospaceValue = false
                                    ),
                                    KlickKeyValueRow(
                                        key = stringResource(R.string.device_info_aspect_ratio),
                                        value = display.aspectRatioText
                                    )
                                )
                            )
                        }
                    }

                    if (state.showSensors) {
                        item(key = "sensors_header") {
                            val totalCount = state.staticInfo.sensors.size
                            val filteredCount = state.filteredSensors.size
                            val countText = if (state.sensorQuery.isBlank()) {
                                totalCount.toString()
                            } else {
                                "$filteredCount/$totalCount"
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                            ) {
                                KlickSectionHeader(
                                    title = stringResource(R.string.device_info_sensors_title),
                                    trailingContent = {
                                        KlickStatusBadge(
                                            text = countText,
                                            accent = KlickAccent.Purple
                                        )
                                    }
                                )
                                KlickTextField(
                                    value = state.sensorQuery,
                                    onValueChange = { onEvent(DeviceInfoUiEvent.OnSensorQueryChange(it)) },
                                    placeholder = stringResource(R.string.device_info_sensor_search_placeholder),
                                    singleLine = true,
                                    leadingIcon = {
                                        KlickIcon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = if (state.sensorQuery.isNotEmpty()) {
                                        {
                                            KlickIconButton(
                                                icon = Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.device_info_sensor_clear_search),
                                                size = 28.dp,
                                                iconSize = 16.dp,
                                                backgroundColor = colors.surfaceSubtle,
                                                onClick = { onEvent(DeviceInfoUiEvent.OnSensorQueryChange("")) }
                                            )
                                        }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }

                        if (state.filteredSensors.isEmpty()) {
                            item(key = "sensors_empty") {
                                KlickEmptyState(
                                    title = stringResource(R.string.device_info_sensor_empty_title),
                                    subtitle = stringResource(R.string.device_info_sensor_empty_desc),
                                    icon = Icons.Rounded.SensorsOff,
                                    accent = KlickAccent.Purple
                                )
                            }
                        } else {
                            items(
                                items = state.filteredSensors,
                                key = { "${it.type}_${it.name}_${it.vendor}" }
                            ) { sensor ->
                                SensorListItem(
                                    sensor = sensor,
                                    onClick = {
                                        onCopyText("${sensor.name} (${sensor.vendor})")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionSelectorRow(
    selectedSection: DeviceInfoSection,
    onSelectSection: (DeviceInfoSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = KlickTheme.spacing
    val shadowPad = KlickTheme.elevation.shadowOffset.coerceAtLeast(4.dp)

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(end = shadowPad, top = 2.dp, bottom = shadowPad),
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        items(items = DeviceInfoSection.entries, key = { it.name }) { section ->
            val selected = section == selectedSection
            KlickChip(
                label = stringResource(section.labelRes),
                selected = selected,
                leadingIcon = if (selected) Icons.Rounded.Check else null,
                selectedAccent = KlickAccent.Purple,
                onClick = { onSelectSection(section) }
            )
        }
    }
}

private fun copyableRow(
    key: String,
    value: String,
    monospace: Boolean = true,
    stacked: Boolean = false,
    onCopy: (String) -> Unit
): KlickKeyValueRow = KlickKeyValueRow(
    key = key,
    value = value,
    monospaceValue = monospace,
    stacked = stacked,
    onCopy = { onCopy("$key: $value") }
)

private fun BatteryChargeStatus.labelRes(): Int = when (this) {
    BatteryChargeStatus.CHARGING -> R.string.device_info_battery_status_charging
    BatteryChargeStatus.DISCHARGING -> R.string.device_info_battery_status_discharging
    BatteryChargeStatus.FULL -> R.string.device_info_battery_status_full
    BatteryChargeStatus.NOT_CHARGING -> R.string.device_info_battery_status_not_charging
    BatteryChargeStatus.UNKNOWN -> R.string.device_info_unknown
}

private fun BatteryPlugSource.labelRes(): Int = when (this) {
    BatteryPlugSource.UNPLUGGED -> R.string.device_info_battery_plug_unplugged
    BatteryPlugSource.AC -> R.string.device_info_battery_plug_ac
    BatteryPlugSource.USB -> R.string.device_info_battery_plug_usb
    BatteryPlugSource.WIRELESS -> R.string.device_info_battery_plug_wireless
    BatteryPlugSource.DOCK -> R.string.device_info_battery_plug_dock
    BatteryPlugSource.UNKNOWN -> R.string.device_info_unknown
}

private fun BatteryHealthStatus.labelRes(): Int = when (this) {
    BatteryHealthStatus.GOOD -> R.string.device_info_battery_health_good
    BatteryHealthStatus.OVERHEAT -> R.string.device_info_battery_health_overheat
    BatteryHealthStatus.DEAD -> R.string.device_info_battery_health_dead
    BatteryHealthStatus.OVER_VOLTAGE -> R.string.device_info_battery_health_over_voltage
    BatteryHealthStatus.UNSPECIFIED_FAILURE -> R.string.device_info_battery_health_failure
    BatteryHealthStatus.COLD -> R.string.device_info_battery_health_cold
    BatteryHealthStatus.UNKNOWN -> R.string.device_info_unknown
}

private fun HdrCapabilityType.displayName(): String = when (this) {
    HdrCapabilityType.DOLBY_VISION -> "Dolby Vision"
    HdrCapabilityType.HDR10 -> "HDR10"
    HdrCapabilityType.HDR10_PLUS -> "HDR10+"
    HdrCapabilityType.HLG -> "HLG"
}

private fun buildSummaryText(context: Context, state: DeviceInfoUiState): String {
    val system = state.staticInfo.system
    val hardware = state.staticInfo.hardware
    val memory = state.dynamicMetrics.memory
    val storage = state.staticInfo.storage
    val battery = state.dynamicMetrics.battery
    val display = state.staticInfo.display
    val unknown = context.getString(R.string.device_info_unknown)

    return buildString {
        appendLine("[${context.getString(R.string.device_info_system_title)}]")
        appendLine("${context.getString(R.string.device_info_brand)}: ${system.brand.ifBlank { unknown }}")
        appendLine("${context.getString(R.string.device_info_model)}: ${system.model.ifBlank { unknown }}")
        appendLine("${context.getString(R.string.device_info_codename)}: ${system.deviceCodename.ifBlank { unknown }}")
        appendLine("${context.getString(R.string.device_info_android_version)}: Android ${system.androidVersion} (API ${system.apiLevel})")
        appendLine("${context.getString(R.string.device_info_security_patch)}: ${system.securityPatch.ifBlank { unknown }}")
        appendLine("${context.getString(R.string.device_info_kernel)}: ${system.kernelVersion.ifBlank { unknown }}")
        appendLine("${context.getString(R.string.device_info_build_number)}: ${system.buildNumber.ifBlank { unknown }}")
        appendLine("${context.getString(R.string.device_info_uptime)}: ${DeviceInfoParsers.formatUptime(state.dynamicMetrics.uptimeMillis)}")
        appendLine()
        appendLine("[${context.getString(R.string.device_info_hardware_title)}]")
        appendLine("${context.getString(R.string.device_info_soc_model)}: ${hardware.socModel.ifBlank { unknown }}")
        appendLine("${context.getString(R.string.device_info_cpu_cores)}: ${hardware.coreCount}")
        appendLine("${context.getString(R.string.device_info_abis)}: ${hardware.supportedAbis.joinToString(", ").ifBlank { unknown }}")
        appendLine()
        appendLine("[${context.getString(R.string.device_info_memory_storage_title)}]")
        appendLine(
            "${context.getString(R.string.device_info_ram_title)}: ${
                DeviceInfoParsers.formatMemoryBytes(memory.usedBytes)
            } / ${DeviceInfoParsers.formatMemoryBytes(memory.totalBytes)} (${String.format(Locale.US, "%.1f%%", memory.usedPercent)})"
        )
        appendLine(
            "${context.getString(R.string.device_info_storage_title)}: ${
                DeviceInfoParsers.formatStorageBytes(storage.usedBytes)
            } / ${DeviceInfoParsers.formatStorageBytes(storage.totalBytes)} (${String.format(Locale.US, "%.1f%%", storage.usedPercent)})"
        )
        appendLine()
        appendLine("[${context.getString(R.string.device_info_battery_title)}]")
        appendLine("${context.getString(R.string.device_info_battery_level)}: ${battery.levelPercent?.let { "$it%" } ?: unknown}")
        appendLine("${context.getString(R.string.device_info_battery_status)}: ${context.getString(battery.status.labelRes())}")
        appendLine("${context.getString(R.string.device_info_battery_temp)}: ${battery.temperatureCelsius?.let { String.format(Locale.US, "%.1f °C", it) } ?: unknown}")
        appendLine("${context.getString(R.string.device_info_battery_voltage)}: ${battery.voltageMv?.let { "$it mV" } ?: unknown}")
        DeviceInfoParsers.formatBatteryCurrentMa(battery.currentMa)?.let {
            appendLine("${context.getString(R.string.device_info_battery_current)}: $it")
        }
        appendLine()
        appendLine("[${context.getString(R.string.device_info_display_title)}]")
        appendLine("${context.getString(R.string.device_info_resolution)}: ${display.widthPx} × ${display.heightPx} px")
        appendLine("${context.getString(R.string.device_info_density)}: ${display.densityDpi} dpi (${String.format(Locale.US, "%.2fx", display.densityScale)})")
        appendLine("${context.getString(R.string.device_info_refresh_rate)}: ${display.refreshRateHz.roundToInt()} Hz")
        appendLine("${context.getString(R.string.device_info_aspect_ratio)}: ${display.aspectRatioText}")
        appendLine("${context.getString(R.string.device_info_sensors_title)}: ${state.staticInfo.sensors.size}")
    }.trim()
}
