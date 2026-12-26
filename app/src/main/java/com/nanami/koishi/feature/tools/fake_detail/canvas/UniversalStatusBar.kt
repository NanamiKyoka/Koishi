package com.nanami.koishi.feature.tools.fake_detail.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.koishi.feature.tools.fake_detail.core.model.DisplaySettings
import com.nanami.koishi.feature.tools.fake_detail.core.model.NetworkType
import com.nanami.koishi.feature.tools.fake_detail.core.model.StatusBarConfig
import com.nanami.koishi.feature.tools.fake_detail.core.model.TopCutoutStyle
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode
import com.nanami.koishi.feature.tools.fake_detail.core.storage.FakeDetailTimeUtils

@Composable
fun UniversalStatusBar(
    display: DisplaySettings,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    if (display.hideStatusBar || display.viewport == ViewportMode.DESKTOP) return

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .then(clickModifier),
    ) {
        when (display.viewport) {
            ViewportMode.IOS -> IosStatusBarRow(
                config = display.statusBar,
                cutout = display.screenPreset.topCutout,
                contentColor = contentColor,
                inverseColor = backgroundColor,
            )
            ViewportMode.ANDROID -> AndroidStatusBarRow(
                config = display.statusBar,
                brandSpec = AndroidBrandSpecs.of(display.androidBrand),
                contentColor = contentColor,
                inverseColor = backgroundColor,
            )
            ViewportMode.DESKTOP -> Unit
        }
    }
}

@Composable
private fun IosStatusBarRow(
    config: StatusBarConfig,
    cutout: TopCutoutStyle,
    contentColor: Color,
    inverseColor: Color,
) {
    val timeLabel = FakeDetailTimeUtils.formatStatusBarClock(config.clockTime, config.is24Hour)
    val heightDp = if (cutout == TopCutoutStyle.NONE) 28.dp else 44.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp)
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BasicText(
                text = timeLabel,
                style = TextStyle(
                    color = contentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                ),
            )
            if (config.showLocation) {
                LocationArrowIcon(tint = contentColor, modifier = Modifier.size(11.dp))
            }
            if (config.showSilent) {
                SilentBellIcon(tint = contentColor, modifier = Modifier.size(11.dp))
            }
        }

        if (cutout == TopCutoutStyle.ISLAND) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(width = 96.dp, height = 26.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A0A0A)),
            )
        } else if (cutout == TopCutoutStyle.NOTCH) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 132.dp, height = 24.dp)
                    .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                    .background(Color(0xFF0A0A0A)),
            )
        }

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (config.networkType == NetworkType.AIRPLANE) {
                AirplaneIcon(tint = contentColor, modifier = Modifier.size(14.dp))
            } else {
                IosSignalGlyph(
                    sim1 = config.sim1Signal,
                    sim2 = if (config.dualSim) config.sim2Signal else null,
                    tint = contentColor,
                )
                IosNetworkBadge(networkType = config.networkType, tint = contentColor)
            }
            IosBatteryGlyph(
                percent = config.batteryPercent.coerceIn(0, 100),
                showPercent = config.showBatteryPercent,
                charging = config.isCharging,
                tint = contentColor,
                inverseColor = inverseColor,
            )
        }
    }
}

