package com.nanami.koishi.feature.tools.compass.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.sensor.SensorAccuracy
import com.nanami.koishi.feature.tools.compass.CompassUiState

@Composable
fun CompassStatusCard(
    state: CompassUiState,
    modifier: Modifier = Modifier
) {
    val content = statusContent(state)
    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = KlickTheme.colors.surface,
        contentPadding = PaddingValues(KlickTheme.spacing.gutterLg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd),
            verticalAlignment = Alignment.Top
        ) {
            KlickIconBadge(
                icon = content.icon,
                accent = content.accent,
                size = 38.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KlickText(
                    text = stringResource(content.titleRes),
                    style = KlickTextStyle.TitleMedium
                )
                KlickText(
                    text = stringResource(content.messageRes),
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
            }
        }
    }
}

private fun statusContent(state: CompassUiState): StatusContent = when {
    state.errorRes != null -> StatusContent(
        icon = Icons.Rounded.ErrorOutline,
        titleRes = R.string.compass_status_error,
        messageRes = state.errorRes,
        accent = KlickAccent.Coral
    )

    state.frame.tiltDeg > 25.0 -> StatusContent(
        icon = Icons.Rounded.WarningAmber,
        titleRes = R.string.compass_status_tilted,
        messageRes = R.string.compass_status_tilted_desc,
        accent = KlickAccent.Yellow
    )

    state.frame.accuracy == SensorAccuracy.LOW ||
        state.frame.accuracy == SensorAccuracy.UNRELIABLE -> StatusContent(
        icon = Icons.Rounded.WarningAmber,
        titleRes = R.string.compass_status_calibrate,
        messageRes = R.string.compass_status_calibrate_desc,
        accent = KlickAccent.Yellow
    )

    else -> StatusContent(
        icon = if (state.frame.accuracy == SensorAccuracy.HIGH) {
            Icons.Rounded.CheckCircle
        } else {
            Icons.Rounded.Explore
        },
        titleRes = R.string.compass_status_ready,
        messageRes = R.string.compass_status_ready_desc,
        accent = if (state.frame.accuracy == SensorAccuracy.HIGH) KlickAccent.Mint else KlickAccent.Purple
    )
}

private data class StatusContent(
    val icon: ImageVector,
    val titleRes: Int,
    val messageRes: Int,
    val accent: KlickAccent
)
