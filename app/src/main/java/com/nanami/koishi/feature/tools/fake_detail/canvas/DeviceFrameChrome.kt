package com.nanami.koishi.feature.tools.fake_detail.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.nanami.koishi.feature.tools.fake_detail.core.model.CanvasFontFamily
import com.nanami.koishi.feature.tools.fake_detail.core.model.DisplaySettings
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode

fun resolveCanvasFontFamily(family: CanvasFontFamily, preferSerif: Boolean = false): FontFamily = when (family) {
    CanvasFontFamily.DEFAULT -> if (preferSerif) FontFamily.Serif else FontFamily.SansSerif
    CanvasFontFamily.SYSTEM -> FontFamily.Default
    CanvasFontFamily.SANS_SERIF -> FontFamily.SansSerif
    CanvasFontFamily.SERIF -> FontFamily.Serif
    CanvasFontFamily.MONOSPACE -> FontFamily.Monospace
}

@Composable
fun DeviceFrameChrome(
    display: DisplaySettings,
    showDeviceFrame: Boolean,
    isExportFullLength: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDesktop = display.viewport == ViewportMode.DESKTOP
    val outerCorner = when {
        !showDeviceFrame -> 0.dp
        isDesktop -> 14.dp
        display.viewport == ViewportMode.IOS -> 40.dp
        else -> 30.dp
    }
    val innerCorner = when {
        !showDeviceFrame -> 0.dp
        isDesktop -> 10.dp
        display.viewport == ViewportMode.IOS -> 32.dp
        else -> 22.dp
    }

    val (logicalW, logicalH) = display.resolvedLogicalSize()
    val bezelPadding = if (showDeviceFrame) (if (isDesktop) 6.dp else 10.dp) else 0.dp
    val bezelColor = if (display.isDark) Color(0xFF1F2124) else Color(0xFF141517)

    val sizeModifier = if (isExportFullLength) {
        Modifier.width(logicalW.dp)
    } else {
        Modifier
            .width(logicalW.dp)
            .height(logicalH.dp)
    }

    val baseDensity = LocalDensity.current
    val effectiveDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * display.resolvedFontScale(),
    )

    CompositionLocalProvider(LocalDensity provides effectiveDensity) {
        if (showDeviceFrame) {
            Box(
                modifier = modifier
                    .clip(RoundedCornerShape(outerCorner))
                    .background(bezelColor)
                    .border(1.5.dp, Color(0xFF3A3D42), RoundedCornerShape(outerCorner))
                    .padding(bezelPadding),
            ) {
                Box(
                    modifier = sizeModifier
                        .clip(RoundedCornerShape(innerCorner)),
                ) {
                    content()
                }
            }
        } else {
            Box(
                modifier = modifier.then(sizeModifier),
            ) {
                content()
            }
        }
    }
}

@Composable
fun ScaledPreviewStage(
    display: DisplaySettings,
    showDeviceFrame: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val (logicalW, logicalH) = display.resolvedLogicalSize()
    val extraBezel = if (showDeviceFrame) (if (display.viewport == ViewportMode.DESKTOP) 12f else 20f) else 0f
    val totalLogicalW = logicalW + extraBezel
    val totalLogicalH = logicalH + extraBezel

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val baseDensity = LocalDensity.current
        val availW = maxWidth.value.coerceAtLeast(100f)
        val availH = maxHeight.value.coerceAtLeast(100f)
        val fitScale = minOf(availW / totalLogicalW, availH / totalLogicalH).coerceIn(0.25f, 1.35f)
        val scaledDensity = Density(
            density = baseDensity.density * fitScale,
            fontScale = 1f,
        )

        CompositionLocalProvider(LocalDensity provides scaledDensity) {
            DeviceFrameChrome(
                display = display,
                showDeviceFrame = showDeviceFrame,
                isExportFullLength = false,
                content = content,
            )
        }
    }
}
