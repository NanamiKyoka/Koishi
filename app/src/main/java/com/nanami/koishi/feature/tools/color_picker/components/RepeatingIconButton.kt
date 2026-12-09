package com.nanami.koishi.feature.tools.color_picker.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.theme.KlickTheme
import kotlinx.coroutines.delay

@Composable
fun RepeatingIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = KlickTheme.colors
    val currentOnClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed, enabled) {
        if (isPressed && enabled) {
            currentOnClick()
            delay(320)
            while (isPressed && enabled) {
                currentOnClick()
                delay(65)
            }
        }
    }

    val backgroundColor = when {
        !enabled -> colors.canvas
        isPressed -> colors.accents.coral
        else -> colors.surface
    }
    val contentColor = if (enabled) colors.contentColorFor(backgroundColor) else colors.onSurfaceMuted
    val borderColor = if (enabled && isPressed) colors.outlineAccent else colors.outline

    KlickSurface(
        modifier = modifier
            .size(44.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    waitForUpOrCancellation()
                    isPressed = false
                }
            },
        shape = CircleShape,
        backgroundColor = backgroundColor,
        contentColor = contentColor,
        borderColor = borderColor,
        shadowEnabled = enabled,
        pressed = isPressed && enabled,
        enabled = enabled,
        contentPadding = PaddingValues(0.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
