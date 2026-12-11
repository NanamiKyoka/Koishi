package com.nanami.koishi.feature.tools.screen_test.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.screen_test.engine.SolidColorItem
import kotlinx.coroutines.delay

@Composable
fun SolidColorTestCanvas(
    currentColor: SolidColorItem,
    colorIndex: Int,
    totalCount: Int,
    onNextColor: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHint by remember { mutableStateOf(true) }
    val latestOnNext by rememberUpdatedState(onNextColor)
    val latestOnExit by rememberUpdatedState(onExit)

    LaunchedEffect(Unit) {
        delay(2400L)
        showHint = false
    }

    val colorName = stringResource(solidColorLabelRes(currentColor.id))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(currentColor.argb))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { latestOnNext() },
                    onDoubleTap = { latestOnExit() }
                )
            }
    ) {
        AnimatedVisibility(
            visible = showHint,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 48.dp)
        ) {
            KlickSurface(
                shape = CircleShape,
                backgroundColor = Color(0xCC16181D),
                contentColor = Color.White,
                borderColor = Color.White.copy(alpha = 0.28f),
                shadowEnabled = false,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    KlickText(
                        text = "$colorName (${colorIndex + 1}/$totalCount)",
                        style = KlickTextStyle.LabelLarge,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum"
                    )
                    KlickText(
                        text = stringResource(R.string.screen_test_solid_hint),
                        style = KlickTextStyle.LabelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

private fun solidColorLabelRes(colorId: String): Int = when (colorId) {
    "red" -> R.string.screen_test_color_red
    "green" -> R.string.screen_test_color_green
    "blue" -> R.string.screen_test_color_blue
    "white" -> R.string.screen_test_color_white
    "black" -> R.string.screen_test_color_black
    "gray_50" -> R.string.screen_test_color_gray_50
    "cyan" -> R.string.screen_test_color_cyan
    "magenta" -> R.string.screen_test_color_magenta
    "yellow" -> R.string.screen_test_color_yellow
    else -> R.string.screen_test_color_white
}
