package com.nanami.koishi.feature.tools.image_compress.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.image_compress.CompressImageItem
import com.nanami.koishi.feature.tools.image_compress.CompressItemStatus
import com.nanami.koishi.feature.tools.image_compress.engine.ImageCompressMath

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageCompressItemCard(
    item: CompressImageItem,
    enabled: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val elevation = KlickTheme.elevation
    val thumbShape = KlickTheme.shapes.small

    val targetW = item.compressedWidth ?: item.estimatedWidth
    val targetH = item.compressedHeight ?: item.estimatedHeight
    val resolutionText = when {
        item.width <= 0 || item.height <= 0 -> null
        targetW > 0 && targetH > 0 && (targetW != item.width || targetH != item.height) ->
            "${item.width}×${item.height} → ${targetW}×${targetH}"
        else -> "${item.width}×${item.height}"
    }

    val originalSizeText = ImageCompressMath.formatFileSize(item.originalBytes)
    val newSizeText = if (item.isActualResult) {
        ImageCompressMath.formatFileSize(item.activeNewBytes)
    } else {
        "~${ImageCompressMath.formatFileSize(item.activeNewBytes)}"
    }

    val savings = item.savingsPercent
    val savingsText = when {
        savings > 0 -> "-$savings%"
        savings < 0 -> "+${-savings}%"
        else -> "0%"
    }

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
                model = item.uriString,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .background(colors.surfaceSubtle, thumbShape)
                    .border(elevation.borderWidth, colors.outline, thumbShape)
                    .clip(thumbShape)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KlickText(
                    text = item.displayName,
                    style = KlickTextStyle.LabelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (resolutionText != null) {
                    KlickText(
                        text = resolutionText,
                        style = KlickTextStyle.LabelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                        muted = true,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.originalBytes > 0L) {
                        KlickText(
                            text = "$originalSizeText → $newSizeText",
                            style = KlickTextStyle.LabelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                            maxLines = 1
                        )
                    }

                    when (item.status) {
                        CompressItemStatus.PROCESSING -> {
                            KlickLoadingIndicator(
                                size = 16.dp,
                                strokeWidth = 2.dp,
                                color = colors.accents.coral
                            )
                        }

                        CompressItemStatus.FAILED -> {
                            KlickStatusBadge(
                                text = stringResource(R.string.image_compress_status_failed),
                                backgroundColor = colors.error,
                                leadingIcon = Icons.Rounded.ErrorOutline
                            )
                        }

                        CompressItemStatus.DONE -> {
                            if (item.originalBytes > 0L) {
                                KlickStatusBadge(
                                    text = savingsText,
                                    accent = if (savings >= 0) KlickAccent.Mint else KlickAccent.Yellow,
                                    leadingIcon = Icons.Rounded.Check
                                )
                            } else {
                                KlickStatusBadge(
                                    text = stringResource(R.string.image_compress_status_done),
                                    accent = KlickAccent.Mint,
                                    leadingIcon = Icons.Rounded.Check
                                )
                            }
                            if (!item.reachedTarget) {
                                KlickStatusBadge(
                                    text = stringResource(R.string.image_compress_target_unmet_tag),
                                    accent = KlickAccent.Yellow
                                )
                            }
                        }

                        CompressItemStatus.IDLE -> {
                            if (item.originalBytes > 0L) {
                                KlickStatusBadge(
                                    text = stringResource(
                                        R.string.image_compress_estimate_badge,
                                        savingsText
                                    ),
                                    accent = if (savings >= 0) KlickAccent.Mint else KlickAccent.Yellow
                                )
                            }
                        }
                    }
                }
            }

            KlickIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.image_compress_remove_image),
                size = 32.dp,
                iconSize = 16.dp,
                enabled = enabled,
                backgroundColor = colors.surfaceSubtle,
                onClick = onRemove
            )
        }
    }
}
