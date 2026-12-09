package com.nanami.koishi.feature.settings.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.theme.LocalKlickThemeRevealState
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.theme.ThemeMode

private val themeOptions = listOf(
    ThemeMode.SYSTEM,
    ThemeMode.LIGHT,
    ThemeMode.DARK,
)

@Composable
fun ThemeModeSelector(
    value: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val systemDark = isSystemInDarkTheme()
    val revealState = LocalKlickThemeRevealState.current
    var controlBounds by remember { mutableStateOf<Rect?>(null) }

    val labels = themeOptions.associateWith { stringResource(it.titleRes) }

    Column(modifier = modifier.fillMaxWidth()) {
        KlickText(
            text = stringResource(R.string.settings_theme_mode),
            style = KlickTextStyle.LabelMedium,
            muted = true,
        )

        Spacer(modifier = Modifier.height(10.dp))

        KlickSegmentedControl(
            options = themeOptions,
            selectedOption = value,
            onOptionSelected = { mode ->
                if (mode == value) return@KlickSegmentedControl
                val willDarkChange = isDarkFor(mode, systemDark) != isDarkFor(value, systemDark)
                val bounds = controlBounds
                if (willDarkChange && revealState != null && bounds != null) {
                    val index = themeOptions.indexOf(mode).coerceAtLeast(0)
                    val segmentWidth = bounds.width / themeOptions.size.toFloat()
                    val origin = Offset(
                        x = bounds.left + (index + 0.5f) * segmentWidth,
                        y = bounds.center.y,
                    )
                    revealState.toggleTheme(originInRoot = origin) {
                        onSelect(mode)
                    }
                } else {
                    onSelect(mode)
                }
            },
            optionLabel = { labels[it].orEmpty() },
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coordinates ->
                    if (coordinates.isAttached) {
                        controlBounds = coordinates.boundsInRoot()
                    }
                },
        )
    }
}

private fun isDarkFor(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}
