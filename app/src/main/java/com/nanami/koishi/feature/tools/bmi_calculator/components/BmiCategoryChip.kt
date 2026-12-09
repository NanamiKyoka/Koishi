package com.nanami.koishi.feature.tools.bmi_calculator.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.koishi.feature.tools.bmi_calculator.engine.BmiCategory

@Composable
fun BmiCategoryChip(
    category: BmiCategory,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    KlickStatusBadge(
        text = stringResource(category.labelRes),
        accent = category.toKlickAccent(),
        showDot = emphasized,
        modifier = modifier
    )
}
