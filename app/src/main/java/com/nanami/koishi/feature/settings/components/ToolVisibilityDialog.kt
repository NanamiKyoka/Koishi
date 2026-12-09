package com.nanami.koishi.feature.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.theme.toKlickAccent
import com.nanami.koishi.core.model.ToolCategory
import com.nanami.koishi.core.model.ToolItem

@Composable
fun ToolVisibilityDialog(
    tools: List<ToolItem>,
    hiddenToolIds: Set<String>,
    onToolHiddenChange: (String, Boolean) -> Unit,
    onShowAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val groupedTools = remember(tools) {
        ToolCategory.entries
            .filter { it != ToolCategory.ALL }
            .mapNotNull { category ->
                tools.filter { it.category == category }
                    .takeIf { it.isNotEmpty() }
                    ?.let { category to it }
            }
    }
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickModalDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_tool_visibility_dialog_title),
        subtitle = stringResource(R.string.settings_tool_visibility_dialog_desc),
        actions = null,
        footer = {
            KlickButton(
                text = stringResource(R.string.settings_tool_visibility_show_all),
                variant = KlickButtonVariant.Ghost,
                enabled = hiddenToolIds.isNotEmpty(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                onClick = onShowAll,
            )
            KlickButton(
                text = stringResource(R.string.settings_tool_visibility_done),
                variant = KlickButtonVariant.Primary,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = onDismiss,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = KlickTheme.elevation.shadowOffset, bottom = KlickTheme.elevation.shadowOffset),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
        ) {
            groupedTools.forEachIndexed { groupIndex, (category, categoryTools) ->
                if (groupIndex > 0) {
                    KlickDivider(
                        thickness = 1.dp,
                        color = colors.outline.copy(alpha = 0.2f),
                    )
                }
                KlickText(
                    text = stringResource(category.titleRes),
                    style = KlickTextStyle.LabelMedium,
                    color = colors.primary,
                    modifier = Modifier.padding(top = if (groupIndex == 0) 0.dp else 4.dp),
                )
                categoryTools.forEach { tool ->
                    ToolVisibilityRow(
                        tool = tool,
                        hidden = hiddenToolIds.contains(tool.id),
                        onHiddenChange = { hidden -> onToolHiddenChange(tool.id, hidden) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolVisibilityRow(
    tool: ToolItem,
    hidden: Boolean,
    onHiddenChange: (Boolean) -> Unit
) {
    val colors = KlickTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onHiddenChange(!hidden) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KlickIcon(
            imageVector = tool.icon,
            contentDescription = null,
            tint = colors.onSurfaceMuted,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            KlickText(
                text = stringResource(tool.nameRes),
                style = KlickTextStyle.TitleMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            KlickText(
                text = stringResource(tool.descriptionRes),
                style = KlickTextStyle.LabelSmall,
                muted = true,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        KlickSwitch(
            checked = hidden,
            onCheckedChange = onHiddenChange,
            checkedAccent = tool.category.toKlickAccent(),
        )
    }
}
