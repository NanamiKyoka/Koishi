package com.nanami.koishi.feature.tools.device_info.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.device_info.engine.CpuCoreFrequency
import com.nanami.koishi.feature.tools.device_info.engine.DeviceInfoParsers

@Composable
fun CpuCoreFrequencyCard(
    cores: List<CpuCoreFrequency>,
    modifier: Modifier = Modifier
) {
    if (cores.isEmpty()) return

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
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KlickText(
                    text = stringResource(R.string.device_info_cpu_frequencies),
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickStatusBadge(
                    text = stringResource(R.string.device_info_cpu_cores_format, cores.size),
                    accent = KlickAccent.Purple
                )
            }

            KlickDivider()

            cores.forEach { core ->
                val curText = core.currentKhz?.let(DeviceInfoParsers::formatFrequencyKhz) ?: "--"
                val rangeText = buildString {
                    val minText = core.minKhz?.let(DeviceInfoParsers::formatFrequencyKhz)
                    val maxText = core.maxKhz?.let(DeviceInfoParsers::formatFrequencyKhz)
                    if (minText != null && maxText != null) {
                        append("$minText – $maxText")
                    } else if (maxText != null) {
                        append("max $maxText")
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        KlickText(
                            text = stringResource(R.string.device_info_core_label, core.coreIndex),
                            style = KlickTextStyle.LabelMedium,
                            fontFamily = FontFamily.Monospace,
                            muted = true
                        )
                        Spacer(modifier = Modifier.width(spacing.gutterSm))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            if (rangeText.isNotEmpty()) {
                                KlickText(
                                    text = rangeText,
                                    style = KlickTextStyle.LabelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    muted = true,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(spacing.gutterSm))
                            }
                            KlickText(
                                text = curText,
                                style = KlickTextStyle.LabelLarge,
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum",
                                color = colors.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    KlickProgressBar(
                        progress = core.progressRatio,
                        accent = KlickAccent.Purple,
                        height = 9.dp,
                        shadowEnabled = false
                    )
                }
            }
        }
    }
}
