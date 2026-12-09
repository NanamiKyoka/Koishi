package com.nanami.koishi.feature.tools.color_picker.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.display.KlickKeyValueRow
import com.nanami.klickui.components.display.KlickKeyValueTable
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.color_picker.engine.FavoriteColor
import java.util.Locale

@Composable
fun ColorFavoritesView(
    favorites: List<FavoriteColor>,
    onSelectDetails: (FavoriteColor) -> Unit,
    onDeleteFavorite: (String) -> Unit,
    onCopyText: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = KlickTheme.spacing

    if (favorites.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(spacing.gutterLg),
            contentAlignment = Alignment.Center
        ) {
            KlickEmptyState(
                title = stringResource(R.string.color_picker_favorites_empty),
                subtitle = stringResource(R.string.color_picker_favorites_empty_desc),
                icon = Icons.Rounded.FavoriteBorder,
                accent = KlickAccent.Coral
            )
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(spacing.pageMargin),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            items(favorites, key = { it.id }) { item ->
                FavoriteColorCard(
                    favorite = item,
                    onClick = { onSelectDetails(item) },
                    onDelete = { onDeleteFavorite(item.id) },
                    onCopyHex = {
                        onCopyText(item.hex, R.string.color_picker_copied_hex)
                    }
                )
            }
        }
    }
}

@Composable
private fun FavoriteColorCard(
    favorite: FavoriteColor,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onCopyHex: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val composeColor = remember(favorite.colorArgb) { Color(favorite.colorArgb) }

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        onClick = onClick,
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .background(composeColor)
            )
            KlickDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                KlickText(
                    text = favorite.hex,
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                KlickText(
                    text = "RGB ${favorite.red}, ${favorite.green}, ${favorite.blue}",
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!favorite.coordinates.isNullOrBlank()) {
                    KlickText(
                        text = favorite.coordinates,
                        style = KlickTextStyle.LabelSmall,
                        muted = true,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(spacing.gutterSm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickIconButton(
                        icon = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.color_picker_copy_color),
                        size = 32.dp,
                        iconSize = 16.dp,
                        backgroundColor = colors.canvas,
                        onClick = onCopyHex
                    )

                    KlickIconButton(
                        icon = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.color_picker_delete_favorite),
                        size = 32.dp,
                        iconSize = 16.dp,
                        backgroundColor = colors.canvas,
                        iconTint = colors.accents.coral,
                        onClick = onDelete
                    )
                }
            }
        }
    }
}

@Composable
fun ColorDetailsDialog(
    visible: Boolean,
    favorite: FavoriteColor?,
    onDismissRequest: () -> Unit,
    onCopyText: (String, Int) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickModalDialog(
        visible = visible && favorite != null,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.color_picker_color_details),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_confirm),
            showDismissButton = false,
            confirmAccent = KlickAccent.Coral,
            onConfirm = onDismissRequest,
        )
    ) {
        if (favorite != null) {
            val composeColor = remember(favorite.colorArgb) { Color(favorite.colorArgb) }
            val hsl = remember(favorite) {
                val hsv = FloatArray(3)
                AndroidColor.RGBToHSV(favorite.red, favorite.green, favorite.blue, hsv)
                val h = hsv[0].toInt()
                val s = (hsv[1] * 100).toInt()
                val v = (hsv[2] * 100).toInt()
                "hsl($h, $s%, $v%)"
            }
            val argbHex = String.format(Locale.US, "0x%08X", favorite.colorArgb)
            val composeCode = "Color($argbHex)"
            val xmlCode = "<color name=\"picked_color\">${favorite.hex}</color>"
            val rgbCode = "rgb(${favorite.red}, ${favorite.green}, ${favorite.blue})"

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                KlickSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = KlickTheme.shapes.small,
                    backgroundColor = composeColor,
                    borderColor = colors.outline,
                    shadowEnabled = false
                ) {}

                KlickKeyValueTable(
                    rows = listOf(
                        KlickKeyValueRow(
                            key = stringResource(R.string.color_picker_format_hex),
                            value = favorite.hex,
                            onCopy = { onCopyText(favorite.hex, R.string.color_picker_copied_value) }
                        ),
                        KlickKeyValueRow(
                            key = stringResource(R.string.color_picker_format_rgb),
                            value = rgbCode,
                            onCopy = { onCopyText(rgbCode, R.string.color_picker_copied_value) }
                        ),
                        KlickKeyValueRow(
                            key = stringResource(R.string.color_picker_format_hsl),
                            value = hsl,
                            onCopy = { onCopyText(hsl, R.string.color_picker_copied_value) }
                        ),
                        KlickKeyValueRow(
                            key = stringResource(R.string.color_picker_format_argb),
                            value = argbHex,
                            onCopy = { onCopyText(argbHex, R.string.color_picker_copied_value) }
                        ),
                        KlickKeyValueRow(
                            key = stringResource(R.string.color_picker_format_compose),
                            value = composeCode,
                            onCopy = { onCopyText(composeCode, R.string.color_picker_copied_value) }
                        ),
                        KlickKeyValueRow(
                            key = stringResource(R.string.color_picker_format_xml),
                            value = xmlCode,
                            onCopy = { onCopyText(xmlCode, R.string.color_picker_copied_value) }
                        )
                    )
                )
            }
        }
    }
}
