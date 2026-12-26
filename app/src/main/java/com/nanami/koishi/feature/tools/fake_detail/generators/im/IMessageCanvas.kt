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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailIcon
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailUiIcon
import com.nanami.koishi.feature.tools.fake_detail.canvas.IosBackgroundLayer
import com.nanami.koishi.feature.tools.fake_detail.canvas.IosBackgroundPresets
import com.nanami.koishi.feature.tools.fake_detail.canvas.UniversalStatusBar
import com.nanami.koishi.feature.tools.fake_detail.canvas.VirtualKeyboardOverlay
import com.nanami.koishi.feature.tools.fake_detail.canvas.resolveCanvasFontFamily
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarSpec
import com.nanami.koishi.feature.tools.fake_detail.core.model.DisplaySettings
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageDeliveryStatus
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageEntry
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupEvent
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageService
import com.nanami.koishi.feature.tools.fake_detail.core.model.IosBackgroundKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.TapbackItem
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode

private data class IMessagePalette(
    val bg: Color,
    val headerBg: Color,
    val ink: Color,
    val subInk: Color,
    val recvBubble: Color,
    val recvInk: Color,
    val blueBubble: Color,
    val greenBubble: Color,
    val cardBg: Color,
    val border: Color,
)

private fun iMessagePalette(isDark: Boolean, hasWallpaper: Boolean, lightWall: Boolean): IMessagePalette {
    val onWallInk = if (lightWall) Color(0xFF111111) else Color.White
    val onWallSub = if (lightWall) Color(0xAA000000) else Color(0xCCFFFFFF)
    return if (isDark) {
        IMessagePalette(
            bg = Color(0xFF010101),
            headerBg = if (hasWallpaper) Color.Black.copy(alpha = 0.25f) else Color(0xF2121214),
            ink = if (hasWallpaper) onWallInk else Color.White,
            subInk = if (hasWallpaper) onWallSub else Color(0xFF8E8E93),
            recvBubble = Color(0xFF262629),
            recvInk = Color.White,
            blueBubble = Color(0xFF0A84FF),
            greenBubble = Color(0xFF30D158),
            cardBg = Color(0xFF1C1C1E),
            border = Color(0x24FFFFFF),
        )
    } else {
        IMessagePalette(
            bg = Color.White,
            headerBg = if (hasWallpaper) Color.White.copy(alpha = 0.22f) else Color(0xF5F6F6F8),
            ink = if (hasWallpaper) onWallInk else Color(0xFF000000),
            subInk = if (hasWallpaper) onWallSub else Color(0xFF8E8E93),
            recvBubble = Color(0xFFE9E9EB),
            recvInk = Color(0xFF000000),
            blueBubble = Color(0xFF007AFF),
            greenBubble = Color(0xFF34C759),
            cardBg = Color(0xFFF2F2F7),
            border = Color(0x1A000000),
        )
    }
}

@Composable
fun IMessageChatCanvas(
    payload: IMessageChatPayload,
    display: DisplaySettings,
    bitmaps: Map<String, Bitmap>,
    isExportFullLength: Boolean,
    isChinese: Boolean,
    onTargetClick: ((CanvasClickTarget) -> Unit)? = null,
) {
    val hasWall = payload.background.kind != IosBackgroundKind.NONE
    val lightWall = hasWall && IosBackgroundPresets.isLightBackdrop(payload.background)
    val palette = iMessagePalette(display.isDark, hasWall, lightWall)
    val fontFamily = resolveCanvasFontFamily(display.fontFamily)
    val isIos = display.viewport == ViewportMode.IOS

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize())
            .background(palette.bg),
    ) {
        if (hasWall) {
            IosBackgroundLayer(payload.background, bitmaps, Modifier.matchParentSize())
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize()),
        ) {
            UniversalStatusBar(
                display = display,
                backgroundColor = palette.headerBg,
                contentColor = palette.ink,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.StatusBar) } },
            )
            IMessageSingleHeader(
                payload = payload,
                palette = palette,
                fontFamily = fontFamily,
                bitmaps = bitmaps,
                isDark = display.isDark,
                isIos = isIos,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
            )

            val bodyMod = if (isExportFullLength) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            }

            Column(
                modifier = bodyMod.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                payload.messages.forEach { msg ->
                    val replyCount = payload.messages.count { it.replyToId == msg.id && it.kind != IMessageMessageKind.DATE }
                    IMessageSingleRow(
                        msg = msg,
                        payload = payload,
                        replyCount = replyCount,
                        palette = palette,
                        fontFamily = fontFamily,
                        bitmaps = bitmaps,
                        isChinese = isChinese,
                        onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Message(msg.id)) } },
                    )
                }
            }

            if (!display.hideFooter) {
                IMessageComposerBar(
                    service = payload.defaultService,
                    draft = display.keyboardDraft,
                    palette = palette,
                    fontFamily = fontFamily,
                    onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Composer) } },
                )
                if (display.showKeyboard) {
                    VirtualKeyboardOverlay(isIos = isIos, isDark = display.isDark)
                } else {
                    HomeIndicatorBar(isIos = isIos, isDark = display.isDark, backgroundColor = Color.Transparent)
                }
            }
        }
    }
}

