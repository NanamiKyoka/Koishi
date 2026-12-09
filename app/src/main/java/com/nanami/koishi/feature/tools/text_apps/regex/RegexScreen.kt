package com.nanami.koishi.feature.tools.text_apps.regex

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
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
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.text_apps.common.TEXT_FILE_MIME_TYPES
import com.nanami.koishi.feature.tools.text_apps.common.TextEditorField
import com.nanami.koishi.feature.tools.text_apps.common.TextFileIo
import com.nanami.koishi.feature.tools.text_apps.common.TextToolTopBar
import com.nanami.koishi.feature.tools.text_apps.common.copyTextToClipboard
import com.nanami.koishi.feature.tools.text_apps.common.formatByteCount
import com.nanami.koishi.feature.tools.text_apps.common.readTextFromClipboard
import com.nanami.koishi.feature.tools.text_apps.common.rememberTextFileImportLauncher
import com.nanami.koishi.feature.tools.text_apps.common.textImportErrorMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class RegexScreenMode {
    EXTRACT,
    REPLACE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegexRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableStateOf(RegexScreenMode.EXTRACT) }
    var input by remember { mutableStateOf("") }
    var pattern by rememberSaveable { mutableStateOf("") }
    var replacement by rememberSaveable { mutableStateOf("") }
    var ignoreCase by rememberSaveable { mutableStateOf(false) }
    var multiline by rememberSaveable { mutableStateOf(false) }
    var dotAll by rememberSaveable { mutableStateOf(false) }
    var literal by rememberSaveable { mutableStateOf(false) }
    var replaceAll by rememberSaveable { mutableStateOf(true) }
    var extraction by remember { mutableStateOf<Result<RegexExtractionResult>?>(null) }
    var replacementResult by remember { mutableStateOf<Result<String>?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val copied = stringResource(R.string.text_tool_copied)
    val extractLabel = stringResource(R.string.text_regex_extract)
    val replaceLabel = stringResource(R.string.text_regex_replace)
    val options = RegexOptions(
        ignoreCase = ignoreCase,
        multiline = multiline,
        dotAll = dotAll,
        literal = literal
    )

    fun showMessage(message: String, tone: KlickToastTone = KlickToastTone.Default) {
        scope.launch { toastHost?.showToast(message = message, tone = tone) }
    }

    val importLauncher = rememberTextFileImportLauncher(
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
                input = text
                showMessage(context.getString(R.string.text_tool_imported, file.displayName), KlickToastTone.Success)
            }
        },
        onError = { error -> showMessage(textImportErrorMessage(context, error), KlickToastTone.Error) }
    )

    LaunchedEffect(
        input,
        pattern,
        replacement,
        replaceAll,
        ignoreCase,
        multiline,
        dotAll,
        literal,
        mode
    ) {
        isProcessing = true
        val sourceInput = input
        val sourcePattern = pattern
        val sourceReplacement = replacement
        val sourceOptions = options
        delay(150)
        val nextExtraction = if (mode == RegexScreenMode.EXTRACT && sourcePattern.isNotEmpty()) {
            withContext(Dispatchers.Default) { RegexEngine.extract(sourceInput, sourcePattern, sourceOptions) }
        } else {
            null
        }
        val nextReplacement = if (mode == RegexScreenMode.REPLACE && sourcePattern.isNotEmpty()) {
            withContext(Dispatchers.Default) {
                RegexEngine.replace(sourceInput, sourcePattern, sourceReplacement, replaceAll, sourceOptions)
            }
        } else {
            null
        }
        if (sourceInput == input && sourcePattern == pattern && sourceReplacement == replacement) {
            extraction = nextExtraction
            replacementResult = nextReplacement
        }
        isProcessing = false
    }
    val error = extraction?.exceptionOrNull() ?: replacementResult?.exceptionOrNull()
    val extractionResult = extraction?.getOrNull()

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            TextToolTopBar(
                titleRes = R.string.tool_regex_tool_name,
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
                        onClick = { input = readTextFromClipboard(context) }
                    )
                    KlickIconButton(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.text_tool_clear),
                        onClick = {
                            input = ""
                            pattern = ""
                            replacement = ""
                        }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 960.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                KlickSegmentedControl(
                    options = RegexScreenMode.entries,
                    selectedOption = mode,
                    onOptionSelected = { mode = it },
                    optionLabel = {
                        when (it) {
                            RegexScreenMode.EXTRACT -> extractLabel
                            RegexScreenMode.REPLACE -> replaceLabel
                        }
                    },
                    accent = KlickAccent.Yellow
                )

                KlickTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.text_regex_pattern),
                    placeholder = stringResource(R.string.text_regex_pattern_placeholder),
                    singleLine = true,
                    isError = error != null
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    KlickChip(
                        label = stringResource(R.string.text_regex_ignore_case),
                        selected = ignoreCase,
                        selectedAccent = KlickAccent.Yellow,
                        onClick = { ignoreCase = !ignoreCase }
                    )
                    KlickChip(
                        label = stringResource(R.string.text_regex_multiline),
                        selected = multiline,
                        selectedAccent = KlickAccent.Yellow,
                        onClick = { multiline = !multiline }
                    )
                    KlickChip(
                        label = stringResource(R.string.text_regex_dot_all),
                        selected = dotAll,
                        selectedAccent = KlickAccent.Yellow,
                        onClick = { dotAll = !dotAll }
                    )
                    KlickChip(
                        label = stringResource(R.string.text_regex_literal),
                        selected = literal,
                        selectedAccent = KlickAccent.Yellow,
                        onClick = { literal = !literal }
                    )
                }

                if (mode == RegexScreenMode.REPLACE) {
                    KlickTextField(
                        value = replacement,
                        onValueChange = { replacement = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.text_regex_replacement),
                        placeholder = stringResource(R.string.text_regex_replacement_placeholder),
                        singleLine = false,
                        maxLines = 4
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                        KlickChip(
                            label = stringResource(R.string.text_regex_all_matches),
                            selected = replaceAll,
                            selectedAccent = KlickAccent.Yellow,
                            onClick = { replaceAll = true }
                        )
                        KlickChip(
                            label = stringResource(R.string.text_regex_first_match),
                            selected = !replaceAll,
                            selectedAccent = KlickAccent.Yellow,
                            onClick = { replaceAll = false }
                        )
                    }
                }

                TextEditorField(
                    value = input,
                    onValueChange = { input = it },
                    label = stringResource(R.string.text_tool_input),
                    placeholder = stringResource(R.string.text_regex_input_placeholder),
                    minLines = 7,
                    maxLines = 12,
                    isError = error != null
                )

                if (isProcessing) {
                    KlickProgressBar(accent = KlickAccent.Yellow)
                }

                error?.let {
                    KlickText(
                        text = "${stringResource(R.string.text_regex_invalid)}: ${it.message.orEmpty()}",
                        style = KlickTextStyle.LabelSmall,
                        color = colors.accents.coral
                    )
                }

                when (mode) {
                    RegexScreenMode.EXTRACT -> RegexExtractionSection(
                        result = extractionResult ?: RegexExtractionResult(emptyList(), 0),
                        onCopy = { value ->
                            copyTextToClipboard(context, value)
                            showMessage(copied, KlickToastTone.Success)
                        }
                    )

                    RegexScreenMode.REPLACE -> {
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
                            KlickIconButton(
                                icon = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.text_tool_copy),
                                enabled = replacementResult?.isSuccess == true,
                                size = 34.dp,
                                iconSize = 18.dp,
                                onClick = {
                                    replacementResult?.getOrNull()?.let { value ->
                                        copyTextToClipboard(context, value)
                                        showMessage(copied, KlickToastTone.Success)
                                    }
                                }
                            )
                        }
                        TextEditorField(
                            value = replacementResult?.getOrDefault("").orEmpty(),
                            onValueChange = {},
                            label = stringResource(R.string.text_tool_result),
                            placeholder = stringResource(R.string.text_regex_result_placeholder),
                            readOnly = true,
                            isError = error != null,
                            minLines = 7,
                            maxLines = 12
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RegexExtractionSection(
    result: RegexExtractionResult,
    onCopy: (String) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val matches = result.matches

    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            KlickText(
                text = if (matches.isEmpty()) {
                    stringResource(R.string.text_regex_no_matches)
                } else {
                    stringResource(R.string.text_regex_match_count, result.matchCount)
                },
                style = KlickTextStyle.TitleMedium,
                muted = true
            )
            if (matches.isNotEmpty()) {
                KlickIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.text_tool_copy),
                    size = 34.dp,
                    iconSize = 18.dp,
                    onClick = { onCopy(matches.joinToString("\n") { it.value }) }
                )
            }
        }

        matches.take(200).forEachIndexed { index, match ->
            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.large,
                backgroundColor = colors.surface,
                contentPadding = PaddingValues(spacing.gutterMd)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        KlickStatusBadge(
                            text = "#${index + 1}",
                            accent = KlickAccent.Yellow
                        )
                        KlickText(
                            text = stringResource(R.string.text_regex_position, match.start, match.end),
                            style = KlickTextStyle.LabelSmall,
                            muted = true
                        )
                        KlickIconButton(
                            icon = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.text_tool_copy),
                            size = 32.dp,
                            iconSize = 16.dp,
                            backgroundColor = colors.canvas,
                            onClick = { onCopy(match.value) }
                        )
                    }
                    SelectionContainer {
                        KlickText(
                            text = match.value,
                            style = KlickTextStyle.BodyMedium,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    match.groups.drop(1).forEach { group ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            KlickText(
                                text = stringResource(R.string.text_regex_group, group.index),
                                style = KlickTextStyle.LabelSmall,
                                muted = true
                            )
                            SelectionContainer {
                                KlickText(
                                    text = group.value.orEmpty(),
                                    style = KlickTextStyle.LabelMedium,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        if (result.matchCount > matches.size) {
            KlickText(
                text = stringResource(R.string.text_regex_truncated),
                style = KlickTextStyle.LabelSmall,
                muted = true
            )
        }
    }
}
