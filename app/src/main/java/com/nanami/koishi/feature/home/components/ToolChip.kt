package com.nanami.koishi.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.core.designsystem.theme.toKlickAccent
import com.nanami.koishi.core.model.ToolItem

@Composable
fun ToolChip(
    tool: ToolItem,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val accentColor = tool.category.toKlickAccent().resolve(colors)

    KlickSurface(
        modifier = modifier,
        shape = CircleShape,
        backgroundColor = colors.surface,
        contentColor = colors.onSurface,
        borderColor = if (tool.isFavorite) colors.accents.coral else colors.outline,
        shadowEnabled = true,
        onClick = onClick,
        onLongClick = onLongClick,
        role = Role.Button,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center,
            ) {
                KlickIcon(
                    imageVector = tool.icon,
                    contentDescription = null,
                    tint = colors.badgeIconColorFor(accentColor),
                    modifier = Modifier.size(13.dp),
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            KlickText(
                text = stringResource(tool.nameRes),
                style = KlickTextStyle.LabelMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (tool.isFavorite) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(colors.accents.coral)
                )
            }
        }
    }
}
