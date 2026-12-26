package com.nanami.koishi.feature.tools.fake_detail.generators.im

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.koishi.feature.tools.fake_detail.canvas.IosBackgroundPresets
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarSpec
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarType
import com.nanami.koishi.feature.tools.fake_detail.core.storage.FakeDetailTimeUtils

sealed interface CanvasClickTarget {
    data object StatusBar : CanvasClickTarget
    data object ProfileHeader : CanvasClickTarget
    data object Composer : CanvasClickTarget
    data class Message(val messageId: String) : CanvasClickTarget
    data class Member(val memberId: String) : CanvasClickTarget
}

fun Modifier.canvasTap(onClick: (() -> Unit)?): Modifier = if (onClick == null) {
    this
} else {
    this.clickable(
        interactionSource = MutableInteractionSource(),
        indication = null,
        onClick = onClick,
    )
}

@Composable
fun CanvasAvatar(
    spec: AvatarSpec,
    name: String,
    bitmaps: Map<String, Bitmap>,
    size: Dp,
    shape: Shape = CircleShape,
    isDark: Boolean = false,
    twoLetters: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val bmp = if (spec.type == AvatarType.IMAGE) spec.imageId?.let { bitmaps[it] } else null
    val defaultBg = if (isDark) Color(0xFF3A3A3A) else Color(0xFFC8C8C8)
    val defaultInk = if (isDark) Color(0xFF6B6B6B) else Color.White
    val clickMod = if (onClick != null) {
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
            .size(size)
            .clip(shape)
            .then(clickMod),
        contentAlignment = Alignment.Center,
    ) {
        when {
            bmp != null -> {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            spec.type == AvatarType.ALPHABET -> {
                val bg = IosBackgroundPresets.parseHexColor(spec.colorHex, Color(0xFF7F8FA6))
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bg),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = FakeDetailTimeUtils.initialsOf(name, "U", twoLetters),
                        style = TextStyle(
                            color = Color.White,
                            fontSize = (size.value * (if (twoLetters) 0.36f else 0.45f)).sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(defaultBg),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        drawCircle(
                            color = defaultInk,
                            radius = w * 0.175f,
                            center = Offset(w * 0.5f, h * 0.38f),
                        )
                        val shoulders = Path().apply {
                            moveTo(w * 0.16f, h * 0.89f)
                            quadraticTo(w * 0.24f, h * 0.61f, w * 0.5f, h * 0.61f)
                            quadraticTo(w * 0.76f, h * 0.61f, w * 0.84f, h * 0.89f)
                            close()
                        }
                        drawPath(shoulders, color = defaultInk)
                    }
                }
            }
        }
    }
}

@Composable
fun PlaceholderPhotoBox(
    tone: Int,
    modifier: Modifier = Modifier,
) {
    val brush = when (tone.mod(6)) {
        0 -> Brush.linearGradient(listOf(Color(0xFFFFD3A5), Color(0xFFFD6585)))
        1 -> Brush.linearGradient(listOf(Color(0xFFF6D365), Color(0xFFFDA085)))
        2 -> Brush.verticalGradient(listOf(Color(0xFF6F9FD8), Color(0xFFB7D3EF), Color(0xFF567C8C), Color(0xFF2F4F5A)))
        3 -> Brush.linearGradient(listOf(Color(0xFF84FAB0), Color(0xFF8FD3F4)))
        4 -> Brush.linearGradient(listOf(Color(0xFF2B5876), Color(0xFF4E4376)))
        else -> Brush.linearGradient(listOf(Color(0xFFCFD9DF), Color(0xFFE2EBF0)))
    }
    Box(modifier = modifier.background(brush))
}

@Composable
fun WeChatVoiceWaves(
    tint: Color,
    mirror: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(width = 12.dp, height = 18.dp)) {
        val w = size.width
        val h = size.height
        val originX = if (mirror) w * 0.82f else w * 0.18f
        val cy = h / 2f
        drawCircle(color = tint, radius = 1.5.dp.toPx(), center = Offset(originX, cy))
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        val startAngle = if (mirror) 138f else -42f
        val r1 = w * 0.42f
        val r2 = w * 0.74f
        drawArc(
            color = tint,
            startAngle = startAngle,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(originX - r1, cy - r1),
            size = Size(r1 * 2f, r1 * 2f),
            style = stroke,
        )
        drawArc(
            color = tint,
            startAngle = startAngle,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(originX - r2, cy - r2),
            size = Size(r2 * 2f, r2 * 2f),
            style = stroke,
        )
    }
}

@Composable
fun WaveformBarsRow(
    tint: Color,
    barCount: Int = 18,
    maxHeightDp: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    val heights = remember(barCount) {
        val pattern = floatArrayOf(0.28f, 0.48f, 0.75f, 0.95f, 0.58f, 0.82f, 1f, 0.65f, 0.42f, 0.78f, 0.9f, 0.5f, 0.35f)
        List(barCount) { idx -> pattern[idx % pattern.size] }
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        heights.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(maxHeightDp * frac)
                    .clip(RoundedCornerShape(1.dp))
                    .background(tint),
            )
        }
    }
}

@Composable
fun DrawnMapThumbnail(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.background(Color(0xFFE8EFE2))) {
        val w = size.width
        val h = size.height
        drawRect(color = Color(0xFFD5E6F5), topLeft = Offset(0f, h * 0.65f), size = Size(w * 0.45f, h * 0.35f))
        drawRect(color = Color(0xFFD7E8CC), topLeft = Offset(w * 0.58f, 0f), size = Size(w * 0.42f, h * 0.4f))
        drawLine(Color.White, Offset(0f, h * 0.35f), Offset(w, h * 0.48f), strokeWidth = 6.dp.toPx())
        drawLine(Color.White, Offset(w * 0.38f, 0f), Offset(w * 0.52f, h), strokeWidth = 5.dp.toPx())
        drawLine(Color(0xFFF6D58E), Offset(0f, h * 0.72f), Offset(w, h * 0.22f), strokeWidth = 3.dp.toPx())
        val cx = w * 0.5f
        val cy = h * 0.48f
        drawCircle(color = Color(0xFFFA5151), radius = 8.dp.toPx(), center = Offset(cx, cy - 4.dp.toPx()))
        drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(cx, cy - 4.dp.toPx()))
    }
}

@Composable
fun HomeIndicatorBar(
    isIos: Boolean,
    isDark: Boolean,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val barColor = if (isDark) Color.White else Color.Black
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isIos) 28.dp else 18.dp)
            .background(backgroundColor),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .width(if (isIos) 128.dp else 80.dp)
                .height(if (isIos) 4.5.dp else 3.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(barColor.copy(alpha = if (isIos) 0.9f else 0.75f)),
        )
    }
}
