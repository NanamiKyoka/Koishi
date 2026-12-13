package com.nanami.koishi.feature.tools.text_apps.json

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.navigation.KlickScaffold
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
import com.nanami.koishi.feature.tools.text_apps.common.ImportedTextFile
import com.nanami.koishi.feature.tools.text_apps.common.TEXT_FILE_MIME_TYPES
import com.nanami.koishi.feature.tools.text_apps.common.TextEditorField
import com.nanami.koishi.feature.tools.text_apps.common.TextFileIo
import com.nanami.koishi.feature.tools.text_apps.common.TextImportErrorKind
import com.nanami.koishi.feature.tools.text_apps.common.TextImportException
import com.nanami.koishi.feature.tools.text_apps.common.TextToolLargeFileCard
import com.nanami.koishi.feature.tools.text_apps.common.TextToolTopBar
import com.nanami.koishi.feature.tools.text_apps.common.copyTextToClipboard
import com.nanami.koishi.feature.tools.text_apps.common.formatByteCount
import com.nanami.koishi.feature.tools.text_apps.common.readTextFromClipboard
import com.nanami.koishi.feature.tools.text_apps.common.rememberTextFileImportLauncher
import com.nanami.koishi.feature.tools.text_apps.common.textImportErrorMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JsonFormatterRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var errorDetail by remember { mutableStateOf<String?>(null) }
    var importedFile by remember { mutableStateOf<ImportedTextFile?>(null) }
    var largeOutputFile by remember { mutableStateOf<File?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var indentSize by rememberSaveable { mutableIntStateOf(2) }
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val invalidJson = stringResource(R.string.text_tool_invalid_json)
    val validJson = stringResource(R.string.text_tool_valid_json)
    val copied = stringResource(R.string.text_tool_copied)
    val exported = stringResource(R.string.text_tool_exported)
    val exportFailed = stringResource(R.string.text_tool_export_failed)
    val processing = stringResource(R.string.text_tool_processing)
    val largeInput = importedFile?.takeIf { !it.isInline }

    fun showMessage(message: String, tone: KlickToastTone = KlickToastTone.Default) {
        scope.launch { toastHost?.showToast(message = message, tone = tone) }
    }

    fun clear() {
        largeOutputFile?.delete()
        input = ""
        output = ""
        errorDetail = null
        importedFile = null
        largeOutputFile = null
    }

    fun acceptImportedFile(file: ImportedTextFile) {
        largeOutputFile?.delete()
        importedFile = file
        input = file.inlineText.orEmpty()
        output = ""
        errorDetail = null
        largeOutputFile = null
        showMessage(context.getString(R.string.text_tool_imported, file.displayName), KlickToastTone.Success)
    }

    val importLauncher = rememberTextFileImportLauncher(
        onImported = ::acceptImportedFile,
        onError = { error -> showMessage(textImportErrorMessage(context, error), KlickToastTone.Error) }
    )

    suspend fun importSharedUri(uri: Uri) {
        try {
            acceptImportedFile(TextFileIo.importDocument(context, uri))
        } catch (error: Throwable) {
            val importError = error as? TextImportException
                ?: TextImportException(TextImportErrorKind.READ_FAILED, cause = error)
            showMessage(textImportErrorMessage(context, importError), KlickToastTone.Error)
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            TextFileIo.cleanupCacheFiles(context, "koishi-json-")
        }
        while (true) {
            val uri = JsonShareStore.consume() ?: break
            importSharedUri(uri)
        }
        JsonShareStore.events.collect {
            val uri = JsonShareStore.consume() ?: return@collect
            importSharedUri(uri)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = runCatching {
                val file = largeOutputFile
                if (file != null) {
                    TextFileIo.copyToFile(file, context, uri)
                } else {
                    TextFileIo.writeText(context, uri, output)
                }
            }
            showMessage(
                if (result.isSuccess) exported else exportFailed,
                if (result.isSuccess) KlickToastTone.Success else KlickToastTone.Error
            )
        }
    }

    fun exportResult() {
        if (largeOutputFile == null && output.isEmpty()) return
        val baseName = importedFile?.displayName
            ?.substringBeforeLast('.')
            ?.takeIf { it.isNotBlank() }
            ?: "formatted"
        exportLauncher.launch("$baseName.json")
    }

    fun processLargeJson(mode: JsonFileMode) {
        val file = largeInput ?: return
        scope.launch {
            isProcessing = true
            largeOutputFile?.delete()
            val target = if (mode == JsonFileMode.VALIDATE) {
                null
            } else {
                TextFileIo.createCacheFile(context, "koishi-json-", ".json")
            }
            val result = JsonFileEngine.process(
                context = context,
                inputUri = file.uri,
                outputFile = target,
                mode = mode,
                indentSize = indentSize
            )
            isProcessing = false
            result.onSuccess { processed ->
                errorDetail = null
                largeOutputFile = processed
                if (mode == JsonFileMode.VALIDATE) showMessage(validJson, KlickToastTone.Success)
            }.onFailure { error ->
                largeOutputFile = null
                errorDetail = error.message
                if (mode == JsonFileMode.VALIDATE) showMessage(invalidJson, KlickToastTone.Error)
            }
        }
    }

    fun applyFormat(minify: Boolean) {
        if (largeInput != null) {
            processLargeJson(if (minify) JsonFileMode.MINIFY else JsonFileMode.FORMAT)
            return
        }

        val source = input
        errorDetail = null
        largeOutputFile?.delete()
        largeOutputFile = null
        scope.launch {
            isProcessing = true
            val result = withContext(Dispatchers.Default) {
                if (minify) JsonFormatterEngine.minify(source) else JsonFormatterEngine.format(source, indentSize)
            }
            if (input == source) {
                result.onSuccess { formatted ->
                    if (formatted.length > TextFileIo.RESULT_INLINE_LIMIT_BYTES) {
                        val file = withContext(Dispatchers.IO) {
                            TextFileIo.createCacheFile(context, "koishi-json-", ".json").apply {
                                writeText(formatted)
                            }
                        }
                        output = ""
                        largeOutputFile = file
                    } else {
                        output = formatted
                    }
                    errorDetail = null
                }.onFailure { error ->
                    output = ""
                    errorDetail = error.message
                }
            }
            isProcessing = false
        }
    }

    fun validate() {
        if (largeInput != null) {
            processLargeJson(JsonFileMode.VALIDATE)
            return
        }

        val source = input
        scope.launch {
            isProcessing = true
            val result = withContext(Dispatchers.Default) { JsonFormatterEngine.minify(source) }
            if (input == source) {
                errorDetail = result.exceptionOrNull()?.message
                showMessage(
                    if (result.isSuccess) validJson else invalidJson,
                    if (result.isSuccess) KlickToastTone.Success else KlickToastTone.Error
                )
            }
            isProcessing = false
        }
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            TextToolTopBar(
                titleRes = R.string.tool_json_formatter_name,
                onBack = onBack,
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.UploadFile,
                        contentDescription = stringResource(R.string.text_tool_import_file),
                        onClick = { importLauncher.launch(TEXT_FILE_MIME_TYPES) }
                    )
                    KlickIconButton(
                        icon = Icons.Rounded.ContentPaste,
                        contentDescription = stringResource(R.string.text_tool_paste),
                        onClick = {
                            input = readTextFromClipboard(context)
                            output = ""
                            errorDetail = null
                            importedFile = null
                            largeOutputFile = null
                        }
                    )
                    KlickIconButton(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.text_tool_clear),
                        onClick = ::clear
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 1100.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val layoutMode = LocalWindowLayoutMode.current
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                KlickSurface(
                    shape = KlickTheme.shapes.large,
                    backgroundColor = colors.surface,
                    contentPadding = PaddingValues(spacing.gutterMd)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                    ) {
                        KlickButton(
                            text = stringResource(R.string.text_tool_format),
                            variant = KlickButtonVariant.Accent,
                            accent = KlickAccent.Yellow,
                            enabled = !isProcessing && (input.isNotEmpty() || largeInput != null),
                            onClick = { applyFormat(false) }
                        )
                        KlickButton(
                            text = stringResource(R.string.text_tool_minify),
                            variant = KlickButtonVariant.Surface,
                            enabled = !isProcessing && (input.isNotEmpty() || largeInput != null),
                            onClick = { applyFormat(true) }
                        )
                        KlickButton(
                            text = stringResource(R.string.text_tool_validate),
                            variant = KlickButtonVariant.Ghost,
                            borderWidth = 1.dp,
                            enabled = !isProcessing && (input.isNotEmpty() || largeInput != null),
                            onClick = ::validate
                        )
                        if (isProcessing) {
                            KlickText(
                                text = processing,
                                style = KlickTextStyle.LabelMedium,
                                muted = true,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        KlickChip(
                            label = stringResource(R.string.text_tool_indent_spaces, 2),
                            selected = indentSize == 2,
                            enabled = !isProcessing,
                            selectedAccent = KlickAccent.Yellow,
                            onClick = { indentSize = 2 }
                        )
                        KlickChip(
                            label = stringResource(R.string.text_tool_indent_spaces, 4),
                            selected = indentSize == 4,
                            enabled = !isProcessing,
                            selectedAccent = KlickAccent.Yellow,
                            onClick = { indentSize = 4 }
                        )
                    }
                }

                if (isProcessing) {
                    KlickProgressBar(accent = KlickAccent.Yellow)
                }

                if (layoutMode == WindowLayoutMode.EXPANDED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterLg),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (largeInput != null) {
                                TextToolLargeFileCard(file = largeInput)
                            } else {
                                JsonInputField(
                                    value = input,
                                    onValueChange = {
                                        input = it
                                        errorDetail = null
                                        importedFile = null
                                        largeOutputFile = null
                                    }
                                )
                            }
                        }
                        JsonOutputField(
                            value = output,
                            largeOutputFile = largeOutputFile,
                            errorDetail = errorDetail,
                            onCopy = {
                                copyTextToClipboard(context, output)
                                showMessage(copied, KlickToastTone.Success)
                            },
                            onExport = ::exportResult,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    if (largeInput != null) {
                        TextToolLargeFileCard(file = largeInput)
                    } else {
                        JsonInputField(
                            value = input,
                            onValueChange = {
                                input = it
                                errorDetail = null
                                importedFile = null
                                largeOutputFile = null
                            }
                        )
                    }
                    JsonOutputField(
                        value = output,
                        largeOutputFile = largeOutputFile,
                        errorDetail = errorDetail,
                        onCopy = {
                            copyTextToClipboard(context, output)
                            showMessage(copied, KlickToastTone.Success)
                        },
                        onExport = ::exportResult
                    )
                }

                Spacer(Modifier.height(spacing.gutterLg))
            }
        }
    }
}

