package com.nanami.koishi.feature.tools.lan_transfer

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.foundation.KlickSectionHeader
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.lan_transfer.engine.transfer.PickedFile

@Composable
internal fun SendSelectionOptions(
    onPickFiles: () -> Unit,
    onPickMedia: () -> Unit,
    onPickText: () -> Unit,
    onPickFolder: () -> Unit
) {
    val shadowOffset = KlickTheme.elevation.shadowOffset

    Column(verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm)) {
        KlickSectionHeader(title = stringResource(R.string.lan_transfer_selection_title))
        LazyRow(
            contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset),
            horizontalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm)
        ) {
            item {
                SelectionOptionButton(
                    icon = Icons.AutoMirrored.Rounded.InsertDriveFile,
                    label = stringResource(R.string.lan_transfer_pick_file),
                    accent = KlickAccent.Blue,
                    onClick = onPickFiles
                )
            }
            item {
                SelectionOptionButton(
                    icon = Icons.Rounded.Image,
                    label = stringResource(R.string.lan_transfer_pick_media),
                    accent = KlickAccent.Coral,
                    onClick = onPickMedia
                )
            }
            item {
                SelectionOptionButton(
                    icon = Icons.AutoMirrored.Rounded.TextSnippet,
                    label = stringResource(R.string.lan_transfer_pick_text),
                    accent = KlickAccent.Yellow,
                    onClick = onPickText
                )
            }
            item {
                SelectionOptionButton(
                    icon = Icons.Rounded.Folder,
                    label = stringResource(R.string.lan_transfer_pick_folder),
                    accent = KlickAccent.Mint,
                    onClick = onPickFolder
                )
            }
        }
    }
}

@Composable
private fun SelectionOptionButton(
    icon: ImageVector,
    label: String,
    accent: KlickAccent,
    onClick: () -> Unit
) {
    KlickSurface(
        modifier = Modifier
            .width(92.dp)
            .height(82.dp),
        shape = KlickTheme.shapes.medium,
        backgroundColor = KlickTheme.colors.surface,
        onClick = onClick,
        contentPadding = PaddingValues(KlickTheme.spacing.gutterSm),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KlickIconBadge(
                icon = icon,
                accent = accent,
                size = 34.dp,
                iconSize = 18.dp
            )
            Spacer(modifier = Modifier.height(6.dp))
            KlickText(
                text = label,
                style = KlickTextStyle.LabelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun SelectedItemsSummaryCard(
    files: List<PickedFile>,
    onClear: () -> Unit,
    onEdit: () -> Unit,
    onAdd: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickText(
                    text = stringResource(R.string.lan_transfer_selection_title),
                    style = KlickTextStyle.TitleMedium,
                    modifier = Modifier.weight(1f)
                )
                KlickIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.lan_transfer_clear_files),
                    size = 34.dp,
                    iconSize = 18.dp,
                    backgroundColor = colors.canvas,
                    onClick = onClear
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickStatusBadge(
                    text = stringResource(R.string.lan_transfer_selection_count, files.size),
                    accent = KlickAccent.Blue
                )
                KlickStatusBadge(
                    text = stringResource(
                        R.string.lan_transfer_selection_size,
                        formatBytes(files.sumOf { it.size })
                    ),
                    backgroundColor = colors.canvas
                )
            }
            val shadowOffset = KlickTheme.elevation.shadowOffset
            LazyRow(
                contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                items(files, key = { it.uri.toString() }) { file ->
                    SendItemThumbnail(
                        file = file,
                        size = 64.dp
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickButton(
                    text = stringResource(R.string.lan_transfer_edit_items),
                    variant = KlickButtonVariant.Surface,
                    onClick = onEdit
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickButton(
                    text = stringResource(R.string.lan_transfer_add_items),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Blue,
                    leadingIcon = Icons.Rounded.Add,
                    onClick = onAdd
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddItemsBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onPickFiles: () -> Unit,
    onPickMedia: () -> Unit,
    onPickText: () -> Unit,
    onPickFolder: () -> Unit
) {
    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.lan_transfer_add_items_title),
        subtitle = stringResource(R.string.lan_transfer_add_items_desc)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd),
            verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd),
            maxItemsInEachRow = 3
        ) {
            AddItemButton(
                icon = Icons.AutoMirrored.Rounded.InsertDriveFile,
                label = stringResource(R.string.lan_transfer_pick_file),
                accent = KlickAccent.Blue,
                onClick = onPickFiles
            )
            AddItemButton(
                icon = Icons.Rounded.Image,
                label = stringResource(R.string.lan_transfer_pick_media),
                accent = KlickAccent.Coral,
                onClick = onPickMedia
            )
            AddItemButton(
                icon = Icons.AutoMirrored.Rounded.TextSnippet,
                label = stringResource(R.string.lan_transfer_pick_text),
                accent = KlickAccent.Yellow,
                onClick = onPickText
            )
            AddItemButton(
                icon = Icons.Rounded.Folder,
                label = stringResource(R.string.lan_transfer_pick_folder),
                accent = KlickAccent.Mint,
                onClick = onPickFolder
            )
        }
    }
}

@Composable
private fun AddItemButton(
    icon: ImageVector,
    label: String,
    accent: KlickAccent,
    onClick: () -> Unit
) {
    KlickSurface(
        modifier = Modifier
            .width(96.dp)
            .height(86.dp),
        shape = KlickTheme.shapes.medium,
        backgroundColor = accent.resolve(KlickTheme.colors),
        onClick = onClick,
        contentPadding = PaddingValues(KlickTheme.spacing.gutterSm),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KlickIcon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            KlickText(
                text = label,
                style = KlickTextStyle.LabelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun SendItemThumbnail(
    file: PickedFile,
    size: Dp
) {
    val shape = KlickTheme.shapes.small
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .border(
                width = KlickTheme.elevation.borderWidth,
                color = KlickTheme.colors.outline,
                shape = shape
            )
    ) {
        when {
            file.mimeType.startsWith("image/") -> AsyncImage(
                model = file.uri,
                contentDescription = file.fileName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            file.mimeType.startsWith("video/") -> ThumbnailIcon(Icons.Rounded.Movie)

            file.mimeType.startsWith("text/") && file.previewText != null ->
                ThumbnailIcon(Icons.AutoMirrored.Rounded.TextSnippet)

            else -> ThumbnailIcon(Icons.AutoMirrored.Rounded.InsertDriveFile)
        }
    }
}

@Composable
private fun ThumbnailIcon(icon: ImageVector) {
    KlickSurface(
        shape = KlickTheme.shapes.small,
        backgroundColor = KlickTheme.colors.canvas,
        borderWidth = 0.dp,
        shadowEnabled = false,
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        KlickIcon(
            imageVector = icon,
            contentDescription = null,
            tint = KlickTheme.colors.onSurface,
            modifier = Modifier.size(26.dp)
        )
    }
}
