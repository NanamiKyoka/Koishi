package com.nanami.koishi.feature.tools.color_picker.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickSlider
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import kotlin.math.roundToInt

@Composable
fun MagnificationSheet(
    visible: Boolean,
    magnification: Float,
    onMagnificationChange: (Float) -> Unit,
    onDismissRequest: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.color_picker_zoom_title),
        subtitle = stringResource(R.string.color_picker_zoom_min_max)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickText(
                    text = stringResource(R.string.color_picker_zoom_min_max),
                    style = KlickTextStyle.LabelMedium,
                    muted = true
                )
                KlickStatusBadge(
                    text = stringResource(R.string.color_picker_zoom_current, magnification),
                    accent = KlickAccent.Coral
                )
            }

            KlickSlider(
                value = magnification,
                onValueChange = { onMagnificationChange((it * 10).roundToInt() / 10f) },
                valueRange = 1f..16f,
                steps = 14,
                activeTrackColor = colors.accents.coral
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
