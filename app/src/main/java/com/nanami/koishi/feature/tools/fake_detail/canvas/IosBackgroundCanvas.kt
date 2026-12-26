package com.nanami.koishi.feature.tools.fake_detail.canvas

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.nanami.koishi.feature.tools.fake_detail.core.model.IosBackgroundKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.IosBackgroundSpec

object IosBackgroundPresets {
    val skyVariants = listOf("clear", "sunrise", "sunset", "dusk", "dawn", "haze")
    val waterVariants = listOf("light", "dark")
    val auroraVariants = listOf("green", "purple", "pink")

    fun parseHexColor(hex: String, fallback: Color = Color(0xFF7A5AF8)): Color {
        val cleaned = hex.trim().removePrefix("#")
        if (cleaned.length != 6) return fallback
        val rgb = cleaned.toLongOrNull(16) ?: return fallback
        return Color((0xFF000000L or rgb).toInt())
    }

    fun isLightBackdrop(spec: IosBackgroundSpec): Boolean = when (spec.kind) {
        IosBackgroundKind.SKY -> spec.variant == "haze"
        IosBackgroundKind.COLOR -> {
            val c1 = parseHexColor(spec.colorHex)
            val c2 = parseHexColor(spec.color2Hex, c1)
            val lum = (relativeLuminance(c1) + relativeLuminance(c2)) / 2f
            lum > 0.45f
        }
        else -> false
    }

    private fun relativeLuminance(color: Color): Float =
        0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue

    fun gradientColorsFor(spec: IosBackgroundSpec): List<Color> = when (spec.kind) {
        IosBackgroundKind.NONE -> listOf(Color.Transparent, Color.Transparent)
        IosBackgroundKind.COLOR -> {
            val c1 = parseHexColor(spec.colorHex)
            val c2 = parseHexColor(spec.color2Hex, c1)
            listOf(c1, c2)
        }
        IosBackgroundKind.SKY -> when (spec.variant) {
            "sunrise" -> listOf(Color(0xFF3F64AD), Color(0xFF8A86BF), Color(0xFFE79A8A), Color(0xFFFFC98A))
            "sunset" -> listOf(Color(0xFF27357C), Color(0xFF7C4689), Color(0xFFD9605F), Color(0xFFF99D55))
            "dusk" -> listOf(Color(0xFF0D1534), Color(0xFF272C66), Color(0xFF614D86), Color(0xFFAD7191))
            "dawn" -> listOf(Color(0xFF2C4A85), Color(0xFF6F7FB8), Color(0xFFC9A5C2), Color(0xFFF1CFC4))
            "haze" -> listOf(Color(0xFFA9BDD2), Color(0xFFC9D4DE), Color(0xFFE0E5E8), Color(0xFFECE9E2))
            else -> listOf(Color(0xFF1B60D8), Color(0xFF2C86EA), Color(0xFF58B6F6), Color(0xFF8FD4FF))
        }
        IosBackgroundKind.WATER -> when (spec.variant) {
            "dark" -> listOf(Color(0xFF0D4B68), Color(0xFF08344C), Color(0xFF052233), Color(0xFF4A3F2E))
            else -> listOf(Color(0xFF7FD6EA), Color(0xFF36B2D6), Color(0xFF1D8EC0), Color(0xFFD9C79C))
        }
        IosBackgroundKind.AURORA -> when (spec.variant) {
            "purple" -> listOf(Color(0xFF05051A), Color(0xFF120D36), Color(0xFF1D1747))
            "pink" -> listOf(Color(0xFF0C0516), Color(0xFF22092F), Color(0xFF2E0F3D))
            else -> listOf(Color(0xFF020716), Color(0xFF061430), Color(0xFF0B2241))
        }
        IosBackgroundKind.PHOTO -> listOf(Color(0xFF1C1C1E), Color(0xFF1C1C1E))
    }
}

@Composable
fun IosBackgroundLayer(
    spec: IosBackgroundSpec,
    bitmaps: Map<String, Bitmap>,
    modifier: Modifier = Modifier,
) {
    if (spec.kind == IosBackgroundKind.NONE) return
    val photoBitmap = spec.imageId?.let { bitmaps[it] }
    if (spec.kind == IosBackgroundKind.PHOTO) {
        if (photoBitmap != null) {
            Image(
                bitmap = photoBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier.fillMaxSize(),
            )
        } else {
            Box(modifier = modifier.fillMaxSize().background(Color(0xFF1C1C1E)))
        }
        return
    }

    val stops = IosBackgroundPresets.gradientColorsFor(spec)
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(brush = Brush.verticalGradient(stops))
        if (spec.kind == IosBackgroundKind.AURORA) {
            val glow1 = when (spec.variant) {
                "purple" -> Color(0xCCA060FF)
                "pink" -> Color(0xCCFF5CAE)
                else -> Color(0xCC2EF59C)
            }
            val glow2 = when (spec.variant) {
                "purple" -> Color(0xAA606EFF)
                "pink" -> Color(0xAAB95CFF)
                else -> Color(0xAA1EC8AA)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow1, Color.Transparent),
                    center = Offset(size.width * 0.32f, size.height * 0.28f),
                    radius = size.width * 0.85f,
                ),
                center = Offset(size.width * 0.32f, size.height * 0.28f),
                radius = size.width * 0.85f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow2, Color.Transparent),
                    center = Offset(size.width * 0.72f, size.height * 0.48f),
                    radius = size.width * 0.75f,
                ),
                center = Offset(size.width * 0.72f, size.height * 0.48f),
                radius = size.width * 0.75f,
            )
        } else if (spec.kind == IosBackgroundKind.SKY || spec.kind == IosBackgroundKind.WATER) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(size.width * 0.76f, size.height * 0.56f),
                    radius = size.width * 0.65f,
                ),
                center = Offset(size.width * 0.76f, size.height * 0.56f),
                radius = size.width * 0.65f,
            )
        }
    }
}
