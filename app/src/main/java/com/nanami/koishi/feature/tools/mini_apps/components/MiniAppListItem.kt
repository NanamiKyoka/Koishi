package com.nanami.koishi.feature.tools.mini_apps.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.mini_apps.engine.MiniAppEntry
import com.nanami.koishi.feature.tools.mini_apps.engine.MiniAppUrl
import kotlin.math.abs

@Composable
fun MiniAppListItem(
    entry: MiniAppEntry,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    dragHandle: (@Composable () -> Unit)? = {
        KlickIcon(
            imageVector = Icons.Rounded.DragHandle,
            contentDescription = null,
            tint = KlickTheme.colors.onSurfaceMuted,
            modifier = Modifier.size(20.dp)
        )
    }
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickListItem(
        headline = entry.title,
        supportingText = entry.url,
        modifier = modifier,
        leading = {
            MiniAppIcon(entry = entry)
        },
        trailing = {
            if (dragHandle != null) {
                dragHandle()
            }
            KlickIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.mini_apps_remove),
                size = 36.dp,
                iconSize = 18.dp,
                backgroundColor = colors.canvas,
                iconTint = colors.accents.coral,
                onClick = onRemove
            )
        },
        onClick = onClick,
        contentPadding = PaddingValues(
            horizontal = spacing.gutterMd,
            vertical = spacing.gutterMd
        )
    )
}

@Composable
fun MiniAppIcon(
    entry: MiniAppEntry,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val context = LocalContext.current
    val favicon = remember(entry.url) {
        ImageRequest.Builder(context)
            .data(MiniAppUrl.faviconUrl(entry.url))
            .crossfade(true)
            .build()
    }

    SubcomposeAsyncImage(
        model = favicon,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        loading = { MiniAppLetterAvatar(title = entry.title, size = size) },
        error = { MiniAppLetterAvatar(title = entry.title, size = size) },
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(
                width = KlickTheme.elevation.borderWidth,
                color = KlickTheme.colors.outline,
                shape = CircleShape
            )
    )
}

@Composable
private fun MiniAppLetterAvatar(title: String, size: Dp) {
    val colors = KlickTheme.colors
    val palettes = listOf(
        colors.accents.yellow,
        colors.accents.mint,
        colors.accents.blue,
        colors.accents.coral,
        colors.accents.purple
    )
    val bg = palettes[abs(title.hashCode()) % palettes.size]
    val fg = colors.contentColorFor(bg)
    val letter = title.trim().firstOrNull()?.uppercaseChar()?.toString().orEmpty()

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        KlickText(
            text = letter,
            color = fg,
            style = KlickTextStyle.TitleMedium
        )
    }
}
