package com.nanami.koishi.feature.tools.fake_detail.generators.im

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailIcon
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailUiIcon
import com.nanami.koishi.feature.tools.fake_detail.canvas.UniversalStatusBar
import com.nanami.koishi.feature.tools.fake_detail.canvas.resolveCanvasFontFamily
import com.nanami.koishi.feature.tools.fake_detail.core.model.DisplaySettings
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqCallState
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqComposerSlot
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupMember
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupRole
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqOnlineStatus
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqTagColor
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode
import com.nanami.koishi.feature.tools.fake_detail.core.storage.FakeDetailTimeUtils

private data class QqColors(
    val bg: Color,
    val headerBg: Color,
    val cardBg: Color,
    val sentBubble: Color,
    val sentText: Color,
    val recvBubble: Color,
    val text: Color,
    val grey: Color,
    val line: Color,
    val link: Color,
    val green: Color,
    val red: Color,
    val unreadBg: Color,
    val quoteBg: Color,
    val sentQuoteBg: Color,
)

private fun qqColors(isDark: Boolean): QqColors = if (isDark) {
    QqColors(
        bg = Color(0xFF0E0F12),
        headerBg = Color(0xFF1A1B1F),
        cardBg = Color(0xFF26282C),
        sentBubble = Color(0xFF26282C),
        sentText = Color(0xFFEAECEF),
        recvBubble = Color(0xFF26282C),
        text = Color(0xFFEAECEF),
        grey = Color(0xFF8E929B),
        line = Color(0x1AFFFFFF),
        link = Color(0xFF53A8FF),
        green = Color(0xFF2ED573),
        red = Color(0xFFFF5252),
        unreadBg = Color(0x1AFFFFFF),
        quoteBg = Color(0x12FFFFFF),
        sentQuoteBg = Color(0x14FFFFFF),
    )
} else {
    QqColors(
        bg = Color(0xFFF0F0F2),
        headerBg = Color(0xFFF0F0F2),
        cardBg = Color.White,
        sentBubble = Color(0xFF0099FF),
        sentText = Color.White,
        recvBubble = Color.White,
        text = Color(0xFF111111),
        grey = Color(0xFF7D8087),
        line = Color(0x14000000),
        link = Color(0xFF0077E6),
        green = Color(0xFF2ECC71),
        red = Color(0xFFE53935),
        unreadBg = Color(0x0F000000),
        quoteBg = Color(0x0F000000),
        sentQuoteBg = Color(0x33FFFFFF),
    )
}

@Composable
fun QqChatCanvas(
    payload: QqChatPayload,
    display: DisplaySettings,
    bitmaps: Map<String, Bitmap>,
    isExportFullLength: Boolean,
    isChinese: Boolean,
    onTargetClick: ((CanvasClickTarget) -> Unit)? = null,
) {
    val palette = qqColors(display.isDark)
    val fontFamily = resolveCanvasFontFamily(display.fontFamily)
    val isIos = display.viewport == ViewportMode.IOS
    val bgBitmap = payload.backgroundImageId?.let { bitmaps[it] }
    val hasWallpaper = bgBitmap != null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize())
            .background(palette.bg),
    ) {
        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize()),
        ) {
            UniversalStatusBar(
                display = display,
                backgroundColor = palette.headerBg,
                contentColor = palette.text,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.StatusBar) } },
            )
            QqChatHeader(
                title = payload.peerName.ifBlank { "QQ" },
                subtitle = qqOnlineStatusText(payload.onlineStatus, payload.customStatusText, isChinese),
                showGreenDot = payload.onlineStatus != QqOnlineStatus.TYPING && payload.onlineStatus != QqOnlineStatus.NONE,
                unreadCount = payload.unreadCount,
                earMode = payload.earMode,
                palette = palette,
                fontFamily = fontFamily,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
            )

            val bodyMod = if (isExportFullLength) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            }

            Column(
                modifier = bodyMod.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                payload.messages.forEach { msg ->
                    QqSingleMessageRow(
                        msg = msg,
                        payload = payload,
                        palette = palette,
                        fontFamily = fontFamily,
                        bitmaps = bitmaps,
                        isDark = display.isDark,
                        is24Hour = display.statusBar.is24Hour,
                        hasWallpaper = hasWallpaper,
                        isChinese = isChinese,
                        onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Message(msg.id)) } },
                    )
                }
            }

            if (!display.hideFooter) {
                QqBottomComposer(
                    draft = payload.draftText,
                    slot = payload.composerSlot,
                    palette = palette,
                    fontFamily = fontFamily,
                    onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Composer) } },
                )
            }
            HomeIndicatorBar(isIos = isIos, isDark = display.isDark, backgroundColor = palette.headerBg)
        }
    }
}

