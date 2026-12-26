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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickDropdown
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
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageDeliveryStatus
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageEntry
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupEvent
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageService
import com.nanami.koishi.feature.tools.fake_detail.core.model.PollOptionItem
import com.nanami.koishi.feature.tools.fake_detail.core.model.TapbackItem
import com.nanami.koishi.feature.tools.fake_detail.core.storage.FakeDetailTimeUtils
import java.util.UUID
import kotlin.math.roundToInt

private val tapbackPresets = listOf(
    "heart" to "❤️",
    "thumbsup" to "👍",
    "thumbsdown" to "👎",
    "haha" to "😂",
    "exclaim" to "‼️",
    "question" to "❓",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IMessageChatMessagesEditor(
    payload: IMessageChatPayload,
    is24Hour: Boolean,
    editingMessageId: String?,
    pendingDraftMediaId: String?,
    onStartEdit: (String?) -> Unit,
    onClearPendingMedia: () -> Unit,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((IMessageChatPayload) -> IMessageChatPayload) -> Unit,
) {
    val editing = remember(payload.messages, editingMessageId) {
        payload.messages.firstOrNull { it.id == editingMessageId }
    }
    var isSent by remember { mutableStateOf(true) }
    var kind by remember { mutableStateOf(IMessageMessageKind.TEXT) }
    var service by remember { mutableStateOf(payload.defaultService) }
    var text by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("09:45") }
    var status by remember { mutableStateOf(IMessageDeliveryStatus.DELIVERED) }
    var reactionEmoji by remember { mutableStateOf("") }
    var imageId by remember { mutableStateOf<String?>(null) }
    var isVideo by remember { mutableStateOf(false) }
    var videoDuration by remember { mutableStateOf("0:15") }
    var musicTitle by remember { mutableStateOf("") }
    var musicArtist by remember { mutableStateOf("") }
    var audioDuration by remember { mutableStateOf("0:08") }
    var audioTranscript by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("Today 9:41 AM") }
    var replyToId by remember { mutableStateOf("") }

    LaunchedEffect(editing?.id, editing?.imageId) {
        if (editing != null) {
            isSent = editing.isSent
            kind = editing.kind
            service = editing.service
            text = editing.text
            timeText = editing.timeText
            status = editing.status
            reactionEmoji = editing.reactionEmoji
            imageId = editing.imageId
            isVideo = editing.isVideo
            videoDuration = editing.videoDuration
            musicTitle = editing.musicTitle
            musicArtist = editing.musicArtist
            audioDuration = editing.audioDuration
            audioTranscript = editing.audioTranscript
            dateText = editing.dateText
            replyToId = editing.replyToId
        }
    }
    LaunchedEffect(pendingDraftMediaId) {
        if (editing == null && pendingDraftMediaId != null) imageId = pendingDraftMediaId
    }

    val meLabel = stringResource(R.string.fd_sender_me)
    val peerLabel = payload.peerName.ifBlank { stringResource(R.string.fd_sender_peer) }
    val noneLabel = stringResource(R.string.fd_none)
    val replyOptions = remember(payload.messages, noneLabel) {
        listOf("" to noneLabel) + payload.messages
            .filter { it.kind != IMessageMessageKind.DATE && it.kind != IMessageMessageKind.NOTIFICATION }
            .map { it.id to (it.text.ifBlank { it.musicTitle.ifBlank { it.kind.name } }.take(24)) }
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
                    IMessageMessageKind.entries.forEach { item ->
                        KlickChip(label = imsgKindLabel(item), selected = kind == item, onClick = { kind = item })
                    }
                }
                val isCenter = kind == IMessageMessageKind.DATE || kind == IMessageMessageKind.NOTIFICATION
                if (!isCenter) {
                    KlickSegmentedControl(
                        options = listOf(true, false),
                        selectedOption = isSent,
                        onOptionSelected = { isSent = it },
                        optionLabel = { if (it) meLabel else peerLabel },
                    )
                    KlickSegmentedControl(
                        options = IMessageService.entries,
                        selectedOption = service,
                        onOptionSelected = { service = it },
                        optionLabel = { imsgServiceLabel(it) },
                    )
                }
                when (kind) {
                    IMessageMessageKind.TEXT -> {
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_message_text), singleLine = false, maxLines = 4)
                        val curReply = replyOptions.firstOrNull { it.first == replyToId } ?: replyOptions.first()
                        KlickDropdown(
                            options = replyOptions,
                            selectedOption = curReply,
                            onOptionSelected = { replyToId = it.first },
                            label = stringResource(R.string.fd_reply_to),
                            optionLabel = { it.second },
                        )
                    }
                    IMessageMessageKind.PHOTO -> {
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
                        EditorSwitchRow(label = stringResource(R.string.fd_is_video), checked = isVideo, onCheckedChange = { isVideo = it })
                        if (isVideo) {
                            KlickTextField(value = videoDuration, onValueChange = { videoDuration = it }, label = stringResource(R.string.fd_duration))
                        }
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_caption_optional))
                    }
                    IMessageMessageKind.MUSIC -> {
                        KlickTextField(value = musicTitle, onValueChange = { musicTitle = it }, label = stringResource(R.string.fd_song_title))
                        KlickTextField(value = musicArtist, onValueChange = { musicArtist = it }, label = stringResource(R.string.fd_artist_name))
                        KlickButton(
                            text = stringResource(R.string.fd_choose_cover),
                            onClick = { onRequestImagePick(ImagePickTarget.MessageMedia(editing?.id)) },
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.AddPhotoAlternate,
                        )
                    }
                    IMessageMessageKind.STICKER -> {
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
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_sticker_emoji), placeholder = "😎")
                    }
                    IMessageMessageKind.AUDIO -> {
                        KlickTextField(value = audioDuration, onValueChange = { audioDuration = it }, label = stringResource(R.string.fd_duration))
                        KlickTextField(value = audioTranscript, onValueChange = { audioTranscript = it }, label = stringResource(R.string.fd_audio_transcript), singleLine = false, maxLines = 3)
                    }
                    IMessageMessageKind.DATE -> {
                        KlickTextField(value = dateText, onValueChange = { dateText = it }, label = stringResource(R.string.fd_time_label), placeholder = "Today 9:41 AM")
                    }
                    IMessageMessageKind.NOTIFICATION -> {
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_message_text))
                    }
                }
                if (!isCenter) {
                    val deliveryLabels = mapOf(
                        IMessageDeliveryStatus.NONE to stringResource(R.string.fd_none),
                        IMessageDeliveryStatus.DELIVERED to stringResource(R.string.fd_delivery_delivered),
                        IMessageDeliveryStatus.READ to stringResource(R.string.fd_delivery_read),
                        IMessageDeliveryStatus.KEEP to stringResource(R.string.fd_delivery_keep),
                        IMessageDeliveryStatus.NOT_DELIVERED to stringResource(R.string.fd_delivery_not_delivered),
                        IMessageDeliveryStatus.SENT_AS_TEXT to stringResource(R.string.fd_delivery_sent_sms),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KlickTextField(value = timeText, onValueChange = { timeText = it }, label = stringResource(R.string.fd_time_label), modifier = Modifier.weight(0.8f))
                        if (isSent) {
                            KlickDropdown(
                                options = IMessageDeliveryStatus.entries,
                                selectedOption = status,
                                onOptionSelected = { status = it },
                                label = stringResource(R.string.fd_delivery_status),
                                optionLabel = { deliveryLabels[it] ?: it.name },
                                modifier = Modifier.weight(1.2f),
                            )
                        }
                    }
                    KlickText(text = stringResource(R.string.fd_tapback_label), style = KlickTextStyle.LabelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KlickChip(label = noneLabel, selected = reactionEmoji.isEmpty(), onClick = { reactionEmoji = "" })
                        tapbackPresets.forEach { (_, emoji) ->
                            KlickChip(label = emoji, selected = reactionEmoji == emoji, onClick = { reactionEmoji = emoji })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KlickButton(
                        text = if (editing != null) stringResource(R.string.fd_save_changes) else stringResource(R.string.fd_add),
                        leadingIcon = if (editing != null) Icons.Rounded.Check else Icons.Rounded.Add,
                        onClick = {
                            val nextTime = if (editing == null && payload.autoStepEnabled) {
                                val lastTime = payload.messages.lastOrNull { it.timeText.isNotBlank() }?.timeText ?: timeText
                                FakeDetailTimeUtils.stepClock(lastTime, payload.autoStepMinutes, is24Hour)
                            } else {
                                timeText.trim()
                            }
                            val msg = IMessageEntry(
                                id = editing?.id ?: "im_${UUID.randomUUID().toString().take(8)}",
                                isSent = isSent,
                                kind = kind,
                                service = service,
                                text = text.trim(),
                                timeText = nextTime,
                                status = if (isSent) status else IMessageDeliveryStatus.NONE,
                                reactionEmoji = reactionEmoji,
                                imageId = imageId,
                                isVideo = isVideo,
                                videoDuration = videoDuration.trim(),
                                musicTitle = musicTitle.trim(),
                                musicArtist = musicArtist.trim(),
                                audioDuration = audioDuration.trim(),
                                audioTranscript = audioTranscript.trim(),
                                dateText = dateText.trim(),
                                replyToId = replyToId,
                            )
                            onUpdatePayload { cur ->
                                if (editing != null) {
                                    cur.copy(messages = cur.messages.map { if (it.id == editing.id) msg else it })
                                } else {
                                    cur.copy(messages = cur.messages + msg)
                                }
                            }
                            timeText = nextTime
                            text = ""
                            imageId = null
                            replyToId = ""
                            reactionEmoji = ""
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
                val isCenter = msg.kind == IMessageMessageKind.DATE || msg.kind == IMessageMessageKind.NOTIFICATION
                val sender = if (isCenter) imsgKindLabel(msg.kind) else if (msg.isSent) meLabel else peerLabel
                val preview = when (msg.kind) {
                    IMessageMessageKind.DATE -> msg.dateText
                    IMessageMessageKind.MUSIC -> "${msg.musicTitle} · ${msg.musicArtist}"
                    IMessageMessageKind.AUDIO -> "${msg.audioDuration} ${msg.audioTranscript}"
                    else -> msg.text.ifBlank { imsgKindLabel(msg.kind) }
                }
                MessageSummaryRow(
                    senderLabel = sender,
                    bodyPreview = preview,
                    isSent = msg.isSent,
                    isCenterLabel = isCenter,
                    isEditing = msg.id == editingMessageId,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < payload.messages.lastIndex,
                    onMoveUp = { onUpdatePayload { it.copy(messages = it.messages.moveItem(idx, idx - 1)) } },
                    onMoveDown = { onUpdatePayload { it.copy(messages = it.messages.moveItem(idx, idx + 1)) } },
                    onDuplicate = {
                        val copy = msg.copy(id = "im_${UUID.randomUUID().toString().take(8)}")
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
fun IMessageChatProfileEditor(
    payload: IMessageChatPayload,
    bitmaps: Map<String, Bitmap>,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((IMessageChatPayload) -> IMessageChatPayload) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlickTextField(
                value = payload.peerName,
                onValueChange = { v -> onUpdatePayload { it.copy(peerName = v) } },
                label = stringResource(R.string.fd_contact_name),
                modifier = Modifier.weight(1.4f),
            )
            KlickTextField(
                value = payload.unreadCount.toString(),
                onValueChange = { raw -> raw.toIntOrNull()?.let { n -> onUpdatePayload { it.copy(unreadCount = n.coerceIn(0, 999)) } } },
                label = stringResource(R.string.fd_unread_count),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(0.6f),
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
        KlickSegmentedControl(
            options = IMessageService.entries,
            selectedOption = payload.defaultService,
            onOptionSelected = { svc -> onUpdatePayload { it.copy(defaultService = svc) } },
            optionLabel = { imsgServiceLabel(it) },
        )
        KlickButton(
            text = stringResource(R.string.fd_apply_service_all),
            variant = KlickButtonVariant.Surface,
            onClick = {
                onUpdatePayload { cur ->
                    cur.copy(messages = cur.messages.map { it.copy(service = cur.defaultService) })
                }
            },
        )
        EditorSwitchRow(label = stringResource(R.string.fd_encrypted_lock), checked = payload.encrypted, onCheckedChange = { v -> onUpdatePayload { it.copy(encrypted = v) } })
        EditorSwitchRow(label = stringResource(R.string.fd_hide_call_icon), checked = payload.hideCallIcon, onCheckedChange = { v -> onUpdatePayload { it.copy(hideCallIcon = v) } })
        EditorSwitchRow(label = stringResource(R.string.fd_hide_video_icon), checked = payload.hideVideoIcon, onCheckedChange = { v -> onUpdatePayload { it.copy(hideVideoIcon = v) } })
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
        IosBackgroundEditorSection(
            spec = payload.background,
            onChange = { bg -> onUpdatePayload { it.copy(background = bg) } },
            onPickPhoto = { onRequestImagePick(ImagePickTarget.Wallpaper) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IMessageGroupMessagesEditor(
    payload: IMessageGroupChatPayload,
    editingMessageId: String?,
    pendingDraftMediaId: String?,
    onStartEdit: (String?) -> Unit,
    onClearPendingMedia: () -> Unit,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((IMessageGroupChatPayload) -> IMessageGroupChatPayload) -> Unit,
) {
    val editing = remember(payload.messages, editingMessageId) {
        payload.messages.firstOrNull { it.id == editingMessageId }
    }
    var from by remember { mutableStateOf("me") }
    var kind by remember { mutableStateOf(IMessageGroupKind.TEXT) }
    var text by remember { mutableStateOf("") }
    var imageId by remember { mutableStateOf<String?>(null) }
    var duration by remember { mutableStateOf("0:07") }
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var placeSub by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var pollTitle by remember { mutableStateOf("") }
    var pollOptionsRaw by remember { mutableStateOf("") }
    var dayLabel by remember { mutableStateOf("Today") }
    var timeText by remember { mutableStateOf("09:41") }
    var eventType by remember { mutableStateOf(IMessageGroupEvent.NAMED) }
    var eventTarget by remember { mutableStateOf("") }
    var replyToId by remember { mutableStateOf("") }
    var selectedTapbacks by remember { mutableStateOf<Set<String>>(emptySet()) }
    var edited by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(editing?.id, editing?.imageId) {
        if (editing != null) {
            from = editing.from
            kind = editing.kind
            text = editing.text
            imageId = editing.imageId
            duration = editing.duration
            url = editing.url
            title = editing.title
            artist = editing.artist
            place = editing.place
            placeSub = editing.placeSub
            contactName = editing.contactName
            pollTitle = editing.pollTitle
            pollOptionsRaw = editing.pollOptions.joinToString("\n") { opt ->
                if (opt.voters.isEmpty()) opt.text else "${opt.text} | ${opt.voters.joinToString(", ")}"
            }
            dayLabel = editing.dayLabel
            timeText = editing.timeText
            eventType = editing.eventType
            eventTarget = editing.eventTarget
            replyToId = editing.replyToId
            selectedTapbacks = editing.tapbacks.map { it.key }.toSet()
            edited = editing.edited
            failed = editing.failed
        }
    }
    LaunchedEffect(pendingDraftMediaId) {
        if (editing == null && pendingDraftMediaId != null) imageId = pendingDraftMediaId
    }

    val meLabel = payload.selfName.ifBlank { stringResource(R.string.fd_sender_me) }
    val senderOptions = remember(payload.selfName, payload.members) {
        listOf("me" to meLabel) + payload.members.map { it.id to it.name }
    }
    val noneLabel = stringResource(R.string.fd_none)
    val replyOptions = remember(payload.messages, noneLabel) {
        listOf("" to noneLabel) + payload.messages
            .filter { it.kind != IMessageGroupKind.TIME && it.kind != IMessageGroupKind.EVENT }
            .map { it.id to (it.text.ifBlank { it.title.ifBlank { it.pollTitle.ifBlank { it.kind.name } } }.take(24)) }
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
                    IMessageGroupKind.entries.forEach { item ->
                        KlickChip(label = imsgGroupKindLabel(item), selected = kind == item, onClick = { kind = item })
                    }
                }
                if (kind != IMessageGroupKind.TIME) {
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
                    IMessageGroupKind.TEXT -> {
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_message_text), singleLine = false, maxLines = 4)
                        val curReply = replyOptions.firstOrNull { it.first == replyToId } ?: replyOptions.first()
                        KlickDropdown(options = replyOptions, selectedOption = curReply, onOptionSelected = { replyToId = it.first }, label = stringResource(R.string.fd_reply_to), optionLabel = { it.second })
                    }
                    IMessageGroupKind.PHOTO, IMessageGroupKind.STICKER, IMessageGroupKind.VIDEO -> {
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
                        if (kind == IMessageGroupKind.VIDEO) {
                            KlickTextField(value = duration, onValueChange = { duration = it }, label = stringResource(R.string.fd_duration))
                        } else if (kind == IMessageGroupKind.STICKER) {
                            KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_sticker_emoji))
                        }
                    }
                    IMessageGroupKind.MUSIC -> {
                        KlickTextField(value = title, onValueChange = { title = it }, label = stringResource(R.string.fd_song_title))
                        KlickTextField(value = artist, onValueChange = { artist = it }, label = stringResource(R.string.fd_artist_name))
                        KlickButton(
                            text = stringResource(R.string.fd_choose_cover),
                            onClick = { onRequestImagePick(ImagePickTarget.MessageMedia(editing?.id)) },
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.AddPhotoAlternate,
                        )
                    }
                    IMessageGroupKind.AUDIO -> {
                        KlickTextField(value = duration, onValueChange = { duration = it }, label = stringResource(R.string.fd_duration))
                        KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_audio_transcript), singleLine = false, maxLines = 3)
                    }
                    IMessageGroupKind.LINK -> {
                        KlickTextField(value = title, onValueChange = { title = it }, label = stringResource(R.string.fd_card_title))
                        KlickTextField(value = url, onValueChange = { url = it }, label = "URL")
                    }
                    IMessageGroupKind.LOCATION -> {
                        KlickTextField(value = place, onValueChange = { place = it }, label = stringResource(R.string.fd_place_name))
                        KlickTextField(value = placeSub, onValueChange = { placeSub = it }, label = stringResource(R.string.fd_address))
                    }
                    IMessageGroupKind.CONTACT -> {
                        KlickTextField(value = contactName, onValueChange = { contactName = it }, label = stringResource(R.string.fd_contact_name))
                    }
                    IMessageGroupKind.POLL -> {
                        KlickTextField(value = pollTitle, onValueChange = { pollTitle = it }, label = stringResource(R.string.fd_vote_title))
                        KlickTextField(
                            value = pollOptionsRaw,
                            onValueChange = { pollOptionsRaw = it },
                            label = stringResource(R.string.fd_poll_options_hint),
                            singleLine = false,
                            maxLines = 5,
                        )
                    }
                    IMessageGroupKind.TIME -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KlickTextField(value = dayLabel, onValueChange = { dayLabel = it }, label = stringResource(R.string.fd_day_label), modifier = Modifier.weight(1f))
                            KlickTextField(value = timeText, onValueChange = { timeText = it }, label = stringResource(R.string.fd_time_label), modifier = Modifier.weight(1f))
                        }
                    }
                    IMessageGroupKind.EVENT -> {
                        KlickDropdown(
                            options = IMessageGroupEvent.entries,
                            selectedOption = eventType,
                            onOptionSelected = { eventType = it },
                            label = stringResource(R.string.fd_system_action),
                            optionLabel = { it.name },
                        )
                        if (eventType == IMessageGroupEvent.CUSTOM) {
                            KlickTextField(value = text, onValueChange = { text = it }, label = stringResource(R.string.fd_message_text))
                        } else {
                            KlickTextField(value = eventTarget, onValueChange = { eventTarget = it }, label = stringResource(R.string.fd_target_or_value))
                        }
                    }
                    IMessageGroupKind.UNSENT -> Unit
                }
                if (kind !in setOf(IMessageGroupKind.TIME, IMessageGroupKind.EVENT, IMessageGroupKind.UNSENT)) {
                    KlickText(text = stringResource(R.string.fd_tapback_label), style = KlickTextStyle.LabelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tapbackPresets.forEach { (key, emoji) ->
                            val selected = key in selectedTapbacks
                            KlickChip(
                                label = emoji,
                                selected = selected,
                                onClick = {
                                    selectedTapbacks = if (selected) selectedTapbacks - key else selectedTapbacks + key
                                },
                            )
                        }
                    }
                    EditorSwitchRow(label = stringResource(R.string.fd_edited_flag), checked = edited, onCheckedChange = { edited = it })
                    EditorSwitchRow(label = stringResource(R.string.fd_failed_flag), checked = failed, onCheckedChange = { failed = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KlickButton(
                        text = if (editing != null) stringResource(R.string.fd_save_changes) else stringResource(R.string.fd_add),
                        leadingIcon = if (editing != null) Icons.Rounded.Check else Icons.Rounded.Add,
                        onClick = {
                            val parsedPoll = pollOptionsRaw.lineSequence()
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .map { line ->
                                    val idx = line.indexOf('|')
                                    if (idx >= 0) {
                                        val optLabel = line.substring(0, idx).trim()
                                        val voters = line.substring(idx + 1).split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }
                                        PollOptionItem(optLabel, voters)
                                    } else {
                                        PollOptionItem(line)
                                    }
                                }.toList()
                            val msg = IMessageGroupMessage(
                                id = editing?.id ?: "img_${UUID.randomUUID().toString().take(8)}",
                                from = from,
                                kind = kind,
                                text = text.trim(),
                                imageId = imageId,
                                duration = duration.trim(),
                                url = url.trim(),
                                title = title.trim(),
                                artist = artist.trim(),
                                place = place.trim(),
                                placeSub = placeSub.trim(),
                                contactName = contactName.trim(),
                                pollTitle = pollTitle.trim(),
                                pollOptions = parsedPoll,
                                dayLabel = dayLabel.trim(),
                                timeText = timeText.trim(),
                                eventType = eventType,
                                eventTarget = eventTarget.trim(),
                                replyToId = replyToId,
                                tapbacks = selectedTapbacks.map { TapbackItem(key = it, mine = from == "me") },
                                edited = edited,
                                failed = failed,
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
                            selectedTapbacks = emptySet()
                            edited = false
                            failed = false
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
                val isCenter = msg.kind == IMessageGroupKind.TIME || msg.kind == IMessageGroupKind.EVENT
                val sender = when {
                    isCenter -> imsgGroupKindLabel(msg.kind)
                    msg.from == "me" -> meLabel
                    else -> payload.members.firstOrNull { it.id == msg.from }?.name ?: msg.from
                }
                val preview = msg.text.ifBlank {
                    msg.title.ifBlank { msg.pollTitle.ifBlank { msg.place.ifBlank { msg.contactName.ifBlank { imsgGroupKindLabel(msg.kind) } } } }
                }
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
                        val copy = msg.copy(id = "img_${UUID.randomUUID().toString().take(8)}")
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
fun IMessageGroupProfileEditor(
    payload: IMessageGroupChatPayload,
    bitmaps: Map<String, Bitmap>,
    onRequestImagePick: (ImagePickTarget) -> Unit,
    onUpdatePayload: ((IMessageGroupChatPayload) -> IMessageGroupChatPayload) -> Unit,
) {
    var membersExpanded by remember { mutableStateOf(true) }
    val noneLabel = stringResource(R.string.fd_none)
    val typingOptions = remember(payload.members, noneLabel) {
        listOf("" to noneLabel) + payload.members.map { it.id to it.name }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KlickTextField(
            value = payload.groupName,
            onValueChange = { v -> onUpdatePayload { it.copy(groupName = v) } },
            label = stringResource(R.string.fd_group_name),
        )
        AvatarEditorRow(
            label = stringResource(R.string.fd_group_avatar),
            name = payload.groupName,
            spec = payload.groupAvatar,
            bitmaps = bitmaps,
            onChangeSpec = { spec -> onUpdatePayload { it.copy(groupAvatar = spec) } },
            onPickPhoto = { onRequestImagePick(ImagePickTarget.GroupAvatar) },
        )
        KlickSegmentedControl(
            options = IMessageService.entries,
            selectedOption = payload.service,
            onOptionSelected = { svc -> onUpdatePayload { it.copy(service = svc) } },
            optionLabel = { imsgServiceLabel(it) },
        )
        EditorSwitchRow(label = stringResource(R.string.fd_show_delivered), checked = payload.showDelivered, onCheckedChange = { v -> onUpdatePayload { it.copy(showDelivered = v) } })
        val curTyping = typingOptions.firstOrNull { it.first == payload.typingMemberId } ?: typingOptions.first()
        KlickDropdown(
            options = typingOptions,
            selectedOption = curTyping,
            onOptionSelected = { opt -> onUpdatePayload { it.copy(typingMemberId = opt.first) } },
            label = stringResource(R.string.fd_typing_member),
            optionLabel = { it.second },
        )
        KlickTextField(
            value = payload.selfName,
            onValueChange = { v -> onUpdatePayload { it.copy(selfName = v) } },
            label = stringResource(R.string.fd_my_name),
        )
        AvatarEditorRow(
            label = stringResource(R.string.fd_self_avatar),
            name = payload.selfName,
            spec = payload.selfAvatar,
            bitmaps = bitmaps,
            onChangeSpec = { spec -> onUpdatePayload { it.copy(selfAvatar = spec) } },
            onPickPhoto = { onRequestImagePick(ImagePickTarget.SelfAvatar) },
        )
        IosBackgroundEditorSection(
            spec = payload.background,
            onChange = { bg -> onUpdatePayload { it.copy(background = bg) } },
            onPickPhoto = { onRequestImagePick(ImagePickTarget.Wallpaper) },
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

private fun imsgServiceLabel(service: IMessageService): String = when (service) {
    IMessageService.IMESSAGE -> "iMessage"
    IMessageService.RCS -> "RCS"
    IMessageService.SMS -> "SMS"
}

@Composable
private fun imsgKindLabel(kind: IMessageMessageKind): String = when (kind) {
    IMessageMessageKind.TEXT -> stringResource(R.string.fd_kind_text)
    IMessageMessageKind.PHOTO -> stringResource(R.string.fd_kind_photo)
    IMessageMessageKind.MUSIC -> stringResource(R.string.fd_kind_music)
    IMessageMessageKind.STICKER -> stringResource(R.string.fd_kind_sticker)
    IMessageMessageKind.AUDIO -> stringResource(R.string.fd_kind_voice)
    IMessageMessageKind.DATE -> stringResource(R.string.fd_kind_time)
    IMessageMessageKind.NOTIFICATION -> stringResource(R.string.fd_kind_notice)
}

@Composable
private fun imsgGroupKindLabel(kind: IMessageGroupKind): String = when (kind) {
    IMessageGroupKind.TEXT -> stringResource(R.string.fd_kind_text)
    IMessageGroupKind.PHOTO -> stringResource(R.string.fd_kind_photo)
    IMessageGroupKind.MUSIC -> stringResource(R.string.fd_kind_music)
    IMessageGroupKind.VIDEO -> stringResource(R.string.fd_kind_video)
    IMessageGroupKind.AUDIO -> stringResource(R.string.fd_kind_voice)
    IMessageGroupKind.STICKER -> stringResource(R.string.fd_kind_sticker)
    IMessageGroupKind.LINK -> stringResource(R.string.fd_kind_link)
    IMessageGroupKind.LOCATION -> stringResource(R.string.fd_kind_location)
    IMessageGroupKind.CONTACT -> stringResource(R.string.fd_kind_contact)
    IMessageGroupKind.POLL -> stringResource(R.string.fd_kind_vote)
    IMessageGroupKind.TIME -> stringResource(R.string.fd_kind_time)
    IMessageGroupKind.EVENT -> stringResource(R.string.fd_kind_system)
    IMessageGroupKind.UNSENT -> stringResource(R.string.fd_kind_unsent)
}
