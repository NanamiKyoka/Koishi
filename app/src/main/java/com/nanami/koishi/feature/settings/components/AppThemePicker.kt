package com.nanami.koishi.feature.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.theme.AppTheme
import com.nanami.koishi.core.designsystem.theme.KoishiTheme
import com.nanami.koishi.core.designsystem.theme.isDynamicColorAvailable

@Composable
fun AppThemePicker(
    value: AppTheme,
    amoled: Boolean,
    darkTheme: Boolean,
    onSelect: (AppTheme) -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
) {
    val themes = remember {
        AppTheme.entries.filterNot { it == AppTheme.MONET && !isDynamicColorAvailable }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        KlickText(
            text = stringResource(R.string.settings_app_theme),
            style = KlickTextStyle.LabelMedium,
            muted = true,
            modifier = Modifier.padding(
                start = horizontalPadding,
                end = horizontalPadding,
                bottom = 10.dp,
            ),
        )

        val shadowOffset = KlickTheme.elevation.shadowOffset

        LazyRow(
            contentPadding = PaddingValues(
                start = horizontalPadding.coerceAtLeast(2.dp),
                end = maxOf(horizontalPadding, shadowOffset, 2.dp),
                bottom = shadowOffset,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = themes, key = { it.name }) { appTheme ->
                Column(modifier = Modifier.width(84.dp)) {
                    KoishiTheme(
                        appTheme = appTheme,
                        amoled = amoled,
                        darkTheme = darkTheme,
                        animateThemeChanges = false,
                        applySystemBars = false,
                    ) {
                        AppThemePreviewItem(
                            selected = value == appTheme,
                            onClick = { onSelect(appTheme) },
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    KlickText(
                        text = stringResource(appTheme.titleRes),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = KlickTextStyle.LabelSmall,
                        muted = value != appTheme,
                        color = if (value == appTheme) KlickTheme.colors.onSurface else Color.Unspecified,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppThemePreviewItem(
    selected: Boolean,
    onClick: () -> Unit
) {
    val klickColors = KlickTheme.colors
    val borderWidth = if (selected) KlickTheme.elevation.borderWidth else 1.5.dp
    val shape = KlickTheme.shapes.medium

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .border(
                width = borderWidth,
                color = if (selected) klickColors.primary else klickColors.outline,
                shape = shape,
            )
            .padding(3.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(klickColors.canvas)
            .clickable(onClick = onClick)
            .padding(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(klickColors.onSurface),
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(klickColors.primary),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(klickColors.primaryContainer),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.32f)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(klickColors.surfaceElevated),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        PreviewToolCard(accent = klickColors.accents.coral)
        Spacer(modifier = Modifier.height(5.dp))
        PreviewToolCard(accent = klickColors.accents.mint)

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .clip(CircleShape)
                .background(klickColors.surface),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (index == 0) {
                                klickColors.primary
                            } else {
                                klickColors.onSurfaceMuted
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun PreviewToolCard(accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(KlickTheme.colors.surface)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(6.dp)
                .clip(CircleShape)
                .background(KlickTheme.colors.onSurfaceMuted),
        )
    }
}
