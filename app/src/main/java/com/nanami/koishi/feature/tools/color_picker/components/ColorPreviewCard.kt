package com.nanami.koishi.feature.tools.color_picker.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R

@Composable
fun ColorPreviewCard(
    color: Color,
    hexString: String,
    rgbString: String,
    coordinateString: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onCopyHex: () -> Unit,
    onCopyRgb: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val animatedBgColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(durationMillis = 150),
        label = "color_preview_bg"
    )

    val isLight = animatedBgColor.luminance() > 0.5f
    val contentColor = if (isLight) Color(0xFF1E1E1E) else Color(0xFFFFFFFF)
    val secondaryContentColor = contentColor.copy(alpha = 0.82f)
    val pillBackground = if (isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.22f)

    KlickSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
        shape = KlickTheme.shapes.large,
        backgroundColor = animatedBgColor,
        contentColor = contentColor,
        borderColor = colors.outline,
        contentPadding = PaddingValues(horizontal = spacing.gutterLg, vertical = spacing.gutterMd)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            KlickSurface(
                shape = CircleShape,
                backgroundColor = pillBackground,
                contentColor = contentColor,
                borderColor = contentColor.copy(alpha = 0.28f),
                borderWidth = 1.dp,
                shadowEnabled = false,
                onClick = onCopyHex,
                contentPadding = PaddingValues(start = 6.dp, end = 14.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleFavorite),
                        contentAlignment = Alignment.Center
                    ) {
                        KlickIcon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isFavorite) colors.accents.coral else contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    KlickText(
                        text = hexString,
                        style = KlickTextStyle.TitleMedium,
                        color = contentColor,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.clickable(onClick = onCopyRgb)
            ) {
                KlickText(
                    text = "RGB $rgbString",
                    style = KlickTextStyle.LabelLarge,
                    color = contentColor,
                    fontFamily = FontFamily.Monospace
                )

                KlickText(
                    text = stringResource(R.string.color_picker_pixel_at, coordinateString),
                    style = KlickTextStyle.LabelSmall,
                    color = secondaryContentColor,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
