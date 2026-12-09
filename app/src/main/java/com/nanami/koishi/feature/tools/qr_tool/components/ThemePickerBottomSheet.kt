package com.nanami.koishi.feature.tools.qr_tool.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R

data class QrThemePreset(
    val id: String,
    @StringRes val nameRes: Int,
    val previewColor: Color,
    val darkColor: Color,
    val lightColor: Color,
    val backgroundColor: Color
)

object QrThemePresets {
    val presets = listOf(
        QrThemePreset(
            id = "black",
            nameRes = R.string.qr_theme_black,
            previewColor = Color(0xFF1E1E1E),
            darkColor = Color(0xFF1A1A1A),
            lightColor = Color(0xFFFFFFFF),
            backgroundColor = Color(0xFFFFFFFF)
        ),
        QrThemePreset(
            id = "coral",
            nameRes = R.string.qr_theme_coral,
            previewColor = Color(0xFFE07A7A),
            darkColor = Color(0xFFB84848),
            lightColor = Color(0xFFFDF0F0),
            backgroundColor = Color(0xFFFFFFFF)
        ),
        QrThemePreset(
            id = "matcha",
            nameRes = R.string.qr_theme_matcha,
            previewColor = Color(0xFF82BA9E),
            darkColor = Color(0xFF3D6B57),
            lightColor = Color(0xFFEAF2EC),
            backgroundColor = Color(0xFFFFFFFF)
        ),
        QrThemePreset(
            id = "orange",
            nameRes = R.string.qr_theme_orange,
            previewColor = Color(0xFFF5A13C),
            darkColor = Color(0xFFCC7216),
            lightColor = Color(0xFFFDF5EB),
            backgroundColor = Color(0xFFFFFFFF)
        ),
        QrThemePreset(
            id = "blue",
            nameRes = R.string.qr_theme_blue,
            previewColor = Color(0xFF688BF8),
            darkColor = Color(0xFF2C55D4),
            lightColor = Color(0xFFEDF2FE),
            backgroundColor = Color(0xFFFFFFFF)
        ),
        QrThemePreset(
            id = "soft_pink",
            nameRes = R.string.qr_theme_soft_pink,
            previewColor = Color(0xFFF8EBEB),
            darkColor = Color(0xFF7A4A57),
            lightColor = Color(0xFFFDF7F8),
            backgroundColor = Color(0xFFFFFFFF)
        ),
        QrThemePreset(
            id = "lime",
            nameRes = R.string.qr_theme_lime,
            previewColor = Color(0xFFB8E04D),
            darkColor = Color(0xFF5A7818),
            lightColor = Color(0xFFF4FBEB),
            backgroundColor = Color(0xFFFFFFFF)
        ),
        QrThemePreset(
            id = "purple",
            nameRes = R.string.qr_theme_purple,
            previewColor = Color(0xFFAE7BF5),
            darkColor = Color(0xFF6E39BA),
            lightColor = Color(0xFFF4EDFF),
            backgroundColor = Color(0xFFFFFFFF)
        )
    )
}

@Composable
fun ThemePickerBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    onThemeSelected: (QrThemePreset) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.qr_theme_title)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterLg),
            contentPadding = PaddingValues(vertical = spacing.gutterSm)
        ) {
            items(QrThemePresets.presets, key = { it.id }) { preset ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)
                ) {
                    KlickSurface(
                        modifier = Modifier
                            .size(56.dp)
                            .aspectRatio(1f),
                        shape = CircleShape,
                        backgroundColor = preset.previewColor,
                        borderColor = colors.outline,
                        onClick = {
                            onThemeSelected(preset)
                            onDismissRequest()
                        }
                    ) {
                        Box(modifier = Modifier.fillMaxWidth())
                    }
                    KlickText(
                        text = stringResource(preset.nameRes),
                        style = KlickTextStyle.LabelSmall,
                        muted = true,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}
