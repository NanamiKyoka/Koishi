package com.nanami.koishi.feature.tools.fake_detail.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickDropdown
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.lists.KlickExpandableCard
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.fake_detail.canvas.AndroidBrandSpecs
import com.nanami.koishi.feature.tools.fake_detail.core.model.AndroidBrand
import com.nanami.koishi.feature.tools.fake_detail.core.model.CanvasFontFamily
import com.nanami.koishi.feature.tools.fake_detail.core.model.DisplaySettings
import com.nanami.koishi.feature.tools.fake_detail.core.model.EditorCapability
import com.nanami.koishi.feature.tools.fake_detail.core.model.NetworkType
import com.nanami.koishi.feature.tools.fake_detail.core.model.ScreenPreset
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode
import com.nanami.koishi.feature.tools.fake_detail.registry.GeneratorSpec
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisplaySettingsPane(
    spec: GeneratorSpec,
    display: DisplaySettings,
    showDeviceFrame: Boolean,
    onToggleDeviceFrame: (Boolean) -> Unit,
    onUpdateDisplay: ((DisplaySettings) -> DisplaySettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var layoutExpanded by remember { mutableStateOf(true) }
    var statusExpanded by remember { mutableStateOf(true) }
    var footerExpanded by remember { mutableStateOf(false) }
    var fontExpanded by remember { mutableStateOf(false) }

    val isMobileViewport = display.viewport != ViewportMode.DESKTOP

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KlickExpandableCard(
            title = stringResource(R.string.fd_sec_layout),
            expanded = layoutExpanded,
            onExpandedChange = { layoutExpanded = it },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (spec.supportedViewports.size > 1) {
                    val desktopLabel = stringResource(R.string.fd_viewport_desktop)
                    KlickSegmentedControl(
                        options = spec.supportedViewports,
                        selectedOption = display.viewport,
                        onOptionSelected = { vp -> onUpdateDisplay { it.copy(viewport = vp) } },
                        optionLabel = {
                            when (it) {
                                ViewportMode.IOS -> "iOS"
                                ViewportMode.ANDROID -> "Android"
                                ViewportMode.DESKTOP -> desktopLabel
                            }
                        },
                    )
                }

                EditorSwitchRow(
                    label = stringResource(R.string.fd_dark_mode),
                    checked = display.isDark,
                    onCheckedChange = { dark -> onUpdateDisplay { it.copy(isDark = dark) } },
                )

                EditorSwitchRow(
                    label = stringResource(R.string.fd_show_device_frame),
                    checked = showDeviceFrame,
                    onCheckedChange = onToggleDeviceFrame,
                )

                if (isMobileViewport && EditorCapability.SCREEN_PRESETS in spec.capabilities) {
                    val allowedPresets = ScreenPreset.entries.filter {
                        it.preferredDevice == null || it.preferredDevice == display.viewport
                    }
                    KlickDropdown(
                        options = allowedPresets,
                        selectedOption = if (display.screenPreset in allowedPresets) display.screenPreset else ScreenPreset.DEFAULT,
                        onOptionSelected = { preset -> onUpdateDisplay { it.copy(screenPreset = preset) } },
                        label = stringResource(R.string.fd_screen_preset),
                        optionLabel = { presetLabel(it) },
                    )
                    if (display.screenPreset == ScreenPreset.CUSTOM) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KlickTextField(
                                value = display.customWidth.toString(),
                                onValueChange = { raw ->
                                    raw.toIntOrNull()?.let { w -> onUpdateDisplay { it.copy(customWidth = w) } }
                                },
                                label = stringResource(R.string.fd_width_dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            KlickTextField(
                                value = display.customHeight.toString(),
                                onValueChange = { raw ->
                                    raw.toIntOrNull()?.let { h -> onUpdateDisplay { it.copy(customHeight = h) } }
                                },
                                label = stringResource(R.string.fd_height_dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        if (isMobileViewport && EditorCapability.STATUS_BAR in spec.capabilities) {
            KlickExpandableCard(
                title = stringResource(R.string.fd_sec_status_bar),
                expanded = statusExpanded,
                onExpandedChange = { statusExpanded = it },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorSwitchRow(
                        label = stringResource(R.string.fd_hide_status_bar),
                        checked = display.hideStatusBar,
                        onCheckedChange = { hide -> onUpdateDisplay { it.copy(hideStatusBar = hide) } },
                    )

                    if (!display.hideStatusBar) {
                        if (display.viewport == ViewportMode.ANDROID) {
                            KlickDropdown(
                                options = AndroidBrand.entries,
                                selectedOption = display.androidBrand,
                                onOptionSelected = { brand -> onUpdateDisplay { it.copy(androidBrand = brand) } },
                                label = stringResource(R.string.fd_android_brand),
                                optionLabel = {
                                    val s = AndroidBrandSpecs.of(it)
                                    "${s.label} (${s.osLabel})"
                                },
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KlickTextField(
                                value = display.statusBar.clockTime,
                                onValueChange = { t -> onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(clockTime = t.take(8))) } },
                                label = stringResource(R.string.fd_clock_time),
                                placeholder = "09:41",
                                modifier = Modifier.weight(1f),
                            )
                            KlickDropdown(
                                options = NetworkType.entries,
                                selectedOption = display.statusBar.networkType,
                                onOptionSelected = { net -> onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(networkType = net)) } },
                                label = stringResource(R.string.fd_network_type),
                                optionLabel = { networkDisplayName(it) },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        EditorSwitchRow(
                            label = stringResource(R.string.fd_24_hour_clock),
                            checked = display.statusBar.is24Hour,
                            onCheckedChange = { h24 -> onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(is24Hour = h24)) } },
                        )

                        EditorSwitchRow(
                            label = stringResource(R.string.fd_dual_sim),
                            checked = display.statusBar.dualSim,
                            onCheckedChange = { dual -> onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(dualSim = dual)) } },
                        )

                        KlickLabeledSlider(
                            label = stringResource(R.string.fd_sim1_signal),
                            value = display.statusBar.sim1Signal.toFloat(),
                            onValueChange = { v -> onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(sim1Signal = v.roundToInt())) } },
                            valueRange = 0f..4f,
                            steps = 3,
                            valueFormatter = { "${it.roundToInt()}/4" },
                        )

                        if (display.statusBar.dualSim) {
                            KlickLabeledSlider(
                                label = stringResource(R.string.fd_sim2_signal),
                                value = display.statusBar.sim2Signal.toFloat(),
                                onValueChange = { v -> onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(sim2Signal = v.roundToInt())) } },
                                valueRange = 0f..4f,
                                steps = 3,
                                valueFormatter = { "${it.roundToInt()}/4" },
                            )
                        }

                        KlickLabeledSlider(
                            label = stringResource(R.string.fd_battery_percent),
                            value = display.statusBar.batteryPercent.toFloat(),
                            onValueChange = { v -> onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(batteryPercent = v.roundToInt())) } },
                            valueRange = 0f..100f,
                            valueFormatter = { "${it.roundToInt()}%" },
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            KlickChip(
                                label = stringResource(R.string.fd_show_battery_percent),
                                selected = display.statusBar.showBatteryPercent,
                                onClick = { onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(showBatteryPercent = !it.statusBar.showBatteryPercent)) } },
                            )
                            KlickChip(
                                label = stringResource(R.string.fd_charging),
                                selected = display.statusBar.isCharging,
                                onClick = { onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(isCharging = !it.statusBar.isCharging)) } },
                            )
                            KlickChip(
                                label = stringResource(R.string.fd_location_icon),
                                selected = display.statusBar.showLocation,
                                onClick = { onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(showLocation = !it.statusBar.showLocation)) } },
                            )
                            KlickChip(
                                label = stringResource(R.string.fd_silent_icon),
                                selected = display.statusBar.showSilent,
                                onClick = { onUpdateDisplay { it.copy(statusBar = it.statusBar.copy(showSilent = !it.statusBar.showSilent)) } },
                            )
                        }
                    }
                }
            }
        }

        if (EditorCapability.HIDE_FOOTER in spec.capabilities || EditorCapability.VIRTUAL_KEYBOARD in spec.capabilities) {
            KlickExpandableCard(
                title = stringResource(R.string.fd_sec_footer_keyboard),
                expanded = footerExpanded,
                onExpandedChange = { footerExpanded = it },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorSwitchRow(
                        label = stringResource(R.string.fd_hide_footer),
                        checked = display.hideFooter,
                        onCheckedChange = { hide -> onUpdateDisplay { it.copy(hideFooter = hide) } },
                    )
                    if (isMobileViewport && !display.hideFooter && EditorCapability.VIRTUAL_KEYBOARD in spec.capabilities) {
                        EditorSwitchRow(
                            label = stringResource(R.string.fd_show_keyboard),
                            checked = display.showKeyboard,
                            onCheckedChange = { kb -> onUpdateDisplay { it.copy(showKeyboard = kb) } },
                        )
                        if (display.showKeyboard) {
                            KlickTextField(
                                value = display.keyboardDraft,
                                onValueChange = { draft -> onUpdateDisplay { it.copy(keyboardDraft = draft) } },
                                label = stringResource(R.string.fd_keyboard_draft),
                                placeholder = stringResource(R.string.fd_keyboard_draft_hint),
                            )
                        }
                    }
                }
            }
        }

        if (EditorCapability.FONT_SETTINGS in spec.capabilities) {
            KlickExpandableCard(
                title = stringResource(R.string.fd_sec_typography),
                expanded = fontExpanded,
                onExpandedChange = { fontExpanded = it },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val defaultFontLabel = stringResource(R.string.fd_font_default)
                    KlickDropdown(
                        options = CanvasFontFamily.entries,
                        selectedOption = display.fontFamily,
                        onOptionSelected = { ff -> onUpdateDisplay { it.copy(fontFamily = ff) } },
                        label = stringResource(R.string.fd_font_family),
                        optionLabel = {
                            when (it) {
                                CanvasFontFamily.DEFAULT -> defaultFontLabel
                                CanvasFontFamily.SYSTEM -> "System"
                                CanvasFontFamily.SANS_SERIF -> "Sans Serif"
                                CanvasFontFamily.SERIF -> "Serif"
                                CanvasFontFamily.MONOSPACE -> "Monospace"
                            }
                        },
                    )
                    KlickLabeledSlider(
                        label = stringResource(R.string.fd_font_size),
                        value = display.fontSizePx.toFloat(),
                        onValueChange = { sz -> onUpdateDisplay { it.copy(fontSizePx = sz.roundToInt()) } },
                        valueRange = 10f..25f,
                        steps = 14,
                        valueFormatter = { "${it.roundToInt()}px" },
                    )
                }
            }
        }
    }
}

