package com.nanami.koishi.feature.tools.decision_maker.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.foundation.KlickIcon
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val HOLD_CHARGE_DELAY_MS = 180L

@Composable
fun DecisionHoldChargeButton(
    text: String,
    isCharging: Boolean,
    loading: Boolean,
    enabled: Boolean,
    chargeAccent: KlickAccent = KlickAccent.Yellow,
    gestureKey: Any? = Unit,
    onTap: () -> Unit,
    onStartCharge: () -> Unit,
    onReleaseCharge: () -> Unit,
    onCancelCharge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val elevation = KlickTheme.elevation
    val scope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }

    val enabledState = rememberUpdatedState(enabled)
    val loadingState = rememberUpdatedState(loading)
    val onTapState = rememberUpdatedState(onTap)
    val onStartChargeState = rememberUpdatedState(onStartCharge)
    val onReleaseChargeState = rememberUpdatedState(onReleaseCharge)
    val onCancelChargeState = rememberUpdatedState(onCancelCharge)

    val interactive = enabled && !loading
    val containerColor = when {
        !enabled -> colors.disabledContainer
        isCharging -> chargeAccent.resolve(colors)
        else -> colors.primary
    }
    val contentColor = if (!enabled) {
        colors.onSurfaceDisabled
    } else {
        colors.contentColorFor(containerColor)
    }
    val borderColor = if (!enabled) {
        colors.outlineDisabled
    } else {
        colors.borderColorFor(containerColor)
    }

    KlickSurface(
        modifier = modifier
            .semantics { role = Role.Button }
            .pointerInput(gestureKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!enabledState.value || loadingState.value) {
                        return@awaitEachGesture
                    }
                    down.consume()
                    isPressed = true
                    var enteredCharge = false
                    var completedNormally = false
                    val chargeJob = scope.launch {
                        delay(HOLD_CHARGE_DELAY_MS)
                        if (enabledState.value && !loadingState.value) {
                            enteredCharge = true
                            onStartChargeState.value()
                        }
                    }

                    try {
                        val up = waitForUpOrCancellation()
                        completedNormally = true
                        chargeJob.cancel()
                        if (up != null) {
                            up.consume()
                            if (enteredCharge) {
                                onReleaseChargeState.value()
                            } else if (enabledState.value && !loadingState.value) {
                                onTapState.value()
                            }
                        } else if (enteredCharge) {
                            onCancelChargeState.value()
                        }
                    } finally {
                        chargeJob.cancel()
                        isPressed = false
                        if (!completedNormally && enteredCharge) {
                            onCancelChargeState.value()
                        }
                    }
                }
            },
        shape = KlickTheme.shapes.medium,
        backgroundColor = containerColor,
        contentColor = contentColor,
        borderColor = borderColor,
        borderWidth = elevation.borderWidth,
        shadowEnabled = interactive,
        pressTranslation = elevation.pressTranslation,
        pressed = (isPressed && interactive) || (loading && enabled),
        enabled = interactive,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                KlickLoadingIndicator(
                    size = 16.dp,
                    strokeWidth = 2.dp,
                    color = contentColor,
                    trackColor = containerColor,
                    borderColor = borderColor
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
            } else {
                KlickIcon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(spacing.gutterSm))
            }
            KlickText(
                text = text,
                style = KlickTextStyle.LabelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
