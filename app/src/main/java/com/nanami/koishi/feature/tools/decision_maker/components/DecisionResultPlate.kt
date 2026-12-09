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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionOption

@Composable
fun DecisionResultPlate(
    option: DecisionOption?,
    settled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val plateBackground = if (settled) colors.accents.yellow else colors.surface
    val plateContentColor = colors.contentColorFor(plateBackground)

    KlickSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = KlickTheme.shapes.large,
        backgroundColor = plateBackground,
        contentColor = plateContentColor,
        borderColor = colors.borderColorFor(plateBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KlickIcon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = plateContentColor.copy(alpha = 0.8f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                KlickText(
                    text = stringResource(R.string.decision_result_title),
                    style = KlickTextStyle.LabelMedium,
                    color = plateContentColor.copy(alpha = 0.8f)
                )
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
                KlickText(
                    text = optionState?.text
                        ?: stringResource(R.string.decision_result_pending),
                    style = KlickTextStyle.HeadlineLargeMobile,
                    textAlign = TextAlign.Center,
                    color = if (settledState) {
                        plateContentColor
                    } else {
                        plateContentColor.copy(alpha = 0.6f)
                    }
                )
            }
        }
    }
}
