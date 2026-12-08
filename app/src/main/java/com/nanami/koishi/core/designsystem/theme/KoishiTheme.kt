package com.nanami.koishi.core.designsystem.theme

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.nanami.klickui.theme.KlickTheme
import com.nanami.klickui.theme.LocalKlickThemeRevealState
import com.nanami.koishi.core.data.preferences.ThemePreferences

@Composable
fun KoishiTheme(
    appTheme: AppTheme? = null,
    amoled: Boolean? = null,
    darkTheme: Boolean? = null,
    animateThemeChanges: Boolean = false,
    applySystemBars: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current

    BaseKoishiTheme(
        appTheme = appTheme ?: ThemePreferences.appTheme(context),
        isDark = darkTheme ?: ThemePreferences.themeMode(context).isDarkTheme,
        isAmoled = amoled ?: ThemePreferences.isAmoled(context),
        animateThemeChanges = animateThemeChanges,
        applySystemBars = applySystemBars,
        content = content,
    )
}

@Composable
private fun BaseKoishiTheme(
    appTheme: AppTheme,
    isDark: Boolean,
    isAmoled: Boolean,
    animateThemeChanges: Boolean,
    applySystemBars: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val themeSpec = remember(appTheme, context) {
        appTheme.toKlickThemeSpec(context)
    }

    val view = LocalView.current
    val revealState = LocalKlickThemeRevealState.current
    val statusBarDark = if (revealState != null && revealState.isRevealing && !revealState.hasRevealReachedTop) {
        !isDark
    } else {
        isDark
    }
    if (applySystemBars && !view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !statusBarDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    KlickTheme(
        spec = themeSpec,
        darkTheme = isDark,
        amoled = isAmoled,
        animateThemeChanges = animateThemeChanges,
        content = content,
    )
}