@Composable
private fun JsonInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    TextEditorField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(R.string.text_tool_input),
        placeholder = stringResource(R.string.text_tool_json_placeholder),
        modifier = modifier,
        minLines = 12,
        maxLines = 18
    )
}

@Composable
private fun JsonOutputField(
    value: String,
    largeOutputFile: File?,
    errorDetail: String?,
    onCopy: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = KlickTheme.spacing

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            KlickText(
                text = stringResource(R.string.text_tool_result),
                style = KlickTextStyle.TitleMedium,
                muted = true
            )
            if (largeOutputFile == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs)) {
                    KlickIconButton(
                        icon = Icons.Rounded.FileDownload,
                        contentDescription = stringResource(R.string.text_tool_export),
                        enabled = value.isNotEmpty(),
                        size = 34.dp,
                        iconSize = 18.dp,
                        onClick = onExport
                    )
                    KlickIconButton(
                        icon = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.text_tool_copy),
                        enabled = value.isNotEmpty(),
                        size = 34.dp,
                        iconSize = 18.dp,
                        onClick = onCopy
                    )
                }
            }
        }
        if (largeOutputFile != null) {
            LargeOutputCard(file = largeOutputFile, onExport = onExport)
        } else {
            TextEditorField(
                value = value,
                onValueChange = {},
                label = stringResource(R.string.text_tool_output),
                placeholder = stringResource(R.string.text_tool_json_output_placeholder),
                readOnly = true,
                isError = errorDetail != null,
                minLines = 10,
                maxLines = 16
            )
        }
        errorDetail?.let { detail ->
            KlickText(
                text = "${stringResource(R.string.text_tool_invalid_json)}: $detail",
                style = KlickTextStyle.LabelSmall,
                color = KlickTheme.colors.accents.coral,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun LargeOutputCard(file: File, onExport: () -> Unit) {
    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = KlickTheme.colors.surface,
        contentPadding = PaddingValues(KlickTheme.spacing.gutterMd)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                KlickText(
                    text = stringResource(R.string.text_tool_large_output),
                    style = KlickTextStyle.TitleMedium
                )
                KlickText(
                    text = stringResource(
                        R.string.text_tool_file_metadata,
                        file.name,
                        formatByteCount(file.length())
                    ),
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }
            KlickIconButton(
                icon = Icons.Rounded.FileDownload,
                contentDescription = stringResource(R.string.text_tool_export),
                backgroundColor = KlickTheme.colors.accents.yellow,
                onClick = onExport
            )
        }
    }
}
