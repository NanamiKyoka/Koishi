package com.nanami.koishi.feature.tools.lan_transfer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickAlertDialog
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.components.lists.KlickSwipeAction
import com.nanami.klickui.components.lists.KlickSwipeActionItem
import com.nanami.klickui.components.lists.KlickSwipeActionState
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.feature.tools.lan_transfer.engine.transfer.PickedFile

@Composable
internal fun LanTransferSelectedItemsScreen(
    files: List<PickedFile>,
    onBack: () -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
    onUpdateText: (uri: String, text: String) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var editingFile by remember { mutableStateOf<PickedFile?>(null) }
    var cachedEditingFile by remember { mutableStateOf<PickedFile?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    if (editingFile != null) {
        cachedEditingFile = editingFile
    }

    BackHandler(onBack = onBack)

    KlickScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.lan_transfer_selection_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back)
            )
        }
    ) { innerPadding ->
        AdaptiveContentWidth(
            maxWidth = 960.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (files.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(spacing.pageMargin),
                    contentAlignment = Alignment.Center
                ) {
                    KlickEmptyState(
                        title = stringResource(R.string.lan_transfer_no_files),
                        icon = Icons.Rounded.Inbox,
                        accent = KlickAccent.Blue
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = spacing.pageMargin,
                        end = spacing.pageMargin,
                        top = spacing.gutterMd,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                KlickText(
                                    text = stringResource(R.string.lan_transfer_selection_count, files.size),
                                    style = KlickTextStyle.TitleMedium
                                )
                                KlickText(
                                    text = stringResource(
                                        R.string.lan_transfer_selection_size,
                                        formatBytes(files.sumOf { it.size })
                                    ),
                                    style = KlickTextStyle.BodyMedium,
                                    muted = true
                                )
                            }
                            KlickButton(
                                text = stringResource(R.string.lan_transfer_delete_all),
                                variant = KlickButtonVariant.Destructive,
                                onClick = { showClearConfirm = true }
                            )
                        }
                    }
                    items(files, key = { it.uri.toString() }) { file ->
                        SelectedItemRow(
                            file = file,
                            onEdit = { editingFile = file },
                            onRemove = { onRemove(file.uri.toString()) }
                        )
                    }
                }
            }
        }
    }

    KlickAlertDialog(
        visible = showClearConfirm,
        onDismissRequest = { showClearConfirm = false },
        title = stringResource(R.string.lan_transfer_delete_all),
        confirmText = stringResource(R.string.lan_transfer_delete_all),
        dismissText = stringResource(R.string.dialog_cancel),
        onConfirm = {
            showClearConfirm = false
            onClear()
        }
    ) {
        KlickText(
            text = stringResource(R.string.lan_transfer_selection_count, files.size),
            style = KlickTextStyle.BodyMedium,
            muted = true
        )
    }

    TextInputDialog(
        visible = editingFile != null,
        title = stringResource(R.string.lan_transfer_edit_message),
        initialText = cachedEditingFile?.previewText.orEmpty(),
        onDismiss = { editingFile = null },
        onConfirm = { text ->
            val target = cachedEditingFile
            editingFile = null
            if (target != null) {
                onUpdateText(target.uri.toString(), text)
            }
        }
    )
}

@Composable
private fun SelectedItemRow(
    file: PickedFile,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    val isText = file.mimeType.startsWith("text/") && file.previewText != null
    val headline = if (isText) {
        "\"${file.previewText.orEmpty().replace('\n', ' ')}\""
    } else {
        file.displayName ?: file.fileName
    }

    val colors = KlickTheme.colors
    val itemKey = file.uri.toString()
    val swipeState = remember(itemKey) { KlickSwipeActionState() }
    val editLabel = stringResource(R.string.lan_transfer_edit_text)
    val removeLabel = stringResource(R.string.lan_transfer_remove_file)
    val endActions = remember(itemKey, isText, colors, editLabel, removeLabel, onEdit, onRemove) {
        buildList {
            if (isText) {
                add(
                    KlickSwipeAction(
                        label = editLabel,
                        icon = Icons.Rounded.Edit,
                        containerColor = colors.accents.blue,
                        contentColor = colors.contentColorFor(colors.accents.blue),
                        onClick = onEdit,
                    )
                )
            }
            add(
                KlickSwipeAction(
                    label = removeLabel,
                    icon = Icons.Rounded.Delete,
                    containerColor = colors.accents.coral,
                    contentColor = colors.contentColorFor(colors.accents.coral),
                    onClick = onRemove,
                )
            )
        }
    }

    KlickSwipeActionItem(
        state = swipeState,
        endActions = endActions,
    ) {
        KlickListItem(
            headline = headline,
            supportingText = formatBytes(file.size),
            leading = {
                SendItemThumbnail(
                    file = file,
                    size = 48.dp
                )
            },
            contentPadding = PaddingValues(KlickTheme.spacing.gutterMd)
        )
    }
}

@Composable
internal fun TextInputDialog(
    visible: Boolean,
    title: String,
    initialText: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(visible, initialText) { mutableStateOf(initialText) }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = title,
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            confirmEnabled = text.isNotBlank(),
            confirmAccent = KlickAccent.Blue,
            onConfirm = { onConfirm(text) },
        )
    ) {
        KlickTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp),
            label = stringResource(R.string.lan_transfer_text_hint),
            singleLine = false,
            maxLines = 8
        )
    }
}