@Composable
private fun IMessageSingleHeader(
    payload: IMessageChatPayload,
    palette: IMessagePalette,
    fontFamily: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isDark: Boolean,
    isIos: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    Column(modifier = Modifier.fillMaxWidth().background(palette.headerBg).then(clickMod)) {
        if (isIos) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    FakeDetailIcon(FakeDetailUiIcon.CHEVRON_LEFT, Color(0xFF007AFF), 22.dp)
                    if (payload.unreadCount > 0) {
                        Box(
                            modifier = Modifier.clip(CircleShape).background(Color(0xFF007AFF)).padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            BasicText("${payload.unreadCount}", style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CanvasAvatar(payload.peerAvatar, payload.peerName, bitmaps, 44.dp, CircleShape, isDark)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = payload.peerName.ifBlank { "Contact" },
                            style = TextStyle(color = palette.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
                        )
                        FakeDetailIcon(FakeDetailUiIcon.CHEVRON_RIGHT, palette.subInk, 11.dp)
                    }
                }
                if (!payload.hideVideoIcon) {
                    FakeDetailIcon(
                        icon = FakeDetailUiIcon.VIDEO,
                        tint = Color(0xFF007AFF),
                        size = 20.dp,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FakeDetailIcon(FakeDetailUiIcon.ARROW_LEFT, palette.ink, 20.dp)
                CanvasAvatar(payload.peerAvatar, payload.peerName, bitmaps, 34.dp, CircleShape, isDark)
                BasicText(
                    text = payload.peerName.ifBlank { "Contact" },
                    style = TextStyle(color = palette.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!payload.hideVideoIcon) FakeDetailIcon(FakeDetailUiIcon.VIDEO, palette.ink, 19.dp)
                if (!payload.hideCallIcon) FakeDetailIcon(FakeDetailUiIcon.PHONE, palette.ink, 18.dp)
                FakeDetailIcon(FakeDetailUiIcon.MORE_VERT, palette.ink, 18.dp)
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(palette.border))
    }
}

@Composable
private fun IMessageSingleRow(
    msg: IMessageEntry,
    payload: IMessageChatPayload,
    replyCount: Int,
    palette: IMessagePalette,
    fontFamily: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isChinese: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier

    if (msg.kind == IMessageMessageKind.DATE || msg.kind == IMessageMessageKind.NOTIFICATION) {
        val showLock = msg.kind == IMessageMessageKind.NOTIFICATION && payload.encrypted && msg.service != IMessageService.SMS
        val label = if (msg.kind == IMessageMessageKind.DATE) {
            msg.dateText
        } else {
            when (msg.service) {
                IMessageService.IMESSAGE -> "iMessage"
                IMessageService.RCS -> "Text Message • RCS"
                IMessageService.SMS -> "Text Message • SMS"
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().then(clickMod).padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(label, style = TextStyle(color = palette.subInk, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily))
            if (showLock) {
                FakeDetailIcon(FakeDetailUiIcon.LOCK, palette.subInk, 11.dp)
            }
        }
        return
    }

    val bubbleBg = when {
        !msg.isSent -> palette.recvBubble
        msg.service == IMessageService.IMESSAGE -> palette.blueBubble
        else -> palette.greenBubble
    }
    val bubbleInk = if (msg.isSent) Color.White else palette.recvInk
    val repliedTarget = msg.replyToId.takeIf { it.isNotBlank() }?.let { id -> payload.messages.find { it.id == id } }

    Column(
        modifier = Modifier.fillMaxWidth().then(clickMod),
        horizontalAlignment = if (msg.isSent) Alignment.End else Alignment.Start,
    ) {
        if (repliedTarget != null) {
            Box(
                modifier = Modifier
                    .padding(bottom = 3.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.recvBubble.copy(alpha = 0.7f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                BasicText(
                    text = repliedTarget.text.ifBlank { repliedTarget.musicTitle.ifBlank { repliedTarget.kind.name } },
                    style = TextStyle(color = palette.subInk, fontSize = 12.sp, fontFamily = fontFamily),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box {
                when (msg.kind) {
                    IMessageMessageKind.PHOTO -> {
                        val bmp = msg.imageId?.let { bitmaps[it] }
                        Box(modifier = Modifier.width(190.dp).clip(RoundedCornerShape(16.dp))) {
                            if (bmp != null) {
                                Image(
                                    bmp.asImageBitmap(),
                                    null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().aspectRatio((bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.65f, 1.6f)),
                                )
                            } else {
                                PlaceholderPhotoBox(0, Modifier.fillMaxWidth().height(145.dp))
                            }
                            if (msg.isVideo) {
                                Box(
                                    modifier = Modifier.align(Alignment.Center).size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)),
                                    contentAlignment = Alignment.Center,
                                ) { FakeDetailIcon(FakeDetailUiIcon.PLAY, Color.White, 15.dp) }
                                if (msg.videoDuration.isNotBlank()) {
                                    Box(
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) { BasicText(msg.videoDuration, style = TextStyle(color = Color.White, fontSize = 10.5.sp)) }
                                }
                            }
                        }
                    }

                    IMessageMessageKind.MUSIC -> IMessageMusicCard(msg.musicTitle, msg.musicArtist, msg.imageId, bitmaps, palette, fontFamily)

                    IMessageMessageKind.STICKER -> {
                        val bmp = msg.imageId?.let { bitmaps[it] }
                        if (bmp != null) {
                            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.size(116.dp))
                        } else {
                            BasicText("✨", style = TextStyle(fontSize = 48.sp))
                        }
                    }

                    IMessageMessageKind.AUDIO -> {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(bubbleBg)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(bubbleInk.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                                    FakeDetailIcon(FakeDetailUiIcon.PLAY, bubbleInk, 10.dp)
                                }
                                WaveformBarsRow(tint = bubbleInk, barCount = 16, maxHeightDp = 14.dp)
                                BasicText(msg.audioDuration, style = TextStyle(color = bubbleInk, fontSize = 12.sp, fontFamily = fontFamily))
                            }
                            if (msg.audioTranscript.isNotBlank()) {
                                BasicText(
                                    text = msg.audioTranscript,
                                    style = TextStyle(color = bubbleInk.copy(alpha = 0.85f), fontSize = 12.5.sp, fontFamily = fontFamily),
                                )
                            }
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 248.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(bubbleBg)
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                        ) {
                            BasicText(
                                text = msg.text,
                                style = TextStyle(color = bubbleInk, fontSize = 15.5.sp, lineHeight = 20.5.sp, fontFamily = fontFamily),
                            )
                        }
                    }
                }

                if (msg.reactionEmoji.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(if (msg.isSent) Alignment.TopStart else Alignment.TopEnd)
                            .offset(x = if (msg.isSent) (-8).dp else 8.dp, y = (-10).dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF007AFF))
                            .border(1.5.dp, palette.bg, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(msg.reactionEmoji, style = TextStyle(fontSize = 12.sp))
                    }
                }
            }

            if (msg.isSent && msg.status == IMessageDeliveryStatus.NOT_DELIVERED) {
                FakeDetailIcon(FakeDetailUiIcon.CIRCLE_ALERT, Color(0xFFFF3B30), 20.dp)
            }
        }

        if (replyCount > 0) {
            BasicText(
                text = if (isChinese) "$replyCount 条回复" else "$replyCount ${if (replyCount == 1) "Reply" else "Replies"}",
                style = TextStyle(color = Color(0xFF007AFF), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        if (msg.isSent && msg.status != IMessageDeliveryStatus.NONE) {
            val statusLabel = when (msg.status) {
                IMessageDeliveryStatus.DELIVERED -> if (isChinese) "已送达" else "Delivered"
                IMessageDeliveryStatus.READ -> if (isChinese) "已读 ${msg.timeText}" else "Read ${msg.timeText}"
                IMessageDeliveryStatus.KEEP -> if (isChinese) "已保留" else "Keep"
                IMessageDeliveryStatus.NOT_DELIVERED -> if (isChinese) "未送达" else "Not Delivered"
                IMessageDeliveryStatus.SENT_AS_TEXT -> if (isChinese) "已作为短信发送" else "Sent as Text Message"
                IMessageDeliveryStatus.NONE -> ""
            }
            BasicText(
                text = statusLabel,
                style = TextStyle(
                    color = if (msg.status == IMessageDeliveryStatus.NOT_DELIVERED) Color(0xFFFF3B30) else palette.subInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily,
                ),
                modifier = Modifier.padding(top = 2.dp, end = 4.dp),
            )
        }
    }
}

@Composable
fun IMessageGroupChatCanvas(
    payload: IMessageGroupChatPayload,
    display: DisplaySettings,
    bitmaps: Map<String, Bitmap>,
    isExportFullLength: Boolean,
    isChinese: Boolean,
    onTargetClick: ((CanvasClickTarget) -> Unit)? = null,
) {
    val hasWall = payload.background.kind != IosBackgroundKind.NONE
    val lightWall = hasWall && IosBackgroundPresets.isLightBackdrop(payload.background)
    val palette = iMessagePalette(display.isDark, hasWall, lightWall)
    val fontFamily = resolveCanvasFontFamily(display.fontFamily)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize())
            .background(palette.bg),
    ) {
        if (hasWall) {
            IosBackgroundLayer(payload.background, bitmaps, Modifier.matchParentSize())
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize()),
        ) {
            UniversalStatusBar(
                display = display.copy(viewport = ViewportMode.IOS),
                backgroundColor = palette.headerBg,
                contentColor = palette.ink,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.StatusBar) } },
            )
            IMessageGroupHeader(
                payload = payload,
                palette = palette,
                fontFamily = fontFamily,
                bitmaps = bitmaps,
                isDark = display.isDark,
                isChinese = isChinese,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
            )

            val bodyMod = if (isExportFullLength) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            }

            Column(
                modifier = bodyMod.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                payload.messages.forEachIndexed { idx, msg ->
                    val prev = payload.messages.getOrNull(idx - 1)
                    val sameAuthorAsPrev = prev != null && prev.from == msg.from && prev.kind !in setOf(IMessageGroupKind.TIME, IMessageGroupKind.EVENT, IMessageGroupKind.UNSENT) && msg.replyToId.isBlank()
                    val replyCount = payload.messages.count { it.replyToId == msg.id }
                    IMessageGroupRow(
                        msg = msg,
                        payload = payload,
                        showSenderHeader = !sameAuthorAsPrev,
                        replyCount = replyCount,
                        palette = palette,
                        fontFamily = fontFamily,
                        bitmaps = bitmaps,
                        isDark = display.isDark,
                        isChinese = isChinese,
                        onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Message(msg.id)) } },
                    )
                }

                if (payload.typingMemberId.isNotBlank()) {
                    val typingMember = payload.members.find { it.id == payload.typingMemberId }
                    if (typingMember != null) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CanvasAvatar(typingMember.avatar, typingMember.name, bitmaps, 28.dp, CircleShape, display.isDark, twoLetters = true)
                            Row(
                                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(palette.recvBubble).padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                repeat(3) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.subInk))
                                }
                            }
                        }
                    }
                }
            }

            if (!display.hideFooter) {
                IMessageComposerBar(
                    service = payload.service,
                    draft = display.keyboardDraft,
                    palette = palette,
                    fontFamily = fontFamily,
                    onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Composer) } },
                )
                if (display.showKeyboard) {
                    VirtualKeyboardOverlay(isIos = true, isDark = display.isDark)
                } else {
                    HomeIndicatorBar(isIos = true, isDark = display.isDark, backgroundColor = Color.Transparent)
                }
            }
        }
    }
}

