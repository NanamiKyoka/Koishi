package com.nanami.koishi.feature.tools.postal_code.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.foundation.KlickSectionHeader
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.display.KlickResultCard
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.postal_code.engine.PostalRecord

@Composable
fun PostalResultCard(
    record: PostalRecord,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = KlickTheme.spacing

    KlickResultCard(
        title = record.postalCode,
        onCopy = onCopy,
        modifier = modifier
    ) {
        if (record.countryName.isNotBlank()) {
            KlickStatusBadge(
                text = record.countryName,
                accent = KlickAccent.Blue
            )
            Spacer(modifier = Modifier.height(spacing.gutterXs))
        }

        val regionPath = record.regionPath
        if (regionPath.isNotEmpty()) {
            PostalInfoRow(
                icon = Icons.Rounded.Place,
                text = regionPath.joinToString(separator = " · ")
            )
        }

        if (record.hasCoordinates) {
            if (regionPath.isNotEmpty()) {
                Spacer(modifier = Modifier.height(spacing.gutterXs))
            }
            PostalInfoRow(
                icon = Icons.Rounded.MyLocation,
                text = stringResource(
                    R.string.postal_coordinates_format,
                    record.latitude,
                    record.longitude
                )
            )
        }
    }
}

@Composable
private fun PostalInfoRow(
    icon: ImageVector,
    text: String
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Row(verticalAlignment = Alignment.Top) {
        KlickIcon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accents.blue,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(spacing.gutterSm))
        KlickText(
            text = text,
            style = KlickTextStyle.BodyMedium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostalHistorySection(
    history: List<String>,
    onPick: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = KlickTheme.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd)
    ) {
        KlickSectionHeader(
            title = stringResource(R.string.postal_history_title),
            trailingContent = {
                KlickButton(
                    text = stringResource(R.string.postal_history_clear),
                    variant = KlickButtonVariant.Ghost,
                    onClick = onClearAll,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        )

        Spacer(modifier = Modifier.height(spacing.gutterSm))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            history.forEach { keyword ->
                KlickChip(
                    label = keyword,
                    selected = false,
                    leadingIcon = Icons.Rounded.History,
                    onClick = { onPick(keyword) }
                )
            }
        }
    }
}

@Composable
fun PostalEmptyState(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: KlickAccent = KlickAccent.Blue,
    action: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null
) {
    val spacing = KlickTheme.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterLg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        KlickEmptyState(
            title = title,
            subtitle = description,
            icon = icon,
            accent = accent,
            bordered = true,
            action = action
        )

        if (footer != null) {
            Spacer(modifier = Modifier.height(spacing.gutterMd))
            footer()
        }
    }
}

@Composable
fun PostalResultHeader(
    resultCount: Int,
    sourceLabel: String,
    fromCache: Boolean,
    modifier: Modifier = Modifier
) {
    val spacing = KlickTheme.spacing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = spacing.gutterXs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        KlickText(
            text = stringResource(R.string.postal_result_count, resultCount),
            style = KlickTextStyle.LabelMedium,
            muted = true
        )

        KlickStatusBadge(
            text = if (fromCache) {
                stringResource(R.string.postal_source_cached, sourceLabel)
            } else {
                sourceLabel
            },
            accent = KlickAccent.Blue
        )
    }
}
