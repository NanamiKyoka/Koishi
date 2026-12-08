package com.nanami.koishi.core.designsystem.theme

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.nanami.klickui.theme.KlickAccentStyle
import com.nanami.klickui.theme.KlickThemeSpec

val isDynamicColorAvailable: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1

object KoishiThemeSpecs {
    val Koishi = KlickThemeSpec(
        brand = Color(0xFF8CD5A6),
        canvasTint = Color(0xFF8CD5A6),
        accentStyle = KlickAccentStyle.Standard,
    )

    val Catppuccin = KlickThemeSpec(
        brand = Color(0xFFCBA6F7),
        canvasTint = Color(0xFFCBA6F7),
        accentStyle = KlickAccentStyle.Soft,
    )

    val Nord = KlickThemeSpec(
        brand = Color(0xFF88C0D0),
        canvasTint = Color(0xFF88C0D0),
        accentStyle = KlickAccentStyle.Soft,
    )

    val TokyoNight = KlickThemeSpec(
        brand = Color(0xFF7AA2F7),
        canvasTint = Color(0xFF7AA2F7),
        accentStyle = KlickAccentStyle.Standard,
    )

    val Gruvbox = KlickThemeSpec(
        brand = Color(0xFFD79921),
        canvasTint = Color(0xFFD79921),
        accentStyle = KlickAccentStyle.Standard,
    )

    val RosePine = KlickThemeSpec(
        brand = Color(0xFFEBBCBA),
        canvasTint = Color(0xFFEBBCBA),
        accentStyle = KlickAccentStyle.Soft,
    )

    val Everforest = KlickThemeSpec(
        brand = Color(0xFFA7C080),
        canvasTint = Color(0xFFA7C080),
        accentStyle = KlickAccentStyle.Soft,
    )

    val Lavender = KlickThemeSpec(
        brand = Color(0xFFB57EDC),
        canvasTint = Color(0xFFB57EDC),
        accentStyle = KlickAccentStyle.Standard,
    )

    val Monochrome = KlickThemeSpec(
        brand = Color(0xFF1E1E1E),
        canvasTint = null,
        accentStyle = KlickAccentStyle.Monochrome,
    )

    fun monet(context: Context): KlickThemeSpec {
        val seed = extractSystemMonetSeed(context) ?: return Koishi
        return KlickThemeSpec(
            brand = seed,
            canvasTint = seed,
            accentStyle = KlickAccentStyle.Standard,
        )
    }

    fun forTheme(
        appTheme: AppTheme,
        context: Context? = null,
    ): KlickThemeSpec = when (appTheme) {
        AppTheme.KOISHI -> Koishi
        AppTheme.MONET -> context?.let(::monet) ?: Koishi
        AppTheme.CATPPUCCIN -> Catppuccin
        AppTheme.NORD -> Nord
        AppTheme.TOKYO_NIGHT -> TokyoNight
        AppTheme.GRUVBOX -> Gruvbox
        AppTheme.ROSE_PINE -> RosePine
        AppTheme.EVERFOREST -> Everforest
        AppTheme.LAVENDER -> Lavender
        AppTheme.MONOCHROME -> Monochrome
    }
}

fun AppTheme.toKlickThemeSpec(context: Context? = null): KlickThemeSpec =
    KoishiThemeSpecs.forTheme(appTheme = this, context = context)

private fun extractSystemMonetSeed(context: Context): Color? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val systemColor = runCatching {
            context.getColor(android.R.color.system_accent1_400)
        }.getOrNull()
        if (systemColor != null) return Color(systemColor)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        return runCatching {
            WallpaperManager.getInstance(context)
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                ?.primaryColor
                ?.toArgb()
                ?.let(::Color)
        }.getOrNull()
    }
    return null
}
