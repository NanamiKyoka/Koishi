package com.nanami.koishi.feature.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.lists.KlickGroupedList
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.components.overlays.KlickModalDialog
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
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
        ) {
            groupedTools.forEach { (category, categoryTools) ->
                KlickGroupedList(
                    title = stringResource(category.titleRes),
                    containerColor = colors.canvas,
                    showShadow = false,
                    dividerStartPadding = spacing.gutterMd * 2 + 20.dp,
                ) {
                    items(categoryTools, key = { it.id }) { tool ->
                        val hidden = hiddenToolIds.contains(tool.id)
                        KlickListItem(
                            headline = stringResource(tool.nameRes),
                            supportingText = stringResource(tool.descriptionRes),
                            supportingMaxLines = 1,
                            contentPadding = PaddingValues(
                                horizontal = spacing.gutterMd,
                                vertical = spacing.gutterSm,
                            ),
                            leading = {
                                KlickIcon(
                                    imageVector = tool.icon,
                                    contentDescription = null,
                                    tint = colors.onSurfaceMuted,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            trailing = {
                                KlickSwitch(
                                    checked = hidden,
                                    onCheckedChange = { onToolHiddenChange(tool.id, it) },
                                    checkedAccent = tool.category.toKlickAccent(),
                                )
                            },
                            onClick = { onToolHiddenChange(tool.id, !hidden) },
                        )
                    }
                }
            }
        }
    }
}
