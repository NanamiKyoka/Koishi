package com.nanami.koishi.feature.tools.text_apps.common

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import kotlinx.coroutines.launch

fun copyTextToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Koishi text tool", text))
}

fun readTextFromClipboard(context: Context): String {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = clipboard.primaryClip ?: return ""
    if (clip.itemCount == 0) return ""
    return clip.getItemAt(0).coerceToText(context).toString()
}

@Composable
fun rememberTextFileImportLauncher(
    inlineLimitBytes: Long = TextFileIo.DEFAULT_INLINE_LIMIT_BYTES,
    onImported: (ImportedTextFile) -> Unit,
    onError: (TextImportException) -> Unit
): ActivityResultLauncher<Array<String>> {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnImported = rememberUpdatedState(onImported)
    val currentOnError = rememberUpdatedState(onError)

    return rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                TextFileIo.importDocument(context, uri, inlineLimitBytes)
            }.onSuccess {
                currentOnImported.value(it)
            }.onFailure {
                currentOnError.value(
                    it as? TextImportException
                        ?: TextImportException(TextImportErrorKind.READ_FAILED, cause = it)
                )
            }
        }
    }
}

fun textImportErrorMessage(context: Context, error: TextImportException): String = when (error.kind) {
    TextImportErrorKind.TOO_LARGE -> context.getString(
        R.string.text_tool_file_too_large,
        formatByteCount(error.byteLimit ?: TextFileIo.DEFAULT_INLINE_LIMIT_BYTES)
    )

    TextImportErrorKind.UNSUPPORTED_ENCODING -> context.getString(R.string.text_tool_unsupported_encoding)
    TextImportErrorKind.READ_FAILED -> context.getString(R.string.text_tool_import_failed)
}

fun formatByteCount(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MiB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(java.util.Locale.US, "%.0f KiB", bytes / 1024.0)
    else -> "$bytes B"
}

val TEXT_FILE_MIME_TYPES = arrayOf(
    "application/json",
    "text/*",
    "application/xml",
    "application/octet-stream"
)

const val MAX_INLINE_TEXT_CHARS = 1024 * 1024

@Composable
fun TextToolLargeFileCard(
    file: ImportedTextFile,
    modifier: Modifier = Modifier
) {
    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = KlickTheme.colors.surface,
        contentPadding = PaddingValues(KlickTheme.spacing.gutterLg)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KlickText(
                text = stringResource(R.string.text_tool_large_file),
                style = KlickTextStyle.TitleMedium
            )
            KlickText(
                text = file.displayName,
                style = KlickTextStyle.BodyMedium
            )
            KlickText(
                text = stringResource(
                    R.string.text_tool_file_metadata,
                    file.byteCount?.let(::formatByteCount) ?: stringResource(R.string.text_tool_unknown_size),
                    stringResource(R.string.text_tool_large_file_desc)
                ),
                style = KlickTextStyle.LabelSmall,
                muted = true
            )
        }
    }
}

@Composable
fun TextToolTopBar(
    @StringRes titleRes: Int,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    KlickTopBar(
        title = stringResource(titleRes),
        onNavigateBack = onBack,
        navigationDescription = stringResource(R.string.btn_back),
        actions = actions
    )
}

@Composable
fun TextEditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    readOnly: Boolean = false,
    isError: Boolean = false,
    minLines: Int = 6,
    maxLines: Int = 12,
    maxChars: Int = MAX_INLINE_TEXT_CHARS
) {
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    val tooLargeMessage = stringResource(R.string.text_tool_text_too_large)

    KlickTextField(
        value = value,
        onValueChange = { updated ->
            if (updated.length <= maxChars) {
                onValueChange(updated)
            } else {
                scope.launch {
                    toastHost?.showToast(
                        message = tooLargeMessage,
                        tone = KlickToastTone.Warning
                    )
                }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = (minLines * 22 + 24).dp),
        label = label,
        placeholder = placeholder,
        readOnly = readOnly,
        isError = isError,
        singleLine = false,
        maxLines = maxLines
    )
}
