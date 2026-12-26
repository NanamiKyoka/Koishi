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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailIcon
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailUiIcon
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
                    contentAlignment = Alignment.Center,
                ) {
                    FakeDetailIcon(
                        icon = FakeDetailUiIcon.USER,
                        tint = defaultInk,
                        size = size * 0.56f,
                    )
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
    FakeDetailIcon(
        icon = FakeDetailUiIcon.WIFI,
        tint = tint,
        size = 15.dp,
        modifier = modifier.graphicsLayer {
            rotationZ = if (mirror) -90f else 90f
        },
    )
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
    Box(
        modifier = modifier.background(Color(0xFFE8EFE2)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(color = Color(0xFFD5E6F5), topLeft = Offset(0f, h * 0.65f), size = Size(w * 0.45f, h * 0.35f))
            drawRect(color = Color(0xFFD7E8CC), topLeft = Offset(w * 0.58f, 0f), size = Size(w * 0.42f, h * 0.4f))
            drawLine(Color.White, Offset(0f, h * 0.35f), Offset(w, h * 0.48f), strokeWidth = 6.dp.toPx())
            drawLine(Color.White, Offset(w * 0.38f, 0f), Offset(w * 0.52f, h), strokeWidth = 5.dp.toPx())
            drawLine(Color(0xFFF6D58E), Offset(0f, h * 0.72f), Offset(w, h * 0.22f), strokeWidth = 3.dp.toPx())
        }
        FakeDetailIcon(
            icon = FakeDetailUiIcon.MAP_PIN,
            tint = Color(0xFFFA5151),
            size = 22.dp,
            modifier = Modifier.offset(y = (-5).dp),
        )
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
