package com.nanami.koishi.feature.tools.ruler.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.navigation.KlickBottomBarItem
import com.nanami.klickui.components.navigation.KlickFloatingBottomBar
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.ruler.RulerTargetMode

@Composable
fun RulerBottomBar(
    currentMode: RulerTargetMode,
    onModeSelected: (RulerTargetMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val items = listOf(
        KlickBottomBarItem(
            label = stringResource(R.string.ruler_straight_title),
            icon = Icons.Rounded.Straighten
        ),
        KlickBottomBarItem(
            label = stringResource(R.string.ruler_protractor_title),
            icon = Icons.Rounded.SquareFoot
        )
    )
    val selectedIndex = if (currentMode == RulerTargetMode.RULER) 0 else 1

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
        contentAlignment = Alignment.Center
    ) {
        KlickFloatingBottomBar(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = { index ->
                onModeSelected(
                    if (index == 0) RulerTargetMode.RULER else RulerTargetMode.PROTRACTOR
                )
            },
            activeIndicatorColor = colors.accents.mint,
            modifier = Modifier.widthIn(max = 420.dp)
        )
    }
}
