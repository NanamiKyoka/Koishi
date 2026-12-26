package com.nanami.koishi.feature.tools.fake_detail.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nanami.koishi.feature.tools.fake_detail.core.model.BrandId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BrandLogoGlyph(
    brandId: BrandId,
    tint: Color,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        when (brandId) {
            BrandId.WECHAT -> {
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.08f, h * 0.14f),
                    size = Size(w * 0.62f, h * 0.52f),
                )
                drawOval(
                    color = tint.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.36f, h * 0.38f),
                    size = Size(w * 0.56f, h * 0.46f),
                )
                drawCircle(color = Color.White, radius = w * 0.045f, center = Offset(w * 0.28f, h * 0.35f))
                drawCircle(color = Color.White, radius = w * 0.045f, center = Offset(w * 0.48f, h * 0.35f))
                drawCircle(color = Color.White, radius = w * 0.04f, center = Offset(w * 0.56f, h * 0.58f))
                drawCircle(color = Color.White, radius = w * 0.04f, center = Offset(w * 0.74f, h * 0.58f))
            }

            BrandId.QQ -> {
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.2f, h * 0.12f),
                    size = Size(w * 0.6f, h * 0.74f),
                )
                drawOval(
                    color = Color.White,
                    topLeft = Offset(w * 0.32f, h * 0.44f),
                    size = Size(w * 0.36f, h * 0.34f),
                )
                drawCircle(color = Color.White, radius = w * 0.055f, center = Offset(w * 0.42f, h * 0.32f))
                drawCircle(color = Color.White, radius = w * 0.055f, center = Offset(w * 0.58f, h * 0.32f))
                drawOval(
                    color = Color(0xFFFFB300),
                    topLeft = Offset(w * 0.4f, h * 0.38f),
                    size = Size(w * 0.2f, h * 0.09f),
                )
            }

            BrandId.IMESSAGE -> {
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.1f, h * 0.14f),
                    size = Size(w * 0.8f, h * 0.66f),
                )
                val tail = Path().apply {
                    moveTo(w * 0.25f, h * 0.68f)
                    lineTo(w * 0.14f, h * 0.88f)
                    lineTo(w * 0.42f, h * 0.75f)
                    close()
                }
                drawPath(tail, color = tint)
            }

            BrandId.CHATGPT -> {
                val stroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round)
                val r = w * 0.22f
                val dist = w * 0.19f
                for (i in 0 until 6) {
                    val angle = i * PI / 3.0
                    val px = cx + (cos(angle) * dist).toFloat()
                    val py = cy + (sin(angle) * dist).toFloat()
                    drawCircle(color = tint, radius = r, center = Offset(px, py), style = stroke)
                }
            }

            BrandId.CLAUDE -> {
                val stroke = Stroke(width = w * 0.1f, cap = StrokeCap.Round)
                for (i in 0 until 8) {
                    val angle = i * PI / 4.0
                    val inner = w * 0.12f
                    val outer = if (i % 2 == 0) w * 0.42f else w * 0.32f
                    drawLine(
                        color = tint,
                        start = Offset(cx + (cos(angle) * inner).toFloat(), cy + (sin(angle) * inner).toFloat()),
                        end = Offset(cx + (cos(angle) * outer).toFloat(), cy + (sin(angle) * outer).toFloat()),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round,
                    )
                }
            }

            BrandId.GEMINI -> {
                val sparkle = Path().apply {
                    moveTo(cx, h * 0.08f)
                    quadraticTo(cx, cy, w * 0.92f, cy)
                    quadraticTo(cx, cy, cx, h * 0.92f)
                    quadraticTo(cx, cy, w * 0.08f, cy)
                    quadraticTo(cx, cy, cx, h * 0.08f)
                    close()
                }
                drawPath(
                    path = sparkle,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF4285F4), Color(0xFF9B72CB), Color(0xFFD96570)),
                    ),
                )
            }

            BrandId.CODEX -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.1f, h * 0.16f),
                    size = Size(w * 0.8f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = Stroke(width = w * 0.095f),
                )
                val chevron = Path().apply {
                    moveTo(w * 0.3f, h * 0.38f)
                    lineTo(w * 0.46f, h * 0.5f)
                    lineTo(w * 0.3f, h * 0.62f)
                }
                drawPath(chevron, color = tint, style = Stroke(width = w * 0.095f, cap = StrokeCap.Round))
                drawLine(
                    color = tint,
                    start = Offset(w * 0.54f, h * 0.62f),
                    end = Offset(w * 0.72f, h * 0.62f),
                    strokeWidth = w * 0.095f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
