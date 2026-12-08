package com.nanami.koishi.feature.tools.noise_meter.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.nanami.klickui.components.composite.KlickStatCard
import com.nanami.klickui.theme.KlickAccent

@Composable
fun NoiseStatCard(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: KlickAccent = KlickAccent.Yellow
) {
    KlickStatCard(
        title = label,
        value = value,
        unit = unit.ifBlank { null },
        icon = icon,
        accent = accent,
        modifier = modifier
    )
}
