package com.nanami.koishi.feature.tools.exif_cleaner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.exif_cleaner.ExifImageItem
import com.nanami.koishi.feature.tools.exif_cleaner.engine.CleanExecutionStrategy
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifCleanerPolicy
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifRiskLevel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExifPreviewCard(
    item: ExifImageItem,
    onPreviewImage: () -> Unit,
    onCopySummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val elevation = KlickTheme.elevation
    val parsed = item.parsedData
    val thumbShape = KlickTheme.shapes.medium

    val formatLabel = item.mimeType
        ?.substringAfter('/')
        ?.uppercase()
        ?.takeIf { it.isNotBlank() }
        ?: item.displayName.substringAfterLast('.', "").uppercase().ifBlank { "IMAGE" }

    val metaLine = buildString {
        if (parsed.width > 0 && parsed.height > 0) {
            append("${parsed.width}×${parsed.height}")
        }
        if (item.sizeBytes > 0L) {
            if (isNotEmpty()) append(" · ")
            append(ExifCleanerPolicy.formatFileSize(item.sizeBytes))
        }
        if (formatLabel.isNotBlank()) {
            if (isNotEmpty()) append(" · ")
            append(formatLabel)
        }
    }

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        shadowEnabled = true,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = item.uriString,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .background(colors.surfaceSubtle, thumbShape)
                        .border(elevation.borderWidth, colors.outline, thumbShape)
                        .clip(thumbShape)
                        .clickable(onClick = onPreviewImage)
                )

                Spacer(modifier = Modifier.width(spacing.gutterMd))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KlickText(
                        text = item.displayName,
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (metaLine.isNotBlank()) {
                        KlickText(
                            text = metaLine,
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
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        when (parsed.riskLevel) {
                            ExifRiskLevel.HIGH -> {
                                KlickStatusBadge(
                                    text = stringResource(
                                        R.string.exif_cleaner_risk_gps,
                                        parsed.sensitiveFieldCount
                                    ),
                                    backgroundColor = colors.error,
                                    leadingIcon = Icons.Rounded.LocationOn
                                )
                            }

                            ExifRiskLevel.LOW -> {
                                KlickStatusBadge(
                                    text = stringResource(
                                        R.string.exif_cleaner_risk_metadata,
                                        parsed.sensitiveFieldCount
                                    ),
                                    accent = KlickAccent.Yellow,
                                    leadingIcon = Icons.Rounded.Info
                                )
                            }

                            ExifRiskLevel.NONE -> {
                                KlickStatusBadge(
                                    text = stringResource(R.string.exif_cleaner_risk_none),
                                    accent = KlickAccent.Mint,
                                    leadingIcon = Icons.Rounded.VerifiedUser
                                )
                            }
                        }

                        item.cleanResult?.let { result ->
                            KlickStatusBadge(
                                text = stringResource(
                                    R.string.exif_cleaner_cleaned_badge,
                                    result.beforeSensitiveCount,
                                    result.afterSensitiveCount
                                ),
                                accent = KlickAccent.Mint,
                                leadingIcon = Icons.Rounded.CheckCircle
                            )
                        }
                    }
                }
            }

            if (parsed.gpsSummary != null || parsed.dateTimeSummary != null || parsed.deviceSummary != null) {
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.small,
                    backgroundColor = colors.surfaceSubtle,
                    borderColor = colors.divider,
                    shadowEnabled = false,
                    contentPadding = PaddingValues(
                        horizontal = spacing.gutterMd,
                        vertical = spacing.gutterSm
                    )
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        parsed.gpsSummary?.let { gps ->
                            SummaryInlineRow(
                                label = stringResource(R.string.exif_cleaner_field_gps_coordinates),
                                value = gps,
                                isMonospace = true
                            )
                        }
                        parsed.dateTimeSummary?.let { dt ->
                            SummaryInlineRow(
                                label = stringResource(R.string.exif_cleaner_field_datetime_original),
                                value = dt,
                                isMonospace = true
                            )
                        }
                        parsed.deviceSummary?.let { device ->
                            SummaryInlineRow(
                                label = stringResource(R.string.exif_cleaner_summary_device),
                                value = device,
                                isMonospace = false
                            )
                        }
                    }
                }
            }

            item.cleanResult?.let { result ->
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.small,
                    backgroundColor = colors.surfaceSubtle,
                    borderColor = colors.accents.mint,
                    shadowEnabled = false,
                    contentPadding = PaddingValues(
                        horizontal = spacing.gutterMd,
                        vertical = spacing.gutterSm
                    )
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KlickText(
                                text = stringResource(
                                    R.string.exif_cleaner_item_compare,
                                    result.beforeSensitiveCount,
                                    result.afterSensitiveCount
                                ),
                                style = KlickTextStyle.LabelMedium
                            )
                            KlickStatusBadge(
                                text = stringResource(
                                    if (result.usedStrategy == CleanExecutionStrategy.LOSSLESS_EXIF_STRIP) {
                                        R.string.exif_cleaner_strategy_lossless
                                    } else {
                                        R.string.exif_cleaner_strategy_reencode
                                    }
                                ),
                                accent = KlickAccent.Mint
                            )
                        }
                        if (result.outputPathOrUri.isNotBlank()) {
                            KlickText(
                                text = result.outputPathOrUri,
                                style = KlickTextStyle.LabelSmall,
                                fontFamily = FontFamily.Monospace,
                                muted = true,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            KlickButton(
                text = stringResource(R.string.exif_cleaner_copy_summary),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.ContentCopy,
                enabled = parsed.fields.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                onClick = onCopySummary
            )
        }
    }
}

@Composable
private fun SummaryInlineRow(
    label: String,
    value: String,
    isMonospace: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        KlickText(
            text = label,
            style = KlickTextStyle.LabelMedium,
            muted = true
        )
        Spacer(modifier = Modifier.width(12.dp))
        KlickText(
            text = value,
            style = KlickTextStyle.LabelMedium,
            fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
            fontFeatureSettings = if (isMonospace) "tnum" else null,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
