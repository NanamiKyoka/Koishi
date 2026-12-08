package com.nanami.koishi.feature.tools.compass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.KlickButton
import com.nanami.klickui.components.KlickButtonVariant
import com.nanami.klickui.components.KlickScaffold
import com.nanami.klickui.components.KlickText
import com.nanami.klickui.components.KlickTextStyle
import com.nanami.klickui.components.KlickTopBar
import com.nanami.klickui.components.composite.KlickKeyValueRow
import com.nanami.klickui.components.composite.KlickKeyValueTable
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.feature.tools.compass.components.CompassRose
import com.nanami.koishi.feature.tools.compass.components.CompassStatusCard

@Composable
fun CompassRoute(
    viewModel: CompassViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current

    DisposableEffect(viewModel, view) {
        val previousKeepScreenOn = view.keepScreenOn
        view.keepScreenOn = true
        viewModel.onEvent(CompassUiEvent.OnStart)
        onDispose {
            viewModel.onEvent(CompassUiEvent.OnStop)
            view.keepScreenOn = previousKeepScreenOn
        }
    }

    CompassScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun CompassScreen(
    state: CompassUiState,
    onEvent: (CompassUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_compass_name),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back)
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 720.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                if (!state.isSupported) {
                    CompassStatusCard(
                        state = state.copy(errorRes = R.string.compass_sensor_unavailable)
                    )
                } else {
                    CompassRose(
                        headingDeg = state.frame.headingDeg,
                        direction = state.direction
                    )

                    CompassStatusCard(state = state)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        KlickButton(
                            text = stringResource(
                                if (state.isHeld) {
                                    R.string.compass_unlock
                                } else {
                                    R.string.compass_hold
                                }
                            ),
                            variant = if (state.isHeld) KlickButtonVariant.Accent else KlickButtonVariant.Surface,
                            accent = KlickAccent.Purple,
                            leadingIcon = if (state.isHeld) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            onClick = { onEvent(CompassUiEvent.OnToggleHold) }
                        )
                    }

                    KlickKeyValueTable(
                        title = stringResource(R.string.compass_reading_title),
                        rows = listOf(
                            KlickKeyValueRow(
                                key = stringResource(R.string.compass_heading),
                                value = stringResource(
                                    R.string.compass_degrees_format,
                                    state.frame.headingDeg.toInt()
                                )
                            ),
                            KlickKeyValueRow(
                                key = stringResource(R.string.compass_pitch),
                                value = stringResource(
                                    R.string.compass_angle_format,
                                    state.frame.pitchDeg.toInt()
                                )
                            ),
                            KlickKeyValueRow(
                                key = stringResource(R.string.compass_roll),
                                value = stringResource(
                                    R.string.compass_angle_format,
                                    state.frame.rollDeg.toInt()
                                )
                            )
                        )
                    )

                    KlickText(
                        text = stringResource(R.string.compass_note),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
            }
        }
    }
}
