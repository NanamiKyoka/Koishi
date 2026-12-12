package com.nanami.koishi.feature.tools.pdf_tool.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfToolMath
import com.nanami.koishi.feature.tools.pdf_tool.engine.PickedPdfImage

@Composable
fun PdfImageItemCard(
    item: PickedPdfImage,
    index: Int,
    totalCount: Int,
    enabled: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val elevation = KlickTheme.elevation
    val thumbShape = KlickTheme.shapes.small

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterMd)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            AsyncImage(
                model = item.uri,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .background(colors.surfaceSubtle, thumbShape)
                    .border(elevation.borderWidth, colors.outline, thumbShape)
                    .clip(thumbShape)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs)
                ) {
                    KlickStatusBadge(
                        text = "#${index + 1}",
                        accent = KlickAccent.Blue
                    )
                    if (item.sizeBytes > 0L) {
                        KlickText(
                            text = PdfToolMath.formatFileSize(item.sizeBytes),
                            style = KlickTextStyle.LabelSmall,
                            muted = true,
                            maxLines = 1
                        )
                    }
                }
                KlickText(
                    text = item.displayName,
                    style = KlickTextStyle.LabelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickIconButton(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.pdf_tool_move_up),
                    size = 32.dp,
                    iconSize = 18.dp,
                    enabled = enabled && index > 0,
                    backgroundColor = colors.surfaceSubtle,
                    onClick = onMoveUp
                )
                KlickIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.pdf_tool_move_down),
                    size = 32.dp,
                    iconSize = 18.dp,
                    enabled = enabled && index < totalCount - 1,
                    backgroundColor = colors.surfaceSubtle,
                    onClick = onMoveDown
                )
                KlickIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.pdf_tool_remove_image),
                    size = 32.dp,
                    iconSize = 16.dp,
                    enabled = enabled,
                    backgroundColor = colors.surfaceSubtle,
                    onClick = onRemove
                )
            }
        }
    }
}
