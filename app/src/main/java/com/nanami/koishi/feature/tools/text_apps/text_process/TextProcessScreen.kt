package com.nanami.koishi.feature.tools.text_apps.text_process

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTabRow
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.display.KlickStatCard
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

private enum class TextProcessTab(@StringRes val labelRes: Int) {
    CASE(R.string.text_process_case),
    DEDUPLICATE(R.string.text_process_deduplicate),
    SORT(R.string.text_process_sort),
    STATISTICS(R.string.text_process_statistics)
}

@Composable
fun TextProcessRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    var tab by rememberSaveable { mutableStateOf(TextProcessTab.CASE) }
    var caseMode by rememberSaveable { mutableStateOf(CaseMode.LOWERCASE) }
    var sortMode by rememberSaveable { mutableStateOf(SortMode.ASCENDING) }
    var trimLines by rememberSaveable { mutableStateOf(false) }
    var removeEmpty by rememberSaveable { mutableStateOf(false) }
    var ignoreCase by rememberSaveable { mutableStateOf(false) }
    var output by remember { mutableStateOf("") }
    var statistics by remember { mutableStateOf(TextProcessEngine.statistics("")) }
    var isProcessing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val copied = stringResource(R.string.text_tool_copied)
    val options = TextProcessOptions(
        trimLines = trimLines,
        removeEmpty = removeEmpty,
        ignoreCase = ignoreCase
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

    LaunchedEffect(input, tab, caseMode, sortMode, trimLines, removeEmpty, ignoreCase) {
        isProcessing = true
        val source = input
        delay(150)
        val result = withContext(Dispatchers.Default) {
            val nextOutput = when (tab) {
                TextProcessTab.CASE -> TextProcessEngine.transformCase(source, caseMode)
                TextProcessTab.DEDUPLICATE -> TextProcessEngine.deduplicate(source, options)
                TextProcessTab.SORT -> TextProcessEngine.sortLines(source, sortMode, options)
                TextProcessTab.STATISTICS -> ""
            }
            val nextStatistics = if (tab == TextProcessTab.STATISTICS) {
                TextProcessEngine.statistics(source)
            } else {
                null
            }
            nextOutput to nextStatistics
        }
        if (source == input) {
            output = result.first
            result.second?.let { statistics = it }
        }
        isProcessing = false
    }

    val tabLabels = TextProcessTab.entries.map { stringResource(it.labelRes) }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            TextToolTopBar(
                titleRes = R.string.tool_text_process_name,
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
                        onClick = { input = "" }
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
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm)
                ) {
                    KlickTabRow(
                        tabs = tabLabels,
                        selectedIndex = TextProcessTab.entries.indexOf(tab),
                        accent = KlickAccent.Yellow,
                        onSelect = { index -> tab = TextProcessTab.entries[index] }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                ) {
                    TextEditorField(
                        value = input,
                        onValueChange = { input = it },
                        label = stringResource(R.string.text_tool_input),
                        placeholder = stringResource(R.string.text_process_input_placeholder),
                        minLines = 7,
                        maxLines = 12
                    )

                    if (isProcessing) {
                        KlickProgressBar(accent = KlickAccent.Yellow)
                    }

                    when (tab) {
                        TextProcessTab.CASE -> CaseControls(
                            selected = caseMode,
                            onSelect = { caseMode = it }
                        )

                        TextProcessTab.DEDUPLICATE -> ProcessOptionControls(
                            trimLines = trimLines,
                            removeEmpty = removeEmpty,
                            ignoreCase = ignoreCase,
                            onTrimLinesChange = { trimLines = it },
                            onRemoveEmptyChange = { removeEmpty = it },
                            onIgnoreCaseChange = { ignoreCase = it }
                        )

                        TextProcessTab.SORT -> SortControls(
                            selected = sortMode,
                            onSelect = { sortMode = it },
                            trimLines = trimLines,
                            removeEmpty = removeEmpty,
                            ignoreCase = ignoreCase,
                            onTrimLinesChange = { trimLines = it },
                            onRemoveEmptyChange = { removeEmpty = it },
                            onIgnoreCaseChange = { ignoreCase = it }
                        )

                        TextProcessTab.STATISTICS -> StatisticsDashboard(statistics)
                    }

                    if (tab != TextProcessTab.STATISTICS) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KlickText(
                                text = stringResource(R.string.text_tool_result),
                                style = KlickTextStyle.TitleMedium,
                                muted = true
                            )
                            KlickIconButton(
                                icon = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.text_tool_copy),
                                enabled = output.isNotEmpty(),
                                size = 34.dp,
                                iconSize = 18.dp,
                                onClick = {
                                    copyTextToClipboard(context, output)
                                    showMessage(copied, KlickToastTone.Success)
                                }
                            )
                        }
                        TextEditorField(
                            value = output,
                            onValueChange = {},
                            label = stringResource(R.string.text_tool_output),
                            placeholder = stringResource(R.string.text_process_output_placeholder),
                            readOnly = true,
                            minLines = 7,
                            maxLines = 12
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaseControls(
    selected: CaseMode,
    onSelect: (CaseMode) -> Unit
) {
    val spacing = KlickTheme.spacing
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        CaseMode.entries.forEach { mode ->
            KlickChip(
                label = stringResource(mode.labelRes),
                selected = selected == mode,
                selectedAccent = KlickAccent.Yellow,
                onClick = { onSelect(mode) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProcessOptionControls(
    trimLines: Boolean,
    removeEmpty: Boolean,
    ignoreCase: Boolean,
    onTrimLinesChange: (Boolean) -> Unit,
    onRemoveEmptyChange: (Boolean) -> Unit,
    onIgnoreCaseChange: (Boolean) -> Unit
) {
    val spacing = KlickTheme.spacing
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
    ) {
        KlickChip(
            label = stringResource(R.string.text_process_trim_lines),
            selected = trimLines,
            selectedAccent = KlickAccent.Yellow,
            onClick = { onTrimLinesChange(!trimLines) }
        )
        KlickChip(
            label = stringResource(R.string.text_process_remove_empty),
            selected = removeEmpty,
            selectedAccent = KlickAccent.Yellow,
            onClick = { onRemoveEmptyChange(!removeEmpty) }
        )
        KlickChip(
            label = stringResource(R.string.text_process_ignore_case),
            selected = ignoreCase,
            selectedAccent = KlickAccent.Yellow,
            onClick = { onIgnoreCaseChange(!ignoreCase) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SortControls(
    selected: SortMode,
    onSelect: (SortMode) -> Unit,
    trimLines: Boolean,
    removeEmpty: Boolean,
    ignoreCase: Boolean,
    onTrimLinesChange: (Boolean) -> Unit,
    onRemoveEmptyChange: (Boolean) -> Unit,
    onIgnoreCaseChange: (Boolean) -> Unit
) {
    val spacing = KlickTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            SortMode.entries.forEach { mode ->
                KlickChip(
                    label = stringResource(mode.labelRes),
                    selected = selected == mode,
                    selectedAccent = KlickAccent.Yellow,
                    onClick = { onSelect(mode) }
                )
            }
        }
        ProcessOptionControls(
            trimLines = trimLines,
            removeEmpty = removeEmpty,
            ignoreCase = ignoreCase,
            onTrimLinesChange = onTrimLinesChange,
            onRemoveEmptyChange = onRemoveEmptyChange,
            onIgnoreCaseChange = onIgnoreCaseChange
        )
    }
}

@Composable
private fun StatisticsDashboard(statistics: TextStatistics) {
    val spacing = KlickTheme.spacing
    val metrics = listOf(
        R.string.text_process_characters to statistics.characters,
        R.string.text_process_characters_no_spaces to statistics.charactersWithoutWhitespace,
        R.string.text_process_letters to statistics.letters,
        R.string.text_process_digits to statistics.digits,
        R.string.text_process_cjk to statistics.cjkCharacters,
        R.string.text_process_whitespace to statistics.whitespaceCharacters,
        R.string.text_process_words to statistics.words,
        R.string.text_process_lines to statistics.lines,
        R.string.text_process_paragraphs to statistics.paragraphs,
        R.string.text_process_utf8_bytes to statistics.utf8Bytes
    )
    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
        metrics.chunked(2).forEach { rowMetrics ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                rowMetrics.forEach { (labelRes, value) ->
                    KlickStatCard(
                        title = stringResource(labelRes),
                        value = value.toString(),
                        accent = KlickAccent.Yellow,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowMetrics.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private val CaseMode.labelRes: Int
    get() = when (this) {
        CaseMode.LOWERCASE -> R.string.text_process_lowercase
        CaseMode.UPPERCASE -> R.string.text_process_uppercase
        CaseMode.TITLE -> R.string.text_process_title
        CaseMode.SENTENCE -> R.string.text_process_sentence
        CaseMode.SWAP -> R.string.text_process_swap
    }

private val SortMode.labelRes: Int
    get() = when (this) {
        SortMode.ASCENDING -> R.string.text_process_sort_ascending
        SortMode.DESCENDING -> R.string.text_process_sort_descending
        SortMode.LENGTH_ASCENDING -> R.string.text_process_sort_length_ascending
        SortMode.LENGTH_DESCENDING -> R.string.text_process_sort_length_descending
        SortMode.NATURAL -> R.string.text_process_sort_natural
    }
