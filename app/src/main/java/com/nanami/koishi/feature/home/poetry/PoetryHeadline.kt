package com.nanami.koishi.feature.home.poetry

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.klickui.components.KlickSurface
import com.nanami.klickui.theme.KlickTheme

private const val MAX_LINES = 2
private const val LINE_HEIGHT_RATIO = 1.32f
private const val FONT_STEP_SP = 1f
private const val MIN_FONT_SIZE_SP = 11f

private val MAX_TEXT_HEIGHT = 40.dp
private val FALLBACK_WIDTH = 220.dp

@Composable
fun PoetryHeadline(
    sentence: Hitokoto?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (sentence == null) return

    val colors = KlickTheme.colors
    val baseStyle = KlickTheme.typography.bodyMedium
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.small,
        backgroundColor = colors.surface,
        contentColor = colors.onSurfaceMuted,
        borderColor = colors.outline,
        shadowEnabled = false,
        onClick = onClick,
        role = Role.Button,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val widthPx = with(density) {
                (maxWidth.takeIf { it.value.isFinite() } ?: FALLBACK_WIDTH).roundToPx()
            }.coerceAtLeast(1)
            val heightPx = with(density) {
                MAX_TEXT_HEIGHT.roundToPx()
            }.coerceAtLeast(1)

            val fontSize = remember(sentence.text, widthPx, heightPx, baseStyle, measurer) {
                fitFontSize(measurer, baseStyle, sentence.text, widthPx, heightPx)
            }

            Text(
                text = sentence.text,
                style = baseStyle.copy(
                    fontSize = fontSize,
                    lineHeight = (fontSize.value * LINE_HEIGHT_RATIO).sp,
                ),
                color = colors.onSurfaceMuted,
                maxLines = MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun fitFontSize(
    measurer: TextMeasurer,
    style: TextStyle,
    text: String,
    maxWidthPx: Int,
    maxHeightPx: Int
): TextUnit {
    var sizeSp = style.fontSize.value
    while (sizeSp > MIN_FONT_SIZE_SP) {
        val size = sizeSp.sp
        val layout = measurer.measure(
            text = AnnotatedString(text),
            style = style.copy(
                fontSize = size,
                lineHeight = (sizeSp * LINE_HEIGHT_RATIO).sp,
            ),
            constraints = Constraints(maxWidth = maxWidthPx),
        )
        if (layout.lineCount <= MAX_LINES && layout.size.height <= maxHeightPx) return size
        sizeSp -= FONT_STEP_SP
    }
    return MIN_FONT_SIZE_SP.sp
}
