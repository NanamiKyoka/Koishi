package com.nanami.koishi.feature.tools.bmi_calculator.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nanami.klickui.components.overlays.KlickAlertDialog
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.koishi.R

@Composable
fun BmiClearAllDialog(
    visible: Boolean,
    recordCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    KlickAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.bmi_clear_title),
        confirmText = stringResource(R.string.bmi_clear_confirm),
        dismissText = stringResource(R.string.bmi_clear_cancel),
        onConfirm = onConfirm
    ) {
        KlickText(
            text = stringResource(R.string.bmi_clear_message, recordCount),
            style = KlickTextStyle.BodyMedium,
            muted = true
        )
    }
}
