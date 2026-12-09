package com.nanami.koishi.feature.tools.mini_apps.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickAlertDialog
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import kotlinx.coroutines.launch

@Composable
fun AddMiniAppDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (url: String, title: String) -> Unit
) {
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val emptyClipboardMessage = stringResource(R.string.mini_apps_clipboard_empty)
    var url by remember(visible) { mutableStateOf("") }
    var name by remember(visible) { mutableStateOf("") }

    val submit = {
        if (url.isNotBlank()) onConfirm(url, name)
    }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.mini_apps_dialog_add_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.mini_apps_dialog_add_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            confirmEnabled = url.isNotBlank(),
            confirmAccent = KlickAccent.Yellow,
            onConfirm = submit,
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd)) {
            KlickTextField(
                value = url,
                onValueChange = { url = it },
                label = stringResource(R.string.mini_apps_dialog_url_label),
                placeholder = stringResource(R.string.mini_apps_dialog_url_hint),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next
                ),
                trailingIcon = {
                    KlickIconButton(
                        icon = Icons.Rounded.ContentPaste,
                        contentDescription = stringResource(R.string.mini_apps_paste),
                        size = 30.dp,
                        iconSize = 16.dp,
                        backgroundColor = KlickTheme.colors.canvas,
                        onClick = {
                            val pasted = readClipboard(context)
                            if (pasted.isNullOrBlank()) {
                                coroutineScope.launch {
                                    toastHost?.showToast(
                                        message = emptyClipboardMessage,
                                        tone = KlickToastTone.Warning
                                    )
                                }
                            } else {
                                url = pasted
                            }
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )

            KlickTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.mini_apps_dialog_name_label),
                placeholder = stringResource(R.string.mini_apps_dialog_name_hint),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ClearBrowsingDataDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    KlickAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.mini_apps_clean_dialog_title),
        confirmText = stringResource(R.string.mini_apps_clean_confirm),
        dismissText = stringResource(R.string.dialog_cancel),
        onConfirm = onConfirm
    ) {
        KlickText(
            text = stringResource(R.string.mini_apps_clean_dialog_desc),
            style = KlickTextStyle.BodyMedium,
            muted = true
        )
    }
}

private fun readClipboard(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0)?.coerceToText(context)?.toString()
}
