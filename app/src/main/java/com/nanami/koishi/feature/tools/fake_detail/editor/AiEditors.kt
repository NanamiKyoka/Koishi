package com.nanami.koishi.feature.tools.fake_detail.editor

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.lists.KlickExpandableCard
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.fake_detail.ImagePickTarget
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiFileKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiScreenMode
import com.nanami.koishi.feature.tools.fake_detail.core.model.GeneratorId
import com.nanami.koishi.feature.tools.fake_detail.core.storage.FakeDetailTimeUtils
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiMessagesEditor(
    generatorId: GeneratorId,
    payload: AiChatPayload,
    is24Hour: Boolean,
    editingMessageId: String?,
    pendingDraftMediaId: String?,
    onStartEdit: (String?) -> Unit,
    onClearPendingMedia: () -> Unit,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((AiChatPayload) -> AiChatPayload) -> Unit,
) {
    val supportedKinds = remember(generatorId) {
        when (generatorId) {
            GeneratorId.CHATGPT_CHAT -> listOf(AiMessageKind.TEXT, AiMessageKind.IMAGE, AiMessageKind.FILE)
            GeneratorId.CLAUDE_CHAT -> listOf(AiMessageKind.TEXT, AiMessageKind.IMAGE, AiMessageKind.FILE, AiMessageKind.ARTIFACT)
            GeneratorId.GEMINI_CHAT -> listOf(AiMessageKind.TEXT, AiMessageKind.IMAGE, AiMessageKind.FILE)
            GeneratorId.CODEX_CHAT -> listOf(AiMessageKind.TEXT, AiMessageKind.IMAGE, AiMessageKind.CHANGES, AiMessageKind.APPROVAL)
            else -> listOf(AiMessageKind.TEXT, AiMessageKind.IMAGE, AiMessageKind.FILE)
        }
    }
    val assistantName = remember(generatorId) {
        when (generatorId) {
            GeneratorId.CHATGPT_CHAT -> "ChatGPT"
            GeneratorId.CLAUDE_CHAT -> "Claude"
            GeneratorId.GEMINI_CHAT -> "Gemini"
            GeneratorId.CODEX_CHAT -> "Codex"
            else -> "AI"
        }
    }
    val userLabel = stringResource(R.string.fd_role_user)

    val editing = remember(payload.messages, editingMessageId) {
        payload.messages.firstOrNull { it.id == editingMessageId }
    }
    var isUser by remember { mutableStateOf(true) }
    var kind by remember { mutableStateOf(AiMessageKind.TEXT) }
    var text by remember { mutableStateOf("") }
    var imageId by remember { mutableStateOf<String?>(null) }
    var fileName by remember { mutableStateOf("") }
    var fileKind by remember { mutableStateOf(AiFileKind.PDF) }
    var fileTypeLabel by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("") }
    var diffFilesText by remember { mutableStateOf("") }
    var approved by remember { mutableStateOf(false) }

    LaunchedEffect(editing?.id, editing?.imageId) {
        if (editing != null) {
            isUser = editing.isUser
            kind = if (editing.kind in supportedKinds) editing.kind else AiMessageKind.TEXT
            text = editing.text
            imageId = editing.imageId
            fileName = editing.fileName
            fileKind = editing.fileKind
            fileTypeLabel = editing.fileTypeLabel
            note = editing.note
            timeText = editing.timeText
            diffFilesText = editing.diffFilesText
            approved = editing.approved
        }
    }
    LaunchedEffect(pendingDraftMediaId) {
        if (editing == null && pendingDraftMediaId != null) imageId = pendingDraftMediaId
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.medium,
            contentPadding = PaddingValues(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KlickText(
                    text = if (editing != null) stringResource(R.string.fd_edit_message) else stringResource(R.string.fd_add_message),
                    style = KlickTextStyle.TitleMedium,
                )
                KlickSegmentedControl(
                    options = listOf(true, false),
                    selectedOption = isUser,
                    onOptionSelected = { isUser = it },
                    optionLabel = { if (it) userLabel else assistantName },
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    supportedKinds.forEach { item ->
                        KlickChip(label = aiKindLabel(item), selected = kind == item, onClick = { kind = item })
                    }
                }
                when (kind) {
                    AiMessageKind.TEXT -> {
                        MarkdownQuickToolbar(onInsertSnippet = { snippet -> text += snippet })
                        KlickTextField(
                            value = text,
                            onValueChange = { text = it },
                            label = stringResource(R.string.fd_message_markdown),
                            singleLine = false,
                            maxLines = 8,
                        )
                    }
                    AiMessageKind.IMAGE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickButton(
                                text = stringResource(R.string.fd_choose_image),
                                onClick = { onRequestImagePick(ImagePickTarget.MessageMedia(editing?.id)) },
                                variant = KlickButtonVariant.Surface,
                                leadingIcon = Icons.Rounded.AddPhotoAlternate,
                            )
                            if (imageId != null) {
                                KlickButton(text = stringResource(R.string.fd_clear), onClick = { imageId = null; onClearPendingMedia() }, variant = KlickButtonVariant.Ghost)
                            }
                        }
                        KlickTextField(
                            value = text,
                            onValueChange = { text = it },
                            label = stringResource(R.string.fd_caption_optional),
                            singleLine = false,
                            maxLines = 4,
                        )
                    }
                    AiMessageKind.FILE -> {
                        KlickTextField(value = fileName, onValueChange = { fileName = it }, label = stringResource(R.string.fd_file_name), placeholder = "report.pdf")
                        KlickSegmentedControl(
                            options = AiFileKind.entries,
                            selectedOption = fileKind,
                            onOptionSelected = { fileKind = it },
                            optionLabel = { it.name },
                        )
                        KlickTextField(value = fileTypeLabel, onValueChange = { fileTypeLabel = it }, label = stringResource(R.string.fd_file_type_tag), placeholder = "PDF")
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_caption_optional), singleLine = false, maxLines = 4)
                    }
                    AiMessageKind.ARTIFACT -> {
                        KlickTextField(value = fileName, onValueChange = { fileName = it }, label = stringResource(R.string.fd_artifact_title), placeholder = "Interactive Dashboard")
                        KlickTextField(value = fileTypeLabel, onValueChange = { fileTypeLabel = it }, label = stringResource(R.string.fd_artifact_subtitle), placeholder = "HTML · Interactive")
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_message_markdown), singleLine = false, maxLines = 6)
                    }
                    AiMessageKind.CHANGES -> {
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_card_title), placeholder = "Updated authentication middleware")
                        KlickTextField(
                            value = diffFilesText,
                            onValueChange = { diffFilesText = it },
                            label = stringResource(R.string.fd_codex_diff_hint),
                            singleLine = false,
                            maxLines = 6,
                        )
                    }
                    AiMessageKind.APPROVAL -> {
                        KlickTextField(
                            value = text,
                            onValueChange = { text = it },
                            label = stringResource(R.string.fd_approval_command),
                            placeholder = "./gradlew :app:testDebugUnitTest",
                            singleLine = false,
                            maxLines = 3,
                        )
                        EditorSwitchRow(label = stringResource(R.string.fd_approved_flag), checked = approved, onCheckedChange = { approved = it })
                    }
                }
                if (generatorId != GeneratorId.CHATGPT_CHAT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KlickTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = stringResource(R.string.fd_ai_note_label),
                            placeholder = if (generatorId == GeneratorId.GEMINI_CHAT) "Show thinking" else "Thought for 4s",
                            modifier = Modifier.weight(1.3f),
                        )
                        KlickTextField(
                            value = timeText,
                            onValueChange = { timeText = it },
                            label = stringResource(R.string.fd_time_label),
                            placeholder = "09:42",
                            modifier = Modifier.weight(0.7f),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KlickButton(
                        text = if (editing != null) stringResource(R.string.fd_save_changes) else stringResource(R.string.fd_add),
                        leadingIcon = if (editing != null) Icons.Rounded.Check else Icons.Rounded.Add,
                        onClick = {
                            val resolvedTime = if (editing == null && generatorId == GeneratorId.CODEX_CHAT && payload.autoStepEnabled) {
                                val lastTime = payload.messages.lastOrNull { it.timeText.isNotBlank() }?.timeText ?: timeText.ifBlank { "09:41" }
                                FakeDetailTimeUtils.stepClock(lastTime, payload.autoStepMinutes, is24Hour)
                            } else {
                                timeText.trim()
                            }
                            val msg = AiMessage(
                                id = editing?.id ?: "ai_${UUID.randomUUID().toString().take(8)}",
                                isUser = isUser,
                                kind = kind,
                                text = text.trim(),
                                imageId = imageId,
                                fileName = fileName.trim(),
                                fileKind = fileKind,
                                fileTypeLabel = fileTypeLabel.trim(),
                                note = note.trim(),
                                timeText = resolvedTime,
                                diffFilesText = diffFilesText.trim(),
                                approved = approved,
                            )
                            onUpdatePayload { cur ->
                                if (editing != null) {
                                    cur.copy(messages = cur.messages.map { if (it.id == editing.id) msg else it })
                                } else {
                                    cur.copy(messages = cur.messages + msg)
                                }
                            }
                            text = ""
                            note = ""
                            imageId = null
                            onClearPendingMedia()
                            onStartEdit(null)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (editing != null) {
                        KlickButton(text = stringResource(R.string.fd_cancel), variant = KlickButtonVariant.Surface, leadingIcon = Icons.Rounded.Close, onClick = { onStartEdit(null) })
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            payload.messages.forEachIndexed { idx, msg ->
                val sender = if (msg.isUser) userLabel else assistantName
                val preview = msg.text.ifBlank { msg.fileName.ifBlank { msg.diffFilesText.ifBlank { aiKindLabel(msg.kind) } } }
                MessageSummaryRow(
                    senderLabel = sender,
                    bodyPreview = preview,
                    isSent = msg.isUser,
                    isCenterLabel = false,
                    isEditing = msg.id == editingMessageId,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < payload.messages.lastIndex,
                    onMoveUp = { onUpdatePayload { it.copy(messages = it.messages.moveItem(idx, idx - 1)) } },
                    onMoveDown = { onUpdatePayload { it.copy(messages = it.messages.moveItem(idx, idx + 1)) } },
                    onDuplicate = {
                        val copy = msg.copy(id = "ai_${UUID.randomUUID().toString().take(8)}")
                        onUpdatePayload { cur ->
                            val list = cur.messages.toMutableList()
                            list.add(idx + 1, copy)
                            cur.copy(messages = list)
                        }
                    },
                    onEdit = { onStartEdit(msg.id) },
                    onDelete = {
                        if (editingMessageId == msg.id) onStartEdit(null)
                        onUpdatePayload { it.copy(messages = it.messages.filterNot { m -> m.id == msg.id }) }
                    },
                )
            }
        }
    }
}

@Composable
fun AiProfileEditor(
    generatorId: GeneratorId,
    payload: AiChatPayload,
    bitmaps: Map<String, Bitmap>,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((AiChatPayload) -> AiChatPayload) -> Unit,
) {
    var sidebarExpanded by remember { mutableStateOf(false) }

    val chatScreenLbl = stringResource(R.string.fd_screen_chat)
    val newChatScreenLbl = stringResource(R.string.fd_screen_new_chat)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KlickSegmentedControl(
            options = AiScreenMode.entries,
            selectedOption = payload.screen,
            onOptionSelected = { mode -> onUpdatePayload { it.copy(screen = mode) } },
            optionLabel = {
                when (it) {
                    AiScreenMode.CHAT -> chatScreenLbl
                    AiScreenMode.NEW -> newChatScreenLbl
                }
            },
        )

        KlickTextField(
            value = payload.title,
            onValueChange = { v -> onUpdatePayload { it.copy(title = v) } },
            label = stringResource(R.string.fd_chat_title),
        )
        KlickTextField(
            value = payload.greeting,
            onValueChange = { v -> onUpdatePayload { it.copy(greeting = v) } },
            label = stringResource(R.string.fd_new_chat_greeting),
        )
        KlickTextField(
            value = payload.draft,
            onValueChange = { v -> onUpdatePayload { it.copy(draft = v) } },
            label = stringResource(R.string.fd_composer_draft),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickTextField(
                value = payload.modelName,
                onValueChange = { v -> onUpdatePayload { it.copy(modelName = v) } },
                label = stringResource(R.string.fd_model_name),
                modifier = Modifier.weight(1.2f),
            )
            KlickTextField(
                value = payload.modelTag,
                onValueChange = { v -> onUpdatePayload { it.copy(modelTag = v) } },
                label = stringResource(R.string.fd_model_tag),
                modifier = Modifier.weight(0.8f),
            )
        }

        if (generatorId == GeneratorId.CODEX_CHAT) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KlickTextField(
                    value = payload.effortLevel,
                    onValueChange = { v -> onUpdatePayload { it.copy(effortLevel = v) } },
                    label = stringResource(R.string.fd_codex_effort),
                    modifier = Modifier.weight(1f),
                )
                KlickTextField(
                    value = payload.projectName,
                    onValueChange = { v -> onUpdatePayload { it.copy(projectName = v) } },
                    label = stringResource(R.string.fd_codex_project),
                    modifier = Modifier.weight(1f),
                )
            }
            KlickTextField(
                value = payload.deviceName,
                onValueChange = { v -> onUpdatePayload { it.copy(deviceName = v) } },
                label = stringResource(R.string.fd_codex_device),
            )
        }

        KlickTextField(
            value = payload.suggestions.joinToString("\n"),
            onValueChange = { raw ->
                val list = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
                onUpdatePayload { it.copy(suggestions = list) }
            },
            label = stringResource(R.string.fd_suggestions_lines),
            singleLine = false,
            maxLines = 4,
        )

        EditorSwitchRow(
            label = stringResource(R.string.fd_ai_answering),
            checked = payload.answering,
            onCheckedChange = { v -> onUpdatePayload { it.copy(answering = v) } },
        )
        EditorSwitchRow(
            label = stringResource(R.string.fd_show_desktop_sidebar),
            checked = payload.showSidebar,
            onCheckedChange = { v -> onUpdatePayload { it.copy(showSidebar = v) } },
        )

        when (generatorId) {
            GeneratorId.CHATGPT_CHAT -> {
                EditorSwitchRow(label = stringResource(R.string.fd_show_think_pill), checked = payload.showThinkPill, onCheckedChange = { v -> onUpdatePayload { it.copy(showThinkPill = v) } })
                EditorSwitchRow(label = stringResource(R.string.fd_show_prompt_actions), checked = payload.showPromptActions, onCheckedChange = { v -> onUpdatePayload { it.copy(showPromptActions = v) } })
                EditorSwitchRow(label = stringResource(R.string.fd_show_disclaimer), checked = payload.showDisclaimer, onCheckedChange = { v -> onUpdatePayload { it.copy(showDisclaimer = v) } })
            }
            GeneratorId.CLAUDE_CHAT -> {
                EditorSwitchRow(label = stringResource(R.string.fd_show_quick_chips), checked = payload.showQuickChips, onCheckedChange = { v -> onUpdatePayload { it.copy(showQuickChips = v) } })
                EditorSwitchRow(label = stringResource(R.string.fd_show_helpful_prompt), checked = payload.showHelpfulPrompt, onCheckedChange = { v -> onUpdatePayload { it.copy(showHelpfulPrompt = v) } })
                EditorSwitchRow(label = stringResource(R.string.fd_show_disclaimer), checked = payload.showDisclaimer, onCheckedChange = { v -> onUpdatePayload { it.copy(showDisclaimer = v) } })
            }
            GeneratorId.GEMINI_CHAT -> {
                EditorSwitchRow(label = stringResource(R.string.fd_show_disclaimer), checked = payload.showDisclaimer, onCheckedChange = { v -> onUpdatePayload { it.copy(showDisclaimer = v) } })
            }
            GeneratorId.CODEX_CHAT -> {
                EditorSwitchRow(label = stringResource(R.string.fd_auto_step_time), checked = payload.autoStepEnabled, onCheckedChange = { v -> onUpdatePayload { it.copy(autoStepEnabled = v) } })
                if (payload.autoStepEnabled) {
                    KlickLabeledSlider(
                        label = stringResource(R.string.fd_step_minutes),
                        value = payload.autoStepMinutes.toFloat(),
                        onValueChange = { m -> onUpdatePayload { it.copy(autoStepMinutes = m.roundToInt()) } },
                        valueRange = 1f..15f,
                        valueFormatter = { "${it.roundToInt()}m" },
                    )
                }
            }
            else -> Unit
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickTextField(
                value = payload.accountName,
                onValueChange = { v -> onUpdatePayload { it.copy(accountName = v) } },
                label = stringResource(R.string.fd_account_name),
                modifier = Modifier.weight(1.2f),
            )
            KlickTextField(
                value = payload.accountPlan,
                onValueChange = { v -> onUpdatePayload { it.copy(accountPlan = v) } },
                label = stringResource(R.string.fd_account_plan),
                modifier = Modifier.weight(0.8f),
            )
        }
        AvatarEditorRow(
            label = stringResource(R.string.fd_account_avatar),
            name = payload.accountName,
            spec = payload.accountAvatar,
            bitmaps = bitmaps,
            onChangeSpec = { spec -> onUpdatePayload { it.copy(accountAvatar = spec) } },
            onPickPhoto = { onRequestImagePick(ImagePickTarget.AccountAvatar) },
        )

        KlickExpandableCard(
            title = stringResource(R.string.fd_sidebar_content),
            expanded = sidebarExpanded,
            onExpandedChange = { sidebarExpanded = it },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KlickTextField(
                    value = payload.sidebarPinned.joinToString("\n"),
                    onValueChange = { raw ->
                        onUpdatePayload { it.copy(sidebarPinned = raw.lineSequence().map { s -> s.trim() }.filter { s -> s.isNotEmpty() }.toList()) }
                    },
                    label = stringResource(R.string.fd_sidebar_pinned),
                    singleLine = false,
                    maxLines = 4,
                )
                KlickTextField(
                    value = payload.sidebarProjects.joinToString("\n"),
                    onValueChange = { raw ->
                        onUpdatePayload { it.copy(sidebarProjects = raw.lineSequence().map { s -> s.trim() }.filter { s -> s.isNotEmpty() }.toList()) }
                    },
                    label = stringResource(R.string.fd_sidebar_projects),
                    singleLine = false,
                    maxLines = 4,
                )
                KlickTextField(
                    value = payload.sidebarRecents.joinToString("\n"),
                    onValueChange = { raw ->
                        onUpdatePayload { it.copy(sidebarRecents = raw.lineSequence().map { s -> s.trim() }.filter { s -> s.isNotEmpty() }.toList()) }
                    },
                    label = stringResource(R.string.fd_sidebar_recents),
                    singleLine = false,
                    maxLines = 5,
                )
            }
        }
    }
}

@Composable
private fun aiKindLabel(kind: AiMessageKind): String = when (kind) {
    AiMessageKind.TEXT -> stringResource(R.string.fd_kind_text)
    AiMessageKind.IMAGE -> stringResource(R.string.fd_kind_photo)
    AiMessageKind.FILE -> stringResource(R.string.fd_kind_file)
    AiMessageKind.ARTIFACT -> stringResource(R.string.fd_kind_artifact)
    AiMessageKind.CHANGES -> stringResource(R.string.fd_kind_diff)
    AiMessageKind.APPROVAL -> stringResource(R.string.fd_kind_approval)
}
