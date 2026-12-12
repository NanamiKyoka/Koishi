package com.nanami.koishi.feature.tools.metal_detector.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.metal_detector.engine.MagneticFieldLevel

@Composable
fun MagneticFieldLevel.color(): Color {
    val colors = KlickTheme.colors
    return when (this) {
        MagneticFieldLevel.NORMAL -> colors.accents.mint
        MagneticFieldLevel.ELEVATED -> colors.accents.yellow
        MagneticFieldLevel.ALERT -> colors.error
    }
}

fun MagneticFieldLevel.accent(): KlickAccent = when (this) {
    MagneticFieldLevel.NORMAL -> KlickAccent.Mint
    MagneticFieldLevel.ELEVATED -> KlickAccent.Yellow
    MagneticFieldLevel.ALERT -> KlickAccent.Coral
}

@StringRes
fun MagneticFieldLevel.labelRes(): Int = when (this) {
    MagneticFieldLevel.NORMAL -> R.string.metal_detector_status_normal
    MagneticFieldLevel.ELEVATED -> R.string.metal_detector_status_elevated
    MagneticFieldLevel.ALERT -> R.string.metal_detector_status_alert
}
