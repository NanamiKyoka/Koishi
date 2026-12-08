package com.nanami.koishi.feature.tools.bmi_calculator.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.feature.tools.bmi_calculator.engine.BmiCategory

@Immutable
data class BmiBandColors(
    val underweight: Color,
    val normal: Color,
    val overweight: Color,
    val obese: Color,
    val underweightText: Color,
    val normalText: Color,
    val overweightText: Color,
    val obeseText: Color
) {
    fun of(category: BmiCategory): Color = when (category) {
        BmiCategory.UNDERWEIGHT -> underweight
        BmiCategory.NORMAL -> normal
        BmiCategory.OVERWEIGHT -> overweight
        BmiCategory.OBESE -> obese
    }

    fun textOf(category: BmiCategory): Color = when (category) {
        BmiCategory.UNDERWEIGHT -> underweightText
        BmiCategory.NORMAL -> normalText
        BmiCategory.OVERWEIGHT -> overweightText
        BmiCategory.OBESE -> obeseText
    }
}

fun BmiCategory.toKlickAccent(): KlickAccent = when (this) {
    BmiCategory.UNDERWEIGHT -> KlickAccent.Blue
    BmiCategory.NORMAL -> KlickAccent.Mint
    BmiCategory.OVERWEIGHT -> KlickAccent.Yellow
    BmiCategory.OBESE -> KlickAccent.Coral
}

@Composable
fun rememberBmiBandColors(): BmiBandColors {
    val colors = KlickTheme.colors
    return remember(colors) {
        if (!colors.isDark) {
            BmiBandColors(
                underweight = colors.accents.blue,
                normal = colors.accents.mint,
                overweight = colors.accents.yellow,
                obese = colors.accents.coral,
                underweightText = Color(0xFF2563EB),
                normalText = Color(0xFF0F766E),
                overweightText = Color(0xFFB45309),
                obeseText = Color(0xFFDC2626)
            )
        } else {
            BmiBandColors(
                underweight = colors.accents.blue,
                normal = colors.accents.mint,
                overweight = colors.accents.yellow,
                obese = colors.accents.coral,
                underweightText = colors.accents.blue,
                normalText = colors.accents.mint,
                overweightText = colors.accents.yellow,
                obeseText = colors.accents.coral
            )
        }
    }
}
