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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickDropdown
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.lists.KlickExpandableCard
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.fake_detail.ImagePickTarget
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarSpec
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarType
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqCallState
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqComposerSlot
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqDayKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupMember
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupRole
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqOnlineStatus
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqTagColor
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QqChatMessagesEditor(
    payload: QqChatPayload,
    editingMessageId: String?,
    pendingDraftMediaId: String?,
    onStartEdit: (String?) -> Unit,
    onClearPendingMedia: () -> Unit,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((QqChatPayload) -> QqChatPayload) -> Unit,
) {
    val editing = remember(payload.messages, editingMessageId) {
        payload.messages.firstOrNull { it.id == editingMessageId }
    }
    var from by remember { mutableStateOf("me") }
    var kind by remember { mutableStateOf(QqMessageKind.TEXT) }
    var text by remember { mutableStateOf("") }
    var quoteText by remember { mutableStateOf("") }
    var quoteFrom by remember { mutableStateOf("them") }
    var quoteTime by remember { mutableStateOf("") }
    var imageId by remember { mutableStateOf<String?>(null) }
    var voiceDuration by remember { mutableStateOf("0:05") }
    var voicePlaying by remember { mutableStateOf(false) }
    var callState by remember { mutableStateOf(QqCallState.ENDED) }
    var callDuration by remember { mutableStateOf("02:16") }
    var title by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var buttonText by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var recallCanEdit by remember { mutableStateOf(false) }
    var noteLinkText by remember { mutableStateOf("") }
    var dayKind by remember { mutableStateOf(QqDayKind.TODAY) }
    var customDate by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("15:40") }

    LaunchedEffect(editing?.id, editing?.imageId) {
        if (editing != null) {
            from = editing.from
            kind = editing.kind
            text = editing.text
            quoteText = editing.quoteText
            quoteFrom = editing.quoteFrom
            quoteTime = editing.quoteTime
            imageId = editing.imageId
            voiceDuration = editing.voiceDuration
            voicePlaying = editing.voicePlaying
            callState = editing.callState
            callDuration = editing.callDuration
            title = editing.title
            lines = editing.lines
            subtitle = editing.subtitle
            buttonText = editing.buttonText
            source = editing.source
            recallCanEdit = editing.recallCanEdit
            noteLinkText = editing.noteLinkText
            dayKind = editing.dayKind
            customDate = editing.customDate
            timeText = editing.timeText
        }
    }
    LaunchedEffect(pendingDraftMediaId) {
        if (editing == null && pendingDraftMediaId != null) imageId = pendingDraftMediaId
    }

    val meLabel = payload.selfName.ifBlank { stringResource(R.string.fd_sender_me) }
    val peerLabel = payload.peerName.ifBlank { stringResource(R.string.fd_sender_peer) }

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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QqMessageKind.entries.forEach { item ->
                        KlickChip(label = qqKindLabel(item), selected = kind == item, onClick = { kind = item })
                    }
                }
                if (kind != QqMessageKind.TIME && kind != QqMessageKind.NOTE) {
                    KlickSegmentedControl(
                        options = listOf("me", "them"),
                        selectedOption = if (from == "them") "them" else "me",
                        onOptionSelected = { from = it },
                        optionLabel = { if (it == "me") meLabel else peerLabel },
                    )
                }
                when (kind) {
                    QqMessageKind.TEXT -> {
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_message_text), singleLine = false, maxLines = 4)
                        KlickTextField(value = quoteText, onValueChange = { quoteText = it }, label = stringResource(R.string.fd_quote_text))
                        if (quoteText.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KlickSegmentedControl(
                                    options = listOf("me", "them"),
                                    selectedOption = if (quoteFrom == "me") "me" else "them",
                                    onOptionSelected = { quoteFrom = it },
                                    optionLabel = { if (it == "me") meLabel else peerLabel },
                                    modifier = Modifier.weight(1f),
                                )
                                KlickTextField(
                                    value = quoteTime,
                                    onValueChange = { quoteTime = it },
                                    label = stringResource(R.string.fd_time_label),
                                    placeholder = "15:38",
                                    modifier = Modifier.weight(0.7f),
                                )
                            }
                        }
                    }
                    QqMessageKind.PHOTO, QqMessageKind.STICKER -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickButton(
                                text = stringResource(R.string.fd_choose_image),
                                onClick = { onRequestImagePick(ImagePickTarget.MessageMedia(editing?.id)) },
                                variant = KlickButtonVariant.Surface,
                                leadingIcon = Icons.Rounded.AddPhotoAlternate,
                            )
                            if (imageId != null) {
                                KlickButton(
                                    text = stringResource(R.string.fd_clear),
                                    onClick = { imageId = null; onClearPendingMedia() },
                                    variant = KlickButtonVariant.Ghost,
                                )
                            }
                        }
                    }
                    QqMessageKind.VOICE -> {
                        KlickTextField(value = voiceDuration, onValueChange = { voiceDuration = it }, label = stringResource(R.string.fd_duration), placeholder = "0:05")
                        EditorSwitchRow(label = stringResource(R.string.fd_voice_playing), checked = voicePlaying, onCheckedChange = { voicePlaying = it })
                    }
                    QqMessageKind.CALL -> {
                        val callEndedLbl = stringResource(R.string.fd_call_ended)
                        val callUnansweredLbl = stringResource(R.string.fd_call_unanswered)
                        val callDeclinedLbl = stringResource(R.string.fd_call_declined)
                        KlickSegmentedControl(
                            options = QqCallState.entries,
                            selectedOption = callState,
                            onOptionSelected = { callState = it },
                            optionLabel = {
                                when (it) {
                                    QqCallState.ENDED -> callEndedLbl
                                    QqCallState.UNANSWERED -> callUnansweredLbl
                                    QqCallState.DECLINED -> callDeclinedLbl
                                }
                            },
                        )
                        if (callState == QqCallState.ENDED) {
                            KlickTextField(value = callDuration, onValueChange = { callDuration = it }, label = stringResource(R.string.fd_duration), placeholder = "02:16")
                        }
                    }
                    QqMessageKind.RECORD -> {
                        KlickTextField(value = title, onValueChange = { title = it }, label = stringResource(R.string.fd_card_title))
                        KlickTextField(value = lines, onValueChange = { lines = it }, label = stringResource(R.string.fd_record_lines), singleLine = false, maxLines = 4)
                        KlickTextField(value = subtitle, onValueChange = { subtitle = it }, label = stringResource(R.string.fd_card_subtitle))
                    }
                    QqMessageKind.LINK -> {
                        KlickTextField(value = title, onValueChange = { title = it }, label = stringResource(R.string.fd_card_title))
                        KlickTextField(value = subtitle, onValueChange = { subtitle = it }, label = stringResource(R.string.fd_card_subtitle))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickTextField(value = buttonText, onValueChange = { buttonText = it }, label = stringResource(R.string.fd_button_label), modifier = Modifier.weight(1f))
                            KlickTextField(value = source, onValueChange = { source = it }, label = stringResource(R.string.fd_card_source), modifier = Modifier.weight(1f))
                        }
                    }
                    QqMessageKind.TIME -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickDropdown(
                                options = QqDayKind.entries,
                                selectedOption = dayKind,
                                onOptionSelected = { dayKind = it },
                                label = stringResource(R.string.fd_day_label),
                                optionLabel = { it.name },
                                modifier = Modifier.weight(1f),
                            )
                            KlickTextField(value = timeText, onValueChange = { timeText = it }, label = stringResource(R.string.fd_time_label), modifier = Modifier.weight(1f))
                        }
                        if (dayKind == QqDayKind.DATE) {
                            KlickTextField(value = customDate, onValueChange = { customDate = it }, label = stringResource(R.string.fd_custom_date), placeholder = "2026-04-12")
                        }
                    }
                    QqMessageKind.RECALL -> {
                        EditorSwitchRow(label = stringResource(R.string.fd_recall_reedit), checked = recallCanEdit, onCheckedChange = { recallCanEdit = it })
                    }
                    QqMessageKind.NOTE -> {
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_message_text))
                        KlickTextField(value = noteLinkText, onValueChange = { noteLinkText = it }, label = stringResource(R.string.fd_note_link))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KlickButton(
                        text = if (editing != null) stringResource(R.string.fd_save_changes) else stringResource(R.string.fd_add),
                        leadingIcon = if (editing != null) Icons.Rounded.Check else Icons.Rounded.Add,
                        onClick = {
                            val msg = QqMessage(
                                id = editing?.id ?: "qq_${UUID.randomUUID().toString().take(8)}",
                                from = from,
                                kind = kind,
                                text = text.trim(),
                                quoteText = quoteText.trim(),
                                quoteFrom = quoteFrom,
                                quoteTime = quoteTime.trim(),
                                imageId = imageId,
                                voiceDuration = voiceDuration.trim(),
                                voicePlaying = voicePlaying,
                                callState = callState,
                                callDuration = callDuration.trim(),
                                title = title.trim(),
                                lines = lines.trim(),
                                subtitle = subtitle.trim(),
                                buttonText = buttonText.trim(),
                                source = source.trim(),
                                recallCanEdit = recallCanEdit,
                                noteLinkText = noteLinkText.trim(),
                                dayKind = dayKind,
                                customDate = customDate.trim(),
                                timeText = timeText.trim(),
                            )
                            onUpdatePayload { cur ->
                                if (editing != null) {
                                    cur.copy(messages = cur.messages.map { if (it.id == editing.id) msg else it })
                                } else {
                                    cur.copy(messages = cur.messages + msg)
                                }
                            }
                            text = ""
                            quoteText = ""
                            imageId = null
                            onClearPendingMedia()
                            onStartEdit(null)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (editing != null) {
                        KlickButton(
                            text = stringResource(R.string.fd_cancel),
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.Close,
                            onClick = { onStartEdit(null) },
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            payload.messages.forEachIndexed { idx, msg ->
                val isCenter = msg.kind == QqMessageKind.TIME || msg.kind == QqMessageKind.RECALL || msg.kind == QqMessageKind.NOTE
                val sender = if (isCenter) qqKindLabel(msg.kind) else if (msg.from == "me") meLabel else peerLabel
                val preview = msg.text.ifBlank { msg.title.ifBlank { if (msg.kind == QqMessageKind.TIME) msg.timeText else qqKindLabel(msg.kind) } }
                MessageSummaryRow(
                    senderLabel = sender,
                    bodyPreview = preview,
                    isSent = msg.from == "me",
                    isCenterLabel = isCenter,
                    isEditing = msg.id == editingMessageId,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < payload.messages.lastIndex,
                    onMoveUp = { onUpdatePayload { it.copy(messages = it.messages.moveItem(idx, idx - 1)) } },
                    onMoveDown = { onUpdatePayload { it.copy(messages = it.messages.moveItem(idx, idx + 1)) } },
                    onDuplicate = {
                        val copy = msg.copy(id = "qq_${UUID.randomUUID().toString().take(8)}")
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
fun QqChatProfileEditor(
    payload: QqChatPayload,
    bitmaps: Map<String, Bitmap>,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((QqChatPayload) -> QqChatPayload) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickTextField(
                value = payload.peerName,
                onValueChange = { v -> onUpdatePayload { it.copy(peerName = v) } },
                label = stringResource(R.string.fd_contact_name),
                modifier = Modifier.weight(1f),
            )
            KlickTextField(
                value = payload.selfName,
                onValueChange = { v -> onUpdatePayload { it.copy(selfName = v) } },
                label = stringResource(R.string.fd_my_name),
                modifier = Modifier.weight(1f),
            )
        }
        AvatarEditorRow(
            label = stringResource(R.string.fd_peer_avatar),
            name = payload.peerName,
            spec = payload.peerAvatar,
            bitmaps = bitmaps,
            onChangeSpec = { spec -> onUpdatePayload { it.copy(peerAvatar = spec) } },
            onPickPhoto = { onRequestImagePick(ImagePickTarget.PeerAvatar) },
        )
        AvatarEditorRow(
            label = stringResource(R.string.fd_self_avatar),
            name = payload.selfName,
            spec = payload.selfAvatar,
            bitmaps = bitmaps,
            onChangeSpec = { spec -> onUpdatePayload { it.copy(selfAvatar = spec) } },
            onPickPhoto = { onRequestImagePick(ImagePickTarget.SelfAvatar) },
        )
        val statusLabels = mapOf(
            QqOnlineStatus.ONLINE to stringResource(R.string.fd_status_online),
            QqOnlineStatus.FIVE_G to "5G",
            QqOnlineStatus.FOUR_G to "4G",
            QqOnlineStatus.WIFI to "Wi-Fi",
            QqOnlineStatus.TYPING to stringResource(R.string.fd_status_typing),
            QqOnlineStatus.CUSTOM to stringResource(R.string.fd_sys_custom),
            QqOnlineStatus.NONE to stringResource(R.string.fd_none),
        )
        KlickDropdown(
            options = QqOnlineStatus.entries,
            selectedOption = payload.onlineStatus,
            onOptionSelected = { st -> onUpdatePayload { it.copy(onlineStatus = st) } },
            label = stringResource(R.string.fd_online_status),
            optionLabel = { statusLabels[it] ?: it.name },
        )
        if (payload.onlineStatus == QqOnlineStatus.CUSTOM) {
            KlickTextField(
                value = payload.customStatusText,
                onValueChange = { v -> onUpdatePayload { it.copy(customStatusText = v) } },
                label = stringResource(R.string.fd_custom_status),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickTextField(
                value = payload.unreadCount,
                onValueChange = { v -> onUpdatePayload { it.copy(unreadCount = v.take(4)) } },
                label = stringResource(R.string.fd_unread_count),
                modifier = Modifier.weight(1f),
            )
            KlickTextField(
                value = payload.draftText,
                onValueChange = { v -> onUpdatePayload { it.copy(draftText = v) } },
                label = stringResource(R.string.fd_composer_draft),
                modifier = Modifier.weight(1.4f),
            )
        }
        EditorSwitchRow(
            label = stringResource(R.string.fd_ear_mode),
            checked = payload.earMode,
            onCheckedChange = { ear -> onUpdatePayload { it.copy(earMode = ear) } },
        )
        val slotMaskLbl = stringResource(R.string.fd_slot_mask)
        val slotPacketLbl = stringResource(R.string.fd_slot_packet)
        val slotNoneLbl = stringResource(R.string.fd_none)
        KlickSegmentedControl(
            options = QqComposerSlot.entries,
            selectedOption = payload.composerSlot,
            onOptionSelected = { slot -> onUpdatePayload { it.copy(composerSlot = slot) } },
            optionLabel = {
                when (it) {
                    QqComposerSlot.MASK -> slotMaskLbl
                    QqComposerSlot.PACKET -> slotPacketLbl
                    QqComposerSlot.NONE -> slotNoneLbl
                }
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickButton(
                text = stringResource(R.string.fd_chat_wallpaper),
                onClick = { onRequestImagePick(ImagePickTarget.Wallpaper) },
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.AddPhotoAlternate,
            )
            if (payload.backgroundImageId != null) {
                KlickButton(
                    text = stringResource(R.string.fd_clear),
                    onClick = { onUpdatePayload { it.copy(backgroundImageId = null) } },
                    variant = KlickButtonVariant.Ghost,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QqGroupMessagesEditor(
    payload: QqGroupChatPayload,
    editingMessageId: String?,
    pendingDraftMediaId: String?,
    onStartEdit: (String?) -> Unit,
    onClearPendingMedia: () -> Unit,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((QqGroupChatPayload) -> QqGroupChatPayload) -> Unit,
) {
    val editing = remember(payload.messages, editingMessageId) {
        payload.messages.firstOrNull { it.id == editingMessageId }
    }
    var from by remember { mutableStateOf("me") }
    var kind by remember { mutableStateOf(QqGroupMessageKind.TEXT) }
    var text by remember { mutableStateOf("") }
    var quoteText by remember { mutableStateOf("") }
    var quoteFrom by remember { mutableStateOf("me") }
    var quoteTime by remember { mutableStateOf("") }
    var imageId by remember { mutableStateOf<String?>(null) }
    var voiceDuration by remember { mutableStateOf("0:05") }
    var voicePlaying by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var buttonText by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var pkSide1 by remember { mutableStateOf("") }
    var pkSide2 by remember { mutableStateOf("") }
    var pkVotes1 by remember { mutableStateOf("") }
    var pkVotes2 by remember { mutableStateOf("") }
    var myVoteIndex by remember { mutableStateOf("0") }
    var voteDaysLeft by remember { mutableStateOf("") }
    var reactions by remember { mutableStateOf("") }
    var recallCanEdit by remember { mutableStateOf(false) }
    var noteLinkText by remember { mutableStateOf("") }
    var dayKind by remember { mutableStateOf(QqDayKind.TODAY) }
    var customDate by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("18:20") }

    LaunchedEffect(editing?.id, editing?.imageId) {
        if (editing != null) {
            from = editing.from
            kind = editing.kind
            text = editing.text
            quoteText = editing.quoteText
            quoteFrom = editing.quoteFrom
            quoteTime = editing.quoteTime
            imageId = editing.imageId
            voiceDuration = editing.voiceDuration
            voicePlaying = editing.voicePlaying
            title = editing.title
            lines = editing.lines
            subtitle = editing.subtitle
            buttonText = editing.buttonText
            source = editing.source
            pkSide1 = editing.pkSide1
            pkSide2 = editing.pkSide2
            pkVotes1 = editing.pkVotes1
            pkVotes2 = editing.pkVotes2
            myVoteIndex = editing.myVoteIndex
            voteDaysLeft = editing.voteDaysLeft
            reactions = editing.reactions
            recallCanEdit = editing.recallCanEdit
            noteLinkText = editing.noteLinkText
            dayKind = editing.dayKind
            customDate = editing.customDate
            timeText = editing.timeText
        }
    }
    LaunchedEffect(pendingDraftMediaId) {
        if (editing == null && pendingDraftMediaId != null) imageId = pendingDraftMediaId
    }

    val senderOptions = remember(payload.selfMember, payload.members) {
        listOf("me" to payload.selfMember.name) + payload.members.map { it.id to it.name }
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QqGroupMessageKind.entries.forEach { item ->
                        KlickChip(label = qqGroupKindLabel(item), selected = kind == item, onClick = { kind = item })
                    }
                }
                val isCenter = kind in setOf(QqGroupMessageKind.TIME, QqGroupMessageKind.NOTE, QqGroupMessageKind.JOINED, QqGroupMessageKind.CALL)
                if (!isCenter) {
                    val curSender = senderOptions.firstOrNull { it.first == from } ?: senderOptions.first()
                    KlickDropdown(
                        options = senderOptions,
                        selectedOption = curSender,
                        onOptionSelected = { from = it.first },
                        label = stringResource(R.string.fd_sender),
                        optionLabel = { it.second },
                    )
                }
                when (kind) {
                    QqGroupMessageKind.TEXT -> {
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_message_text), singleLine = false, maxLines = 4)
                        KlickTextField(value = quoteText, onValueChange = { quoteText = it }, label = stringResource(R.string.fd_quote_text))
                        if (quoteText.isNotBlank()) {
                            val qOpt = senderOptions.firstOrNull { it.first == quoteFrom } ?: senderOptions.first()
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KlickDropdown(
                                    options = senderOptions,
                                    selectedOption = qOpt,
                                    onOptionSelected = { quoteFrom = it.first },
                                    label = stringResource(R.string.fd_sender),
                                    optionLabel = { it.second },
                                    modifier = Modifier.weight(1f),
                                )
                                KlickTextField(value = quoteTime, onValueChange = { quoteTime = it }, label = stringResource(R.string.fd_time_label), modifier = Modifier.weight(0.8f))
                            }
                        }
                    }
                    QqGroupMessageKind.PHOTO, QqGroupMessageKind.STICKER -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickButton(
                                text = stringResource(R.string.fd_choose_image),
                                onClick = { onRequestImagePick(ImagePickTarget.MessageMedia(editing?.id)) },
                                variant = KlickButtonVariant.Surface,
                                leadingIcon = Icons.Rounded.AddPhotoAlternate,
                            )
                            if (imageId != null) {
                                KlickButton(
                                    text = stringResource(R.string.fd_clear),
                                    onClick = { imageId = null; onClearPendingMedia() },
                                    variant = KlickButtonVariant.Ghost,
                                )
                            }
                        }
                    }
                    QqGroupMessageKind.VOICE -> {
                        KlickTextField(value = voiceDuration, onValueChange = { voiceDuration = it }, label = stringResource(R.string.fd_duration))
                        EditorSwitchRow(label = stringResource(R.string.fd_voice_playing), checked = voicePlaying, onCheckedChange = { voicePlaying = it })
                    }
                    QqGroupMessageKind.VOTE -> {
                        KlickTextField(value = title, onValueChange = { title = it }, label = stringResource(R.string.fd_vote_title))
                        KlickTextField(
                            value = lines,
                            onValueChange = { lines = it },
                            label = stringResource(R.string.fd_vote_options_hint),
                            singleLine = false,
                            maxLines = 5,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickTextField(value = myVoteIndex, onValueChange = { myVoteIndex = it }, label = stringResource(R.string.fd_my_vote_index), modifier = Modifier.weight(1f))
                            KlickTextField(value = voteDaysLeft, onValueChange = { voteDaysLeft = it }, label = stringResource(R.string.fd_vote_days_left), modifier = Modifier.weight(1f))
                        }
                    }
                    QqGroupMessageKind.PK -> {
                        KlickTextField(value = title, onValueChange = { title = it }, label = stringResource(R.string.fd_pk_title))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickTextField(value = pkSide1, onValueChange = { pkSide1 = it }, label = stringResource(R.string.fd_pk_side_1), modifier = Modifier.weight(1.3f))
                            KlickTextField(value = pkVotes1, onValueChange = { pkVotes1 = it }, label = stringResource(R.string.fd_votes), modifier = Modifier.weight(0.7f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickTextField(value = pkSide2, onValueChange = { pkSide2 = it }, label = stringResource(R.string.fd_pk_side_2), modifier = Modifier.weight(1.3f))
                            KlickTextField(value = pkVotes2, onValueChange = { pkVotes2 = it }, label = stringResource(R.string.fd_votes), modifier = Modifier.weight(0.7f))
                        }
                        KlickTextField(value = myVoteIndex, onValueChange = { myVoteIndex = it }, label = stringResource(R.string.fd_my_vote_index))
                    }
                    QqGroupMessageKind.RECORD -> {
                        KlickTextField(value = title, onValueChange = { title = it }, label = stringResource(R.string.fd_card_title))
                        KlickTextField(value = lines, onValueChange = { lines = it }, label = stringResource(R.string.fd_record_lines), singleLine = false, maxLines = 4)
                        KlickTextField(value = subtitle, onValueChange = { subtitle = it }, label = stringResource(R.string.fd_card_subtitle))
                    }
                    QqGroupMessageKind.LINK -> {
                        KlickTextField(value = title, onValueChange = { title = it }, label = stringResource(R.string.fd_card_title))
                        KlickTextField(value = subtitle, onValueChange = { subtitle = it }, label = stringResource(R.string.fd_card_subtitle))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickTextField(value = buttonText, onValueChange = { buttonText = it }, label = stringResource(R.string.fd_button_label), modifier = Modifier.weight(1f))
                            KlickTextField(value = source, onValueChange = { source = it }, label = stringResource(R.string.fd_card_source), modifier = Modifier.weight(1f))
                        }
                    }
                    QqGroupMessageKind.CALL, QqGroupMessageKind.JOINED, QqGroupMessageKind.NOTE -> {
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_message_text))
                        if (kind == QqGroupMessageKind.NOTE) {
                            KlickTextField(value = noteLinkText, onValueChange = { noteLinkText = it }, label = stringResource(R.string.fd_note_link))
                        }
                    }
                    QqGroupMessageKind.RECALL -> {
                        EditorSwitchRow(label = stringResource(R.string.fd_recall_reedit), checked = recallCanEdit, onCheckedChange = { recallCanEdit = it })
                    }
                    QqGroupMessageKind.TIME -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickDropdown(
                                options = QqDayKind.entries,
                                selectedOption = dayKind,
                                onOptionSelected = { dayKind = it },
                                label = stringResource(R.string.fd_day_label),
                                optionLabel = { it.name },
                                modifier = Modifier.weight(1f),
                            )
                            KlickTextField(value = timeText, onValueChange = { timeText = it }, label = stringResource(R.string.fd_time_label), modifier = Modifier.weight(1f))
                        }
                        if (dayKind == QqDayKind.DATE) {
                            KlickTextField(value = customDate, onValueChange = { customDate = it }, label = stringResource(R.string.fd_custom_date))
                        }
                    }
                }
                if (!isCenter && kind != QqGroupMessageKind.RECALL) {
                    KlickTextField(
                        value = reactions,
                        onValueChange = { reactions = it },
                        label = stringResource(R.string.fd_reactions_label),
                        placeholder = "👍 5, 😂 2",
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KlickButton(
                        text = if (editing != null) stringResource(R.string.fd_save_changes) else stringResource(R.string.fd_add),
                        leadingIcon = if (editing != null) Icons.Rounded.Check else Icons.Rounded.Add,
                        onClick = {
                            val msg = QqGroupMessage(
                                id = editing?.id ?: "qqg_${UUID.randomUUID().toString().take(8)}",
                                from = from,
                                kind = kind,
                                text = text.trim(),
                                quoteText = quoteText.trim(),
                                quoteFrom = quoteFrom,
                                quoteTime = quoteTime.trim(),
                                imageId = imageId,
                                voiceDuration = voiceDuration.trim(),
                                voicePlaying = voicePlaying,
                                title = title.trim(),
                                lines = lines.trim(),
                                subtitle = subtitle.trim(),
                                buttonText = buttonText.trim(),
                                source = source.trim(),
                                pkSide1 = pkSide1.trim(),
                                pkSide2 = pkSide2.trim(),
                                pkVotes1 = pkVotes1.trim(),
                                pkVotes2 = pkVotes2.trim(),
                                myVoteIndex = myVoteIndex.trim(),
                                voteDaysLeft = voteDaysLeft.trim(),
                                reactions = reactions.trim(),
                                recallCanEdit = recallCanEdit,
                                noteLinkText = noteLinkText.trim(),
                                dayKind = dayKind,
                                customDate = customDate.trim(),
                                timeText = timeText.trim(),
                            )
                            onUpdatePayload { cur ->
                                if (editing != null) {
                                    cur.copy(messages = cur.messages.map { if (it.id == editing.id) msg else it })
                                } else {
                                    cur.copy(messages = cur.messages + msg)
                                }
                            }
                            text = ""
                            quoteText = ""
                            reactions = ""
                            imageId = null
                            onClearPendingMedia()
                            onStartEdit(null)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (editing != null) {
                        KlickButton(
                            text = stringResource(R.string.fd_cancel),
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.Close,
                            onClick = { onStartEdit(null) },
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            payload.messages.forEachIndexed { idx, msg ->
                val isCenter = msg.kind in setOf(QqGroupMessageKind.TIME, QqGroupMessageKind.NOTE, QqGroupMessageKind.JOINED, QqGroupMessageKind.RECALL, QqGroupMessageKind.CALL)
                val senderName = when {
                    isCenter -> qqGroupKindLabel(msg.kind)
                    msg.from == "me" -> payload.selfMember.name
                    else -> payload.members.firstOrNull { it.id == msg.from }?.name ?: msg.from
                }
                val preview = msg.text.ifBlank { msg.title.ifBlank { qqGroupKindLabel(msg.kind) } }
                MessageSummaryRow(
                    senderLabel = senderName,
                    bodyPreview = preview,
                    isSent = msg.from == "me",
                    isCenterLabel = isCenter,
                    isEditing = msg.id == editingMessageId,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < payload.messages.lastIndex,
                    onMoveUp = { onUpdatePayload { it.copy(messages = it.messages.moveItem(idx, idx - 1)) } },
                    onMoveDown = { onUpdatePayload { it.copy(messages = it.messages.moveItem(idx, idx + 1)) } },
                    onDuplicate = {
                        val copy = msg.copy(id = "qqg_${UUID.randomUUID().toString().take(8)}")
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
fun QqGroupProfileEditor(
    payload: QqGroupChatPayload,
    bitmaps: Map<String, Bitmap>,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((QqGroupChatPayload) -> QqGroupChatPayload) -> Unit,
) {
    var membersExpanded by remember { mutableStateOf(true) }
    var newName by remember { mutableStateOf("") }
    val colors = KlickTheme.colors
    val palette = listOf("#5C6BC0", "#EC407A", "#26A69A", "#FFA726", "#7E57C2", "#42A5F5")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KlickTextField(
            value = payload.groupName,
            onValueChange = { v -> onUpdatePayload { it.copy(groupName = v) } },
            label = stringResource(R.string.fd_group_name),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickTextField(
                value = payload.memberCount,
                onValueChange = { v -> onUpdatePayload { it.copy(memberCount = v.take(5)) } },
                label = stringResource(R.string.fd_member_count),
                modifier = Modifier.weight(1f),
            )
            KlickTextField(
                value = payload.unreadCount,
                onValueChange = { v -> onUpdatePayload { it.copy(unreadCount = v.take(4)) } },
                label = stringResource(R.string.fd_unread_count),
                modifier = Modifier.weight(1f),
            )
        }
        KlickTextField(
            value = payload.draftText,
            onValueChange = { v -> onUpdatePayload { it.copy(draftText = v) } },
            label = stringResource(R.string.fd_composer_draft),
        )
        EditorSwitchRow(label = stringResource(R.string.fd_show_role_tags), checked = payload.showTags, onCheckedChange = { v -> onUpdatePayload { it.copy(showTags = v) } })
        EditorSwitchRow(label = stringResource(R.string.fd_show_scroll_down), checked = payload.showScrollDown, onCheckedChange = { v -> onUpdatePayload { it.copy(showScrollDown = v) } })
        val slotMaskLbl = stringResource(R.string.fd_slot_mask)
        val slotPacketLbl = stringResource(R.string.fd_slot_packet)
        val slotNoneLbl = stringResource(R.string.fd_none)
        KlickSegmentedControl(
            options = QqComposerSlot.entries,
            selectedOption = payload.composerSlot,
            onOptionSelected = { slot -> onUpdatePayload { it.copy(composerSlot = slot) } },
            optionLabel = {
                when (it) {
                    QqComposerSlot.MASK -> slotMaskLbl
                    QqComposerSlot.PACKET -> slotPacketLbl
                    QqComposerSlot.NONE -> slotNoneLbl
                }
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickButton(
                text = stringResource(R.string.fd_chat_wallpaper),
                onClick = { onRequestImagePick(ImagePickTarget.Wallpaper) },
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.AddPhotoAlternate,
            )
            if (payload.backgroundImageId != null) {
                KlickButton(
                    text = stringResource(R.string.fd_clear),
                    onClick = { onUpdatePayload { it.copy(backgroundImageId = null) } },
                    variant = KlickButtonVariant.Ghost,
                )
            }
        }

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.medium,
            backgroundColor = colors.surfaceSubtle,
            contentPadding = PaddingValues(10.dp),
        ) {
            QqMemberCardFields(
                label = stringResource(R.string.fd_my_profile),
                member = payload.selfMember,
                bitmaps = bitmaps,
                canDelete = false,
                onPickAvatar = { onRequestImagePick(ImagePickTarget.SelfAvatar) },
                onChange = { updated -> onUpdatePayload { it.copy(selfMember = updated) } },
                onDelete = {},
            )
        }

        KlickExpandableCard(
            title = stringResource(R.string.fd_members_section),
            expanded = membersExpanded,
            onExpandedChange = { membersExpanded = it },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    KlickTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = stringResource(R.string.fd_add_member),
                        placeholder = stringResource(R.string.fd_member_name_hint),
                        modifier = Modifier.weight(1f),
                    )
                    KlickButton(
                        text = stringResource(R.string.fd_add),
                        leadingIcon = Icons.Rounded.Add,
                        onClick = {
                            val clean = newName.trim()
                            if (clean.isNotEmpty()) {
                                val added = QqGroupMember(
                                    id = "qm_${UUID.randomUUID().toString().take(6)}",
                                    name = clean,
                                    level = "8",
                                    avatar = AvatarSpec(type = AvatarType.ALPHABET, colorHex = palette[payload.members.size % palette.size]),
                                )
                                onUpdatePayload { it.copy(members = it.members + added) }
                                newName = ""
                            }
                        },
                    )
                }
                payload.members.forEach { member ->
                    KlickSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = KlickTheme.shapes.medium,
                        backgroundColor = colors.surfaceSubtle,
                        contentPadding = PaddingValues(10.dp),
                    ) {
                        QqMemberCardFields(
                            label = member.name,
                            member = member,
                            bitmaps = bitmaps,
                            canDelete = payload.members.size > 1,
                            onPickAvatar = { onRequestImagePick(ImagePickTarget.MemberAvatar(member.id)) },
                            onChange = { updated ->
                                onUpdatePayload { cur -> cur.copy(members = cur.members.map { if (it.id == member.id) updated else it }) }
                            },
                            onDelete = {
                                onUpdatePayload { cur -> cur.copy(members = cur.members.filterNot { it.id == member.id }) }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QqMemberCardFields(
    label: String,
    member: QqGroupMember,
    bitmaps: Map<String, Bitmap>,
    canDelete: Boolean,
    onPickAvatar: () -> Unit,
    onChange: (QqGroupMember) -> Unit,
    onDelete: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickText(text = label, style = KlickTextStyle.LabelLarge, modifier = Modifier.weight(1f))
            if (canDelete) {
                KlickIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.fd_delete),
                    onClick = onDelete,
                    size = 32.dp,
                    iconSize = 16.dp,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickTextField(value = member.name, onValueChange = { onChange(member.copy(name = it)) }, label = stringResource(R.string.fd_contact_name), modifier = Modifier.weight(1.4f))
            KlickTextField(value = member.level, onValueChange = { onChange(member.copy(level = it.take(4))) }, label = "LV", modifier = Modifier.weight(0.6f))
        }
        val roleLabels = mapOf(
            QqGroupRole.MEMBER to stringResource(R.string.fd_role_member),
            QqGroupRole.ADMIN to stringResource(R.string.fd_role_admin),
            QqGroupRole.OWNER to stringResource(R.string.fd_role_owner),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickDropdown(
                options = QqGroupRole.entries,
                selectedOption = member.role,
                onOptionSelected = { onChange(member.copy(role = it)) },
                label = stringResource(R.string.fd_role),
                optionLabel = { roleLabels[it] ?: it.name },
                modifier = Modifier.weight(1f),
            )
            KlickDropdown(
                options = QqTagColor.entries,
                selectedOption = member.tagColor,
                onOptionSelected = { onChange(member.copy(tagColor = it)) },
                label = stringResource(R.string.fd_tag_color),
                optionLabel = { it.name },
                modifier = Modifier.weight(1f),
            )
        }
        KlickTextField(value = member.title, onValueChange = { onChange(member.copy(title = it)) }, label = stringResource(R.string.fd_custom_title))
        EditorSwitchRow(label = stringResource(R.string.fd_bot_badge), checked = member.isBot, onCheckedChange = { onChange(member.copy(isBot = it)) })
        AvatarEditorRow(
            label = stringResource(R.string.fd_avatar),
            name = member.name,
            spec = member.avatar,
            bitmaps = bitmaps,
            onChangeSpec = { onChange(member.copy(avatar = it)) },
            onPickPhoto = onPickAvatar,
        )
    }
}

@Composable
private fun qqKindLabel(kind: QqMessageKind): String = when (kind) {
    QqMessageKind.TEXT -> stringResource(R.string.fd_kind_text)
    QqMessageKind.PHOTO -> stringResource(R.string.fd_kind_photo)
    QqMessageKind.STICKER -> stringResource(R.string.fd_kind_sticker)
    QqMessageKind.VOICE -> stringResource(R.string.fd_kind_voice)
    QqMessageKind.CALL -> stringResource(R.string.fd_kind_call)
    QqMessageKind.RECORD -> stringResource(R.string.fd_kind_record)
    QqMessageKind.LINK -> stringResource(R.string.fd_kind_link)
    QqMessageKind.TIME -> stringResource(R.string.fd_kind_time)
    QqMessageKind.RECALL -> stringResource(R.string.fd_kind_recall)
    QqMessageKind.NOTE -> stringResource(R.string.fd_kind_notice)
}

@Composable
private fun qqGroupKindLabel(kind: QqGroupMessageKind): String = when (kind) {
    QqGroupMessageKind.TEXT -> stringResource(R.string.fd_kind_text)
    QqGroupMessageKind.PHOTO -> stringResource(R.string.fd_kind_photo)
    QqGroupMessageKind.STICKER -> stringResource(R.string.fd_kind_sticker)
    QqGroupMessageKind.VOICE -> stringResource(R.string.fd_kind_voice)
    QqGroupMessageKind.VOTE -> stringResource(R.string.fd_kind_vote)
    QqGroupMessageKind.PK -> stringResource(R.string.fd_kind_pk)
    QqGroupMessageKind.RECORD -> stringResource(R.string.fd_kind_record)
    QqGroupMessageKind.LINK -> stringResource(R.string.fd_kind_link)
    QqGroupMessageKind.CALL -> stringResource(R.string.fd_kind_call)
    QqGroupMessageKind.JOINED -> stringResource(R.string.fd_kind_joined)
    QqGroupMessageKind.RECALL -> stringResource(R.string.fd_kind_recall)
    QqGroupMessageKind.TIME -> stringResource(R.string.fd_kind_time)
    QqGroupMessageKind.NOTE -> stringResource(R.string.fd_kind_notice)
}