@Composable
private fun IMessageGroupHeader(
    payload: IMessageGroupChatPayload,
    palette: IMessagePalette,
    fontFamily: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isDark: Boolean,
    isChinese: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    Column(modifier = Modifier.fillMaxWidth().background(palette.headerBg).then(clickMod)) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
            FakeDetailIcon(
                icon = FakeDetailUiIcon.CHEVRON_LEFT,
                tint = Color(0xFF007AFF),
                size = 22.dp,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (payload.groupAvatar.imageId != null) {
                    CanvasAvatar(payload.groupAvatar, payload.groupName, bitmaps, 46.dp, CircleShape, isDark)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                        payload.members.take(3).forEach { member ->
                            CanvasAvatar(
                                spec = member.avatar,
                                name = member.name,
                                bitmaps = bitmaps,
                                size = 32.dp,
                                shape = CircleShape,
                                isDark = isDark,
                                twoLetters = true,
                                modifier = Modifier.border(1.5.dp, palette.bg, CircleShape),
                            )
                        }
                    }
                }
                val title = payload.groupName.ifBlank {
                    if (isChinese) "${payload.members.size + 1} 人" else "${payload.members.size + 1} People"
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    BasicText(
                        text = title,
                        style = TextStyle(color = palette.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
                    )
                    FakeDetailIcon(FakeDetailUiIcon.CHEVRON_RIGHT, palette.subInk, 11.dp)
                }
            }
            FakeDetailIcon(
                icon = FakeDetailUiIcon.VIDEO,
                tint = Color(0xFF007AFF),
                size = 20.dp,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(palette.border))
    }
}

