package com.nanami.koishi.feature.tools.exif_cleaner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickIcon
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.exif_cleaner.ExifCleanItemStatus
import com.nanami.koishi.feature.tools.exif_cleaner.ExifImageItem
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifRiskLevel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExifBatchSelectorRow(
    items: List<ExifImageItem>,
    selectedItemId: String?,
    highRiskCount: Int,
    enabled: Boolean,
    onSelectItem: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddPhotos: () -> Unit,
    onAddFiles: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterXs),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                KlickStatusBadge(
                    text = stringResource(R.string.exif_cleaner_selected_count, items.size),
                    accent = KlickAccent.Coral
                )
                if (highRiskCount > 0) {
                    KlickStatusBadge(
                        text = stringResource(R.string.exif_cleaner_gps_count_badge, highRiskCount),
                        backgroundColor = colors.error
                    )
                }
            }

            Spacer(modifier = Modifier.width(spacing.gutterSm))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)
            ) {
                KlickButton(
                    text = stringResource(R.string.exif_cleaner_add_more),
                    variant = KlickButtonVariant.Surface,
                    leadingIcon = Icons.Rounded.AddPhotoAlternate,
                    enabled = enabled,
                    onClick = onAddPhotos
                )
                KlickIconButton(
                    icon = Icons.Rounded.FolderOpen,
                    contentDescription = stringResource(R.string.exif_cleaner_pick_files),
                    enabled = enabled,
                    backgroundColor = colors.surface,
                    onClick = onAddFiles
                )
                KlickIconButton(
                    icon = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(R.string.exif_cleaner_clear_all),
                    enabled = enabled,
                    backgroundColor = colors.surfaceSubtle,
                    onClick = onClearAll
                )
            }
        }

        if (items.size > 1) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                items(items, key = { it.id }) { item ->
                    val isSelected = item.id == selectedItemId
                    val riskColor = when (item.parsedData.riskLevel) {
                        ExifRiskLevel.HIGH -> colors.error
                        ExifRiskLevel.LOW -> colors.accents.yellow
                        ExifRiskLevel.NONE -> colors.accents.mint
                    }
                    KlickSurface(
                        modifier = Modifier
                            .width(148.dp)
                            .clickable { onSelectItem(item.id) },
                        shape = KlickTheme.shapes.medium,
                        backgroundColor = if (isSelected) colors.surface else colors.surfaceSubtle,
                        borderColor = if (isSelected) colors.accents.coral else colors.outline,
                        shadowEnabled = isSelected,
                        contentPadding = PaddingValues(spacing.gutterSm)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clip(KlickTheme.shapes.small)
                                    .background(colors.surfaceSubtle)
                                    .border(
                                        width = KlickTheme.elevation.borderWidth,
                                        color = colors.outline,
                                        shape = KlickTheme.shapes.small
                                    )
                            ) {
                                AsyncImage(
                                    model = item.uriString,
                                    contentDescription = item.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // 右上角移除按钮
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(colors.surface.copy(alpha = 0.9f))
                                        .border(1.dp, colors.outline, CircleShape)
                                        .clickable(enabled = enabled) { onRemoveItem(item.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    KlickIcon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.exif_cleaner_remove_image),
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }

                                // 左下角风险指示点 / 状态
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(4.dp)
                                ) {
                                    when (item.status) {
                                        ExifCleanItemStatus.PROCESSING -> {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.surface.copy(alpha = 0.9f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                KlickLoadingIndicator(
                                                    size = 12.dp,
                                                    strokeWidth = 2.dp,
                                                    color = colors.accents.coral
                                                )
                                            }
                                        }

                                        ExifCleanItemStatus.DONE -> {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accents.mint)
                                                    .border(1.dp, colors.outline, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                KlickIcon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = colors.contentColorFor(colors.accents.mint),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }

                                        ExifCleanItemStatus.FAILED -> {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.error)
                                                    .border(1.dp, colors.outline, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                KlickIcon(
                                                    imageVector = Icons.Rounded.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = colors.contentColorFor(colors.error),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }

                                        ExifCleanItemStatus.IDLE -> {
                                            Box(
                                                modifier = Modifier
                                                    .size(11.dp)
                                                    .clip(CircleShape)
                                                    .background(riskColor)
                                                    .border(1.5.dp, colors.surface, CircleShape)
                                            )
                                        }
                                    }
                                }
                            }

                            KlickText(
                                text = item.displayName,
                                style = KlickTextStyle.LabelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