@Composable
private fun QqSingleMessageRow(
    msg: QqMessage,
    payload: QqChatPayload,
    palette: QqColors,
    fontFamily: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isDark: Boolean,
    is24Hour: Boolean,
    hasWallpaper: Boolean,
    isChinese: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier

    if (msg.kind == QqMessageKind.TIME || msg.kind == QqMessageKind.NOTE || msg.kind == QqMessageKind.RECALL) {
        val isMe = msg.from == "me"
        val mainText = when (msg.kind) {
            QqMessageKind.TIME -> FakeDetailTimeUtils.formatQqDayHeader(msg.dayKind, msg.customDate, msg.timeText, is24Hour, isChinese)
            QqMessageKind.NOTE -> msg.text
            QqMessageKind.RECALL -> if (isChinese) {
                if (isMe) "你撤回了一条消息" else "对方撤回了一条消息"
            } else {
                if (isMe) "You recalled a message" else "The other person recalled a message"
            }
        }
        val linkSuffix = when (msg.kind) {
            QqMessageKind.NOTE -> msg.noteLinkText
            QqMessageKind.RECALL -> if (isMe && msg.recallCanEdit) (if (isChinese) "重新编辑" else "Edit again") else ""
            else -> ""
        }
        QqCenterNoticeLine(mainText, linkSuffix, hasWallpaper, palette, fontFamily, clickMod)
        return
    }

    val isMe = msg.from == "me"
    val avatar = if (isMe) payload.selfAvatar else payload.peerAvatar
    val name = if (isMe) payload.selfName else payload.peerName
    val bubbleBg = if (isMe) palette.sentBubble else palette.recvBubble
    val bubbleInk = if (isMe) palette.sentText else palette.text

    Row(
        modifier = Modifier.fillMaxWidth().then(clickMod),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isMe) {
            CanvasAvatar(avatar, name, bitmaps, 38.dp, CircleShape, isDark)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 250.dp),
            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
        ) {
            when (msg.kind) {
                QqMessageKind.PHOTO -> QqImageBubble(msg.imageId, bitmaps, msg.imageAspectRatio, 180.dp, 10.dp)
                QqMessageKind.STICKER -> QqImageBubble(msg.imageId, bitmaps, 1f, 112.dp, 0.dp, isSticker = true)
                QqMessageKind.VOICE -> QqVoiceBubble(msg.voiceDuration, msg.voicePlaying, bubbleBg, bubbleInk, fontFamily)
                QqMessageKind.CALL -> {
                    val missed = msg.callState == QqCallState.UNANSWERED && !isMe
                    val callText = when (msg.callState) {
                        QqCallState.ENDED -> if (isChinese) "通话时长 ${msg.callDuration}" else "Call length ${msg.callDuration}"
                        QqCallState.UNANSWERED -> if (isMe) {
                            if (isChinese) "已取消，点击重拨" else "Canceled. Tap to call again"
                        } else {
                            if (isChinese) "未接听，点击回拨" else "Missed. Tap to call back"
                        }
                        QqCallState.DECLINED -> if (isMe) {
                            if (isChinese) "对方已拒绝" else "Call declined"
                        } else {
                            if (isChinese) "已拒绝" else "Declined"
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(bubbleBg)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FakeDetailIcon(FakeDetailUiIcon.PHONE, if (missed) palette.red else bubbleInk, 15.dp)
                        BasicText(
                            text = callText,
                            style = TextStyle(color = if (missed) palette.red else bubbleInk, fontSize = 15.sp, fontFamily = fontFamily),
                        )
                    }
                }
                QqMessageKind.RECORD -> QqRecordCard(msg.title, msg.lines, palette, fontFamily, isChinese)
                QqMessageKind.LINK -> QqLinkCard(msg.title, msg.subtitle, msg.imageId, msg.buttonText, msg.source, bitmaps, palette, fontFamily)
                else -> {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(bubbleBg)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (msg.quoteText.isNotBlank()) {
                            val qAuthor = if (msg.quoteFrom == "me") payload.selfName else payload.peerName
                            QqQuoteBox(qAuthor, msg.quoteTime, msg.quoteText, isMe, palette, fontFamily)
                        }
                        BasicText(
                            text = msg.text,
                            style = TextStyle(color = bubbleInk, fontSize = 15.5.sp, lineHeight = 22.sp, fontFamily = fontFamily),
                        )
                    }
                }
            }
        }

        if (isMe) {
            Spacer(modifier = Modifier.width(8.dp))
            CanvasAvatar(avatar, name, bitmaps, 38.dp, CircleShape, isDark)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QqGroupChatCanvas(
    payload: QqGroupChatPayload,
    display: DisplaySettings,
    bitmaps: Map<String, Bitmap>,
    isExportFullLength: Boolean,
    isChinese: Boolean,
    onTargetClick: ((CanvasClickTarget) -> Unit)? = null,
) {
    val palette = qqColors(display.isDark)
    val fontFamily = resolveCanvasFontFamily(display.fontFamily)
    val isIos = display.viewport == ViewportMode.IOS
    val bgBitmap = payload.backgroundImageId?.let { bitmaps[it] }
    val hasWallpaper = bgBitmap != null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize())
            .background(palette.bg),
    ) {
        if (bgBitmap != null) {
            Image(bgBitmap.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize()),
        ) {
            UniversalStatusBar(
                display = display,
                backgroundColor = palette.headerBg,
                contentColor = palette.text,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.StatusBar) } },
            )
            val title = payload.groupName + if (payload.memberCount.isNotBlank()) " (${payload.memberCount})" else ""
            QqChatHeader(
                title = title,
                subtitle = "",
                showGreenDot = false,
                unreadCount = payload.unreadCount,
                earMode = false,
                palette = palette,
                fontFamily = fontFamily,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
            )

            Box(modifier = if (isExportFullLength) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth()) {
                val scrollMod = if (isExportFullLength) Modifier.fillMaxWidth() else Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                Column(
                    modifier = scrollMod.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    payload.messages.forEach { msg ->
                        QqGroupMessageRow(
                            msg = msg,
                            payload = payload,
                            palette = palette,
                            fontFamily = fontFamily,
                            bitmaps = bitmaps,
                            isDark = display.isDark,
                            is24Hour = display.statusBar.is24Hour,
                            hasWallpaper = hasWallpaper,
                            isChinese = isChinese,
                            onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Message(msg.id)) } },
                        )
                    }
                }
                if (payload.showScrollDown) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.cardBg)
                            .border(0.5.dp, palette.line, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        FakeDetailIcon(FakeDetailUiIcon.CHEVRON_DOWN, palette.text, 18.dp)
                    }
                }
            }

            if (!display.hideFooter) {
                QqBottomComposer(
                    draft = payload.draftText,
                    slot = payload.composerSlot,
                    palette = palette,
                    fontFamily = fontFamily,
                    onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Composer) } },
                )
            }
            HomeIndicatorBar(isIos = isIos, isDark = display.isDark, backgroundColor = palette.headerBg)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QqGroupMessageRow(
    msg: QqGroupMessage,
    payload: QqGroupChatPayload,
    palette: QqColors,
    fontFamily: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isDark: Boolean,
    is24Hour: Boolean,
    hasWallpaper: Boolean,
    isChinese: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    val isMe = msg.from == "me"
    val member = if (isMe) payload.selfMember else (payload.members.find { it.id == msg.from } ?: payload.selfMember)

    if (msg.kind in setOf(QqGroupMessageKind.TIME, QqGroupMessageKind.NOTE, QqGroupMessageKind.JOINED, QqGroupMessageKind.RECALL)) {
        val text = when (msg.kind) {
            QqGroupMessageKind.TIME -> FakeDetailTimeUtils.formatQqDayHeader(msg.dayKind, msg.customDate, msg.timeText, is24Hour, isChinese)
            QqGroupMessageKind.NOTE -> msg.text
            QqGroupMessageKind.JOINED -> if (isChinese) {
                if (isMe) "你加入了群聊" else "${member.name}加入了群聊"
            } else {
                if (isMe) "You joined the group" else "${member.name} joined the group"
            }
            QqGroupMessageKind.RECALL -> if (isChinese) {
                if (isMe) "你撤回了一条消息" else "${member.name}撤回了一条消息"
            } else {
                if (isMe) "You recalled a message" else "${member.name} recalled a message"
            }
            else -> ""
        }
        val suffix = when (msg.kind) {
            QqGroupMessageKind.NOTE -> msg.noteLinkText
            QqGroupMessageKind.RECALL -> if (isMe && msg.recallCanEdit) (if (isChinese) "重新编辑" else "Edit again") else ""
            else -> ""
        }
        QqCenterNoticeLine(text, suffix, hasWallpaper, palette, fontFamily, clickMod)
        return
    }

    val bubbleBg = if (isMe) palette.sentBubble else palette.recvBubble
    val bubbleInk = if (isMe) palette.sentText else palette.text
    val reactions = FakeDetailTimeUtils.parseCountedReactions(msg.reactions)

    Row(
        modifier = Modifier.fillMaxWidth().then(clickMod),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isMe) {
            CanvasAvatar(member.avatar, member.name, bitmaps, 36.dp, CircleShape, isDark)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 250.dp),
            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (payload.showTags) {
                    QqMemberTagBadge(member, isChinese)
                }
                BasicText(
                    text = member.name,
                    style = TextStyle(color = palette.grey, fontSize = 11.5.sp, fontFamily = fontFamily),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (member.isBot) {
                    FakeDetailIcon(FakeDetailUiIcon.BOT, palette.grey, 13.dp)
                }
            }

            when (msg.kind) {
                QqGroupMessageKind.PHOTO -> QqImageBubble(msg.imageId, bitmaps, msg.imageAspectRatio, 180.dp, 10.dp)
                QqGroupMessageKind.STICKER -> QqImageBubble(msg.imageId, bitmaps, 1f, 112.dp, 0.dp, isSticker = true)
                QqGroupMessageKind.VOICE -> QqVoiceBubble(msg.voiceDuration, msg.voicePlaying, bubbleBg, bubbleInk, fontFamily)
                QqGroupMessageKind.CALL -> Row(
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(bubbleBg).padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FakeDetailIcon(FakeDetailUiIcon.PHONE, bubbleInk, 15.dp)
                    BasicText(
                        text = if (isChinese) "发起了语音通话" else "Started a voice call",
                        style = TextStyle(color = bubbleInk, fontSize = 14.5.sp, fontFamily = fontFamily),
                    )
                }
                QqGroupMessageKind.VOTE -> QqVoteCard(msg, member.name, palette, fontFamily, isChinese)
                QqGroupMessageKind.PK -> QqPkCard(msg, member.name, palette, fontFamily, isChinese)
                QqGroupMessageKind.RECORD -> QqRecordCard(msg.title, msg.lines, palette, fontFamily, isChinese)
                QqGroupMessageKind.LINK -> QqLinkCard(msg.title, msg.subtitle, msg.imageId, msg.buttonText, msg.source, bitmaps, palette, fontFamily)
                else -> {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(bubbleBg)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (msg.quoteText.isNotBlank()) {
                            val qAuthor = if (msg.quoteFrom == "me") payload.selfMember.name else (payload.members.find { it.id == msg.quoteFrom }?.name ?: "")
                            QqQuoteBox(qAuthor, msg.quoteTime, msg.quoteText, isMe, palette, fontFamily)
                        }
                        BasicText(
                            text = highlightMentions(msg.text, if (isMe && !isDark) Color(0xFFD6EEFF) else palette.link),
                            style = TextStyle(color = bubbleInk, fontSize = 15.5.sp, lineHeight = 22.sp, fontFamily = fontFamily),
                        )
                    }
                }
            }

            if (reactions.isNotEmpty() && msg.kind != QqGroupMessageKind.CALL) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    reactions.forEach { reaction ->
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.cardBg)
                                .border(0.5.dp, palette.line, CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            BasicText(reaction.emoji, style = TextStyle(fontSize = 11.sp))
                            BasicText("${reaction.count}", style = TextStyle(color = palette.grey, fontSize = 11.sp, fontFamily = fontFamily))
                        }
                    }
                }
            }
        }

        if (isMe) {
            Spacer(modifier = Modifier.width(8.dp))
            CanvasAvatar(member.avatar, member.name, bitmaps, 36.dp, CircleShape, isDark)
        }
    }
}

