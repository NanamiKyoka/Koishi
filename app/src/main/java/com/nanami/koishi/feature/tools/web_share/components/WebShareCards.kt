package com.nanami.koishi.feature.tools.web_share.components

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.display.KlickKeyValueRow
import com.nanami.klickui.components.display.KlickKeyValueTable
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedVisibility
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.components.lists.KlickSwipeAction
import com.nanami.klickui.components.lists.KlickSwipeActionItem
import com.nanami.klickui.components.lists.KlickSwipeActionState
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.web_share.WebShareUiState
import com.nanami.koishi.feature.tools.web_share.engine.ReceivedFileEntry
import com.nanami.koishi.feature.tools.web_share.engine.SharedFileEntry
import com.nanami.koishi.feature.tools.web_share.engine.UploadProgressEntry
import com.nanami.koishi.feature.tools.web_share.engine.WebShareQrUtil
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
internal fun WebShareControlCard(
    state: WebShareUiState,
    onToggleServer: (Boolean) -> Unit,
    onSelectAddress: (Int) -> Unit,
    onTogglePasscode: (Boolean) -> Unit,
    onRegeneratePasscode: () -> Unit,
    onToggleAllowUpload: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val urlCopiedMessage = stringResource(R.string.web_share_url_copied)
    val passcodeCopiedMessage = stringResource(R.string.web_share_passcode_copied)
    val primaryUrl = state.primaryUrl
    val qrBitmap = remember(primaryUrl) {
        primaryUrl?.let { WebShareQrUtil.generateBitmap(it, sizePx = 512)?.asImageBitmap() }
    }

    fun copyToClipboard(label: String, text: String, toastMessage: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        coroutineScope.launch {
            toastHost?.showToast(message = toastMessage, tone = KlickToastTone.Success)
        }
    }

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KlickIconBadge(
                    icon = Icons.Rounded.Language,
                    accent = if (state.isRunning) KlickAccent.Mint else KlickAccent.Blue,
                    size = 44.dp,
                    iconSize = 22.dp,
                    bordered = true
                )
                Spacer(modifier = Modifier.width(spacing.gutterMd))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                    ) {
                        KlickText(
                            text = stringResource(R.string.web_share_service_title),
                            style = KlickTextStyle.TitleMedium,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        KlickStatusBadge(
                            text = stringResource(
                                if (state.isRunning) R.string.web_share_status_running
                                else R.string.web_share_status_stopped
                            ),
                            accent = if (state.isRunning) KlickAccent.Mint else null,
                            backgroundColor = if (state.isRunning) null else colors.canvas,
                            showDot = state.isRunning
                        )
                    }
                    KlickText(
                        text = if (state.isRunning && state.port != null) {
                            stringResource(R.string.web_share_port_label, state.port)
                        } else {
                            stringResource(R.string.web_share_service_subtitle)
                        },
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
            }

            KlickButton(
                text = stringResource(
                    if (state.isRunning) R.string.web_share_stop_service
                    else R.string.web_share_start_service
                ),
                onClick = { onToggleServer(!state.isRunning) },
                variant = if (state.isRunning) KlickButtonVariant.Destructive else KlickButtonVariant.Primary,
                leadingIcon = if (state.isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                loading = state.isTransitioning,
                enabled = !state.isTransitioning,
                modifier = Modifier.fillMaxWidth()
            )

            KlickShadowSafeAnimatedVisibility(visible = state.isRunning && primaryUrl != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                ) {
                    if (qrBitmap != null) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            KlickSurface(
                                shape = KlickTheme.shapes.medium,
                                backgroundColor = Color.White,
                                shadowEnabled = false,
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = stringResource(R.string.web_share_qr_desc),
                                    modifier = Modifier
                                        .size(184.dp)
                                        .clip(KlickTheme.shapes.small)
                                        .background(Color.White)
                                )
                            }
                        }
                    }

                    val urls = state.accessUrls
                    if (urls.isNotEmpty()) {
                        val safeUrl = primaryUrl ?: urls.first()
                        KlickKeyValueTable(
                            rows = listOf(
                                KlickKeyValueRow(
                                    key = stringResource(R.string.web_share_address_label),
                                    value = safeUrl,
                                    monospaceValue = true,
                                    stacked = true,
                                    onCopy = {
                                        copyToClipboard("Koishi Web Share URL", safeUrl, urlCopiedMessage)
                                    }
                                )
                            )
                        )
                        if (urls.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                            ) {
                                urls.forEachIndexed { index, url ->
                                    val selected = index == state.selectedAddressIndex.coerceIn(0, urls.lastIndex)
                                    val hostLabel = url.removePrefix("http://").substringBefore(':')
                                    KlickButton(
                                        text = hostLabel,
                                        onClick = { onSelectAddress(index) },
                                        variant = if (selected) KlickButtonVariant.Accent else KlickButtonVariant.Surface,
                                        accent = KlickAccent.Blue,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            KlickDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    KlickText(
                        text = stringResource(R.string.web_share_passcode_toggle),
                        style = KlickTextStyle.LabelLarge
                    )
                    KlickText(
                        text = stringResource(R.string.web_share_passcode_desc),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickSwitch(
                    checked = state.passcodeEnabled,
                    onCheckedChange = onTogglePasscode,
                    checkedAccent = KlickAccent.Blue
                )
            }

            KlickShadowSafeAnimatedVisibility(visible = state.passcodeEnabled && state.passcode.isNotBlank()) {
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = colors.canvas,
                    shadowEnabled = false,
                    contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KlickIconBadge(
                            icon = Icons.Rounded.Lock,
                            accent = KlickAccent.Yellow,
                            size = 34.dp,
                            iconSize = 18.dp
                        )
                        Spacer(modifier = Modifier.width(spacing.gutterSm))
                        Column(modifier = Modifier.weight(1f)) {
                            KlickText(
                                text = stringResource(R.string.web_share_passcode_current),
                                style = KlickTextStyle.LabelSmall,
                                muted = true
                            )
                            KlickText(
                                text = state.passcode,
                                style = KlickTextStyle.TitleMedium,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        KlickIconButton(
                            icon = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.web_share_copy_passcode),
                            onClick = {
                                copyToClipboard("Koishi Web Share Passcode", state.passcode, passcodeCopiedMessage)
                            }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        KlickIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.web_share_regenerate_passcode),
                            onClick = onRegeneratePasscode
                        )
                    }
                }
            }

            KlickDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    KlickText(
                        text = stringResource(R.string.web_share_allow_upload_toggle),
                        style = KlickTextStyle.LabelLarge
                    )
                    KlickText(
                        text = stringResource(R.string.web_share_allow_upload_desc),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickSwitch(
                    checked = state.allowUpload,
                    onCheckedChange = onToggleAllowUpload,
                    checkedAccent = KlickAccent.Mint
                )
            }
        }
    }
}

