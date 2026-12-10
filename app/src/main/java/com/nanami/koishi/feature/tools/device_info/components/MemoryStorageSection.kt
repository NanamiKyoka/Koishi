package com.nanami.koishi.feature.tools.device_info.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.display.KlickKeyValueRow
import com.nanami.klickui.components.display.KlickKeyValueTable
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.device_info.engine.DeviceInfoParsers
import com.nanami.koishi.feature.tools.device_info.engine.MemorySnapshot
import com.nanami.koishi.feature.tools.device_info.engine.StorageSnapshot

@Composable
fun MemoryStorageSection(
    memory: MemorySnapshot,
    storage: StorageSnapshot,
    onCopyRow: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = KlickTheme.spacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
    ) {
        UsageOverviewBarCard(
            title = stringResource(R.string.device_info_ram_title),
            usedBytesText = DeviceInfoParsers.formatMemoryBytes(memory.usedBytes),
            totalBytesText = DeviceInfoParsers.formatMemoryBytes(memory.totalBytes),
            usedPercent = memory.usedPercent,
            accent = KlickAccent.Purple
        )

        KlickKeyValueTable(
            title = stringResource(R.string.device_info_ram_title),
            rows = listOf(
                KlickKeyValueRow(
                    key = stringResource(R.string.device_info_total),
                    value = DeviceInfoParsers.formatMemoryBytes(memory.totalBytes),
                    onCopy = { onCopyRow(DeviceInfoParsers.formatMemoryBytes(memory.totalBytes)) }
                ),
                KlickKeyValueRow(
                    key = stringResource(R.string.device_info_available),
                    value = DeviceInfoParsers.formatMemoryBytes(memory.availableBytes),
                    onCopy = { onCopyRow(DeviceInfoParsers.formatMemoryBytes(memory.availableBytes)) }
                ),
                KlickKeyValueRow(
                    key = stringResource(R.string.device_info_used),
                    value = "${DeviceInfoParsers.formatMemoryBytes(memory.usedBytes)} (${
                        stringResource(R.string.device_info_usage_percent_format, memory.usedPercent)
                    })"
                )
            )
        )

        UsageOverviewBarCard(
            title = stringResource(R.string.device_info_storage_title),
            usedBytesText = DeviceInfoParsers.formatStorageBytes(storage.usedBytes),
            totalBytesText = DeviceInfoParsers.formatStorageBytes(storage.totalBytes),
            usedPercent = storage.usedPercent,
            accent = KlickAccent.Mint
        )

        KlickKeyValueTable(
            title = stringResource(R.string.device_info_storage_title),
            rows = listOf(
                KlickKeyValueRow(
                    key = stringResource(R.string.device_info_total),
                    value = DeviceInfoParsers.formatStorageBytes(storage.totalBytes),
                    onCopy = { onCopyRow(DeviceInfoParsers.formatStorageBytes(storage.totalBytes)) }
                ),
                KlickKeyValueRow(
                    key = stringResource(R.string.device_info_available),
                    value = DeviceInfoParsers.formatStorageBytes(storage.availableBytes),
                    onCopy = { onCopyRow(DeviceInfoParsers.formatStorageBytes(storage.availableBytes)) }
                ),
                KlickKeyValueRow(
                    key = stringResource(R.string.device_info_used),
                    value = "${DeviceInfoParsers.formatStorageBytes(storage.usedBytes)} (${
                        stringResource(R.string.device_info_usage_percent_format, storage.usedPercent)
                    })"
                )
            )
        )
    }
}

@Composable
private fun UsageOverviewBarCard(
    title: String,
    usedBytesText: String,
    totalBytesText: String,
    usedPercent: Float,
    accent: KlickAccent,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        shadowEnabled = true,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KlickText(
                    text = title,
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickStatusBadge(
                    text = stringResource(R.string.device_info_usage_percent_format, usedPercent),
                    accent = accent
                )
            }

            KlickProgressBar(
                progress = (usedPercent / 100f).coerceIn(0f, 1f),
                accent = accent,
                height = 12.dp,
                shadowEnabled = false
            )

            KlickText(
                text = "$usedBytesText / $totalBytesText",
                style = KlickTextStyle.LabelMedium,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
                muted = true
            )
        }
    }
}
