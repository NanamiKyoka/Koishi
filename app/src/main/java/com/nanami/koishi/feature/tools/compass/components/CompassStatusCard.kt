package com.nanami.koishi.feature.tools.compass.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.nanami.klickui.components.display.KlickBanner
import com.nanami.klickui.components.display.KlickBannerTone
import com.nanami.koishi.R
import com.nanami.koishi.core.sensor.SensorAccuracy
import com.nanami.koishi.feature.tools.compass.CompassUiState

@Composable
fun CompassStatusCard(
    state: CompassUiState,
    modifier: Modifier = Modifier
) {
    val content = statusContent(state)
    KlickBanner(
        title = stringResource(content.titleRes),
        message = stringResource(content.messageRes),
        tone = content.tone,
        icon = content.icon,
        modifier = modifier
    )
}

private fun statusContent(state: CompassUiState): StatusContent = when {
    state.errorRes != null -> StatusContent(
        tone = KlickBannerTone.Error,
        titleRes = R.string.compass_status_error,
        messageRes = state.errorRes
    )

    state.frame.tiltDeg > 25.0 -> StatusContent(
        tone = KlickBannerTone.Warning,
        titleRes = R.string.compass_status_tilted,
        messageRes = R.string.compass_status_tilted_desc
    )

    state.frame.accuracy == SensorAccuracy.LOW ||
        state.frame.accuracy == SensorAccuracy.UNRELIABLE -> StatusContent(
        tone = KlickBannerTone.Warning,
        titleRes = R.string.compass_status_calibrate,
        messageRes = R.string.compass_status_calibrate_desc
    )

    state.frame.accuracy == SensorAccuracy.HIGH -> StatusContent(
        tone = KlickBannerTone.Success,
        titleRes = R.string.compass_status_ready,
        messageRes = R.string.compass_status_ready_desc
    )

    else -> StatusContent(
        tone = KlickBannerTone.Info,
        icon = Icons.Rounded.Explore,
        titleRes = R.string.compass_status_ready,
        messageRes = R.string.compass_status_ready_desc
    )
}

private data class StatusContent(
    val tone: KlickBannerTone,
    val titleRes: Int,
    val messageRes: Int,
    val icon: ImageVector? = null
)