@Composable
private fun QqMemberTagBadge(member: QqGroupMember, isChinese: Boolean) {
    val label = member.title.trim().ifEmpty {
        when (member.role) {
            QqGroupRole.OWNER -> if (isChinese) "群主" else "Owner"
            QqGroupRole.ADMIN -> if (isChinese) "管理员" else "Admin"
            QqGroupRole.MEMBER -> ""
        }
    }
    if (member.level.isBlank() && label.isBlank()) return
    val tagColor = when (member.tagColor) {
        QqTagColor.YELLOW -> Color(0xFFFFB300)
        QqTagColor.TEAL -> Color(0xFF00B8A9)
        QqTagColor.PURPLE -> Color(0xFF9C6ADE)
        QqTagColor.GREY -> Color(0xFF9AA0A6)
        QqTagColor.AUTO -> when (member.role) {
            QqGroupRole.OWNER -> Color(0xFFFFB300)
            QqGroupRole.ADMIN -> Color(0xFF00B8A9)
            QqGroupRole.MEMBER -> Color(0xFF9AA0A6)
        }
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(tagColor)
            .padding(horizontal = 4.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (member.level.isNotBlank()) {
            BasicText("LV${member.level}", style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold))
        }
        if (label.isNotBlank()) {
            BasicText(label, style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Medium))
        }
    }
}

