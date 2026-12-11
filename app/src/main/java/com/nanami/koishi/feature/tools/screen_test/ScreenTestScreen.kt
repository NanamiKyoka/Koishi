package com.nanami.koishi.feature.tools.screen_test

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.foundation.KlickSectionHeader
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.feature.tools.screen_test.components.BorderGridTestCanvas
import com.nanami.koishi.feature.tools.screen_test.components.GrayscaleGradientTestCanvas
import com.nanami.koishi.feature.tools.screen_test.components.MultiTouchTestCanvas
import com.nanami.koishi.feature.tools.screen_test.components.RefreshRateTestView
import com.nanami.koishi.feature.tools.screen_test.components.ScreenOverviewCard
import com.nanami.koishi.feature.tools.screen_test.components.ScreenTestModeCard
import com.nanami.koishi.feature.tools.screen_test.components.SolidColorTestCanvas
import com.nanami.koishi.feature.tools.screen_test.engine.ScreenDisplayFormatters
import com.nanami.koishi.navigation.LocalImmersiveFullscreenSetter

@Composable
fun ScreenTestRoute(
    viewModel: ScreenTestViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ScreenTestScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun ScreenTestScreen(
    state: ScreenTestUiState,
    onEvent: (ScreenTestUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val window = remember(context) { context.findActivity()?.window }
    val setShellImmersive = LocalImmersiveFullscreenSetter.current
    val latestAutoMaxBrightness by rememberUpdatedState(state.autoMaxBrightness)

    BackHandler(enabled = state.activeMode != null) {
        onEvent(ScreenTestUiEvent.OnExitMode)
    }

    val keepScreenAwake = state.activeMode != null
    DisposableEffect(keepScreenAwake, view) {
        val previousKeepScreenOn = view.keepScreenOn
        if (keepScreenAwake) {
            view.keepScreenOn = true
        }
        onDispose {
            view.keepScreenOn = previousKeepScreenOn
        }
    }

    val isImmersive = state.isImmersiveFullscreen
    DisposableEffect(isImmersive) {
        setShellImmersive(isImmersive)
        onDispose {
            setShellImmersive(false)
        }
    }

    DisposableEffect(isImmersive, window, lifecycleOwner) {
        if (!isImmersive || window == null) {
            onDispose { }
        } else {
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            val previousBehavior = controller.systemBarsBehavior
            val previousBrightness = window.attributes.screenBrightness
            val previousCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode
            } else {
                0
            }

            fun applyImmersiveState() {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())

                val params = window.attributes
                var paramsChanged = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    params.layoutInDisplayCutoutMode !=
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                ) {
                    params.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    paramsChanged = true
                }
                if (latestAutoMaxBrightness &&
                    params.screenBrightness != WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
                ) {
                    params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
                    paramsChanged = true
                }
                if (paramsChanged) {
                    window.attributes = params
                }
            }

            applyImmersiveState()

            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    applyImmersiveState()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                val restoreParams = window.attributes
                restoreParams.screenBrightness = if (previousBrightness >= 0f) {
                    previousBrightness
                } else {
                    WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    restoreParams.layoutInDisplayCutoutMode = previousCutoutMode
                }
                window.attributes = restoreParams
                controller.systemBarsBehavior = previousBehavior
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    when (state.activeMode) {
        ScreenTestMode.SOLID_COLOR -> {
            SolidColorTestCanvas(
                currentColor = state.currentSolidColor,
                colorIndex = state.solidColorIndex,
                totalCount = state.solidColorTotal,
                onNextColor = { onEvent(ScreenTestUiEvent.OnNextSolidColor) },
                onExit = { onEvent(ScreenTestUiEvent.OnExitMode) },
                modifier = modifier
            )
        }

        ScreenTestMode.GRAYSCALE_GRADIENT -> {
            GrayscaleGradientTestCanvas(
                pattern = state.grayscalePattern,
                onNextPattern = { onEvent(ScreenTestUiEvent.OnNextGrayscalePattern) },
                onExit = { onEvent(ScreenTestUiEvent.OnExitMode) },
                modifier = modifier
            )
        }

        ScreenTestMode.MULTI_TOUCH -> {
            MultiTouchTestCanvas(
                activeTouchCount = state.activeTouchCount,
                maxTouchCount = state.maxTouchCount,
                onTouchCountChanged = { count ->
                    onEvent(ScreenTestUiEvent.OnTouchCountChanged(count))
                },
                onReset = { onEvent(ScreenTestUiEvent.OnResetMultiTouch) },
                onExit = { onEvent(ScreenTestUiEvent.OnExitMode) },
                modifier = modifier
            )
        }

        ScreenTestMode.REFRESH_RATE -> {
            RefreshRateTestView(
                displayInfo = state.displayInfo,
                frameMetrics = state.frameMetrics,
                onFrameTimestamp = { frameTimeNanos ->
                    onEvent(ScreenTestUiEvent.OnFrameTimestamp(frameTimeNanos))
                },
                onResetMetrics = { onEvent(ScreenTestUiEvent.OnResetFrameMetrics) },
                onExit = { onEvent(ScreenTestUiEvent.OnExitMode) },
                modifier = modifier
            )
        }

        ScreenTestMode.BORDER_GRID -> {
            BorderGridTestCanvas(
                style = state.borderGridStyle,
                onNextStyle = { onEvent(ScreenTestUiEvent.OnNextBorderGridStyle) },
                onExit = { onEvent(ScreenTestUiEvent.OnExitMode) },
                modifier = modifier
            )
        }

        null -> {
            ScreenTestEntryPage(
                state = state,
                onEvent = onEvent,
                onBack = onBack,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun ScreenTestEntryPage(
    state: ScreenTestUiState,
    onEvent: (ScreenTestUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val modes = remember { ScreenTestMode.entries }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_screen_test_name),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.screen_test_refresh_info),
                        onClick = { onEvent(ScreenTestUiEvent.OnRefreshDisplayInfo) }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 720.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.pageMargin,
                    end = spacing.pageMargin + shadowOffset,
                    top = spacing.gutterMd,
                    bottom = spacing.gutterXl + shadowOffset + navBarsBottom
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                item(key = "overview") {
                    ScreenOverviewCard(
                        displayInfo = state.displayInfo,
                        completedCount = state.completedCount,
                        totalModeCount = modes.size
                    )
                }

                item(key = "auto_brightness") {
                    KlickListItem(
                        headline = stringResource(R.string.screen_test_auto_brightness_title),
                        supportingText = stringResource(R.string.screen_test_auto_brightness_desc),
                        supportingMaxLines = 2,
                        leading = {
                            KlickIconBadge(
                                icon = Icons.Rounded.BrightnessHigh,
                                accent = KlickAccent.Yellow,
                                size = 38.dp,
                                iconSize = 20.dp,
                                bordered = true
                            )
                        },
                        trailing = {
                            KlickSwitch(
                                checked = state.autoMaxBrightness,
                                onCheckedChange = { enabled ->
                                    onEvent(ScreenTestUiEvent.OnToggleAutoMaxBrightness(enabled))
                                },
                                checkedAccent = KlickAccent.Purple
                            )
                        },
                        onClick = {
                            onEvent(ScreenTestUiEvent.OnToggleAutoMaxBrightness(!state.autoMaxBrightness))
                        }
                    )
                }

                item(key = "modes_header") {
                    KlickSectionHeader(
                        title = stringResource(R.string.screen_test_modes_section_title)
                    )
                }

                items(
                    items = modes,
                    key = { it.name }
                ) { mode ->
                    val extraBadge = when (mode) {
                        ScreenTestMode.MULTI_TOUCH -> if (state.maxTouchCount > 0) {
                            stringResource(R.string.screen_test_touch_peak_badge, state.maxTouchCount)
                        } else {
                            null
                        }
                        ScreenTestMode.REFRESH_RATE -> {
                            val hz = ScreenDisplayFormatters.formatRefreshRateHz(
                                state.displayInfo.currentRefreshRateHz
                            )
                            hz.takeIf { it != "--" }
                        }
                        else -> null
                    }
                    ScreenTestModeCard(
                        mode = mode,
                        icon = modeIcon(mode),
                        accent = modeAccent(mode),
                        isCompleted = state.completedModes.contains(mode),
                        extraBadgeText = extraBadge,
                        onClick = { onEvent(ScreenTestUiEvent.OnEnterMode(mode)) }
                    )
                }
            }
        }
    }
}

private fun modeIcon(mode: ScreenTestMode): ImageVector = when (mode) {
    ScreenTestMode.SOLID_COLOR -> Icons.Rounded.Palette
    ScreenTestMode.GRAYSCALE_GRADIENT -> Icons.Rounded.Gradient
    ScreenTestMode.MULTI_TOUCH -> Icons.Rounded.TouchApp
    ScreenTestMode.REFRESH_RATE -> Icons.Rounded.Speed
    ScreenTestMode.BORDER_GRID -> Icons.Rounded.GridOn
}

private fun modeAccent(mode: ScreenTestMode): KlickAccent = when (mode) {
    ScreenTestMode.SOLID_COLOR -> KlickAccent.Coral
    ScreenTestMode.GRAYSCALE_GRADIENT -> KlickAccent.Blue
    ScreenTestMode.MULTI_TOUCH -> KlickAccent.ElectricPurple
    ScreenTestMode.REFRESH_RATE -> KlickAccent.Mint
    ScreenTestMode.BORDER_GRID -> KlickAccent.Yellow
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
