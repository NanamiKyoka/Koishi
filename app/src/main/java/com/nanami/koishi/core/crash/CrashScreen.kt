package com.nanami.koishi.core.crash

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth

@Composable
fun CrashScreen(
    crashReport: String,
    errorMessage: String,
    onRestartClick: () -> Unit
) {
    val context = LocalContext.current
    val copiedToast = stringResource(R.string.crash_copied_toast)
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(title = stringResource(R.string.crash_title))
        },
    ) { innerPadding ->
        AdaptiveContentWidth(maxWidth = 720.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val bannerFg = colors.contentColorFor(colors.accents.coral)
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = colors.accents.coral,
                    contentColor = bannerFg,
                    borderColor = colors.borderColorFor(colors.accents.coral),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KlickIconBadge(
                            icon = Icons.Rounded.BugReport,
                            accent = KlickAccent.Yellow,
                            size = 44.dp,
                            iconSize = 24.dp,
                            bordered = true,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            KlickText(
                                text = stringResource(R.string.crash_title),
                                style = KlickTextStyle.TitleMedium,
                                color = bannerFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            KlickText(
                                text = errorMessage.ifBlank { stringResource(R.string.crash_subtitle_default) },
                                style = KlickTextStyle.LabelSmall,
                                color = bannerFg,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                KlickSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = colors.surface,
                    borderColor = colors.outline,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val verticalScroll = rememberScrollState()
                        val horizontalScroll = rememberScrollState()

                        KlickText(
                            text = crashReport,
                            style = KlickTextStyle.LabelSmall,
                            color = colors.onSurface,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(verticalScroll)
                                .horizontalScroll(horizontalScroll),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KlickButton(
                        text = stringResource(R.string.crash_btn_copy),
                        variant = KlickButtonVariant.Surface,
                        leadingIcon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Koishi Crash Report", crashReport))
                            Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
                        },
                    )

                    KlickButton(
                        text = stringResource(R.string.crash_btn_restart),
                        variant = KlickButtonVariant.Primary,
                        leadingIcon = Icons.Rounded.RestartAlt,
                        modifier = Modifier.weight(1f),
                        onClick = onRestartClick,
                    )
                }
            }
        }
    }
}