@Composable
private fun AndroidStatusBarRow(
    config: StatusBarConfig,
    brandSpec: AndroidBrandSpec,
    contentColor: Color,
    inverseColor: Color,
) {
    val timeLabel = FakeDetailTimeUtils.formatClock(config.clockTime, config.is24Hour)
    val fontWeight = when {
        brandSpec.clockWeight >= 600 -> FontWeight.SemiBold
        brandSpec.clockWeight >= 500 -> FontWeight.Medium
        else -> FontWeight.Normal
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(
            text = timeLabel,
            style = TextStyle(
                color = contentColor,
                fontSize = brandSpec.clockSizeSp.sp,
                fontWeight = fontWeight,
            ),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(brandSpec.itemGapDp.dp),
        ) {
            if (config.showLocation) {
                LocationArrowIcon(tint = contentColor, modifier = Modifier.size(11.dp))
            }
            if (config.showSilent) {
                SilentBellIcon(tint = contentColor, modifier = Modifier.size(11.dp))
            }
            if (config.networkType == NetworkType.AIRPLANE) {
                AirplaneIcon(tint = contentColor, modifier = Modifier.size(13.dp))
            } else {
                if (config.networkType == NetworkType.WIFI) {
                    WifiIcon(
                        tint = contentColor,
                        arcs = brandSpec.wifiShape == WifiShape.ARCS,
                        modifier = Modifier.size(brandSpec.wifiSizeDp.dp),
                    )
                } else if (config.networkType != NetworkType.NONE) {
                    BasicText(
                        text = networkLabel(config.networkType, androidStyle = true),
                        style = TextStyle(
                            color = contentColor,
                            fontSize = brandSpec.netSizeSp.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                AndroidSignalGlyph(
                    level = config.sim1Signal,
                    spec = brandSpec,
                    tint = contentColor,
                )
                if (config.dualSim) {
                    AndroidSignalGlyph(
                        level = config.sim2Signal,
                        spec = brandSpec,
                        tint = contentColor,
                    )
                }
            }
            AndroidBatteryGlyph(
                percent = config.batteryPercent.coerceIn(0, 100),
                showPercent = config.showBatteryPercent,
                charging = config.isCharging,
                spec = brandSpec,
                tint = contentColor,
                inverseColor = inverseColor,
            )
        }
    }
}

@Composable
private fun IosSignalGlyph(
    sim1: Int,
    sim2: Int?,
    tint: Color,
) {
    val active1 = sim1.coerceIn(0, 4)
    val active2 = sim2?.coerceIn(0, 4)
    Canvas(modifier = Modifier.size(width = 17.dp, height = 12.dp)) {
        val barW = size.width / 6.2f
        val gap = (size.width - barW * 4f) / 3f
        val fractions = floatArrayOf(0.36f, 0.54f, 0.74f, 1.0f)
        if (active2 == null) {
            for (i in 0 until 4) {
                val h = size.height * fractions[i]
                drawRoundRect(
                    color = if (i < active1) tint else tint.copy(alpha = 0.28f),
                    topLeft = Offset(i * (barW + gap), size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
            }
        } else {
            val topH = size.height * 0.65f
            for (i in 0 until 4) {
                val h = topH * fractions[i]
                drawRoundRect(
                    color = if (i < active1) tint else tint.copy(alpha = 0.28f),
                    topLeft = Offset(i * (barW + gap), topH - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
                drawCircle(
                    color = if (i < active2) tint else tint.copy(alpha = 0.28f),
                    radius = barW * 0.48f,
                    center = Offset(i * (barW + gap) + barW / 2f, size.height - barW * 0.5f),
                )
            }
        }
    }
}

@Composable
private fun IosNetworkBadge(networkType: NetworkType, tint: Color) {
    when (networkType) {
        NetworkType.WIFI -> WifiIcon(tint = tint, arcs = false, modifier = Modifier.size(14.dp))
        NetworkType.NONE, NetworkType.AIRPLANE -> Unit
        else -> BasicText(
            text = networkLabel(networkType, androidStyle = false),
            style = TextStyle(
                color = tint,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}

@Composable
private fun IosBatteryGlyph(
    percent: Int,
    showPercent: Boolean,
    charging: Boolean,
    tint: Color,
    inverseColor: Color,
) {
    val fillColor = when {
        charging -> Color(0xFF34C759)
        percent <= 20 -> Color(0xFFFF3B30)
        else -> tint
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(width = 25.dp, height = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val bodyW = size.width - 2.5.dp.toPx()
                val bodyH = size.height
                val radius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                if (showPercent) {
                    drawRoundRect(
                        color = tint.copy(alpha = 0.28f),
                        size = Size(bodyW, bodyH),
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = fillColor,
                        size = Size(bodyW * (percent / 100f), bodyH),
                        cornerRadius = radius,
                    )
                } else {
                    drawRoundRect(
                        color = tint.copy(alpha = 0.45f),
                        size = Size(bodyW, bodyH),
                        cornerRadius = radius,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    val pad = 1.6.dp.toPx()
                    val innerW = (bodyW - pad * 2f).coerceAtLeast(0f) * (percent / 100f)
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(pad, pad),
                        size = Size(innerW, (bodyH - pad * 2f).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
                drawRoundRect(
                    color = tint.copy(alpha = 0.45f),
                    topLeft = Offset(bodyW + 1.dp.toPx(), bodyH * 0.32f),
                    size = Size(1.5.dp.toPx(), bodyH * 0.36f),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                )
            }
            if (showPercent) {
                BasicText(
                    text = if (charging && percent < 100) "$percent⚡" else "$percent",
                    style = TextStyle(
                        color = if (charging || percent <= 20) Color.White else inverseColor,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    modifier = Modifier.padding(end = 2.dp),
                )
            } else if (charging) {
                BasicText(
                    text = "⚡",
                    style = TextStyle(color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(end = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun AndroidSignalGlyph(
    level: Int,
    spec: AndroidBrandSpec,
    tint: Color,
) {
    val active = level.coerceIn(0, 4)
    if (spec.signalShape == SignalShape.TRIANGLE) {
        Canvas(modifier = Modifier.size(width = 13.dp, height = spec.signalHeightDp.dp)) {
            val fullPath = Path().apply {
                moveTo(0f, size.height)
                lineTo(size.width, size.height)
                lineTo(size.width, 0f)
                close()
            }
            drawPath(fullPath, color = tint.copy(alpha = 0.25f))
            val frac = active / 4f
            if (frac > 0f) {
                val fillW = size.width * frac
                val fillH = size.height * frac
                val activePath = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(fillW, size.height)
                    lineTo(fillW, size.height - fillH)
                    close()
                }
                drawPath(activePath, color = tint)
            }
        }
    } else {
        val totalW = spec.signalBarWidthDp * 4 + spec.signalGapDp * 3
        Canvas(modifier = Modifier.size(width = totalW.dp, height = spec.signalHeightDp.dp)) {
            val barW = spec.signalBarWidthDp.dp.toPx()
            val gap = spec.signalGapDp.dp.toPx()
            val r = spec.signalRadiusDp.dp.toPx()
            val heights = floatArrayOf(0.35f, 0.55f, 0.78f, 1.0f)
            for (i in 0 until 4) {
                val h = size.height * heights[i]
                drawRoundRect(
                    color = if (i < active) tint else tint.copy(alpha = 0.28f),
                    topLeft = Offset(i * (barW + gap), size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(r, r),
                )
            }
        }
    }
}

@Composable
private fun AndroidBatteryGlyph(
    percent: Int,
    showPercent: Boolean,
    charging: Boolean,
    spec: AndroidBrandSpec,
    tint: Color,
    inverseColor: Color,
) {
    val fillColor = when {
        charging -> Color(0xFF2EBD59)
        percent <= 20 -> Color(0xFFE53935)
        else -> tint
    }

    when (spec.batteryLayout) {
        BatteryLayout.INSIDE -> {
            Box(
                modifier = Modifier.size(width = (spec.batteryWidthDp + 2f).dp, height = spec.batteryHeightDp.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val bodyW = size.width - 2.dp.toPx()
                    val r = spec.batteryRadiusDp.dp.toPx()
                    drawRoundRect(
                        color = tint.copy(alpha = spec.fillAlpha.coerceAtMost(0.45f)),
                        size = Size(bodyW, size.height),
                        cornerRadius = CornerRadius(r, r),
                    )
                    drawRoundRect(
                        color = fillColor,
                        size = Size(bodyW * (percent / 100f), size.height),
                        cornerRadius = CornerRadius(r, r),
                    )
                    drawRoundRect(
                        color = tint.copy(alpha = 0.5f),
                        topLeft = Offset(bodyW + 0.8.dp.toPx(), size.height * 0.3f),
                        size = Size(1.2.dp.toPx(), size.height * 0.4f),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                    )
                }
                if (showPercent) {
                    BasicText(
                        text = if (charging) "$percent⚡" else "$percent",
                        style = TextStyle(
                            color = if (charging || percent <= 20) Color.White else inverseColor,
                            fontSize = spec.batteryTextSp.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier.padding(end = 1.5.dp),
                    )
                }
            }
        }

        BatteryLayout.VERTICAL -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (showPercent) {
                    BasicText(
                        text = "$percent%",
                        style = TextStyle(color = tint, fontSize = spec.batteryTextSp.sp, fontWeight = FontWeight.Medium),
                    )
                }
                Canvas(modifier = Modifier.size(width = spec.batteryWidthDp.dp, height = spec.batteryHeightDp.dp)) {
                    val capH = 1.5.dp.toPx()
                    val bodyH = size.height - capH - 0.5.dp.toPx()
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(size.width * 0.25f, 0f),
                        size = Size(size.width * 0.5f, capH),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                    )
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(0f, capH + 0.5.dp.toPx()),
                        size = Size(size.width, bodyH),
                        cornerRadius = CornerRadius(spec.batteryRadiusDp.dp.toPx(), spec.batteryRadiusDp.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    val pad = 1.4.dp.toPx()
                    val fillH = (bodyH - pad * 2f).coerceAtLeast(0f) * (percent / 100f)
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(pad, capH + 0.5.dp.toPx() + bodyH - pad - fillH),
                        size = Size((size.width - pad * 2f).coerceAtLeast(0f), fillH),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                    )
                }
            }
        }

        BatteryLayout.OUTSIDE -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (showPercent) {
                    BasicText(
                        text = "$percent%",
                        style = TextStyle(color = tint, fontSize = spec.batteryTextSp.sp, fontWeight = FontWeight.Medium),
                    )
                }
                Canvas(modifier = Modifier.size(width = (spec.batteryWidthDp + 2f).dp, height = spec.batteryHeightDp.dp)) {
                    val bodyW = size.width - 2.dp.toPx()
                    val r = spec.batteryRadiusDp.dp.toPx()
                    drawRoundRect(
                        color = tint,
                        size = Size(bodyW, size.height),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    val pad = 1.5.dp.toPx()
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(pad, pad),
                        size = Size((bodyW - pad * 2f).coerceAtLeast(0f) * (percent / 100f), (size.height - pad * 2f).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                    )
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(bodyW + 0.8.dp.toPx(), size.height * 0.28f),
                        size = Size(1.2.dp.toPx(), size.height * 0.44f),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                    )
                }
                if (charging) {
                    BasicText(
                        text = "⚡",
                        style = TextStyle(color = fillColor, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun WifiIcon(tint: Color, arcs: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.85f
        val stroke = Stroke(width = if (arcs) size.width * 0.11f else size.width * 0.13f, cap = StrokeCap.Round)
        drawCircle(color = tint, radius = size.width * 0.08f, center = Offset(cx, cy))
        val radii = floatArrayOf(size.width * 0.27f, size.width * 0.46f, size.width * 0.65f)
        radii.forEach { r ->
            drawArc(
                color = tint,
                startAngle = -135f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = stroke,
            )
        }
    }
}

@Composable
private fun LocationArrowIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.9f, size.height * 0.1f)
            lineTo(size.width * 0.1f, size.height * 0.48f)
            lineTo(size.width * 0.48f, size.height * 0.54f)
            lineTo(size.width * 0.55f, size.height * 0.92f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
private fun SilentBellIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = tint, radius = size.width * 0.26f, center = Offset(size.width * 0.5f, size.height * 0.48f))
        drawLine(
            color = tint,
            start = Offset(size.width * 0.15f, size.height * 0.15f),
            end = Offset(size.width * 0.85f, size.height * 0.85f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun AirplaneIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.95f, h * 0.5f)
            lineTo(w * 0.62f, h * 0.42f)
            lineTo(w * 0.38f, h * 0.08f)
            lineTo(w * 0.28f, h * 0.08f)
            lineTo(w * 0.42f, h * 0.42f)
            lineTo(w * 0.18f, h * 0.44f)
            lineTo(w * 0.08f, h * 0.28f)
            lineTo(w * 0.02f, h * 0.28f)
            lineTo(w * 0.08f, h * 0.5f)
            lineTo(w * 0.02f, h * 0.72f)
            lineTo(w * 0.08f, h * 0.72f)
            lineTo(w * 0.18f, h * 0.56f)
            lineTo(w * 0.42f, h * 0.58f)
            lineTo(w * 0.28f, h * 0.92f)
            lineTo(w * 0.38f, h * 0.92f)
            lineTo(w * 0.62f, h * 0.58f)
            close()
        }
        drawPath(path, color = tint)
    }
}

private fun networkLabel(type: NetworkType, androidStyle: Boolean): String = when (type) {
    NetworkType.FIVE_G -> "5G"
    NetworkType.FIVE_G_PLUS -> "5G+"
    NetworkType.FOUR_G -> if (androidStyle) "LTE" else "4G"
    NetworkType.THREE_G -> if (androidStyle) "H+" else "3G"
    NetworkType.TWO_G -> if (androidStyle) "E" else "2G"
    NetworkType.WIFI, NetworkType.AIRPLANE, NetworkType.NONE -> ""
}

@Composable
fun VirtualKeyboardOverlay(
    isIos: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFD1D4D9)
    val keyBg = if (isDark) Color(0xFF424245) else Color.White
    val specialKeyBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFAEB3BC)
    val ink = if (isDark) Color.White else Color(0xFF111111)
    val rows = listOf(
        listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
        listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
        listOf("⇧", "Z", "X", "C", "V", "B", "N", "M", "⌫"),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bg)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEachIndexed { rowIdx, keys ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (rowIdx == 1) 14.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                keys.forEach { label ->
                    val isSpecial = label == "⇧" || label == "⌫"
                    Box(
                        modifier = Modifier
                            .weight(if (isSpecial) 1.35f else 1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(if (isIos) 5.dp else 6.dp))
                            .background(if (isSpecial) specialKeyBg else keyBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = label,
                            style = TextStyle(color = ink, fontSize = 15.sp, fontWeight = FontWeight.Normal),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1.4f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(specialKeyBg),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("123", style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            }
            Box(
                modifier = Modifier
                    .weight(4.5f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(keyBg),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = if (isIos) "space" else "English",
                    style = TextStyle(color = ink.copy(alpha = 0.7f), fontSize = 13.sp),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1.6f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (isIos) Color(0xFF007AFF) else Color(0xFF1A73E8)),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("Send", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(120.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ink.copy(alpha = 0.55f)),
        )
    }
}
