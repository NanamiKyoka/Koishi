package com.nanami.koishi.feature.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.navigation.KlickSearchBar
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R

@Composable
fun SearchInputField(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = KlickTheme.spacing

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
    ) {
        KlickIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.btn_back),
            onClick = onBack,
        )

        KlickSearchBar(
            query = value,
            onQueryChange = onValueChange,
            placeholder = stringResource(R.string.search_tools_placeholder),
            onSearch = { onSearch() },
            onClear = onClear,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
        )
    }
}
