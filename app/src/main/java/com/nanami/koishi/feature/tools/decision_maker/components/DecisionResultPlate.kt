package com.nanami.koishi.feature.tools.decision_maker.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickIcon
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedVisibility
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.icons.KlickIcons
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionOption

@Composable
fun DecisionResultPlate(
    option: DecisionOption?,
    settled: Boolean,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    pendingText: String? = null,
    onCopy: ((String) -> Unit)? = null
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val plateBackground = if (settled) colors.accents.yellow else colors.surface
    val plateContentColor = colors.contentColorFor(plateBackground)
    val resolvedPending = pendingText ?: stringResource(R.string.decision_result_pending)

    KlickSurface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 90.dp),
        shape = KlickTheme.shapes.large,
        backgroundColor = plateBackground,
        contentColor = plateContentColor,
        borderColor = colors.borderColorFor(plateBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm, Alignment.CenterVertically)
        ) {
            if (settled) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KlickIcon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = plateContentColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp)
                        )
                        KlickText(
                            text = stringResource(R.string.decision_result_title),
                            style = KlickTextStyle.LabelMedium,
                            color = plateContentColor.copy(alpha = 0.85f)
                        )
                        if (!badgeText.isNullOrBlank()) {
                            KlickStatusBadge(
                                text = badgeText,
                                backgroundColor = colors.surface
                            )
                        }
                    }

                    if (onCopy != null) {
                        KlickShadowSafeAnimatedVisibility(
                            visible = option != null,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        ) {
                            KlickIconButton(
                                icon = KlickIcons.ContentCopy,
                                contentDescription = stringResource(R.string.decision_copy_result),
                                size = 32.dp,
                                iconSize = 16.dp,
                                backgroundColor = colors.surface,
                                onClick = { option?.text?.let(onCopy) }
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = option to settled,
                transitionSpec = {
                    if (initialState.second && targetState.second) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f)) togetherWith
                            fadeOut(tween(120))
                    }
                },
                label = "decisionResultText"
            ) { (optionState, settledState) ->
                val displayText = optionState?.text ?: resolvedPending
                val textStyle = when {
                    optionState == null && !settledState -> KlickTextStyle.TitleMedium
                    displayText.length > 26 -> KlickTextStyle.TitleMedium
                    displayText.length > 12 -> KlickTextStyle.HeadlineMedium
                    else -> KlickTextStyle.HeadlineLargeMobile
                }
                KlickText(
                    text = displayText,
                    style = textStyle,
                    textAlign = TextAlign.Center,
                    softWrap = true,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = if (settledState) {
                        plateContentColor
                    } else {
                        plateContentColor.copy(alpha = 0.68f)
                    }
                )
            }
        }
    }
}
