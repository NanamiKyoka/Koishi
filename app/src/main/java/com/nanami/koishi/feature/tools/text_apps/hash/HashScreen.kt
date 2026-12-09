package com.nanami.koishi.feature.tools.text_apps.hash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.display.KlickResultCard
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.text_apps.common.ImportedTextFile
import com.nanami.koishi.feature.tools.text_apps.common.TEXT_FILE_MIME_TYPES
import com.nanami.koishi.feature.tools.text_apps.common.TextEditorField
import com.nanami.koishi.feature.tools.text_apps.common.TextToolLargeFileCard
import com.nanami.koishi.feature.tools.text_apps.common.TextToolTopBar
import com.nanami.koishi.feature.tools.text_apps.common.copyTextToClipboard
import com.nanami.koishi.feature.tools.text_apps.common.readTextFromClipboard
import com.nanami.koishi.feature.tools.text_apps.common.rememberTextFileImportLauncher
import com.nanami.koishi.feature.tools.text_apps.common.textImportErrorMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun HashRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    var importedFile by remember { mutableStateOf<ImportedTextFile?>(null) }
    var digests by remember { mutableStateOf<Map<HashAlgorithm, String>>(emptyMap()) }
    var uppercase by rememberSaveable { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val copied = stringResource(R.string.text_tool_copied)
    val largeFile = importedFile?.takeIf { !it.isInline }

    fun showMessage(message: String, tone: KlickToastTone = KlickToastTone.Default) {
        scope.launch { toastHost?.showToast(message = message, tone = tone) }
    }

    val importLauncher = rememberTextFileImportLauncher(
        onImported = { file ->
            importedFile = file
            input = file.inlineText.orEmpty()
            showMessage(context.getString(R.string.text_tool_imported, file.displayName), KlickToastTone.Success)
        },
        onError = { error -> showMessage(textImportErrorMessage(context, error), KlickToastTone.Error) }
    )

    LaunchedEffect(input, uppercase, largeFile?.uri) {
        isProcessing = true
        val result = if (largeFile != null) {
            HashFileEngine.digestFile(context, largeFile.uri)
        } else {
            delay(150)
            val source = input
            if (source != input) {
                isProcessing = false
                return@LaunchedEffect
            }
            withContext(Dispatchers.Default) { Result.success(HashEngine.digestAll(source)) }
        }
        result.onSuccess { values ->
            digests = values.mapValues { (_, digest) ->
                if (uppercase) digest.uppercase(Locale.ROOT) else digest.lowercase(Locale.ROOT)
            }
        }.onFailure {
            digests = emptyMap()
        }
        isProcessing = false
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            TextToolTopBar(
                titleRes = R.string.tool_text_hash_name,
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
                            importedFile = null
                        }
                    )
                    KlickIconButton(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.text_tool_clear),
                        onClick = {
                            input = ""
                            importedFile = null
                            digests = emptyMap()
                        }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 920.dp,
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
                if (largeFile != null) {
                    TextToolLargeFileCard(file = largeFile)
                } else {
                    TextEditorField(
                        value = input,
                        onValueChange = {
                            input = it
                            importedFile = null
                        },
                        label = stringResource(R.string.text_tool_input),
                        placeholder = stringResource(R.string.text_hash_input_placeholder),
                        minLines = 7,
                        maxLines = 12
                    )
                }

                if (isProcessing) {
                    KlickProgressBar(accent = KlickAccent.Yellow)
                }

                KlickChip(
                    label = stringResource(R.string.text_hash_uppercase),
                    selected = uppercase,
                    selectedAccent = KlickAccent.Yellow,
                    onClick = { uppercase = !uppercase }
                )

                HashAlgorithm.entries.forEach { algorithm ->
                    val digest = digests[algorithm].orEmpty()
                    KlickResultCard(
                        title = algorithm.displayName,
                        onCopy = if (digest.isNotEmpty()) {
                            {
                                copyTextToClipboard(context, digest)
                                showMessage(copied, KlickToastTone.Success)
                            }
                        } else {
                            null
                        }
                    ) {
                        SelectionContainer {
                            KlickText(
                                text = digest.ifEmpty { "—" },
                                style = KlickTextStyle.BodyMedium,
                                fontFamily = FontFamily.Monospace,
                                muted = digest.isEmpty()
                            )
                        }
                    }
                }
            }
        }
    }
}

private val HashAlgorithm.displayName: String
    get() = when (this) {
        HashAlgorithm.MD5 -> "MD5"
        HashAlgorithm.SHA_1 -> "SHA-1"
        HashAlgorithm.SHA_256 -> "SHA-256"
        HashAlgorithm.SHA_512 -> "SHA-512"
    }
