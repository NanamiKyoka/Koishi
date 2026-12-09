package com.nanami.koishi.feature.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.display.KlickToolGridCard
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.theme.toKlickAccent
import com.nanami.koishi.core.model.ToolItem

@Composable
fun ToolCard(
    tool: ToolItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = onToggleFavorite,
) {
    val colors = KlickTheme.colors

    KlickToolGridCard(
        title = stringResource(tool.nameRes),
        icon = tool.icon,
        accent = tool.category.toKlickAccent(),
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        badge = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!tool.badge.isNullOrBlank()) {
                    KlickStatusBadge(
                        text = tool.badge,
                        accent = KlickAccent.Yellow,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center,
                ) {
                    KlickIcon(
                        imageVector = if (tool.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(
                            if (tool.isFavorite) R.string.remove_favorite else R.string.add_favorite
                        ),
                        tint = if (tool.isFavorite) colors.accents.coral else colors.onSurfaceMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        },
    )
}
