package com.nanami.koishi.feature.tools.today_in_history.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.lists.KlickExpandableCard
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickMotion
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.today_in_history.engine.HistoryEvent

@Composable
fun TimelineEventItem(
    event: HistoryEvent,
    index: Int,
    expanded: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onToggle: () -> Unit,
    onImageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val nodeColor by animateColorAsState(
        targetValue = if (expanded) colors.accents.blue else colors.surface,
        animationSpec = KlickMotion.stateSwitchSpec(),
        label = "timelineNodeColor"
    )
    val lineColor = colors.outline.copy(alpha = 0.28f)

    Row(modifier = modifier.fillMaxWidth()) {
        TimelineNode(
            index = index,
            nodeColor = nodeColor,
            isSelected = expanded,
            isFirst = isFirst,
            isLast = isLast,
            lineColor = lineColor
        )

        KlickExpandableCard(
            title = event.title,
            expanded = expanded,
            onExpandedChange = { onToggle() },
            leading = { YearBadge(year = event.year) },
            contentPadding = PaddingValues(spacing.gutterLg),
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else spacing.gutterMd)
        ) {
            if (event.content.isNotBlank()) {
                KlickText(
                    text = event.content,
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
            } else {
                KlickText(
                    text = stringResource(R.string.history_no_detail),
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
            }

            if (event.imageUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(spacing.gutterSm))
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(event.imageUrl)
                        .crossfade(true)
                        .diskCachePolicy(CachePolicy.DISABLED)
                        .build(),
                    contentDescription = event.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(KlickTheme.shapes.medium)
                        .background(colors.canvas)
                        .border(
                            width = KlickTheme.elevation.borderWidth,
                            color = colors.outline,
                            shape = KlickTheme.shapes.medium
                        )
                        .clickable(onClick = onImageClick)
                )
            }
        }
    }
}

@Composable
private fun TimelineNode(
    index: Int,
    nodeColor: Color,
    isSelected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    lineColor: Color
) {
    val colors = KlickTheme.colors
    val elevation = KlickTheme.elevation

    Column(
        modifier = Modifier.width(36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .height(16.dp)
                .width(2.dp)
                .background(if (isFirst) Color.Transparent else lineColor)
        )

        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(nodeColor)
                .border(elevation.borderWidth, colors.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            KlickText(
                text = (index + 1).toString(),
                style = KlickTextStyle.LabelSmall,
                color = if (isSelected) colors.contentColorFor(nodeColor) else colors.onSurface,
                fontFamily = FontFamily.Monospace
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .width(2.dp)
                .background(if (isLast) Color.Transparent else lineColor)
        )
    }
}

@Composable
fun YearBadge(year: Int, modifier: Modifier = Modifier) {
    KlickStatusBadge(
        text = if (year > 0) stringResource(R.string.history_year_label, year)
        else stringResource(R.string.history_year_unknown),
        accent = KlickAccent.Blue,
        modifier = modifier
    )
}

@Composable
fun TimelineEmptyState(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: KlickAccent = KlickAccent.Blue,
    action: (@Composable () -> Unit)? = null
) {
    val spacing = KlickTheme.spacing

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterXl),
        contentAlignment = Alignment.TopCenter
    ) {
        KlickEmptyState(
            title = title,
            subtitle = description,
            icon = icon,
            accent = accent,
            bordered = true,
            action = action
        )
    }
}