@Composable
internal fun SharedFileRow(
    entry: SharedFileEntry,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val swipeState = remember(entry.id) { KlickSwipeActionState() }
    val removeLabel = stringResource(R.string.web_share_remove)
    val endActions = remember(entry.id, colors, removeLabel, onRemove) {
        listOf(
            KlickSwipeAction(
                label = removeLabel,
                icon = Icons.Rounded.Delete,
                containerColor = colors.accents.coral,
                contentColor = colors.contentColorFor(colors.accents.coral),
                onClick = onRemove
            )
        )
    }

    KlickSwipeActionItem(
        state = swipeState,
        endActions = endActions,
        modifier = modifier
    ) {
        KlickListItem(
            headline = entry.name,
            supportingText = formatFileSize(entry.size),
            leading = {
                KlickIconBadge(
                    icon = iconForMimeType(entry.mimeType),
                    accent = KlickAccent.Blue,
                    size = 40.dp,
                    iconSize = 20.dp
                )
            },
            contentPadding = PaddingValues(KlickTheme.spacing.gutterMd)
        )
    }
}

@Composable
internal fun ActiveUploadCard(
    entry: UploadProgressEntry,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val percentText = if (entry.totalBytes > 0L) {
        "${(entry.progress * 100f).toInt().coerceIn(0, 100)}%"
    } else {
        formatFileSize(entry.bytesReceived)
    }

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(spacing.gutterMd)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                KlickIconBadge(
                    icon = Icons.Rounded.CloudUpload,
                    accent = KlickAccent.Mint,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                KlickText(
                    text = entry.fileName,
                    style = KlickTextStyle.BodyMedium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                KlickText(
                    text = percentText,
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }
            if (entry.totalBytes > 0L) {
                KlickProgressBar(progress = entry.progress, accent = KlickAccent.Mint)
            } else {
                KlickProgressBar(accent = KlickAccent.Mint)
            }
        }
    }
}

@Composable
internal fun ReceivedFileRow(
    entry: ReceivedFileEntry,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val swipeState = remember(entry.id) { KlickSwipeActionState() }
    val removeLabel = stringResource(R.string.web_share_remove)
    val endActions = remember(entry.id, colors, removeLabel, onRemove) {
        listOf(
            KlickSwipeAction(
                label = removeLabel,
                icon = Icons.Rounded.Delete,
                containerColor = colors.accents.coral,
                contentColor = colors.contentColorFor(colors.accents.coral),
                onClick = onRemove
            )
        )
    }

    KlickSwipeActionItem(
        state = swipeState,
        endActions = endActions,
        modifier = modifier
    ) {
        KlickListItem(
            headline = entry.name,
            supportingText = formatFileSize(entry.size),
            leading = {
                KlickIconBadge(
                    icon = iconForMimeType(entry.mimeType),
                    accent = KlickAccent.Mint,
                    size = 40.dp,
                    iconSize = 20.dp
                )
            },
            trailing = {
                KlickIconButton(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = stringResource(R.string.web_share_open_file),
                    onClick = onOpen
                )
            },
            onClick = onOpen,
            contentPadding = PaddingValues(KlickTheme.spacing.gutterMd)
        )
    }
}

internal fun formatFileSize(bytes: Long): String {
    if (bytes < 0L) return "0 B"
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes / 1024.0
    var index = 0
    while (value >= 1024.0 && index < units.lastIndex) {
        value /= 1024.0
        index += 1
    }
    val pattern = if (value >= 100.0) "%.0f %s" else "%.1f %s"
    return String.format(Locale.US, pattern, value, units[index])
}

private fun iconForMimeType(mimeType: String): ImageVector {
    val lower = mimeType.lowercase(Locale.ROOT)
    return when {
        lower.startsWith("image/") -> Icons.Rounded.Image
        lower.startsWith("video/") -> Icons.Rounded.VideoFile
        lower.startsWith("audio/") -> Icons.Rounded.AudioFile
        lower.startsWith("text/") || lower.contains("pdf") -> Icons.Rounded.Description
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile
    }
}
