package com.nanami.koishi.feature.tools.screen_test.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickIcon
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.icons.KlickIcons
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.screen_test.ScreenTestMode
import com.nanami.koishi.feature.tools.screen_test.engine.ScreenDisplayFormatters
import com.nanami.koishi.feature.tools.screen_test.engine.ScreenDisplayInfo

@Composable
fun ScreenOverviewCard(
    displayInfo: ScreenDisplayInfo,
    completedCount: Int,
    totalModeCount: Int,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val resolutionText = ScreenDisplayFormatters.formatResolution(displayInfo.widthPx, displayInfo.heightPx)
    val aspectRatioText = ScreenDisplayFormatters.formatAspectRatio(displayInfo.widthPx, displayInfo.heightPx)
    val refreshRateText = ScreenDisplayFormatters.formatRefreshRateHz(displayInfo.currentRefreshRateHz)
    val densityText = ScreenDisplayFormatters.formatDensity(displayInfo.densityDpi, displayInfo.densityScale)
    val supportedRates = ScreenDisplayFormatters.distinctRefreshRates(displayInfo.supportedModes)
    val rateSubtitle = if (supportedRates.size > 1) {
        supportedRates.joinToString(" / ") { ScreenDisplayFormatters.formatRefreshRateHz(it) }
    } else {
        null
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
                KlickIconBadge(
                    icon = Icons.Rounded.Monitor,
                    accent = KlickAccent.Purple,
                    size = 44.dp,
                    iconSize = 24.dp,
                    bordered = true
                )
                Spacer(modifier = Modifier.width(spacing.gutterMd))
                Column(modifier = Modifier.weight(1f)) {
                    KlickText(
                        text = stringResource(R.string.screen_test_overview_title),
                        style = KlickTextStyle.HeadlineMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    KlickText(
                        text = stringResource(R.string.screen_test_overview_subtitle),
                        style = KlickTextStyle.LabelSmall,
                        muted = true,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickStatusBadge(
                    text = stringResource(R.string.screen_test_progress_format, completedCount, totalModeCount),
                    accent = if (completedCount == totalModeCount) KlickAccent.Mint else KlickAccent.Purple
                )
            }

            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.surfaceSubtle,
                borderColor = colors.divider,
                shadowEnabled = false,
                contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KlickIcon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = null,
                            tint = KlickAccent.Purple.resolve(colors),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(spacing.gutterXs))
                        KlickText(
                            text = stringResource(R.string.screen_test_param_resolution),
                            style = KlickTextStyle.LabelMedium,
                            muted = true
                        )
                    }
                    Spacer(modifier = Modifier.width(spacing.gutterSm))
                    KlickText(
                        text = if (aspectRatioText != "--") "$resolutionText ($aspectRatioText)" else resolutionText,
                        style = KlickTextStyle.LabelLarge,
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                DisplayMetricTile(
                    icon = Icons.Rounded.Speed,
                    label = stringResource(R.string.screen_test_param_refresh_rate),
                    value = refreshRateText,
                    subtitle = rateSubtitle,
                    accent = KlickAccent.Mint,
                    modifier = Modifier.weight(1f)
                )
                DisplayMetricTile(
                    icon = Icons.Rounded.Monitor,
                    label = stringResource(R.string.screen_test_param_dpi),
                    value = densityText,
                    subtitle = null,
                    accent = KlickAccent.Blue,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DisplayMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String?,
    accent: KlickAccent,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier,
        shape = KlickTheme.shapes.small,
        backgroundColor = colors.surfaceSubtle,
        borderColor = colors.divider,
        shadowEnabled = false,
        contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KlickIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent.resolve(colors),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(spacing.gutterXs))
                KlickText(
                    text = label,
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            KlickText(
                text = value,
                style = KlickTextStyle.LabelLarge,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                KlickText(
                    text = subtitle,
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ScreenTestModeCard(
    mode: ScreenTestMode,
    icon: ImageVector,
    accent: KlickAccent,
    isCompleted: Boolean,
    extraBadgeText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        shadowEnabled = true,
        onClick = onClick,
        role = Role.Button,
        contentPadding = PaddingValues(horizontal = spacing.gutterLg, vertical = spacing.gutterMd)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KlickIconBadge(
                icon = icon,
                accent = accent,
                size = 42.dp,
                iconSize = 22.dp,
                bordered = true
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
                        text = stringResource(mode.titleRes),
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (mode.isImmersiveFullscreen) {
                        KlickStatusBadge(
                            text = stringResource(R.string.screen_test_badge_fullscreen),
                            accent = KlickAccent.Blue
                        )
                    }
                    if (isCompleted) {
                        KlickStatusBadge(
                            text = stringResource(R.string.screen_test_badge_tested),
                            accent = KlickAccent.Mint
                        )
                    }
                    if (!extraBadgeText.isNullOrBlank()) {
                        KlickStatusBadge(
                            text = extraBadgeText,
                            accent = accent
                        )
                    }
                }
                KlickText(
                    text = stringResource(mode.descriptionRes),
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(spacing.gutterSm))
            KlickIcon(
                imageVector = KlickIcons.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
