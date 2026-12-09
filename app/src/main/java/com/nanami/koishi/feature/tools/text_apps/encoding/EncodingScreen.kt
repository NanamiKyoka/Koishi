package com.nanami.koishi.feature.tools.text_apps.encoding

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.SwapVert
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
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EncodingRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var scheme by rememberSaveable { mutableStateOf(EncodingScheme.BASE64) }
    var direction by rememberSaveable { mutableStateOf(EncodingDirection.ENCODE) }
    var base64UrlSafe by rememberSaveable { mutableStateOf(false) }
    var includePadding by rememberSaveable { mutableStateOf(true) }
    var urlForm by rememberSaveable { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val copied = stringResource(R.string.text_tool_copied)
    val base64Label = stringResource(R.string.text_encoding_base64)
    val urlLabel = stringResource(R.string.text_encoding_url)
    val encodeLabel = stringResource(R.string.text_encoding_encode)
    val decodeLabel = stringResource(R.string.text_encoding_decode)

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

    LaunchedEffect(input, scheme, direction, base64UrlSafe, includePadding, urlForm) {
        isProcessing = true
        val source = input
        val result = if (source.isEmpty()) {
            Result.success("")
        } else {
            delay(150)
            withContext(Dispatchers.Default) {
                EncodingEngine.transform(
                    input = source,
                    direction = direction,
                    scheme = scheme,
                    options = EncodingOptions(
                        base64UrlSafe = base64UrlSafe,
                        includePadding = includePadding,
                        urlForm = urlForm
                    )
                )
            }
        }
        if (source == input) {
            output = result.getOrDefault("")
            hasError = result.isFailure
        }
        isProcessing = false
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            TextToolTopBar(
                titleRes = R.string.tool_text_encoding_name,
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
                            output = ""
                            hasError = false
                        }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 840.dp,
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
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.large,
                    backgroundColor = colors.surface,
                    contentPadding = PaddingValues(spacing.gutterLg)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
                        KlickSegmentedControl(
                            options = EncodingScheme.entries,
                            selectedOption = scheme,
                            onOptionSelected = { scheme = it },
                            optionLabel = {
                                when (it) {
                                    EncodingScheme.BASE64 -> base64Label
                                    EncodingScheme.URL -> urlLabel
                                }
                            },
                            accent = KlickAccent.Yellow
                        )

                        KlickSegmentedControl(
                            options = EncodingDirection.entries,
                            selectedOption = direction,
                            onOptionSelected = { direction = it },
                            optionLabel = {
                                when (it) {
                                    EncodingDirection.ENCODE -> encodeLabel
                                    EncodingDirection.DECODE -> decodeLabel
                                }
                            },
                            accent = KlickAccent.Blue
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                        ) {
                            if (scheme == EncodingScheme.BASE64) {
                                KlickChip(
                                    label = stringResource(R.string.text_encoding_url_safe),
                                    selected = base64UrlSafe,
                                    selectedAccent = KlickAccent.Yellow,
                                    onClick = { base64UrlSafe = !base64UrlSafe }
                                )
                                KlickChip(
                                    label = stringResource(R.string.text_encoding_padding),
                                    selected = includePadding,
                                    selectedAccent = KlickAccent.Yellow,
                                    onClick = { includePadding = !includePadding }
                                )
                            } else {
                                KlickChip(
                                    label = stringResource(R.string.text_encoding_form),
                                    selected = urlForm,
                                    selectedAccent = KlickAccent.Yellow,
                                    onClick = { urlForm = !urlForm }
                                )
                            }
                        }
                    }
                }

                TextEditorField(
                    value = input,
                    onValueChange = { input = it },
                    label = stringResource(R.string.text_tool_input),
                    placeholder = stringResource(R.string.text_encoding_input_placeholder),
                    minLines = 8,
                    maxLines = 14
                )

                if (isProcessing) {
                    KlickProgressBar(accent = KlickAccent.Yellow)
                }

                KlickIconButton(
                    icon = Icons.Rounded.SwapVert,
                    contentDescription = stringResource(R.string.text_tool_reverse_direction),
                    backgroundColor = colors.accents.yellow,
                    onClick = {
                        direction = if (direction == EncodingDirection.ENCODE) {
                            EncodingDirection.DECODE
                        } else {
                            EncodingDirection.ENCODE
                        }
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickText(
                        text = stringResource(R.string.text_tool_output),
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
                    label = stringResource(R.string.text_tool_result),
                    placeholder = stringResource(R.string.text_encoding_output_placeholder),
                    readOnly = true,
                    isError = hasError,
                    minLines = 8,
                    maxLines = 14
                )

                if (hasError) {
                    KlickText(
                        text = stringResource(R.string.text_encoding_error),
                        style = KlickTextStyle.LabelSmall,
                        color = colors.accents.coral
                    )
                }
            }
        }
    }
}
