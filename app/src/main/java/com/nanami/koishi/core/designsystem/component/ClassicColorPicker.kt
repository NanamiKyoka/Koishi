package com.nanami.koishi.core.designsystem.component

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import kotlin.math.roundToInt

/**
 * 经典专业 2D 平面色板 (Classic 2D Area) + 单轴滑杆 (Hue & Alpha) + RGB/HEX 双向输入
 */
@Composable
fun ClassicColorPicker(
    initialColor: Color,
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val elevation = KlickTheme.elevation

    val initialHsv = remember(initialColor) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(initialColor.toArgb(), hsv)
        hsv
    }

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var alpha by remember { mutableFloatStateOf(initialColor.alpha) }

    val currentColor = remember(hue, saturation, value, alpha) {
        Color.hsv(hue.coerceIn(0f, 360f), saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f), alpha.coerceIn(0f, 1f))
    }

    LaunchedEffect(currentColor) {
        onColorChanged(currentColor)
    }

    var inputMode by remember { mutableIntStateOf(0) }
    var hexText by remember { mutableStateOf(formatHex(currentColor)) }
    var rText by remember { mutableStateOf((currentColor.red * 255).roundToInt().toString()) }
    var gText by remember { mutableStateOf((currentColor.green * 255).roundToInt().toString()) }
    var bText by remember { mutableStateOf((currentColor.blue * 255).roundToInt().toString()) }
    var aText by remember { mutableStateOf((currentColor.alpha * 100).roundToInt().toString()) }

    LaunchedEffect(currentColor) {
        val newHex = formatHex(currentColor)
        if (hexText.uppercase() != newHex.uppercase()) {
            hexText = newHex
        }
        rText = (currentColor.red * 255).roundToInt().toString()
        gText = (currentColor.green * 255).roundToInt().toString()
        bText = (currentColor.blue * 255).roundToInt().toString()
        aText = (currentColor.alpha * 100).roundToInt().toString()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ClassicColorArea2D(
            hue = hue,
            saturation = saturation,
            value = value,
            onSaturationValueChanged = { s, v ->
                saturation = s
                value = v
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(KlickTheme.shapes.medium)
                .border(elevation.borderWidth, colors.outline, KlickTheme.shapes.medium)
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickText(
                    text = stringResource(R.string.classic_color_picker_hue),
                    style = KlickTextStyle.LabelMedium,
                    color = colors.onSurface
                )
                KlickText(
                    text = "${hue.roundToInt()}°",
                    style = KlickTextStyle.LabelLarge,
                    color = colors.primary,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            ColorBarSlider(
                value = hue,
                valueRange = 0f..360f,
                onValueChange = { hue = it },
                trackBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Red,
                        Color.Yellow,
                        Color.Green,
                        Color.Cyan,
                        Color.Blue,
                        Color.Magenta,
                        Color.Red
                    )
                )
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickText(
                    text = stringResource(R.string.classic_color_picker_alpha),
                    style = KlickTextStyle.LabelMedium,
                    color = colors.onSurface
                )
                KlickText(
                    text = "${(alpha * 100).roundToInt()}%",
                    style = KlickTextStyle.LabelLarge,
                    color = colors.primary,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            ColorBarSlider(
                value = alpha,
                valueRange = 0f..1f,
                onValueChange = { alpha = it },
                isCheckerboard = true,
                trackBrush = Brush.horizontalGradient(
                    colors = listOf(
                        currentColor.copy(alpha = 0f),
                        currentColor.copy(alpha = 1f)
                    )
                )
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KlickSegmentedControl(
                options = listOf("HEX", "RGB"),
                selectedOption = if (inputMode == 0) "HEX" else "RGB",
                onOptionSelected = { selected ->
                    inputMode = if (selected == "HEX") 0 else 1
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (inputMode == 0) {
                KlickTextField(
                    value = hexText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isLetterOrDigit() || it == '#' }.take(9)
                        hexText = clean
                        val parsed = parseHexColor(clean)
                        if (parsed != null) {
                            val hsv = FloatArray(3)
                            AndroidColor.colorToHSV(parsed.toArgb(), hsv)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                            alpha = parsed.alpha
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.classic_color_picker_hex_label),
                    singleLine = true
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RgbChannelField(
                        label = "R",
                        value = rText,
                        modifier = Modifier.weight(1f)
                    ) { newR ->
                        rText = newR
                        newR.toIntOrNull()?.let { r ->
                            val validR = r.coerceIn(0, 255)
                            val g = gText.toIntOrNull()?.coerceIn(0, 255) ?: 0
                            val b = bText.toIntOrNull()?.coerceIn(0, 255) ?: 0
                            val color = Color(validR, g, b)
                            val hsv = FloatArray(3)
                            AndroidColor.colorToHSV(color.toArgb(), hsv)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                        }
                    }

                    RgbChannelField(
                        label = "G",
                        value = gText,
                        modifier = Modifier.weight(1f)
                    ) { newG ->
                        gText = newG
                        newG.toIntOrNull()?.let { g ->
                            val validG = g.coerceIn(0, 255)
                            val r = rText.toIntOrNull()?.coerceIn(0, 255) ?: 0
                            val b = bText.toIntOrNull()?.coerceIn(0, 255) ?: 0
                            val color = Color(r, validG, b)
                            val hsv = FloatArray(3)
                            AndroidColor.colorToHSV(color.toArgb(), hsv)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                        }
                    }

                    RgbChannelField(
                        label = "B",
                        value = bText,
                        modifier = Modifier.weight(1f)
                    ) { newB ->
                        bText = newB
                        newB.toIntOrNull()?.let { b ->
                            val validB = b.coerceIn(0, 255)
                            val r = rText.toIntOrNull()?.coerceIn(0, 255) ?: 0
                            val g = gText.toIntOrNull()?.coerceIn(0, 255) ?: 0
                            val color = Color(r, g, validB)
                            val hsv = FloatArray(3)
                            AndroidColor.colorToHSV(color.toArgb(), hsv)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                        }
                    }

                    RgbChannelField(
                        label = "A%",
                        value = aText,
                        modifier = Modifier.weight(1f)
                    ) { newA ->
                        aText = newA
                        newA.toIntOrNull()?.let { a ->
                            alpha = (a.coerceIn(0, 100) / 100f)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorBarSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    trackBrush: Brush,
    isCheckerboard: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val elevation = KlickTheme.elevation

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val thumbRadius = 12.dp
        val thumbRadiusPx = with(density) { thumbRadius.toPx() }
        val usableWidthPx = (widthPx - 2 * thumbRadiusPx).coerceAtLeast(1f)

        val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
        val thumbCenterXPx = thumbRadiusPx + fraction * usableWidthPx

        val updateFromPosition: (Float) -> Unit = { x ->
            val clampedX = (x - thumbRadiusPx).coerceIn(0f, usableWidthPx)
            val newFraction = clampedX / usableWidthPx
            val newValue = valueRange.start + newFraction * (valueRange.endInclusive - valueRange.start)
            onValueChange(newValue)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        updateFromPosition(offset.x)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        updateFromPosition(change.position.x)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val trackShape = RoundedCornerShape(9.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(trackShape)
                    .border(elevation.borderWidth, colors.outline, trackShape)
            ) {
                if (isCheckerboard) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCheckerboard(size, checkSize = 7f)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(trackBrush)
                )
            }

            val barWidth = 7.dp
            val barHeight = 26.dp
            val barShape = RoundedCornerShape(3.5.dp)
            val halfBarWidthPx = with(density) { (barWidth / 2).toPx() }

            Box(
                modifier = Modifier
                    .offset { IntOffset((thumbCenterXPx - halfBarWidthPx).roundToInt(), 0) }
                    .size(barWidth, barHeight)
                    .clip(barShape)
                    .background(colors.primary)
                    .border(elevation.borderWidth, colors.outline, barShape)
            )
        }
    }
}

@Composable
private fun ClassicColorArea2D(
    hue: Float,
    saturation: Float,
    value: Float,
    onSaturationValueChanged: (saturation: Float, value: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var areaSize by remember { mutableStateOf(Size.Zero) }

    val baseHueColor = remember(hue) {
        Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f)
    }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (areaSize.width > 0 && areaSize.height > 0) {
                        val s = (offset.x / areaSize.width).coerceIn(0f, 1f)
                        val v = (1f - (offset.y / areaSize.height)).coerceIn(0f, 1f)
                        onSaturationValueChanged(s, v)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (areaSize.width > 0 && areaSize.height > 0) {
                        val s = (change.position.x / areaSize.width).coerceIn(0f, 1f)
                        val v = (1f - (change.position.y / areaSize.height)).coerceIn(0f, 1f)
                        onSaturationValueChanged(s, v)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            areaSize = size
            val w = size.width
            val h = size.height

            drawRect(color = baseHueColor, size = size)

            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, Color.Transparent),
                    startX = 0f,
                    endX = w
                ),
                size = size
            )

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startY = 0f,
                    endY = h
                ),
                size = size
            )

            val thumbX = (saturation.coerceIn(0f, 1f) * w)
            val thumbY = ((1f - value.coerceIn(0f, 1f)) * h)
            val thumbRadius = 10.dp.toPx()

            drawCircle(
                color = Color.Black.copy(alpha = 0.6f),
                radius = thumbRadius + 1.5.dp.toPx(),
                center = Offset(thumbX, thumbY),
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = thumbRadius,
                center = Offset(thumbX, thumbY),
                style = Stroke(width = 3.dp.toPx())
            )
        }
    }
}

@Composable
private fun RgbChannelField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    KlickTextField(
        value = value,
        onValueChange = { input ->
            val digits = input.filter { it.isDigit() }.take(3)
            onValueChange(digits)
        },
        modifier = modifier,
        label = label,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
    )
}

private fun DrawScope.drawCheckerboard(size: Size, checkSize: Float) {
    val cols = (size.width / checkSize).toInt() + 1
    val rows = (size.height / checkSize).toInt() + 1
    val light = Color(0xFFE0E0E0)
    val dark = Color(0xFFB0B0B0)

    for (row in 0 until rows) {
        for (col in 0 until cols) {
            val isEven = (row + col) % 2 == 0
            drawRect(
                color = if (isEven) light else dark,
                topLeft = Offset(col * checkSize, row * checkSize),
                size = Size(checkSize, checkSize)
            )
        }
    }
}

internal fun formatHex(color: Color): String {
    val a = (color.alpha * 255).roundToInt().coerceIn(0, 255)
    val r = (color.red * 255).roundToInt().coerceIn(0, 255)
    val g = (color.green * 255).roundToInt().coerceIn(0, 255)
    val b = (color.blue * 255).roundToInt().coerceIn(0, 255)
    return if (a == 255) {
        String.format("#%02X%02X%02X", r, g, b)
    } else {
        String.format("#%02X%02X%02X%02X", a, r, g, b)
    }
}

internal fun parseHexColor(hex: String): Color? {
    val clean = hex.removePrefix("#").trim()
    return try {
        when (clean.length) {
            6 -> {
                val colorInt = clean.toLong(16).toInt() or (0xFF shl 24)
                Color(colorInt)
            }
            8 -> {
                val colorLong = clean.toLong(16)
                Color(colorLong.toInt())
            }
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ClassicColorPickerDialog(
    title: String,
    initialColor: Color,
    onDismissRequest: () -> Unit,
    onColorSelected: (Color) -> Unit
) {
    var selectedColor by remember { mutableStateOf(initialColor) }
    val colors = KlickTheme.colors
    val elevation = KlickTheme.elevation
    val spacing = KlickTheme.spacing

    KlickModalDialog(
        visible = true,
        onDismissRequest = onDismissRequest,
        title = title,
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            onConfirm = {
                onColorSelected(selectedColor)
                onDismissRequest()
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = elevation.shadowOffset, bottom = elevation.shadowOffset),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val previewShape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .size(48.dp, 28.dp)
                            .clip(previewShape)
                            .border(elevation.borderWidth, colors.outline, previewShape)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCheckerboard(size, checkSize = 8f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(selectedColor)
                        )
                    }

                    KlickText(
                        text = formatHex(selectedColor),
                        style = KlickTextStyle.LabelLarge,
                        color = colors.onSurface,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            ClassicColorPicker(
                initialColor = initialColor,
                onColorChanged = { selectedColor = it }
            )
        }
    }
}
