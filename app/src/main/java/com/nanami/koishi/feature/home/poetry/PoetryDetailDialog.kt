package com.nanami.koishi.feature.home.poetry

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastHostState
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun PoetryDetailDialog(
    sentence: Hitokoto,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
    visible: Boolean = true,
) {
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val failedText = stringResource(R.string.hitokoto_browser_failed)

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.hitokoto_dialog_title),
        actions = null,
        footer = {
            KlickButton(
                text = stringResource(R.string.hitokoto_open_website),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                onClick = {
                    openHitokotoWebsite(
                        context = context,
                        url = sentence.websiteUrl,
                        failedText = failedText,
                        toastHost = toastHost,
                        scope = scope,
                    )
                },
            )
            KlickButton(
                text = stringResource(R.string.hitokoto_refresh),
                variant = KlickButtonVariant.Primary,
                leadingIcon = if (isRefreshing) null else Icons.Rounded.Refresh,
                loading = isRefreshing,
                enabled = !isRefreshing,
                onClick = onRefresh,
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
        ) {
            SelectionContainer {
                KlickText(
                    text = sentence.text,
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface,
                )
            }

            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                contentPadding = PaddingValues(spacing.gutterMd),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                ) {
                    PoetryMetaRow(
                        label = stringResource(R.string.hitokoto_author_label),
                        value = sentence.author.ifBlank { stringResource(R.string.hitokoto_unknown) },
                    )
                    KlickDivider(
                        thickness = 1.dp,
                        color = colors.outline.copy(alpha = 0.2f),
                    )
                    PoetryMetaRow(
                        label = stringResource(R.string.hitokoto_source_label),
                        value = sentence.source.ifBlank { stringResource(R.string.hitokoto_unknown) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PoetryMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KlickText(
            text = label,
            style = KlickTextStyle.LabelMedium,
            muted = true,
        )
        Spacer(modifier = Modifier.width(10.dp))
        KlickText(
            text = value,
            style = KlickTextStyle.BodyMedium,
            color = KlickTheme.colors.onSurface,
        )
    }
}

private fun openHitokotoWebsite(
    context: Context,
    url: String,
    failedText: String,
    toastHost: KlickToastHostState?,
    scope: CoroutineScope,
) {
    try {
        CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            if (toastHost != null) {
                scope.launch {
                    toastHost.showToast(
                        message = failedText,
                        tone = KlickToastTone.Error,
                    )
                }
            } else {
                Toast.makeText(context, R.string.hitokoto_browser_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
