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
import androidx.compose.ui.text.style.TextOverflow
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.device_info.engine.SensorInfoItem
import java.util.Locale

@Composable
fun SensorListItem(
    sensor: SensorInfoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val unknownText = stringResource(R.string.device_info_unknown)
    val vendorText = sensor.vendor.ifBlank { unknownText }
    val resolutionFormatted = formatSensorResolution(sensor.resolution)

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        shadowEnabled = true,
        onClick = onClick,
        contentPadding = PaddingValues(spacing.gutterMd)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KlickText(
                    text = sensor.name.ifBlank { unknownText },
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickStatusBadge(
                    text = sensor.typeName,
                    accent = KlickAccent.Purple
                )
            }

            KlickText(
                text = stringResource(R.string.device_info_sensor_vendor, vendorText),
                style = KlickTextStyle.BodyMedium,
                muted = true,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KlickText(
                    text = stringResource(R.string.device_info_sensor_power, sensor.powerMa),
                    style = KlickTextStyle.LabelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum",
                    muted = true
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickText(
                    text = stringResource(R.string.device_info_sensor_resolution, resolutionFormatted),
                    style = KlickTextStyle.LabelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum",
                    muted = true,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatSensorResolution(resolution: Float): String {
    if (resolution == 0f) return "0"
    return if (resolution >= 0.01f) {
        String.format(Locale.US, "%.4f", resolution).trimEnd('0').trimEnd('.')
    } else {
        String.format(Locale.US, "%.3e", resolution)
    }
}