private fun presetLabel(preset: ScreenPreset): String = when (preset) {
    ScreenPreset.DEFAULT -> "Default"
    ScreenPreset.IPHONE_15 -> "iPhone 15 / 14 (390×844)"
    ScreenPreset.IPHONE_15_PRO -> "iPhone 15 Pro (393×852)"
    ScreenPreset.IPHONE_15_PRO_MAX -> "iPhone 15 Pro Max (430×932)"
    ScreenPreset.IPHONE_X -> "iPhone X / 11 Pro (375×812)"
    ScreenPreset.IPHONE_SE -> "iPhone SE (375×667)"
    ScreenPreset.GALAXY_S24 -> "Galaxy S24 (360×780)"
    ScreenPreset.PIXEL_8 -> "Pixel 8 (412×915)"
    ScreenPreset.GALAXY_A54 -> "Galaxy A54 (384×854)"
    ScreenPreset.ANDROID_800 -> "Android (360×800)"
    ScreenPreset.CUSTOM -> "Custom"
}

private fun networkDisplayName(type: NetworkType): String = when (type) {
    NetworkType.FIVE_G -> "5G"
    NetworkType.FIVE_G_PLUS -> "5G+"
    NetworkType.FOUR_G -> "4G / LTE"
    NetworkType.THREE_G -> "3G / H+"
    NetworkType.TWO_G -> "2G / E"
    NetworkType.WIFI -> "Wi-Fi"
    NetworkType.AIRPLANE -> "Airplane"
    NetworkType.NONE -> "None"
}
