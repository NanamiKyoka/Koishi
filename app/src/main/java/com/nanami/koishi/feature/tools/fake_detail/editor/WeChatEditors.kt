package com.nanami.koishi.feature.tools.fake_detail.editor

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickDropdown
import com.nanami.klickui.components.controls.KlickIconButton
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
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarSpec
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarType
import com.nanami.koishi.feature.tools.fake_detail.core.model.GroupMember
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatChatMode
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupScreen
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatSystemAction
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeChatChatMessagesEditor(
    payload: WeChatChatPayload,
    editingMessageId: String?,
    pendingDraftMediaId: String?,
    onStartEdit: (String?) -> Unit,
    onClearPendingMedia: () -> Unit,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((WeChatChatPayload) -> WeChatChatPayload) -> Unit,
) {
    val editing = remember(payload.messages, editingMessageId) {
        payload.messages.firstOrNull { it.id == editingMessageId }
    }
    var from by remember { mutableStateOf("me") }
    var kind by remember { mutableStateOf(WeChatMessageKind.TEXT) }
    var text by remember { mutableStateOf("") }
    var imageId by remember { mutableStateOf<String?>(null) }
    var tone by remember { mutableIntStateOf(0) }
    var voiceSec by remember { mutableIntStateOf(8) }

    LaunchedEffect(editing?.id, editing?.imageId) {
        if (editing != null) {
            from = editing.from
            kind = editing.kind
            text = editing.text
            imageId = editing.imageId
            tone = editing.placeholderTone
            voiceSec = editing.voiceSeconds
        }
    }
    LaunchedEffect(pendingDraftMediaId) {
        if (editing == null && pendingDraftMediaId != null) {
            imageId = pendingDraftMediaId
        }
    }

    val senderOptions = remember(payload.mode, payload.chatName, payload.members) {
        if (payload.mode == WeChatChatMode.SINGLE) {
            listOf("me" to "Me", "them" to payload.chatName.ifBlank { "Peer" })
        } else {
            listOf("me" to "Me") + payload.members.map { it.id to it.name }
        }
    }
    val meLabel = stringResource(R.string.fd_sender_me)
    val peerLabel = payload.chatName.ifBlank { stringResource(R.string.fd_sender_peer) }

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
                    WeChatMessageKind.entries.forEach { item ->
                        KlickChip(
                            label = weChatKindLabel(item),
                            selected = kind == item,
                            onClick = { kind = item },
                        )
                    }
                }
                if (kind != WeChatMessageKind.TIME && kind != WeChatMessageKind.NOTICE) {
                    val safeFrom = senderOptions.firstOrNull { it.first == from }?.first ?: senderOptions.first().first
                    KlickDropdown(
                        options = senderOptions,
                        selectedOption = senderOptions.first { it.first == safeFrom },
                        onOptionSelected = { from = it.first },
                        label = stringResource(R.string.fd_sender),
                        optionLabel = { if (it.first == "me") meLabel else if (it.first == "them") peerLabel else it.second },
                    )
                }
                when (kind) {
                    WeChatMessageKind.TEXT, WeChatMessageKind.TIME, WeChatMessageKind.NOTICE -> {
                        KlickTextField(
                            value = text,
                            onValueChange = { text = it },
                            label = stringResource(R.string.fd_message_text),
                            singleLine = kind == WeChatMessageKind.TIME,
                            maxLines = if (kind == WeChatMessageKind.TIME) 1 else 4,
                        )
                    }
                    WeChatMessageKind.PHOTO, WeChatMessageKind.STICKER -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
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
                        if (imageId == null) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (0..3).forEach { idx ->
                                    KlickChip(
                                        label = "${stringResource(R.string.fd_placeholder_style)} ${idx + 1}",
                                        selected = tone == idx,
                                        onClick = { tone = idx },
                                    )
                                }
                            }
                        }
                    }
                    WeChatMessageKind.VOICE -> {
                        KlickLabeledSlider(
                            label = stringResource(R.string.fd_voice_seconds),
                            value = voiceSec.toFloat(),
                            onValueChange = { voiceSec = it.roundToInt() },
                            valueRange = 1f..60f,
                            valueFormatter = { "${it.roundToInt()}s" },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KlickButton(
                        text = if (editing != null) stringResource(R.string.fd_save_changes) else stringResource(R.string.fd_add),
                        leadingIcon = if (editing != null) Icons.Rounded.Check else Icons.Rounded.Add,
                        onClick = {
                            val msg = WeChatMessage(
                                id = editing?.id ?: "wc_${UUID.randomUUID().toString().take(8)}",
                                from = from,
                                kind = kind,
                                text = text.trim(),
                                imageId = imageId,
                                placeholderTone = tone,
                                voiceSeconds = voiceSec,
                            )
                            onUpdatePayload { cur ->
                                if (editing != null) {
                                    cur.copy(messages = cur.messages.map { if (it.id == editing.id) msg else it })
                                } else {
                                    cur.copy(messages = cur.messages + msg)
                                }
                            }
                            text = ""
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
                            onClick = {
                                text = ""
                                imageId = null
                                onStartEdit(null)
                            },
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            payload.messages.forEachIndexed { idx, msg ->
                val isCenter = msg.kind == WeChatMessageKind.TIME || msg.kind == WeChatMessageKind.NOTICE
                val senderTitle = when {
                    isCenter -> weChatKindLabel(msg.kind)
                    msg.from == "me" -> meLabel
                    payload.mode == WeChatChatMode.SINGLE -> peerLabel
                    else -> payload.members.firstOrNull { it.id == msg.from }?.name ?: peerLabel
                }
                val preview = when (msg.kind) {
                    WeChatMessageKind.VOICE -> "${weChatKindLabel(msg.kind)} ${msg.voiceSeconds}\""
                    WeChatMessageKind.PHOTO, WeChatMessageKind.STICKER -> weChatKindLabel(msg.kind)
                    else -> msg.text
                }
                MessageSummaryRow(
                    senderLabel = senderTitle,
                    bodyPreview = preview,
                    isSent = msg.from == "me",
                    isCenterLabel = isCenter,
                    isEditing = msg.id == editingMessageId,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < payload.messages.lastIndex,
                    onMoveUp = { onUpdatePayload { it.copy(messages = it.messages.moveItem(idx, idx - 1)) } },
                    onMoveDown = { onUpdatePayload { it.copy(messages = it.messages.moveItem(idx, idx + 1)) } },
                    onDuplicate = {
                        val copy = msg.copy(id = "wc_${UUID.randomUUID().toString().take(8)}")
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
fun WeChatChatProfileEditor(
    payload: WeChatChatPayload,
    bitmaps: Map<String, Bitmap>,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((WeChatChatPayload) -> WeChatChatPayload) -> Unit,
) {
    var membersExpanded by remember { mutableStateOf(true) }

    val singleModeLabel = stringResource(R.string.fd_mode_single)
    val groupModeLabel = stringResource(R.string.fd_mode_group)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KlickSegmentedControl(
            options = WeChatChatMode.entries,
            selectedOption = payload.mode,
            onOptionSelected = { mode -> onUpdatePayload { it.copy(mode = mode) } },
            optionLabel = {
                when (it) {
                    WeChatChatMode.SINGLE -> singleModeLabel
                    WeChatChatMode.GROUP -> groupModeLabel
                }
            },
        )
        KlickTextField(
            value = payload.chatName,
            onValueChange = { v -> onUpdatePayload { it.copy(chatName = v) } },
            label = if (payload.mode == WeChatChatMode.SINGLE) stringResource(R.string.fd_contact_name) else stringResource(R.string.fd_group_name),
        )
        AvatarEditorRow(
            label = stringResource(R.string.fd_self_avatar),
            name = stringResource(R.string.fd_sender_me),
            spec = payload.selfAvatar,
            bitmaps = bitmaps,
            onChangeSpec = { spec -> onUpdatePayload { it.copy(selfAvatar = spec) } },
            onPickPhoto = { onRequestImagePick(ImagePickTarget.SelfAvatar) },
        )
        if (payload.mode == WeChatChatMode.SINGLE) {
            AvatarEditorRow(
                label = stringResource(R.string.fd_peer_avatar),
                name = payload.chatName,
                spec = payload.peerAvatar,
                bitmaps = bitmaps,
                onChangeSpec = { spec -> onUpdatePayload { it.copy(peerAvatar = spec) } },
                onPickPhoto = { onRequestImagePick(ImagePickTarget.PeerAvatar) },
            )
        } else {
            KlickTextField(
                value = payload.memberCount.toString(),
                onValueChange = { raw -> raw.toIntOrNull()?.let { n -> onUpdatePayload { it.copy(memberCount = n.coerceIn(2, 500)) } } },
                label = stringResource(R.string.fd_member_count),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            EditorSwitchRow(
                label = stringResource(R.string.fd_show_member_names),
                checked = payload.showMemberNames,
                onCheckedChange = { show -> onUpdatePayload { it.copy(showMemberNames = show) } },
            )
            KlickExpandableCard(
                title = stringResource(R.string.fd_members_section),
                expanded = membersExpanded,
                onExpandedChange = { membersExpanded = it },
            ) {
                GroupMembersListEditor(
                    members = payload.members,
                    bitmaps = bitmaps,
                    onRequestMemberPhoto = { onRequestImagePick(ImagePickTarget.MemberAvatar(it)) },
                    onUpdateMembers = { list -> onUpdatePayload { it.copy(members = list) } },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeChatGroupMessagesEditor(
    payload: WeChatGroupChatPayload,
    editingMessageId: String?,
    pendingDraftMediaId: String?,
    onStartEdit: (String?) -> Unit,
    onClearPendingMedia: () -> Unit,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((WeChatGroupChatPayload) -> WeChatGroupChatPayload) -> Unit,
) {
    val editing = remember(payload.messages, editingMessageId) {
        payload.messages.firstOrNull { it.id == editingMessageId }
    }
    var from by remember { mutableStateOf("me") }
    var kind by remember { mutableStateOf(WeChatGroupMessageKind.TEXT) }
    var text by remember { mutableStateOf("") }
    var imageId by remember { mutableStateOf<String?>(null) }
    var tone by remember { mutableIntStateOf(0) }
    var voiceSec by remember { mutableIntStateOf(8) }
    var voiceUnread by remember { mutableStateOf(false) }
    var videoDuration by remember { mutableStateOf("0:15") }
    var fileName by remember { mutableStateOf("") }
    var fileSize by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf("") }
    var sysAction by remember { mutableStateOf(WeChatSystemAction.INVITED) }
    var sysActor by remember { mutableStateOf("me") }
    var sysTarget by remember { mutableStateOf("") }
    var replyToId by remember { mutableStateOf("") }

    LaunchedEffect(editing?.id, editing?.imageId) {
        if (editing != null) {
            from = editing.from
            kind = editing.kind
            text = editing.text
            imageId = editing.imageId
            tone = editing.placeholderTone
            voiceSec = editing.voiceSeconds
            voiceUnread = editing.voiceUnread
            videoDuration = editing.videoDuration
            fileName = editing.fileName
            fileSize = editing.fileSize
            title = editing.title
            desc = editing.desc
            source = editing.source
            place = editing.place
            address = editing.address
            lines = editing.lines
            sysAction = editing.systemAction
            sysActor = editing.systemActor
            sysTarget = editing.systemTarget
            replyToId = editing.replyToId
        }
    }
    LaunchedEffect(pendingDraftMediaId) {
        if (editing == null && pendingDraftMediaId != null) {
            imageId = pendingDraftMediaId
        }
    }

    val meLabel = payload.myName.ifBlank { stringResource(R.string.fd_sender_me) }
    val senderOptions = remember(payload.myName, payload.members) {
        listOf("me" to meLabel) + payload.members.map { it.id to it.name }
    }
    val replyNoneLabel = stringResource(R.string.fd_none)
    val replyOptions = remember(payload.messages, replyNoneLabel) {
        listOf("" to replyNoneLabel) + payload.messages
            .filter { it.kind != WeChatGroupMessageKind.TIME && it.kind != WeChatGroupMessageKind.SYSTEM }
            .map { it.id to (it.text.ifBlank { it.title.ifBlank { it.kind.name } }.take(24)) }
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
                    WeChatGroupMessageKind.entries.forEach { item ->
                        KlickChip(
                            label = weChatGroupKindLabel(item),
                            selected = kind == item,
                            onClick = { kind = item },
                        )
                    }
                }
                if (kind != WeChatGroupMessageKind.TIME && kind != WeChatGroupMessageKind.SYSTEM) {
                    val safeFrom = senderOptions.firstOrNull { it.first == from } ?: senderOptions.first()
                    KlickDropdown(
                        options = senderOptions,
                        selectedOption = safeFrom,
                        onOptionSelected = { from = it.first },
                        label = stringResource(R.string.fd_sender),
                        optionLabel = { it.second },
                    )
                }
                when (kind) {
                    WeChatGroupMessageKind.TEXT -> {
                        KlickTextField(
                            value = text,
                            onValueChange = { text = it },
                            label = stringResource(R.string.fd_message_text),
                            singleLine = false,
                            maxLines = 4,
                        )
                        val curReply = replyOptions.firstOrNull { it.first == replyToId } ?: replyOptions.first()
                        KlickDropdown(
                            options = replyOptions,
                            selectedOption = curReply,
                            onOptionSelected = { replyToId = it.first },
                            label = stringResource(R.string.fd_reply_to),
                            optionLabel = { it.second },
                        )
                    }
                    WeChatGroupMessageKind.PHOTO, WeChatGroupMessageKind.STICKER, WeChatGroupMessageKind.VIDEO -> {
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
                        if (kind == WeChatGroupMessageKind.VIDEO) {
                            KlickTextField(
                                value = videoDuration,
                                onValueChange = { videoDuration = it },
                                label = stringResource(R.string.fd_duration),
                                placeholder = "0:15",
                            )
                        }
                    }
                    WeChatGroupMessageKind.VOICE -> {
                        KlickLabeledSlider(
                            label = stringResource(R.string.fd_voice_seconds),
                            value = voiceSec.toFloat(),
                            onValueChange = { voiceSec = it.roundToInt() },
                            valueRange = 1f..60f,
                            valueFormatter = { "${it.roundToInt()}s" },
                        )
                        EditorSwitchRow(
                            label = stringResource(R.string.fd_voice_unread),
                            checked = voiceUnread,
                            onCheckedChange = { voiceUnread = it },
                        )
                    }
                    WeChatGroupMessageKind.FILE -> {
                        KlickTextField(value = fileName, onValueChange = { fileName = it }, label = stringResource(R.string.fd_file_name))
                        KlickTextField(value = fileSize, onValueChange = { fileSize = it }, label = stringResource(R.string.fd_file_size), placeholder = "2.4 MB")
                    }
                    WeChatGroupMessageKind.LOCATION -> {
                        KlickTextField(value = place, onValueChange = { place = it }, label = stringResource(R.string.fd_place_name))
                        KlickTextField(value = address, onValueChange = { address = it }, label = stringResource(R.string.fd_address))
                    }
                    WeChatGroupMessageKind.LINK -> {
                        KlickTextField(value = title, onValueChange = { title = it }, label = stringResource(R.string.fd_card_title))
                        KlickTextField(value = desc, onValueChange = { desc = it }, label = stringResource(R.string.fd_card_desc), singleLine = false, maxLines = 3)
                        KlickTextField(value = source, onValueChange = { source = it }, label = stringResource(R.string.fd_card_source))
                    }
                    WeChatGroupMessageKind.HISTORY -> {
                        KlickTextField(value = title, onValueChange = { title = it }, label = stringResource(R.string.fd_card_title))
                        KlickTextField(
                            value = lines,
                            onValueChange = { lines = it },
                            label = stringResource(R.string.fd_record_lines),
                            singleLine = false,
                            maxLines = 4,
                        )
                    }
                    WeChatGroupMessageKind.SYSTEM -> {
                        val sysLabels = mapOf(
                            WeChatSystemAction.INVITED to stringResource(R.string.fd_sys_invited),
                            WeChatSystemAction.QR to stringResource(R.string.fd_sys_qr),
                            WeChatSystemAction.REMOVED to stringResource(R.string.fd_sys_removed),
                            WeChatSystemAction.RENAMED to stringResource(R.string.fd_sys_renamed),
                            WeChatSystemAction.RECALLED to stringResource(R.string.fd_sys_recalled),
                            WeChatSystemAction.PATTED to stringResource(R.string.fd_sys_patted),
                            WeChatSystemAction.OWNER to stringResource(R.string.fd_sys_owner),
                            WeChatSystemAction.CUSTOM to stringResource(R.string.fd_sys_custom),
                        )
                        KlickDropdown(
                            options = WeChatSystemAction.entries,
                            selectedOption = sysAction,
                            onOptionSelected = { sysAction = it },
                            label = stringResource(R.string.fd_system_action),
                            optionLabel = { sysLabels[it] ?: it.name },
                        )
                        if (sysAction != WeChatSystemAction.CUSTOM) {
                            val actorOpt = senderOptions.firstOrNull { it.first == sysActor } ?: senderOptions.first()
                            KlickDropdown(
                                options = senderOptions,
                                selectedOption = actorOpt,
                                onOptionSelected = { sysActor = it.first },
                                label = stringResource(R.string.fd_actor),
                                optionLabel = { it.second },
                            )
                            KlickTextField(
                                value = sysTarget,
                                onValueChange = { sysTarget = it },
                                label = stringResource(R.string.fd_target_or_value),
                            )
                        } else {
                            KlickTextField(
                                value = text,
                                onValueChange = { text = it },
                                label = stringResource(R.string.fd_message_text),
                                singleLine = false,
                                maxLines = 3,
                            )
                        }
                    }
                    WeChatGroupMessageKind.TIME -> {
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_time_label), placeholder = "10:25")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KlickButton(
                        text = if (editing != null) stringResource(R.string.fd_save_changes) else stringResource(R.string.fd_add),
                        leadingIcon = if (editing != null) Icons.Rounded.Check else Icons.Rounded.Add,
                        onClick = {
                            val msg = WeChatGroupMessage(
                                id = editing?.id ?: "wcg_${UUID.randomUUID().toString().take(8)}",
                                from = from,
                                kind = kind,
                                text = text.trim(),
                                imageId = imageId,
                                placeholderTone = tone,
                                voiceSeconds = voiceSec,
                                voiceUnread = voiceUnread,
                                videoDuration = videoDuration.trim(),
                                fileName = fileName.trim(),
                                fileSize = fileSize.trim(),
                                title = title.trim(),
                                desc = desc.trim(),
                                source = source.trim(),
                                place = place.trim(),
                                address = address.trim(),
                                lines = lines.trim(),
                                systemAction = sysAction,
                                systemActor = sysActor,
                                systemTarget = sysTarget.trim(),
                                replyToId = replyToId,
                            )
                            onUpdatePayload { cur ->
                                if (editing != null) {
                                    cur.copy(messages = cur.messages.map { if (it.id == editing.id) msg else it })
                                } else {
                                    cur.copy(messages = cur.messages + msg)
                                }
                            }
                            text = ""
                            imageId = null
                            replyToId = ""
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
                val isCenter = msg.kind == WeChatGroupMessageKind.TIME || msg.kind == WeChatGroupMessageKind.SYSTEM
                val senderName = when {
                    isCenter -> weChatGroupKindLabel(msg.kind)
                    msg.from == "me" -> meLabel
                    else -> payload.members.firstOrNull { it.id == msg.from }?.name ?: msg.from
                }
                val preview = msg.text.ifBlank {
                    msg.title.ifBlank { msg.fileName.ifBlank { msg.place.ifBlank { weChatGroupKindLabel(msg.kind) } } }
                }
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
                        val copy = msg.copy(id = "wcg_${UUID.randomUUID().toString().take(8)}")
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
fun WeChatGroupProfileEditor(
    payload: WeChatGroupChatPayload,
    bitmaps: Map<String, Bitmap>,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((WeChatGroupChatPayload) -> WeChatGroupChatPayload) -> Unit,
) {
    var infoExpanded by remember { mutableStateOf(false) }
    var membersExpanded by remember { mutableStateOf(true) }

    val chatScreenLabel = stringResource(R.string.fd_screen_chat)
    val infoScreenLabel = stringResource(R.string.fd_screen_chat_info)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KlickSegmentedControl(
            options = WeChatGroupScreen.entries,
            selectedOption = payload.screen,
            onOptionSelected = { screen -> onUpdatePayload { it.copy(screen = screen) } },
            optionLabel = {
                when (it) {
                    WeChatGroupScreen.CHAT -> chatScreenLabel
                    WeChatGroupScreen.INFO -> infoScreenLabel
                }
            },
        )
        KlickTextField(
            value = payload.groupName,
            onValueChange = { v -> onUpdatePayload { it.copy(groupName = v) } },
            label = stringResource(R.string.fd_group_name),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KlickTextField(
                value = payload.memberCount.toString(),
                onValueChange = { raw -> raw.toIntOrNull()?.let { n -> onUpdatePayload { it.copy(memberCount = n.coerceIn(2, 500)) } } },
                label = stringResource(R.string.fd_member_count),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            KlickTextField(
                value = payload.myName,
                onValueChange = { v -> onUpdatePayload { it.copy(myName = v) } },
                label = stringResource(R.string.fd_my_name),
                modifier = Modifier.weight(1f),
            )
        }
        EditorSwitchRow(
            label = stringResource(R.string.fd_show_member_names),
            checked = payload.showMemberNames,
            onCheckedChange = { show -> onUpdatePayload { it.copy(showMemberNames = show) } },
        )
        AvatarEditorRow(
            label = stringResource(R.string.fd_self_avatar),
            name = payload.myName,
            spec = payload.selfAvatar,
            bitmaps = bitmaps,
            onChangeSpec = { spec -> onUpdatePayload { it.copy(selfAvatar = spec) } },
            onPickPhoto = { onRequestImagePick(ImagePickTarget.SelfAvatar) },
        )

        KlickExpandableCard(
            title = stringResource(R.string.fd_group_info_settings),
            expanded = infoExpanded,
            onExpandedChange = { infoExpanded = it },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KlickTextField(
                    value = payload.notice,
                    onValueChange = { v -> onUpdatePayload { it.copy(notice = v) } },
                    label = stringResource(R.string.fd_group_notice),
                    singleLine = false,
                    maxLines = 3,
                )
                KlickTextField(
                    value = payload.remarks,
                    onValueChange = { v -> onUpdatePayload { it.copy(remarks = v) } },
                    label = stringResource(R.string.fd_group_remark),
                )
                KlickTextField(
                    value = payload.myAlias,
                    onValueChange = { v -> onUpdatePayload { it.copy(myAlias = v) } },
                    label = stringResource(R.string.fd_my_alias),
                )
                EditorSwitchRow(
                    label = stringResource(R.string.fd_mute_notifications),
                    checked = payload.muteNotifications,
                    onCheckedChange = { v -> onUpdatePayload { it.copy(muteNotifications = v) } },
                )
                EditorSwitchRow(
                    label = stringResource(R.string.fd_sticky_on_top),
                    checked = payload.stickyOnTop,
                    onCheckedChange = { v -> onUpdatePayload { it.copy(stickyOnTop = v) } },
                )
                EditorSwitchRow(
                    label = stringResource(R.string.fd_save_to_contacts),
                    checked = payload.saveToContacts,
                    onCheckedChange = { v -> onUpdatePayload { it.copy(saveToContacts = v) } },
                )
            }
        }

        KlickExpandableCard(
            title = stringResource(R.string.fd_members_section),
            expanded = membersExpanded,
            onExpandedChange = { membersExpanded = it },
        ) {
            GroupMembersListEditor(
                members = payload.members,
                bitmaps = bitmaps,
                onRequestMemberPhoto = { onRequestImagePick(ImagePickTarget.MemberAvatar(it)) },
                onUpdateMembers = { list -> onUpdatePayload { it.copy(members = list) } },
            )
        }
    }
}

@Composable
fun GroupMembersListEditor(
    members: List<GroupMember>,
    bitmaps: Map<String, Bitmap>,
    onRequestMemberPhoto: (String) -> Unit,
    onUpdateMembers: (List<GroupMember>) -> Unit,
) {
    val colors = KlickTheme.colors
    var newName by remember { mutableStateOf("") }
    val palette = listOf("#42A5F5", "#EF5350", "#66BB6A", "#AB47BC", "#FFA726", "#26A69A")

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
                        val colorHex = palette[members.size % palette.size]
                        val added = GroupMember(
                            id = "m_${UUID.randomUUID().toString().take(6)}",
                            name = clean,
                            avatar = AvatarSpec(type = AvatarType.ALPHABET, colorHex = colorHex),
                        )
                        onUpdateMembers(members + added)
                        newName = ""
                    }
                },
            )
        }
        members.forEach { member ->
            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.medium,
                backgroundColor = colors.surfaceSubtle,
                contentPadding = PaddingValues(10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KlickTextField(
                            value = member.name,
                            onValueChange = { v ->
                                onUpdateMembers(members.map { if (it.id == member.id) it.copy(name = v) else it })
                            },
                            modifier = Modifier.weight(1f),
                        )
                        KlickIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.fd_delete),
                            onClick = { onUpdateMembers(members.filterNot { it.id == member.id }) },
                            enabled = members.size > 1,
                            size = 34.dp,
                            iconSize = 18.dp,
                        )
                    }
                    AvatarEditorRow(
                        label = stringResource(R.string.fd_avatar),
                        name = member.name,
                        spec = member.avatar,
                        bitmaps = bitmaps,
                        onChangeSpec = { spec ->
                            onUpdateMembers(members.map { if (it.id == member.id) it.copy(avatar = spec) else it })
                        },
                        onPickPhoto = { onRequestMemberPhoto(member.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun weChatKindLabel(kind: WeChatMessageKind): String = when (kind) {
    WeChatMessageKind.TEXT -> stringResource(R.string.fd_kind_text)
    WeChatMessageKind.PHOTO -> stringResource(R.string.fd_kind_photo)
    WeChatMessageKind.VOICE -> stringResource(R.string.fd_kind_voice)
    WeChatMessageKind.STICKER -> stringResource(R.string.fd_kind_sticker)
    WeChatMessageKind.TIME -> stringResource(R.string.fd_kind_time)
    WeChatMessageKind.NOTICE -> stringResource(R.string.fd_kind_notice)
}

@Composable
private fun weChatGroupKindLabel(kind: WeChatGroupMessageKind): String = when (kind) {
    WeChatGroupMessageKind.TEXT -> stringResource(R.string.fd_kind_text)
    WeChatGroupMessageKind.PHOTO -> stringResource(R.string.fd_kind_photo)
    WeChatGroupMessageKind.VIDEO -> stringResource(R.string.fd_kind_video)
    WeChatGroupMessageKind.VOICE -> stringResource(R.string.fd_kind_voice)
    WeChatGroupMessageKind.STICKER -> stringResource(R.string.fd_kind_sticker)
    WeChatGroupMessageKind.FILE -> stringResource(R.string.fd_kind_file)
    WeChatGroupMessageKind.LOCATION -> stringResource(R.string.fd_kind_location)
    WeChatGroupMessageKind.LINK -> stringResource(R.string.fd_kind_link)
    WeChatGroupMessageKind.HISTORY -> stringResource(R.string.fd_kind_record)
    WeChatGroupMessageKind.SYSTEM -> stringResource(R.string.fd_kind_system)
    WeChatGroupMessageKind.TIME -> stringResource(R.string.fd_kind_time)
}
