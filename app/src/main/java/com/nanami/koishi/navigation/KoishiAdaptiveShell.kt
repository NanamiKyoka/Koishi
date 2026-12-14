package com.nanami.koishi.navigation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedVisibility
import com.nanami.klickui.components.navigation.KlickBottomBarItem
import com.nanami.klickui.components.navigation.KlickFloatingBottomBar
import com.nanami.klickui.components.navigation.KlickNavRailItem
import com.nanami.klickui.components.navigation.KlickNavigationRail
import com.nanami.klickui.components.overlays.KlickToastHost
import com.nanami.klickui.components.overlays.KlickToastHostState
import com.nanami.klickui.theme.KlickMotion
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.BottomBarVisibilityController
import com.nanami.koishi.core.designsystem.adaptive.LocalBottomBarVisibilityController
import com.nanami.koishi.core.designsystem.adaptive.LocalWindowLayoutMode
import com.nanami.koishi.core.designsystem.adaptive.WindowLayoutMode
import com.nanami.koishi.core.designsystem.adaptive.windowLayoutModeForWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.home.MainTab

val LocalImmersiveFullscreenSetter = staticCompositionLocalOf<(Boolean) -> Unit> { {} }

@Composable
fun KoishiAdaptiveShell(
    selectedTab: MainTab,
    showBottomNavigation: Boolean,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val layoutMode = windowLayoutModeForWidth(maxWidth)
        val density = LocalDensity.current
        val hideThresholdPx = with(density) { 16.dp.toPx() }
        val showThresholdPx = with(density) { 10.dp.toPx() }
        val bottomBarVisibilityController = remember(hideThresholdPx, showThresholdPx) {
            BottomBarVisibilityController(
                hideThresholdPx = hideThresholdPx,
                showThresholdPx = showThresholdPx
            )
        }
        val toastHostState = remember { KlickToastHostState() }
        var isImmersiveFullscreen by remember { mutableStateOf(false) }
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        LaunchedEffect(selectedTab, showBottomNavigation, layoutMode) {
            if (
                layoutMode != WindowLayoutMode.COMPACT ||
                selectedTab != MainTab.TOOLBOX ||
                !showBottomNavigation
            ) {
                bottomBarVisibilityController.show()
            }
        }

        CompositionLocalProvider(
            LocalWindowLayoutMode provides layoutMode,
            LocalBottomBarVisibilityController provides bottomBarVisibilityController,
            LocalKoishiToastHost provides toastHostState,
            LocalImmersiveFullscreenSetter provides { isImmersiveFullscreen = it },
        ) {
            val tabs = MainTab.entries
            val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
            val configuration = LocalConfiguration.current
            val context = LocalContext.current
            if (layoutMode == WindowLayoutMode.COMPACT) {
                val bottomItems = remember(tabs, configuration, context) {
                    tabs.map { tab ->
                        KlickBottomBarItem(
                            label = context.getString(tab.titleRes),
                            icon = tab.icon(),
                        )
                    }
                }
                val isBottomBarVisible = showBottomNavigation && bottomBarVisibilityController.isVisible
                val toastBottomPadding by animateDpAsState(
                    targetValue = if (isBottomBarVisible) 96.dp else 16.dp,
                    animationSpec = KlickMotion.navDockSlideSpec(),
                    label = "koishiToastBottomPadding",
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(KlickTheme.colors.canvas),
                ) {
                    content(PaddingValues(bottom = navBarBottom + 96.dp))

                    if (!isImmersiveFullscreen) {
                        KlickToastHost(
                            hostState = toastHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = toastBottomPadding),
                        )

                        KlickFloatingBottomBar(
                            items = bottomItems,
                            selectedIndex = selectedIndex,
                            onSelect = { index -> onSelectTab(tabs[index]) },
                            visible = isBottomBarVisible,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .widthIn(max = 520.dp)
                                .navigationBarsPadding()
                                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
                        )
                    }
                }
            } else {
                val railItems = remember(tabs, configuration, context) {
                    tabs.map { tab ->
                        KlickNavRailItem(
                            label = context.getString(tab.titleRes),
                            icon = tab.icon(),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(KlickTheme.colors.canvas),
                ) {
                    KlickShadowSafeAnimatedVisibility(
                        visible = !isImmersiveFullscreen,
                        enter = fadeIn(animationSpec = KlickMotion.surfaceEnterSpec()) +
                            expandHorizontally(animationSpec = KlickMotion.navDockSlideSpec()),
                        exit = fadeOut(animationSpec = KlickMotion.surfaceExitSpec()) +
                            shrinkHorizontally(animationSpec = KlickMotion.navDockSlideSpec()),
                        label = "koishiNavigationRailVisibility",
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
                        ) {
                            KlickNavigationRail(
                                items = railItems,
                                selectedIndex = selectedIndex,
                                onSelect = { index -> onSelectTab(tabs[index]) },
                                showLabels = true,
                                modifier = Modifier.fillMaxHeight(),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clipToBounds(),
                    ) {
                        content(PaddingValues(bottom = if (isImmersiveFullscreen) 0.dp else navBarBottom))

                        if (!isImmersiveFullscreen) {
                            KlickToastHost(
                                hostState = toastHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private val MainTab.titleRes: Int
    get() = when (this) {
        MainTab.FAVORITES -> R.string.nav_favorites
        MainTab.TOOLBOX -> R.string.nav_toolbox
        MainTab.SETTINGS -> R.string.nav_settings
    }

private fun MainTab.icon(): ImageVector = when (this) {
    MainTab.FAVORITES -> Icons.Rounded.Favorite
    MainTab.TOOLBOX -> Icons.Rounded.Widgets
    MainTab.SETTINGS -> Icons.Rounded.Settings
}
