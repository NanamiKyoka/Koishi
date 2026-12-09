package com.nanami.koishi.feature.home.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.theme.toKlickAccent
import com.nanami.koishi.core.model.ToolItem
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.ui.unit.dp

@Composable
fun SearchResultItem(
    tool: ToolItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val accent = tool.category.toKlickAccent()

    KlickListItem(
        headline = stringResource(tool.nameRes),
        supportingText = stringResource(tool.descriptionRes),
        overlineText = stringResource(tool.category.titleRes),
        accent = accent,
        leading = {
            KlickIconBadge(
                icon = tool.icon,
                accent = accent,
                size = 40.dp,
                iconSize = 20.dp,
                bordered = true,
            )
        },
        trailing = {
            KlickIconButton(
                icon = if (tool.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(
                    if (tool.isFavorite) R.string.remove_favorite else R.string.add_favorite
                ),
                onClick = onToggleFavorite,
                size = 36.dp,
                iconSize = 18.dp,
                backgroundColor = if (tool.isFavorite) colors.accents.coral else colors.surface,
                iconTint = if (tool.isFavorite) colors.contentColorFor(colors.accents.coral) else colors.onSurfaceMuted,
            )
        },
        onClick = onClick,
        modifier = modifier,
    )
}
