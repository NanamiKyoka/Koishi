package com.nanami.koishi.feature.tools.device_info.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickIcon
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.device_info.DeviceInfoUiState
import com.nanami.koishi.feature.tools.device_info.engine.BatteryChargeStatus
import com.nanami.koishi.feature.tools.device_info.engine.DeviceInfoParsers
import java.util.Locale

@Composable
fun DeviceOverviewCard(
    state: DeviceInfoUiState,
    onCopySummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val system = state.staticInfo.system
    val hardware = state.staticInfo.hardware
    val battery = state.dynamicMetrics.battery
    val memory = state.dynamicMetrics.memory

    val unknownText = stringResource(R.string.device_info_unknown)
    val deviceTitle = formatDeviceDisplayTitle(system.brand, system.model).ifBlank { unknownText }
    val androidLabel = if (system.androidVersion.isNotBlank() && system.apiLevel > 0) {
        stringResource(R.string.device_info_api_format, system.androidVersion, system.apiLevel)
    } else {
        unknownText
    }
    val socText = hardware.socModel.ifBlank { unknownText }
    val abiText = hardware.supportedAbis.firstOrNull().orEmpty().ifBlank { unknownText }

    val batteryValue = buildString {
        append(battery.levelPercent?.let { "$it%" } ?: "--")
        battery.temperatureCelsius?.let {
            append(String.format(Locale.US, " · %.1f°C", it))
        }
    }
    val ramValue = if (memory.totalBytes > 0L) {
        String.format(
            Locale.US,
            "%.0f%% · %s",
            memory.usedPercent,
            DeviceInfoParsers.formatMemoryBytes(memory.totalBytes)
        )
    } else {
        "--"
    }

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        shadowEnabled = true,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickIconBadge(
                    icon = Icons.Rounded.PhoneAndroid,
                    accent = KlickAccent.Purple,
                    size = 46.dp,
                    iconSize = 24.dp,
                    bordered = true
                )
                Spacer(modifier = Modifier.width(spacing.gutterMd))
                Column(modifier = Modifier.weight(1f)) {
                    KlickText(
                        text = deviceTitle,
                        style = KlickTextStyle.HeadlineMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    KlickText(
                        text = androidLabel,
                        style = KlickTextStyle.BodyMedium,
                        muted = true,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickStatusBadge(
                    text = abiText,
                    accent = KlickAccent.Purple
                )
            }

            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.surfaceSubtle,
                borderColor = colors.divider,
                shadowEnabled = false,
                contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    KlickText(
                        text = stringResource(R.string.device_info_overview_soc),
                        style = KlickTextStyle.LabelMedium,
                        muted = true
                    )
                    Spacer(modifier = Modifier.width(spacing.gutterSm))
                    KlickText(
                        text = socText,
                        style = KlickTextStyle.BodyMedium,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                OverviewMetricTile(
                    icon = if (battery.status == BatteryChargeStatus.CHARGING) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        Icons.Rounded.BatteryStd
                    },
                    label = stringResource(R.string.device_info_overview_battery),
                    value = batteryValue,
                    accent = if ((battery.levelPercent ?: 100) <= 15) KlickAccent.Coral else KlickAccent.Mint,
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricTile(
                    icon = Icons.Rounded.Memory,
                    label = stringResource(R.string.device_info_overview_ram),
                    value = ramValue,
                    accent = KlickAccent.Purple,
                    modifier = Modifier.weight(1f)
                )
            }

            KlickButton(
                text = stringResource(R.string.device_info_copy_summary),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Purple,
                leadingIcon = Icons.Rounded.ContentCopy,
                modifier = Modifier.fillMaxWidth(),
                onClick = onCopySummary
            )
        }
    }
}

@Composable
private fun OverviewMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: KlickAccent,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier,
        shape = KlickTheme.shapes.small,
        backgroundColor = colors.surfaceSubtle,
        borderColor = colors.divider,
        shadowEnabled = false,
        contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KlickIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent.resolve(colors),
                    modifier = Modifier.width(15.dp)
                )
                Spacer(modifier = Modifier.width(spacing.gutterXs))
                KlickText(
                    text = label,
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            KlickText(
                text = value,
                style = KlickTextStyle.LabelLarge,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun formatDeviceDisplayTitle(brand: String, model: String): String {
    val cleanBrand = brand.trim()
    val cleanModel = model.trim()
    if (cleanBrand.isEmpty()) return cleanModel
    if (cleanModel.isEmpty()) return cleanBrand
    if (cleanModel.startsWith(cleanBrand, ignoreCase = true)) return cleanModel
    return "$cleanBrand $cleanModel"
}