@Composable
private fun QqVoteCard(
    msg: QqGroupMessage,
    starter: String,
    palette: QqColors,
    fontFamily: FontFamily,
    isChinese: Boolean,
) {
    val options = FakeDetailTimeUtils.parseVoteOptions(msg.lines)
    val total = options.sumOf { it.votes }.coerceAtLeast(1)
    val myChoice = msg.myVoteIndex.toIntOrNull() ?: 0
    val days = msg.voteDaysLeft.toIntOrNull()

    Column(
        modifier = Modifier
            .width(240.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.cardBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val header = buildString {
            append(if (isChinese) "$starter 发起了投票" else "$starter started a vote")
            if (days != null && days > 0) {
                append(if (isChinese) " · ${days}天后截止" else " · ends in ${days}d")
            }
        }
        BasicText(header, style = TextStyle(color = palette.grey, fontSize = 11.sp, fontFamily = fontFamily))
        BasicText(msg.title, style = TextStyle(color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily))
        options.forEachIndexed { idx, opt ->
            val pct = (opt.votes * 100f / total).toInt()
            val selected = myChoice == idx + 1
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.unreadBg),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((opt.votes.toFloat() / total).coerceIn(0.04f, 1f))
                        .fillMaxHeight()
                        .background(if (selected) Color(0x330099FF) else Color(0x18000000)),
                )
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (selected) {
                            FakeDetailIcon(FakeDetailUiIcon.CHECK, palette.link, 12.dp)
                        }
                        BasicText(
                            text = opt.label,
                            style = TextStyle(color = if (selected) palette.link else palette.text, fontSize = 12.5.sp, fontFamily = fontFamily),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicText(
                        text = if (isChinese) "${opt.votes}票 $pct%" else "${opt.votes} · $pct%",
                        style = TextStyle(color = palette.grey, fontSize = 11.sp, fontFamily = fontFamily),
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(palette.line))
        BasicText(if (isChinese) "投票PK" else "Group vote", style = TextStyle(color = palette.grey, fontSize = 11.sp, fontFamily = fontFamily))
    }
}

@Composable
private fun QqPkCard(
    msg: QqGroupMessage,
    starter: String,
    palette: QqColors,
    fontFamily: FontFamily,
    isChinese: Boolean,
) {
    val v1 = msg.pkVotes1.toIntOrNull() ?: 0
    val v2 = msg.pkVotes2.toIntOrNull() ?: 0
    val sum = (v1 + v2).coerceAtLeast(1)
    val ratio = (v1.toFloat() / sum).coerceIn(0.15f, 0.85f)
    val myVote = msg.myVoteIndex.toIntOrNull() ?: 0

    Column(
        modifier = Modifier
            .width(240.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.cardBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BasicText(
            text = if (isChinese) "$starter 发起了PK" else "$starter started a PK",
            style = TextStyle(color = palette.grey, fontSize = 11.sp, fontFamily = fontFamily),
        )
        BasicText(msg.title, style = TextStyle(color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText("${(v1 * 100 / sum)}%", style = TextStyle(color = Color(0xFFFF4D6A), fontSize = 11.5.sp, fontWeight = FontWeight.Bold))
            BasicText("${(v2 * 100 / sum)}%", style = TextStyle(color = Color(0xFF0099FF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold))
        }
        Row(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape)) {
            Box(modifier = Modifier.weight(ratio).fillMaxHeight().background(Color(0xFFFF4D6A)))
            Box(modifier = Modifier.weight(1f - ratio).fillMaxHeight().background(Color(0xFF0099FF)))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x1FFF4D6A))
                    .padding(vertical = 6.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (myVote == 1) {
                        FakeDetailIcon(FakeDetailUiIcon.CHECK, Color(0xFFFF4D6A), 12.dp)
                    }
                    BasicText(
                        text = msg.pkSide1.ifBlank { "A" },
                        style = TextStyle(color = Color(0xFFFF4D6A), fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x1F0099FF))
                    .padding(vertical = 6.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (myVote == 2) {
                        FakeDetailIcon(FakeDetailUiIcon.CHECK, Color(0xFF0099FF), 12.dp)
                    }
                    BasicText(
                        text = msg.pkSide2.ifBlank { "B" },
                        style = TextStyle(color = Color(0xFF0099FF), fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun QqQuoteBox(
    author: String,
    time: String,
    quote: String,
    isMe: Boolean,
    palette: QqColors,
    fontFamily: FontFamily,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (isMe) palette.sentQuoteBg else palette.quoteBg)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicText(
                text = author,
                style = TextStyle(color = if (isMe) Color.White.copy(alpha = 0.85f) else palette.grey, fontSize = 11.5.sp, fontFamily = fontFamily),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (time.isNotBlank()) {
                BasicText(
                    text = time,
                    style = TextStyle(color = if (isMe) Color.White.copy(alpha = 0.7f) else palette.grey, fontSize = 11.sp, fontFamily = fontFamily),
                )
            }
        }
        BasicText(
            text = quote,
            style = TextStyle(color = if (isMe) Color.White.copy(alpha = 0.9f) else palette.grey, fontSize = 12.5.sp, lineHeight = 17.sp, fontFamily = fontFamily),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QqVoiceBubble(
    duration: String,
    playing: Boolean,
    bg: Color,
    ink: Color,
    fontFamily: FontFamily,
) {
    val secs = FakeDetailTimeUtils.voiceDurationToSeconds(duration)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.size(22.dp).clip(CircleShape).background(ink.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            FakeDetailIcon(
                icon = if (playing) FakeDetailUiIcon.PAUSE else FakeDetailUiIcon.PLAY,
                tint = ink,
                size = 10.dp,
            )
        }
        WaveformBarsRow(tint = ink.copy(alpha = 0.85f), barCount = 14, maxHeightDp = 13.dp)
        BasicText("${secs}\"", style = TextStyle(color = ink, fontSize = 13.5.sp, fontFamily = fontFamily))
    }
}

@Composable
private fun QqImageBubble(
    imageId: String?,
    bitmaps: Map<String, Bitmap>,
    ratio: Float,
    maxWidth: androidx.compose.ui.unit.Dp,
    corner: androidx.compose.ui.unit.Dp,
    isSticker: Boolean = false,
) {
    val bmp = imageId?.let { bitmaps[it] }
    Box(modifier = Modifier.width(maxWidth).clip(RoundedCornerShape(corner))) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = if (isSticker) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio((bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.6f, 1.8f)),
            )
        } else if (isSticker) {
            Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                BasicText("🐱", style = TextStyle(fontSize = 44.sp))
            }
        } else {
            PlaceholderPhotoBox(1, Modifier.fillMaxWidth().aspectRatio(ratio.coerceIn(0.7f, 1.6f)))
        }
    }
}

@Composable
private fun QqRecordCard(title: String, lines: String, palette: QqColors, fontFamily: FontFamily, isChinese: Boolean) {
    val rows = lines.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.take(4).toList()
    Column(
        modifier = Modifier
            .width(236.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.cardBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BasicText(title.ifBlank { if (isChinese) "聊天记录" else "Chat record" }, style = TextStyle(color = palette.text, fontSize = 15.sp, fontFamily = fontFamily))
        rows.forEach {
            BasicText(it, style = TextStyle(color = palette.grey, fontSize = 12.5.sp, fontFamily = fontFamily), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(palette.line))
        BasicText(if (isChinese) "聊天记录" else "Chat record", style = TextStyle(color = palette.grey, fontSize = 11.sp, fontFamily = fontFamily))
    }
}

@Composable
private fun QqLinkCard(
    title: String,
    subtitle: String,
    imageId: String?,
    buttonText: String,
    source: String,
    bitmaps: Map<String, Bitmap>,
    palette: QqColors,
    fontFamily: FontFamily,
) {
    val bmp = imageId?.let { bitmaps[it] }
    Column(
        modifier = Modifier
            .width(236.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.cardBg),
    ) {
        if (bmp != null) {
            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(124.dp))
        }
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(title.ifBlank { "Link" }, style = TextStyle(color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily))
            if (subtitle.isNotBlank()) {
                BasicText(subtitle, style = TextStyle(color = palette.grey, fontSize = 13.sp, fontFamily = fontFamily), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (buttonText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .fillMaxWidth()
                        .border(0.8.dp, palette.line, CircleShape)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(buttonText, style = TextStyle(color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily))
                }
            }
        }
        if (source.isNotBlank()) {
            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(palette.line))
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FakeDetailIcon(FakeDetailUiIcon.LINK, palette.grey, 12.dp)
                BasicText(
                    text = source,
                    style = TextStyle(color = palette.grey, fontSize = 11.sp, fontFamily = fontFamily),
                )
            }
        }
    }
}

@Composable
private fun QqCenterNoticeLine(
    text: String,
    linkSuffix: String,
    hasWallpaper: Boolean,
    palette: QqColors,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth().padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
        val pillMod = if (hasWallpaper) {
            Modifier.clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.34f)).padding(horizontal = 8.dp, vertical = 2.dp)
        } else Modifier
        BasicText(
            text = buildAnnotatedString {
                append(text)
                if (linkSuffix.isNotBlank()) {
                    append(" ")
                    pushStyle(SpanStyle(color = if (hasWallpaper) Color(0xFFA9D6FF) else palette.link))
                    append(linkSuffix)
                    pop()
                }
            },
            style = TextStyle(
                color = if (hasWallpaper) Color.White else palette.grey,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                fontFamily = fontFamily,
                textAlign = TextAlign.Center,
            ),
            modifier = pillMod,
        )
    }
}