@Composable
private fun IMessageGroupRow(
    msg: IMessageGroupMessage,
    payload: IMessageGroupChatPayload,
    showSenderHeader: Boolean,
    replyCount: Int,
    palette: IMessagePalette,
    fontFamily: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isDark: Boolean,
    isChinese: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    val isMe = msg.from == "me"
    val member = if (!isMe) payload.members.find { it.id == msg.from } ?: payload.members.firstOrNull() else null
    val senderName = if (isMe) (if (isChinese) "你" else "You") else (member?.name ?: (if (isChinese) "成员" else "Member"))

    if (msg.kind == IMessageGroupKind.TIME || msg.kind == IMessageGroupKind.EVENT || msg.kind == IMessageGroupKind.UNSENT) {
        val line = when (msg.kind) {
            IMessageGroupKind.TIME -> listOf(msg.dayLabel, msg.timeText).filter { it.isNotBlank() }.joinToString(" ")
            IMessageGroupKind.UNSENT -> if (isChinese) "${senderName}撤回了一条消息。" else "$senderName unsent a message."
            IMessageGroupKind.EVENT -> {
                val targetName = payload.members.find { it.id == msg.eventTarget }?.name ?: msg.eventTarget
                val groupTitle = msg.eventTarget.ifBlank { msg.text.ifBlank { payload.groupName } }
                when (msg.eventType) {
                    IMessageGroupEvent.NAMED -> if (isChinese) "${senderName}将群聊命名为“${groupTitle}”" else "$senderName named the conversation “${groupTitle}”."
                    IMessageGroupEvent.PHOTO -> if (isChinese) "${senderName}更换了群聊头像" else "$senderName changed the group photo."
                    IMessageGroupEvent.ADDED -> if (isChinese) "${senderName}将${targetName}加入了群聊" else "$senderName added $targetName to the conversation."
                    IMessageGroupEvent.REMOVED -> if (isChinese) "${senderName}移除了${targetName}" else "$senderName removed $targetName from the conversation."
                    IMessageGroupEvent.LEFT -> if (isChinese) "${senderName}退出了群聊" else "$senderName left the conversation."
                    IMessageGroupEvent.CUSTOM -> "$senderName ${msg.text}"
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().then(clickMod).padding(vertical = 3.dp), contentAlignment = Alignment.Center) {
            BasicText(line, style = TextStyle(color = palette.subInk, fontSize = 11.5.sp, fontFamily = fontFamily, textAlign = TextAlign.Center))
        }
        return
    }

    val bubbleBg = when {
        !isMe -> palette.recvBubble
        payload.service == IMessageService.IMESSAGE -> palette.blueBubble
        else -> palette.greenBubble
    }
    val bubbleInk = if (isMe) Color.White else palette.recvInk
    val replied = msg.replyToId.takeIf { it.isNotBlank() }?.let { id -> payload.messages.find { it.id == id } }

    Column(
        modifier = Modifier.fillMaxWidth().then(clickMod),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
    ) {
        if (!isMe && showSenderHeader) {
            BasicText(
                text = senderName,
                style = TextStyle(color = palette.subInk, fontSize = 11.sp, fontFamily = fontFamily),
                modifier = Modifier.padding(start = 38.dp, bottom = 2.dp),
            )
        }
        if (replied != null) {
            Box(
                modifier = Modifier
                    .padding(start = if (isMe) 0.dp else 36.dp, bottom = 3.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.recvBubble.copy(alpha = 0.72f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                BasicText(
                    text = replied.text.ifBlank { replied.title.ifBlank { replied.pollTitle.ifBlank { replied.kind.name } } },
                    style = TextStyle(color = palette.subInk, fontSize = 11.5.sp, fontFamily = fontFamily),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!isMe) {
                CanvasAvatar(member?.avatar ?: AvatarSpec(), senderName, bitmaps, 28.dp, CircleShape, isDark, twoLetters = true)
            }
            Box {
                when (msg.kind) {
                    IMessageGroupKind.PHOTO, IMessageGroupKind.VIDEO -> {
                        val bmp = msg.imageId?.let { bitmaps[it] }
                        Box(modifier = Modifier.width(184.dp).clip(RoundedCornerShape(16.dp))) {
                            if (bmp != null) {
                                Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(1.2f))
                            } else {
                                PlaceholderPhotoBox(3, Modifier.fillMaxWidth().height(136.dp))
                            }
                            if (msg.kind == IMessageGroupKind.VIDEO) {
                                Box(modifier = Modifier.align(Alignment.Center).size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                                    FakeDetailIcon(FakeDetailUiIcon.PLAY, Color.White, 14.dp)
                                }
                            }
                        }
                    }

                    IMessageGroupKind.MUSIC -> IMessageMusicCard(msg.title, msg.artist, msg.imageId, bitmaps, palette, fontFamily)

                    IMessageGroupKind.AUDIO -> Row(
                        modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(bubbleBg).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FakeDetailIcon(FakeDetailUiIcon.PLAY, bubbleInk, 11.dp)
                        WaveformBarsRow(tint = bubbleInk, barCount = 14, maxHeightDp = 13.dp)
                        BasicText(msg.duration, style = TextStyle(color = bubbleInk, fontSize = 12.sp, fontFamily = fontFamily))
                    }

                    IMessageGroupKind.STICKER -> {
                        val bmp = msg.imageId?.let { bitmaps[it] }
                        if (bmp != null) Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.size(108.dp))
                        else BasicText("🎉", style = TextStyle(fontSize = 44.sp))
                    }

                    IMessageGroupKind.LINK -> Column(
                        modifier = Modifier.width(220.dp).clip(RoundedCornerShape(16.dp)).background(palette.cardBg),
                    ) {
                        msg.imageId?.let { bitmaps[it] }?.let { bmp ->
                            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(106.dp))
                        }
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(msg.title.ifBlank { msg.url.ifBlank { "Link" } }, style = TextStyle(color = palette.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily), maxLines = 2)
                            if (msg.url.isNotBlank()) {
                                BasicText(msg.url.removePrefix("https://").removePrefix("http://").substringBefore("/"), style = TextStyle(color = palette.subInk, fontSize = 11.5.sp, fontFamily = fontFamily))
                            }
                        }
                    }

                    IMessageGroupKind.LOCATION -> Column(
                        modifier = Modifier.width(220.dp).clip(RoundedCornerShape(16.dp)).background(palette.cardBg),
                    ) {
                        msg.imageId?.let { bitmaps[it] }?.let { bmp ->
                            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(98.dp))
                        } ?: DrawnMapThumbnail(Modifier.fillMaxWidth().height(98.dp))
                        Column(modifier = Modifier.padding(10.dp)) {
                            BasicText(msg.place.ifBlank { if (isChinese) "共享位置" else "Shared Location" }, style = TextStyle(color = palette.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily))
                            if (msg.placeSub.isNotBlank()) BasicText(msg.placeSub, style = TextStyle(color = palette.subInk, fontSize = 11.5.sp, fontFamily = fontFamily))
                        }
                    }

                    IMessageGroupKind.CONTACT -> Row(
                        modifier = Modifier.width(204.dp).clip(RoundedCornerShape(16.dp)).background(palette.cardBg).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CanvasAvatar(AvatarSpec(), msg.contactName, bitmaps, 32.dp, CircleShape, isDark, twoLetters = true)
                        BasicText(msg.contactName.ifBlank { if (isChinese) "联系人" else "Contact" }, style = TextStyle(color = palette.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily), modifier = Modifier.weight(1f))
                        FakeDetailIcon(FakeDetailUiIcon.CHEVRON_RIGHT, palette.subInk, 15.dp)
                    }

                    IMessageGroupKind.POLL -> Column(
                        modifier = Modifier.width(228.dp).clip(RoundedCornerShape(16.dp)).background(palette.cardBg).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (msg.pollTitle.isNotBlank()) {
                            BasicText(msg.pollTitle, style = TextStyle(color = palette.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily))
                        }
                        val opts = msg.pollOptions.ifEmpty {
                            listOf(
                                com.nanami.koishi.feature.tools.fake_detail.core.model.PollOptionItem("Choice 1"),
                                com.nanami.koishi.feature.tools.fake_detail.core.model.PollOptionItem("Choice 2"),
                            )
                        }
                        opts.forEach { opt ->
                            val votedByMe = "me" in opt.voters
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (votedByMe) Color(0x26007AFF) else palette.bg)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                BasicText(opt.text, style = TextStyle(color = palette.ink, fontSize = 13.sp, fontFamily = fontFamily), modifier = Modifier.weight(1f))
                                if (opt.voters.isNotEmpty()) {
                                    BasicText("${opt.voters.size}", style = TextStyle(color = Color(0xFF007AFF), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold))
                                }
                            }
                        }
                        BasicText(
                            text = if (isChinese) "添加选项" else "Add Choice",
                            style = TextStyle(color = Color(0xFF007AFF), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }

                    else -> Box(
                        modifier = Modifier
                            .widthIn(max = 236.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(bubbleBg)
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                    ) {
                        BasicText(
                            text = msg.text,
                            style = TextStyle(color = bubbleInk, fontSize = 15.sp, lineHeight = 20.sp, fontFamily = fontFamily),
                        )
                    }
                }

                if (msg.tapbacks.isNotEmpty()) {
                    TapbackCluster(
                        tapbacks = msg.tapbacks.takeLast(3),
                        bgColor = palette.bg,
                        modifier = Modifier
                            .align(if (isMe) Alignment.TopStart else Alignment.TopEnd)
                            .offset(x = if (isMe) (-8).dp else 8.dp, y = (-12).dp),
                    )
                }
            }

            if (isMe && msg.failed) {
                FakeDetailIcon(FakeDetailUiIcon.CIRCLE_ALERT, Color(0xFFFF3B30), 19.dp)
            }
        }

        val underParts = buildList {
            if (msg.edited) add(if (isChinese) "已编辑" else "Edited")
            if (replyCount > 0) add(if (isChinese) "$replyCount 条回复" else "$replyCount ${if (replyCount == 1) "Reply" else "Replies"}")
        }
        if (underParts.isNotEmpty()) {
            BasicText(
                text = underParts.joinToString(" · "),
                style = TextStyle(color = Color(0xFF007AFF), fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
                modifier = Modifier.padding(start = if (isMe) 0.dp else 36.dp, top = 2.dp),
            )
        }
        if (isMe && msg.failed) {
            BasicText(if (isChinese) "未送达" else "Not Delivered", style = TextStyle(color = Color(0xFFFF3B30), fontSize = 11.sp, fontFamily = fontFamily))
        } else if (isMe && payload.showDelivered && msg.id == payload.messages.lastOrNull { it.from == "me" }?.id) {
            BasicText(if (isChinese) "已送达" else "Delivered", style = TextStyle(color = palette.subInk, fontSize = 11.sp, fontFamily = fontFamily))
        }
    }
}

@Composable
private fun IMessageMusicCard(
    title: String,
    artist: String,
    imageId: String?,
    bitmaps: Map<String, Bitmap>,
    palette: IMessagePalette,
    fontFamily: FontFamily,
) {
    val bmp = imageId?.let { bitmaps[it] }
    Row(
        modifier = Modifier
            .width(226.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.cardBg)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (bmp != null) {
            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)))
        } else {
            Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFFA2D48)), contentAlignment = Alignment.Center) {
                FakeDetailIcon(FakeDetailUiIcon.MUSIC, Color.White, 22.dp)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(title.ifBlank { "Song Title" }, style = TextStyle(color = palette.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(artist.ifBlank { "Apple Music" }, style = TextStyle(color = palette.subInk, fontSize = 12.sp, fontFamily = fontFamily), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TapbackCluster(
    tapbacks: List<TapbackItem>,
    bgColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
        tapbacks.forEach { tb ->
            val glyph = when (tb.key) {
                "heart" -> "❤️"
                "like" -> "👍"
                "dislike" -> "👎"
                "haha" -> "HA"
                "emphasize" -> "!!"
                "question" -> "?"
                else -> tb.key
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (tb.mine) Color(0xFF007AFF) else Color(0xFFE5E5EA))
                    .border(1.5.dp, bgColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = glyph,
                    style = TextStyle(
                        color = if (tb.mine) Color.White else Color(0xFF3A3A3C),
                        fontSize = if (glyph.length > 1 && glyph.all { it.isLetterOrDigit() || it == '!' || it == '?' }) 9.sp else 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun IMessageComposerBar(
    service: IMessageService,
    draft: String,
    palette: IMessagePalette,
    fontFamily: FontFamily,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    val placeholder = when (service) {
        IMessageService.IMESSAGE -> "iMessage"
        IMessageService.RCS -> "Text Message • RCS"
        IMessageService.SMS -> "Text Message • SMS"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickMod)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.size(30.dp).clip(CircleShape).background(palette.cardBg),
            contentAlignment = Alignment.Center,
        ) {
            FakeDetailIcon(FakeDetailUiIcon.PLUS, palette.subInk, 17.dp)
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .clip(CircleShape)
                .background(palette.bg.copy(alpha = 0.85f))
                .border(1.dp, palette.border, CircleShape)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(
                text = draft.ifBlank { placeholder },
                style = TextStyle(
                    color = if (draft.isBlank()) palette.subInk else palette.ink,
                    fontSize = 14.5.sp,
                    fontFamily = fontFamily,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (draft.isNotBlank()) {
                Box(
                    modifier = Modifier.size(24.dp).clip(CircleShape).background(if (service == IMessageService.IMESSAGE) palette.blueBubble else palette.greenBubble),
                    contentAlignment = Alignment.Center,
                ) {
                    FakeDetailIcon(FakeDetailUiIcon.SEND_UP, Color.White, 14.dp)
                }
            } else {
                FakeDetailIcon(FakeDetailUiIcon.MIC, palette.subInk, 16.dp)
            }
        }
    }
}
