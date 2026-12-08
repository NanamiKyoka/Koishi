package com.nanami.koishi.feature.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.composite.KlickExpandableCard
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.core.designsystem.theme.toKlickAccent
import com.nanami.koishi.core.model.ToolCategory
import com.nanami.koishi.core.model.ToolItem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategorySectionCard(
    category: ToolCategory,
    tools: List<ToolItem>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToolClick: (ToolItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shadowPad = KlickTheme.elevation.shadowOffset

    KlickExpandableCard(
        title = stringResource(category.titleRes),
        expanded = isExpanded,
        onExpandedChange = { onToggleExpand() },
        count = tools.size,
        badgeAccent = category.toKlickAccent(),
        modifier = modifier,
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = shadowPad, bottom = shadowPad),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            tools.forEach { tool ->
                ToolChip(
                    tool = tool,
                    onClick = { onToolClick(tool) },
                    onLongClick = { onToggleFavorite(tool.id) },
                )
            }
        }
    }
}
