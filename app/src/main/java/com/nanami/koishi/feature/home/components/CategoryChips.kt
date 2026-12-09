package com.nanami.koishi.feature.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.core.designsystem.theme.toKlickAccent
import com.nanami.koishi.core.model.ToolCategory

@Composable
fun CategoryChips(
    categories: List<ToolCategory>,
    selectedCategory: ToolCategory,
    onSelectCategory: (ToolCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = KlickTheme.spacing
    val shadowPad = KlickTheme.elevation.shadowOffset.coerceAtLeast(4.dp)
    val items = listOf(ToolCategory.ALL) + categories.filter { it != ToolCategory.ALL }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = spacing.pageMargin,
            end = spacing.pageMargin + shadowPad,
            top = 2.dp,
            bottom = shadowPad,
        ),
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
    ) {
        items(items = items, key = { it.name }) { category ->
            val selected = category == selectedCategory
            KlickChip(
                label = stringResource(category.titleRes),
                selected = selected,
                leadingIcon = if (selected) Icons.Rounded.Check else null,
                selectedAccent = category.toKlickAccent(),
                onClick = { onSelectCategory(category) },
            )
        }
    }
}
