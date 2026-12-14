package com.nanami.koishi.feature.tools.bmi_calculator.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.DeleteOutline
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.lists.KlickSwipeAction
import com.nanami.klickui.components.lists.KlickSwipeActionItem
import com.nanami.klickui.components.lists.KlickSwipeActionState
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.bmi_calculator.BmiRecordUi
import com.nanami.koishi.feature.tools.bmi_calculator.BmiTrendDirection

@Composable
fun BmiRecordItem(
    record: BmiRecordUi,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val bandColors = rememberBmiBandColors()
    val accentColor = bandColors.of(record.category)
    val swipeState = remember(record.id) { KlickSwipeActionState() }
    val deleteLabel = stringResource(R.string.bmi_delete_record)
    val endActions = remember(record.id, colors, deleteLabel, onDelete) {
        listOf(
            KlickSwipeAction(
                label = deleteLabel,
                icon = Icons.Rounded.DeleteOutline,
                containerColor = colors.accents.coral,
                contentColor = colors.contentColorFor(colors.accents.coral),
                onClick = onDelete,
            )
        )
    }

    KlickSwipeActionItem(
        modifier = modifier.fillMaxWidth(),
        state = swipeState,
        endActions = endActions,
    ) {
        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.medium,
            backgroundColor = if (isSelected) accentColor.copy(alpha = 0.14f) else colors.surface,
            borderColor = if (isSelected) colors.outlineAccent else colors.outline,
            onClick = onClick,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(accentColor)
                        .border(1.dp, colors.outline, RoundedCornerShape(3.dp))
                )

                Spacer(modifier = Modifier.width(spacing.gutterMd))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs)
                    ) {
                        KlickText(
                            text = record.timeText,
                            style = KlickTextStyle.LabelSmall,
                            muted = true
                        )
                        if (record.isLatest) {
                            KlickStatusBadge(
                                text = stringResource(R.string.bmi_record_latest),
                                accent = KlickAccent.Yellow
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                    ) {
                        KlickText(
                            text = stringResource(R.string.bmi_record_bmi, record.bmiText),
                            style = KlickTextStyle.TitleMedium,
                            color = bandColors.textOf(record.category),
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        )
                        BmiCategoryChip(category = record.category)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KlickText(
                            text = stringResource(
                                R.string.bmi_record_detail,
                                record.heightText,
                                record.weightText
                            ),
                            style = KlickTextStyle.LabelSmall,
                            muted = true,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (record.deltaDirection != BmiTrendDirection.FLAT) {
                            Spacer(modifier = Modifier.width(spacing.gutterSm))
                            KlickIcon(
                                imageVector = record.deltaDirection.trendIcon(),
                                contentDescription = null,
                                tint = colors.onSurfaceMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            KlickText(
                                text = stringResource(
                                    if (record.deltaDirection == BmiTrendDirection.UP) {
                                        R.string.bmi_record_delta_up
                                    } else {
                                        R.string.bmi_record_delta_down
                                    },
                                    record.deltaText
                                ),
                                style = KlickTextStyle.LabelSmall,
                                muted = true
                            )
                        } else if (record.deltaText.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(spacing.gutterSm))
                            KlickText(
                                text = stringResource(R.string.bmi_record_delta_same),
                                style = KlickTextStyle.LabelSmall,
                                muted = true
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun BmiTrendDirection.trendIcon(): ImageVector = when (this) {
    BmiTrendDirection.UP -> Icons.AutoMirrored.Rounded.TrendingUp
    BmiTrendDirection.DOWN -> Icons.AutoMirrored.Rounded.TrendingDown
    BmiTrendDirection.FLAT -> Icons.AutoMirrored.Rounded.TrendingFlat
}