@Composable
private fun QqChatHeader(
    title: String,
    subtitle: String,
    showGreenDot: Boolean,
    unreadCount: String,
    earMode: Boolean,
    palette: QqColors,
    fontFamily: FontFamily,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    Column(modifier = Modifier.fillMaxWidth().background(palette.headerBg).then(clickMod)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FakeDetailIcon(FakeDetailUiIcon.CHEVRON_LEFT, palette.text, 20.dp)
            if (unreadCount.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.unreadBg)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    BasicText(unreadCount, style = TextStyle(color = palette.text, fontSize = 12.5.sp, fontFamily = fontFamily))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText(
                        text = title,
                        style = TextStyle(color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (earMode) {
                        FakeDetailIcon(FakeDetailUiIcon.EAR, palette.grey, 13.dp)
                    }
                }
                if (subtitle.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (showGreenDot) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(palette.green))
                        }
                        BasicText(
                            text = subtitle,
                            style = TextStyle(color = palette.grey, fontSize = 11.sp, fontFamily = fontFamily),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            FakeDetailIcon(FakeDetailUiIcon.MENU, palette.text, 20.dp)
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(palette.line))
    }
}

@Composable
private fun QqBottomComposer(
    draft: String,
    slot: QqComposerSlot,
    palette: QqColors,
    fontFamily: FontFamily,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.headerBg)
            .then(clickMod)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.cardBg)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicText(
                    text = draft,
                    style = TextStyle(color = palette.text, fontSize = 14.5.sp, fontFamily = fontFamily),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (draft.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0099FF))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    BasicText("发送", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                }
            }
        }
        val icons = buildList {
            add(FakeDetailUiIcon.MIC)
            add(FakeDetailUiIcon.IMAGE)
            add(FakeDetailUiIcon.CAMERA)
            when (slot) {
                QqComposerSlot.MASK -> add(FakeDetailUiIcon.SPARKLES)
                QqComposerSlot.PACKET -> add(FakeDetailUiIcon.GIFT)
                QqComposerSlot.NONE -> Unit
            }
            add(FakeDetailUiIcon.SMILE)
            add(FakeDetailUiIcon.CIRCLE_PLUS)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icons.forEach { icon ->
                FakeDetailIcon(icon, palette.text, 21.dp)
            }
        }
    }
}

private fun qqOnlineStatusText(status: QqOnlineStatus, custom: String, zh: Boolean): String = when (status) {
    QqOnlineStatus.ONLINE -> if (zh) "在线" else "Online"
    QqOnlineStatus.FIVE_G -> if (zh) "在线 - 5G" else "Online - 5G"
    QqOnlineStatus.FOUR_G -> if (zh) "在线 - 4G" else "Online - 4G"
    QqOnlineStatus.WIFI -> if (zh) "在线 - WiFi" else "Online - WiFi"
    QqOnlineStatus.TYPING -> if (zh) "正在输入中…" else "Typing…"
    QqOnlineStatus.CUSTOM -> custom.trim()
    QqOnlineStatus.NONE -> ""
}

private fun highlightMentions(text: String, mentionColor: Color) = buildAnnotatedString {
    append(text)
    Regex("""@[^\s@]+""").findAll(text).forEach { match ->
        addStyle(SpanStyle(color = mentionColor), match.range.first, match.range.last + 1)
    }
}
