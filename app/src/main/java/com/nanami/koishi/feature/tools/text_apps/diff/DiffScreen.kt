package com.nanami.koishi.feature.tools.text_apps.diff

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.adaptive.LocalWindowLayoutMode
import com.nanami.koishi.core.designsystem.adaptive.WindowLayoutMode
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.text_apps.common.TEXT_FILE_MIME_TYPES
import com.nanami.koishi.feature.tools.text_apps.common.TextEditorField
import com.nanami.koishi.feature.tools.text_apps.common.TextFileIo
import com.nanami.koishi.feature.tools.text_apps.common.TextToolTopBar
import com.nanami.koishi.feature.tools.text_apps.common.copyTextToClipboard
import com.nanami.koishi.feature.tools.text_apps.common.formatByteCount
import com.nanami.koishi.feature.tools.text_apps.common.rememberTextFileImportLauncher
import com.nanami.koishi.feature.tools.text_apps.common.textImportErrorMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DiffRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var oldText by remember { mutableStateOf("") }
    var newText by remember { mutableStateOf("") }
    var ignoreCase by rememberSaveable { mutableStateOf(false) }
    var ignoreWhitespace by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val copied = stringResource(R.string.text_tool_copied)
    var result by remember { mutableStateOf<Result<DiffResult>?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    fun showMessage(message: String, tone: KlickToastTone = KlickToastTone.Default) {
        scope.launch { toastHost?.showToast(message = message, tone = tone) }
    }

    val oldImportLauncher = rememberTextFileImportLauncher(
        onImported = { file ->
            val text = file.inlineText
            if (text == null) {
                showMessage(
                    context.getString(
                        R.string.text_tool_file_too_large,
                        formatByteCount(TextFileIo.DEFAULT_INLINE_LIMIT_BYTES)
                    ),
                    KlickToastTone.Warning
                )
            } else {
                oldText = text
                showMessage(context.getString(R.string.text_tool_imported, file.displayName), KlickToastTone.Success)
            }
        },
        onError = { error -> showMessage(textImportErrorMessage(context, error), KlickToastTone.Error) }
    )

    val newImportLauncher = rememberTextFileImportLauncher(
        onImported = { file ->
            val text = file.inlineText
            if (text == null) {
                showMessage(
                    context.getString(
                        R.string.text_tool_file_too_large,
                        formatByteCount(TextFileIo.DEFAULT_INLINE_LIMIT_BYTES)
                    ),
                    KlickToastTone.Warning
                )
            } else {
                newText = text
                showMessage(context.getString(R.string.text_tool_imported, file.displayName), KlickToastTone.Success)
            }
        },
        onError = { error -> showMessage(textImportErrorMessage(context, error), KlickToastTone.Error) }
    )

    LaunchedEffect(oldText, newText, ignoreCase, ignoreWhitespace) {
        isProcessing = true
        val sourceOld = oldText
        val sourceNew = newText
        delay(200)
        val next = withContext(Dispatchers.Default) {
            DiffEngine.diff(sourceOld, sourceNew, ignoreCase, ignoreWhitespace)
        }
        if (sourceOld == oldText && sourceNew == newText) {
            result = next
        }
        isProcessing = false
    }

    val diffResult = result?.getOrNull()
    val error = result?.exceptionOrNull()
    val errorText = when (error) {
        is DiffLimitExceededException -> stringResource(R.string.text_diff_limit)
        null -> null
        else -> stringResource(R.string.text_diff_failed)
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            TextToolTopBar(
                titleRes = R.string.tool_text_diff_name,
                onBack = onBack,
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.text_tool_clear),
                        onClick = {
                            oldText = ""
                            newText = ""
                        }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 1200.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.pageMargin,
                    end = spacing.pageMargin,
                    top = spacing.gutterSm,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                item(key = "options") {
                    KlickSurface(
                        shape = KlickTheme.shapes.large,
                        backgroundColor = colors.surface,
                        contentPadding = PaddingValues(spacing.gutterMd)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                            KlickChip(
                                label = stringResource(R.string.text_diff_ignore_case),
                                selected = ignoreCase,
                                selectedAccent = KlickAccent.Yellow,
                                onClick = { ignoreCase = !ignoreCase }
                            )
                            KlickChip(
                                label = stringResource(R.string.text_diff_ignore_whitespace),
                                selected = ignoreWhitespace,
                                selectedAccent = KlickAccent.Yellow,
                                onClick = { ignoreWhitespace = !ignoreWhitespace }
                            )
                        }
                    }
                }

                item(key = "inputs") {
                    val layoutMode = LocalWindowLayoutMode.current
                    if (layoutMode == WindowLayoutMode.EXPANDED) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd),
                            verticalAlignment = Alignment.Top
                        ) {
                            DiffInput(
                                value = oldText,
                                onValueChange = { oldText = it },
                                label = stringResource(R.string.text_diff_original),
                                placeholder = stringResource(R.string.text_diff_original_placeholder),
                                onImport = { oldImportLauncher.launch(TEXT_FILE_MIME_TYPES) },
                                modifier = Modifier.weight(1f)
                            )
                            DiffInput(
                                value = newText,
                                onValueChange = { newText = it },
                                label = stringResource(R.string.text_diff_modified),
                                placeholder = stringResource(R.string.text_diff_modified_placeholder),
                                onImport = { newImportLauncher.launch(TEXT_FILE_MIME_TYPES) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
                            DiffInput(
                                value = oldText,
                                onValueChange = { oldText = it },
                                label = stringResource(R.string.text_diff_original),
                                placeholder = stringResource(R.string.text_diff_original_placeholder),
                                onImport = { oldImportLauncher.launch(TEXT_FILE_MIME_TYPES) }
                            )
                            DiffInput(
                                value = newText,
                                onValueChange = { newText = it },
                                label = stringResource(R.string.text_diff_modified),
                                placeholder = stringResource(R.string.text_diff_modified_placeholder),
                                onImport = { newImportLauncher.launch(TEXT_FILE_MIME_TYPES) }
                            )
                        }
                    }
                }

                if (isProcessing) {
                    item(key = "processing") {
                        KlickProgressBar(accent = KlickAccent.Yellow)
                    }
                }

                errorText?.let { message ->
                    item(key = "error") {
                        KlickSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = KlickTheme.shapes.large,
                            backgroundColor = colors.accents.coral.copy(alpha = 0.16f),
                            borderColor = colors.accents.coral,
                            shadowEnabled = false,
                            contentPadding = PaddingValues(spacing.gutterMd)
                        ) {
                            KlickText(
                                text = message,
                                color = colors.accents.coral,
                                style = KlickTextStyle.BodyMedium
                            )
                        }
                    }
                }

                diffResult?.let { diff ->
                    item(key = "summary") {
                        DiffSummary(
                            result = diff,
                            onCopy = {
                                copyTextToClipboard(context, diff.toUnifiedText())
                                showMessage(copied, KlickToastTone.Success)
                            }
                        )
                    }

                    itemsIndexed(
                        items = diff.lines,
                        key = { index, _ -> index }
                    ) { _, line ->
                        DiffLineRow(line)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiffInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    onImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            KlickIconButton(
                icon = Icons.Rounded.UploadFile,
                contentDescription = stringResource(R.string.text_tool_import_file),
                size = 34.dp,
                iconSize = 18.dp,
                onClick = onImport
            )
        }
        TextEditorField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            placeholder = placeholder,
            minLines = 6,
            maxLines = 10
        )
    }
}

