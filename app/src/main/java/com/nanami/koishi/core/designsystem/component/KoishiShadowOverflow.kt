package com.nanami.koishi.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import com.nanami.klickui.theme.KlickTheme

/**
 * 为内部包含硬阴影组件的过渡容器预留右侧与底部的阴影溢出测量空间，避免动画期间被裁切。
 */
fun Modifier.koishiHardShadowOverflow(shadowOffset: Dp): Modifier = layout { measurable, constraints ->
    val shadowPx = shadowOffset.roundToPx().coerceAtLeast(0)
    if (shadowPx == 0) {
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            placeable.place(0, 0)
        }
    } else {
        val expandedConstraints = constraints.copy(
            minWidth = if (constraints.minWidth > 0) constraints.minWidth + shadowPx else 0,
            maxWidth = if (constraints.hasBoundedWidth) {
                (constraints.maxWidth + shadowPx).coerceAtLeast(constraints.minWidth + shadowPx)
            } else {
                constraints.maxWidth
            },
            minHeight = if (constraints.minHeight > 0) constraints.minHeight + shadowPx else 0,
            maxHeight = if (constraints.hasBoundedHeight) {
                (constraints.maxHeight + shadowPx).coerceAtLeast(constraints.minHeight + shadowPx)
            } else {
                constraints.maxHeight
            },
        )
        val placeable = measurable.measure(expandedConstraints)
        val layoutWidth = (placeable.width - shadowPx).coerceIn(constraints.minWidth, constraints.maxWidth)
        val layoutHeight = (placeable.height - shadowPx).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(layoutWidth, layoutHeight) {
            placeable.place(0, 0)
        }
    }
}

/**
 * 保留硬阴影溢出空间的 [AnimatedVisibility] 封装。
 */
@Composable
fun KoishiShadowSafeAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    shadowOffset: Dp = KlickTheme.elevation.shadowOffset,
    enter: EnterTransition = fadeIn() + expandIn(),
    exit: ExitTransition = shrinkOut() + fadeOut(),
    label: String = "KoishiShadowSafeAnimatedVisibility",
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.koishiHardShadowOverflow(shadowOffset),
        enter = enter,
        exit = exit,
        label = label,
    ) {
        Box(
            modifier = Modifier.absolutePadding(
                right = shadowOffset,
                bottom = shadowOffset,
            ),
            propagateMinConstraints = true,
        ) {
            content()
        }
    }
}
