package com.nanami.koishi.feature.tools.app_manager.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.navigation.KlickSearchBar
import com.nanami.klickui.components.overlays.KlickPopupMenu
import com.nanami.klickui.components.overlays.KlickPopupMenuEntry
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.app_manager.engine.AppFilterType
import com.nanami.koishi.feature.tools.app_manager.engine.AppSortOrder

@Composable
fun AppFilterBar(
    query: String,
    filterType: AppFilterType,
    sortOrder: AppSortOrder,
    resultCount: Int,
    onQueryChange: (String) -> Unit,
    onFilterChange: (AppFilterType) -> Unit,
    onSortChange: (AppSortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = KlickTheme.spacing
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val userLabel = stringResource(R.string.app_manager_filter_user)
    val systemLabel = stringResource(R.string.app_manager_filter_system)
    val allLabel = stringResource(R.string.app_manager_filter_all)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        KlickSearchBar(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(R.string.app_manager_search_placeholder),
            onClear = { onQueryChange("") }
        )

        KlickSegmentedControl(
            options = AppFilterType.entries,
            selectedOption = filterType,
            onOptionSelected = onFilterChange,
            optionLabel = { type ->
                when (type) {
                    AppFilterType.USER -> userLabel
                    AppFilterType.SYSTEM -> systemLabel
                    AppFilterType.ALL -> allLabel
                }
            },
            accent = KlickAccent.Purple
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            KlickStatusBadge(
                text = stringResource(R.string.app_manager_count_format, resultCount),
                accent = KlickAccent.Purple
            )

            Box {
                KlickChip(
                    label = stringResource(sortOrder.labelRes()),
                    selected = false,
                    leadingIcon = Icons.AutoMirrored.Rounded.Sort,
                    onClick = { sortMenuExpanded = true }
                )

                val entries = AppSortOrder.entries.map { order ->
                    val selected = order == sortOrder
                    KlickPopupMenuEntry.Item(
                        label = stringResource(order.labelRes()),
                        icon = if (selected) Icons.Rounded.Check else null,
                        highlighted = selected,
                        onClick = { onSortChange(order) }
                    )
                }

                KlickPopupMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                    entries = entries,
                    horizontalAlignment = Alignment.End,
                    accent = KlickAccent.Purple
                )
            }
        }
    }
}

private fun AppSortOrder.labelRes(): Int = when (this) {
    AppSortOrder.NAME -> R.string.app_manager_sort_name
    AppSortOrder.SIZE_DESC -> R.string.app_manager_sort_size
    AppSortOrder.LAST_UPDATE_DESC -> R.string.app_manager_sort_updated
    AppSortOrder.FIRST_INSTALL_DESC -> R.string.app_manager_sort_installed
}
