package com.nanami.koishi.feature.tools.ruler

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.feature.tools.ruler.components.ProtractorCardIllustration
import com.nanami.koishi.feature.tools.ruler.components.RulerCardIllustration

enum class RulerTargetMode {
    RULER,
    PROTRACTOR
}

@Composable
fun RulerSelectionScreen(
    onBack: () -> Unit,
    onSelectMode: (RulerTargetMode) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickScaffold(
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.ruler_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back)
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 1000.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterLg)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                RulerModeCard(
                    title = stringResource(R.string.ruler_straight_title),
                    description = stringResource(R.string.ruler_straight_desc),
                    onClick = { onSelectMode(RulerTargetMode.RULER) }
                ) {
                    RulerCardIllustration(
                        size = 96.dp,
                        tint = Color(0xFF8E8474)
                    )
                }

                RulerModeCard(
                    title = stringResource(R.string.ruler_protractor_title),
                    description = stringResource(R.string.ruler_protractor_desc),
                    onClick = { onSelectMode(RulerTargetMode.PROTRACTOR) }
                ) {
                    ProtractorCardIllustration(
                        size = 96.dp,
                        tint = Color(0xFF3E6971)
                    )
                }
            }
        }
    }
}

@Composable
private fun RulerModeCard(
    title: String,
    description: String,
    onClick: () -> Unit,
    illustration: @Composable () -> Unit
) {
    val colors = KlickTheme.colors

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        onClick = onClick,
        contentPadding = PaddingValues(start = 24.dp, end = 16.dp, top = 24.dp, bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                KlickText(
                    text = title,
                    style = KlickTextStyle.HeadlineMedium,
                    color = colors.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                KlickText(
                    text = description,
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
            }
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .padding(start = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                illustration()
            }
        }
    }
}