@Composable
private fun DiffSummary(
    result: DiffResult,
    onCopy: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            if (result.additions == 0 && result.deletions == 0) {
                KlickStatusBadge(
                    text = stringResource(R.string.text_diff_identical),
                    accent = KlickAccent.Mint
                )
            } else {
                KlickStatusBadge(
                    text = stringResource(R.string.text_diff_additions, result.additions),
                    accent = KlickAccent.Mint
                )
                KlickStatusBadge(
                    text = stringResource(R.string.text_diff_deletions, result.deletions),
                    accent = KlickAccent.Coral
                )
            }
            Spacer(Modifier.weight(1f))
            KlickText(
                text = stringResource(R.string.text_diff_unchanged, result.lines.count { it.kind == DiffLineKind.EQUAL }),
                style = KlickTextStyle.LabelSmall,
                muted = true
            )
            KlickIconButton(
                icon = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.text_tool_copy),
                size = 34.dp,
                iconSize = 18.dp,
                backgroundColor = colors.canvas,
                onClick = onCopy
            )
        }
    }
}

@Composable
private fun DiffLineRow(line: DiffLine) {
    val colors = KlickTheme.colors
    val containerColor = when (line.kind) {
        DiffLineKind.EQUAL -> colors.surface
        DiffLineKind.INSERT -> colors.accents.mint.copy(alpha = 0.22f)
        DiffLineKind.DELETE -> colors.accents.coral.copy(alpha = 0.22f)
    }
    val borderColor = when (line.kind) {
        DiffLineKind.EQUAL -> colors.outline.copy(alpha = 0.25f)
        DiffLineKind.INSERT -> colors.accents.mint
        DiffLineKind.DELETE -> colors.accents.coral
    }
    val contentColor = colors.onSurface
    val marker = when (line.kind) {
        DiffLineKind.EQUAL -> " "
        DiffLineKind.INSERT -> "+"
        DiffLineKind.DELETE -> "-"
    }

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.small,
        backgroundColor = containerColor,
        borderColor = borderColor,
        borderWidth = 1.dp,
        shadowEnabled = false,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            KlickText(
                text = line.oldLineNumber?.toString().orEmpty(),
                modifier = Modifier.width(30.dp),
                style = KlickTextStyle.LabelSmall,
                fontFamily = FontFamily.Monospace,
                color = contentColor,
                textAlign = TextAlign.End
            )
            KlickText(
                text = line.newLineNumber?.toString().orEmpty(),
                modifier = Modifier.width(30.dp),
                style = KlickTextStyle.LabelSmall,
                fontFamily = FontFamily.Monospace,
                color = contentColor,
                textAlign = TextAlign.End
            )
            KlickText(
                text = marker,
                modifier = Modifier.width(14.dp),
                style = KlickTextStyle.BodyMedium,
                fontFamily = FontFamily.Monospace,
                color = contentColor
            )
            KlickText(
                text = line.text,
                modifier = Modifier.weight(1f),
                style = KlickTextStyle.BodyMedium,
                fontFamily = FontFamily.Monospace,
                color = contentColor
            )
        }
    }
}

private fun DiffResult.toUnifiedText(): String = lines.joinToString("\n") { line ->
    val marker = when (line.kind) {
        DiffLineKind.EQUAL -> " "
        DiffLineKind.INSERT -> "+"
        DiffLineKind.DELETE -> "-"
    }
    "$marker${line.text}"
}
