package com.nanami.koishi.feature.tools.fake_detail.generators.im

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.nanami.koishi.feature.tools.fake_detail.canvas.UniversalStatusBar
import com.nanami.koishi.feature.tools.fake_detail.canvas.VirtualKeyboardOverlay
import com.nanami.koishi.feature.tools.fake_detail.canvas.resolveCanvasFontFamily
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarSpec
import com.nanami.koishi.feature.tools.fake_detail.core.model.DisplaySettings
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatChatMode
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupScreen
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatSystemAction
import com.nanami.koishi.feature.tools.fake_detail.core.storage.FakeDetailTimeUtils

private data class WeChatColors(
    val bg: Color,
    val topLine: Color,
    val ink: Color,
    val recvBubble: Color,
    val recvInk: Color,
    val sentBubble: Color,
    val sentInk: Color,
    val label: Color,
    val senderName: Color,
    val barBg: Color,
    val fieldBg: Color,
    val cardBg: Color,
    val cardSub: Color,
    val quoteBg: Color,
)

private fun weChatColors(isDark: Boolean): WeChatColors = if (isDark) {
    WeChatColors(
        bg = Color(0xFF111111),
        topLine = Color(0x1AFFFFFF),
        ink = Color(0xCCFFFFFF),
        recvBubble = Color(0xFF2C2C2C),
        recvInk = Color(0xCCFFFFFF),
        sentBubble = Color(0xFF3EB575),
        sentInk = Color(0xE6000000),
        label = Color(0x4DFFFFFF),
        senderName = Color(0x80FFFFFF),
        barBg = Color(0xFF1E1E1E),
        fieldBg = Color(0xFF2C2C2C),
        cardBg = Color(0xFF2C2C2C),
        cardSub = Color(0x88FFFFFF),
        quoteBg = Color(0xFF242424),
    )
} else {
    WeChatColors(
        bg = Color(0xFFEDEDED),
        topLine = Color(0x1A000000),
        ink = Color(0xE6000000),
        recvBubble = Color.White,
        recvInk = Color(0xE6000000),
        sentBubble = Color(0xFF95EC69),
        sentInk = Color(0xE6000000),
        label = Color(0x4D000000),
        senderName = Color(0x8C000000),
        barBg = Color(0xFFF7F7F7),
        fieldBg = Color.White,
        cardBg = Color.White,
        cardSub = Color(0x80000000),
        quoteBg = Color(0xFFE1E1E1),
    )
}

@Composable
fun WeChatChatCanvas(
    payload: WeChatChatPayload,
    display: DisplaySettings,
    bitmaps: Map<String, Bitmap>,
    isExportFullLength: Boolean,
    isChinese: Boolean,
    onTargetClick: ((CanvasClickTarget) -> Unit)? = null,
) {
    val palette = weChatColors(display.isDark)
    val fontFamily = resolveCanvasFontFamily(display.fontFamily)
    val isIos = display.viewport == ViewportMode.IOS
    val isGroup = payload.mode == WeChatChatMode.GROUP
    val titleText = payload.chatName.ifBlank { if (isGroup) (if (isChinese) "群聊" else "Group Chat") else (if (isChinese) "微信" else "WeChat") }
    val countSuffix = if (isGroup) " (${payload.memberCount.coerceIn(3, 500)})" else ""

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize())
            .background(palette.bg),
    ) {
        UniversalStatusBar(
            display = display,
            backgroundColor = palette.bg,
            contentColor = palette.ink,
            onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.StatusBar) } },
        )
        WeChatTopHeader(
            title = titleText + countSuffix,
            showMore = true,
            palette = palette,
            fontFamily = fontFamily,
            onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
        )

        val bodyMod = if (isExportFullLength) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        }

        Column(
            modifier = bodyMod.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            payload.messages.forEach { msg ->
                WeChatMessageRow(
                    msg = msg,
                    payload = payload,
                    palette = palette,
                    fontFamily = fontFamily,
                    bitmaps = bitmaps,
                    isDark = display.isDark,
                    onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Message(msg.id)) } },
                )
            }
        }

        if (!display.hideFooter) {
            WeChatBottomBar(
                draft = display.keyboardDraft,
                showKeyboard = display.showKeyboard,
                palette = palette,
                fontFamily = fontFamily,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Composer) } },
            )
            if (display.showKeyboard) {
                VirtualKeyboardOverlay(isIos = isIos, isDark = display.isDark)
            } else {
                HomeIndicatorBar(isIos = isIos, isDark = display.isDark, backgroundColor = palette.barBg)
            }
        } else {
            HomeIndicatorBar(isIos = isIos, isDark = display.isDark, backgroundColor = palette.bg)
        }
    }
}

@Composable
private fun WeChatMessageRow(
    msg: WeChatMessage,
    payload: WeChatChatPayload,
    palette: WeChatColors,
    fontFamily: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isDark: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    if (msg.kind == WeChatMessageKind.TIME || msg.kind == WeChatMessageKind.NOTICE) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickMod)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = msg.text,
                style = TextStyle(
                    color = palette.label,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontFamily = fontFamily,
                    textAlign = TextAlign.Center,
                ),
            )
        }
        return
    }

    val isSent = msg.from == "me"
    val member = if (!isSent && payload.mode == WeChatChatMode.GROUP) {
        payload.members.find { it.id == msg.from } ?: payload.members.firstOrNull()
    } else null
    val senderName = member?.name ?: payload.chatName
    val senderAvatar = when {
        isSent -> payload.selfAvatar
        member != null -> member.avatar
        else -> payload.peerAvatar
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickMod),
        horizontalArrangement = if (isSent) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isSent) {
            CanvasAvatar(
                spec = senderAvatar,
                name = senderName,
                bitmaps = bitmaps,
                size = 38.dp,
                shape = RoundedCornerShape(4.dp),
                isDark = isDark,
            )
            Spacer(modifier = Modifier.width(10.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 244.dp),
            horizontalAlignment = if (isSent) Alignment.End else Alignment.Start,
        ) {
            if (!isSent && payload.mode == WeChatChatMode.GROUP && payload.showMemberNames) {
                BasicText(
                    text = senderName,
                    style = TextStyle(color = palette.senderName, fontSize = 11.5.sp, fontFamily = fontFamily),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }

            when (msg.kind) {
                WeChatMessageKind.PHOTO -> {
                    val bmp = msg.imageId?.let { bitmaps[it] }
                    Box(
                        modifier = Modifier
                            .widthIn(max = 146.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(146.dp)
                                    .aspectRatio((bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.65f, 1.5f)),
                            )
                        } else {
                            PlaceholderPhotoBox(tone = msg.placeholderTone, modifier = Modifier.size(140.dp))
                        }
                    }
                }

                WeChatMessageKind.STICKER -> {
                    val bmp = msg.imageId?.let { bitmaps[it] }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(116.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.recvBubble),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText("😊", style = TextStyle(fontSize = 44.sp))
                        }
                    }
                }

                WeChatMessageKind.VOICE -> {
                    val bubbleBg = if (isSent) palette.sentBubble else palette.recvBubble
                    val ink = if (isSent) palette.sentInk else palette.recvInk
                    val widthDp = FakeDetailTimeUtils.weChatVoiceWidthDp(msg.voiceSeconds).dp
                    WeChatBubbleWithTail(bubbleBg = bubbleBg, isSent = isSent) {
                        Row(
                            modifier = Modifier
                                .width(widthDp.coerceAtMost(220.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = if (isSent) Arrangement.End else Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isSent) {
                                BasicText("${msg.voiceSeconds}″", style = TextStyle(color = ink, fontSize = 15.sp, fontFamily = fontFamily))
                                Spacer(modifier = Modifier.width(8.dp))
                                WeChatVoiceWaves(tint = ink, mirror = true)
                            } else {
                                WeChatVoiceWaves(tint = ink, mirror = false)
                                Spacer(modifier = Modifier.width(8.dp))
                                BasicText("${msg.voiceSeconds}″", style = TextStyle(color = ink, fontSize = 15.sp, fontFamily = fontFamily))
                            }
                        }
                    }
                }

                else -> {
                    val bubbleBg = if (isSent) palette.sentBubble else palette.recvBubble
                    val ink = if (isSent) palette.sentInk else palette.recvInk
                    WeChatBubbleWithTail(bubbleBg = bubbleBg, isSent = isSent) {
                        BasicText(
                            text = msg.text,
                            style = TextStyle(
                                color = ink,
                                fontSize = 15.5.sp,
                                lineHeight = 22.sp,
                                fontFamily = fontFamily,
                            ),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        if (isSent) {
            Spacer(modifier = Modifier.width(10.dp))
            CanvasAvatar(
                spec = senderAvatar,
                name = "Me",
                bitmaps = bitmaps,
                size = 38.dp,
                shape = RoundedCornerShape(4.dp),
                isDark = isDark,
            )
        }
    }
}

@Composable
fun WeChatGroupChatCanvas(
    payload: WeChatGroupChatPayload,
    display: DisplaySettings,
    bitmaps: Map<String, Bitmap>,
    isExportFullLength: Boolean,
    isChinese: Boolean,
    onTargetClick: ((CanvasClickTarget) -> Unit)? = null,
) {
    val palette = weChatColors(display.isDark)
    val fontFamily = resolveCanvasFontFamily(display.fontFamily)
    val isIos = display.viewport == ViewportMode.IOS
    val isInfo = payload.screen == WeChatGroupScreen.INFO
    val count = if (payload.memberCount > 0) payload.memberCount else payload.members.size + 1
    val headerTitle = if (isInfo) {
        (if (isChinese) "聊天信息" else "Chat Info") + "($count)"
    } else {
        payload.groupName.ifBlank { if (isChinese) "群聊" else "Group Chat" } + "($count)"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize())
            .background(palette.bg),
    ) {
        UniversalStatusBar(
            display = display,
            backgroundColor = palette.bg,
            contentColor = palette.ink,
            onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.StatusBar) } },
        )
        WeChatTopHeader(
            title = headerTitle,
            showMore = !isInfo,
            palette = palette,
            fontFamily = fontFamily,
            onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
        )

        val bodyMod = if (isExportFullLength) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        }

        if (isInfo) {
            WeChatGroupInfoBody(
                payload = payload,
                palette = palette,
                fontFamily = fontFamily,
                bitmaps = bitmaps,
                isDark = display.isDark,
                isChinese = isChinese,
                modifier = bodyMod,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
            )
            HomeIndicatorBar(isIos = isIos, isDark = display.isDark, backgroundColor = palette.bg)
        } else {
            Column(
                modifier = bodyMod.padding(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                payload.messages.forEach { msg ->
                    WeChatGroupMessageRow(
                        msg = msg,
                        payload = payload,
                        palette = palette,
                        fontFamily = fontFamily,
                        bitmaps = bitmaps,
                        isDark = display.isDark,
                        isChinese = isChinese,
                        onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Message(msg.id)) } },
                    )
                }
            }
            if (!display.hideFooter) {
                WeChatBottomBar(
                    draft = display.keyboardDraft,
                    showKeyboard = display.showKeyboard,
                    palette = palette,
                    fontFamily = fontFamily,
                    onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Composer) } },
                )
                if (display.showKeyboard) {
                    VirtualKeyboardOverlay(isIos = isIos, isDark = display.isDark)
                } else {
                    HomeIndicatorBar(isIos = isIos, isDark = display.isDark, backgroundColor = palette.barBg)
                }
            } else {
                HomeIndicatorBar(isIos = isIos, isDark = display.isDark, backgroundColor = palette.bg)
            }
        }
    }
}

@Composable
private fun WeChatGroupMessageRow(
    msg: WeChatGroupMessage,
    payload: WeChatGroupChatPayload,
    palette: WeChatColors,
    fontFamily: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isDark: Boolean,
    isChinese: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        )
    } else Modifier

    if (msg.kind == WeChatGroupMessageKind.TIME || msg.kind == WeChatGroupMessageKind.SYSTEM) {
        val label = if (msg.kind == WeChatGroupMessageKind.TIME) {
            msg.text.ifBlank { "9:41" }
        } else {
            formatWeChatSystemLine(msg, payload, isChinese)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickMod)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = label,
                style = TextStyle(color = palette.label, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = fontFamily, textAlign = TextAlign.Center),
            )
        }
        return
    }

    val isSent = msg.from == "me"
    val member = if (!isSent) payload.members.find { it.id == msg.from } ?: payload.members.firstOrNull() else null
    val senderName = if (isSent) payload.myName else (member?.name ?: (if (isChinese) "群成员" else "Member"))
    val avatar = if (isSent) payload.selfAvatar else (member?.avatar ?: AvatarSpec())

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickMod),
        horizontalArrangement = if (isSent) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isSent) {
            CanvasAvatar(avatar, senderName, bitmaps, 38.dp, RoundedCornerShape(4.dp), isDark)
            Spacer(modifier = Modifier.width(10.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 242.dp),
            horizontalAlignment = if (isSent) Alignment.End else Alignment.Start,
        ) {
            if (!isSent && payload.showMemberNames) {
                BasicText(
                    text = senderName,
                    style = TextStyle(color = palette.senderName, fontSize = 11.5.sp, fontFamily = fontFamily),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }

            when (msg.kind) {
                WeChatGroupMessageKind.PHOTO, WeChatGroupMessageKind.VIDEO -> {
                    val bmp = msg.imageId?.let { bitmaps[it] }
                    Box(
                        modifier = Modifier
                            .width(146.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio((bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.65f, 1.5f)),
                            )
                        } else {
                            PlaceholderPhotoBox(msg.placeholderTone, Modifier.size(146.dp))
                        }
                        if (msg.kind == WeChatGroupMessageKind.VIDEO) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("▶", style = TextStyle(color = Color.White, fontSize = 15.sp))
                            }
                            if (msg.videoDuration.isNotBlank()) {
                                BasicText(
                                    text = msg.videoDuration,
                                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp),
                                )
                            }
                        }
                    }
                }

                WeChatGroupMessageKind.STICKER -> {
                    val bmp = msg.imageId?.let { bitmaps[it] }
                    if (bmp != null) {
                        Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.size(112.dp))
                    } else {
                        Box(
                            modifier = Modifier.size(90.dp).clip(RoundedCornerShape(10.dp)).background(palette.cardBg),
                            contentAlignment = Alignment.Center,
                        ) { BasicText("😄", style = TextStyle(fontSize = 40.sp)) }
                    }
                }

                WeChatGroupMessageKind.VOICE -> {
                    val bubbleBg = if (isSent) palette.sentBubble else palette.recvBubble
                    val ink = if (isSent) palette.sentInk else palette.recvInk
                    val widthDp = FakeDetailTimeUtils.weChatVoiceWidthDp(msg.voiceSeconds).dp
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WeChatBubbleWithTail(bubbleBg = bubbleBg, isSent = isSent) {
                            Row(
                                modifier = Modifier
                                    .width(widthDp.coerceAtMost(210.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = if (isSent) Arrangement.End else Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (isSent) {
                                    BasicText("${msg.voiceSeconds}″", style = TextStyle(color = ink, fontSize = 15.sp, fontFamily = fontFamily))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    WeChatVoiceWaves(tint = ink, mirror = true)
                                } else {
                                    WeChatVoiceWaves(tint = ink, mirror = false)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    BasicText("${msg.voiceSeconds}″", style = TextStyle(color = ink, fontSize = 15.sp, fontFamily = fontFamily))
                                }
                            }
                        }
                        if (!isSent && msg.voiceUnread) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFA5151)))
                        }
                    }
                }

                WeChatGroupMessageKind.FILE -> {
                    val ext = FakeDetailTimeUtils.fileExtensionTag(msg.fileName)
                    val extColor = when (ext.lowercase()) {
                        "pdf" -> Color(0xFFFA5151)
                        "doc", "docx" -> Color(0xFF3A7BF6)
                        "xls", "xlsx", "csv" -> Color(0xFF07C160)
                        "ppt", "pptx" -> Color(0xFFFA9D3B)
                        "zip", "rar" -> Color(0xFF8A6DD4)
                        else -> Color(0xFF7F8FA6)
                    }
                    WeChatBubbleWithTail(bubbleBg = palette.cardBg, isSent = isSent) {
                        Row(
                            modifier = Modifier.width(220.dp).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                BasicText(
                                    text = msg.fileName.ifBlank { if (isChinese) "未命名文档.pdf" else "Document.pdf" },
                                    style = TextStyle(color = palette.ink, fontSize = 14.sp, lineHeight = 19.sp, fontFamily = fontFamily),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                BasicText(
                                    text = msg.fileSize.ifBlank { ext },
                                    style = TextStyle(color = palette.cardSub, fontSize = 11.5.sp, fontFamily = fontFamily),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp, 44.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(extColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(ext.take(3), style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                WeChatGroupMessageKind.LOCATION -> {
                    val bmp = msg.imageId?.let { bitmaps[it] }
                    WeChatBubbleWithTail(bubbleBg = palette.cardBg, isSent = isSent) {
                        Column(modifier = Modifier.width(220.dp)) {
                            Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)) {
                                BasicText(
                                    text = msg.place.ifBlank { if (isChinese) "位置分享" else "Location" },
                                    style = TextStyle(color = palette.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (msg.address.isNotBlank()) {
                                    BasicText(
                                        text = msg.address,
                                        style = TextStyle(color = palette.cardSub, fontSize = 11.5.sp, fontFamily = fontFamily),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (bmp != null) {
                                Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(92.dp))
                            } else {
                                DrawnMapThumbnail(modifier = Modifier.fillMaxWidth().height(92.dp))
                            }
                        }
                    }
                }

                WeChatGroupMessageKind.LINK -> {
                    val bmp = msg.imageId?.let { bitmaps[it] }
                    WeChatBubbleWithTail(bubbleBg = palette.cardBg, isSent = isSent) {
                        Column(modifier = Modifier.width(224.dp).padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BasicText(
                                text = msg.title.ifBlank { if (isChinese) "分享链接" else "Shared Link" },
                                style = TextStyle(color = palette.ink, fontSize = 14.5.sp, lineHeight = 19.sp, fontFamily = fontFamily),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                BasicText(
                                    text = msg.desc,
                                    style = TextStyle(color = palette.cardSub, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = fontFamily),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (bmp != null) {
                                    Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(3.dp)))
                                }
                            }
                            if (msg.source.isNotBlank()) {
                                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(palette.topLine))
                                BasicText(msg.source, style = TextStyle(color = palette.cardSub, fontSize = 11.sp, fontFamily = fontFamily))
                            }
                        }
                    }
                }

                WeChatGroupMessageKind.HISTORY -> {
                    val previewLines = msg.lines.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.take(4).toList()
                    WeChatBubbleWithTail(bubbleBg = palette.cardBg, isSent = isSent) {
                        Column(modifier = Modifier.width(224.dp).padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BasicText(
                                text = msg.title.ifBlank { if (isChinese) "群聊的聊天记录" else "Chat History" },
                                style = TextStyle(color = palette.ink, fontSize = 14.5.sp, fontFamily = fontFamily),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            previewLines.forEach { line ->
                                BasicText(
                                    text = line,
                                    style = TextStyle(color = palette.cardSub, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = fontFamily),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(palette.topLine))
                            BasicText(
                                text = if (isChinese) "聊天记录" else "Chat History",
                                style = TextStyle(color = palette.cardSub, fontSize = 11.sp, fontFamily = fontFamily),
                            )
                        }
                    }
                }

                else -> {
                    val bubbleBg = if (isSent) palette.sentBubble else palette.recvBubble
                    val ink = if (isSent) palette.sentInk else palette.recvInk
                    WeChatBubbleWithTail(bubbleBg = bubbleBg, isSent = isSent) {
                        BasicText(
                            text = highlightUrls(msg.text, Color(0xFF576B95)),
                            style = TextStyle(color = ink, fontSize = 15.5.sp, lineHeight = 22.sp, fontFamily = fontFamily),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            if (msg.replyToId.isNotBlank()) {
                val target = payload.messages.find { it.id == msg.replyToId }
                if (target != null) {
                    val targetSender = if (target.from == "me") payload.myName else (payload.members.find { it.id == target.from }?.name ?: "")
                    val targetSnippet = when (target.kind) {
                        WeChatGroupMessageKind.TEXT -> target.text
                        WeChatGroupMessageKind.PHOTO -> if (isChinese) "[图片]" else "[Photo]"
                        WeChatGroupMessageKind.VIDEO -> if (isChinese) "[视频]" else "[Video]"
                        WeChatGroupMessageKind.VOICE -> if (isChinese) "[语音]" else "[Voice]"
                        WeChatGroupMessageKind.FILE -> "${if (isChinese) "[文件] " else "[File] "}${target.fileName}"
                        else -> target.title.ifBlank { target.text }
                    }
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.quoteBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        BasicText(
                            text = "$targetSender${if (isChinese) "：" else ": "}$targetSnippet",
                            style = TextStyle(color = palette.cardSub, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = fontFamily),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (isSent) {
            Spacer(modifier = Modifier.width(10.dp))
            CanvasAvatar(avatar, senderName, bitmaps, 38.dp, RoundedCornerShape(4.dp), isDark)
        }
    }
}

@Composable
private fun WeChatGroupInfoBody(
    payload: WeChatGroupChatPayload,
    palette: WeChatColors,
    fontFamily: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isDark: Boolean,
    isChinese: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) {
        Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick)
    } else Modifier

    val tiles = buildList {
        add((payload.myAlias.ifBlank { payload.myName }) to payload.selfAvatar)
        payload.members.take(17).forEach { add(it.name to it.avatar) }
    }

    Column(
        modifier = modifier.then(clickMod),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.cardBg)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val allSlots = tiles + listOf("+" to null, "-" to null)
            allSlots.chunked(5).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (label, av) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (av != null) {
                                CanvasAvatar(av, label, bitmaps, 46.dp, RoundedCornerShape(4.dp), isDark)
                                BasicText(
                                    text = label,
                                    style = TextStyle(color = palette.cardSub, fontSize = 11.sp, fontFamily = fontFamily),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .border(1.dp, palette.topLine, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(label, style = TextStyle(color = palette.cardSub, fontSize = 22.sp))
                                }
                            }
                        }
                    }
                    repeat(5 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }

        WeChatInfoSection(palette) {
            WeChatInfoCell(if (isChinese) "群聊名称" else "Group Name", payload.groupName, palette, fontFamily)
            WeChatInfoCell(if (isChinese) "群公告" else "Group Notice", payload.notice.ifBlank { if (isChinese) "未设置" else "Not set" }, palette, fontFamily)
            WeChatInfoCell(if (isChinese) "备注" else "Remarks", payload.remarks, palette, fontFamily, showDivider = false)
        }
        WeChatInfoSection(palette) {
            WeChatInfoSwitchCell(if (isChinese) "消息免打扰" else "Mute Notifications", payload.muteNotifications, palette, fontFamily)
            WeChatInfoSwitchCell(if (isChinese) "置顶聊天" else "Sticky on Top", payload.stickyOnTop, palette, fontFamily)
            WeChatInfoSwitchCell(if (isChinese) "保存到通讯录" else "Save to Contacts", payload.saveToContacts, palette, fontFamily, showDivider = false)
        }
        WeChatInfoSection(palette) {
            WeChatInfoCell(if (isChinese) "我在本群的昵称" else "My Alias in Group", payload.myAlias.ifBlank { payload.myName }, palette, fontFamily)
            WeChatInfoSwitchCell(if (isChinese) "显示群成员昵称" else "On-Screen Names", payload.showMemberNames, palette, fontFamily, showDivider = false)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.cardBg)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = if (isChinese) "退出群聊" else "Leave",
                style = TextStyle(color = Color(0xFFFA5151), fontSize = 15.5.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun WeChatInfoSection(palette: WeChatColors, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(palette.cardBg)) { content() }
}

@Composable
private fun WeChatInfoCell(
    label: String,
    value: String,
    palette: WeChatColors,
    fontFamily: FontFamily,
    showDivider: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(label, style = TextStyle(color = palette.ink, fontSize = 15.sp, fontFamily = fontFamily))
            Spacer(modifier = Modifier.width(12.dp))
            BasicText(
                text = value,
                style = TextStyle(color = palette.cardSub, fontSize = 14.sp, fontFamily = fontFamily, textAlign = TextAlign.End),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            BasicText(" ›", style = TextStyle(color = palette.cardSub, fontSize = 16.sp))
        }
        if (showDivider) {
            Box(modifier = Modifier.fillMaxWidth().padding(start = 16.dp).height(0.5.dp).background(palette.topLine))
        }
    }
}

@Composable
private fun WeChatInfoSwitchCell(
    label: String,
    checked: Boolean,
    palette: WeChatColors,
    fontFamily: FontFamily,
    showDivider: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(label, style = TextStyle(color = palette.ink, fontSize = 15.sp, fontFamily = fontFamily))
            Box(
                modifier = Modifier
                    .size(44.dp, 26.dp)
                    .clip(CircleShape)
                    .background(if (checked) Color(0xFF07C160) else palette.topLine)
                    .padding(2.dp),
                contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(Color.White))
            }
        }
        if (showDivider) {
            Box(modifier = Modifier.fillMaxWidth().padding(start = 16.dp).height(0.5.dp).background(palette.topLine))
        }
    }
}

@Composable
private fun WeChatTopHeader(
    title: String,
    showMore: Boolean,
    palette: WeChatColors,
    fontFamily: FontFamily,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) {
        Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick)
    } else Modifier

    Column(modifier = Modifier.fillMaxWidth().background(palette.bg).then(clickMod)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 14.dp),
        ) {
            Canvas(modifier = Modifier.align(Alignment.CenterStart).size(width = 10.dp, height = 16.dp)) {
                val p = Path().apply {
                    moveTo(size.width * 0.85f, size.height * 0.08f)
                    lineTo(size.width * 0.15f, size.height * 0.5f)
                    lineTo(size.width * 0.85f, size.height * 0.92f)
                }
                drawPath(p, color = palette.ink, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
            }
            BasicText(
                text = title,
                style = TextStyle(
                    color = palette.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 36.dp),
            )
            if (showMore) {
                Canvas(modifier = Modifier.align(Alignment.CenterEnd).size(width = 18.dp, height = 4.dp)) {
                    val r = 1.8.dp.toPx()
                    drawCircle(palette.ink, r, Offset(r, size.height / 2f))
                    drawCircle(palette.ink, r, Offset(size.width / 2f, size.height / 2f))
                    drawCircle(palette.ink, r, Offset(size.width - r, size.height / 2f))
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(palette.topLine))
    }
}

@Composable
private fun WeChatBottomBar(
    draft: String,
    showKeyboard: Boolean,
    palette: WeChatColors,
    fontFamily: FontFamily,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) {
        Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick)
    } else Modifier

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(palette.barBg)
            .then(clickMod)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        WeChatCircleIcon(palette.ink) { WeChatVoiceWaves(tint = palette.ink, mirror = false) }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(36.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(palette.fieldBg)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (draft.isNotEmpty() || showKeyboard) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        text = draft,
                        style = TextStyle(color = palette.ink, fontSize = 15.sp, fontFamily = fontFamily),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showKeyboard) {
                        Box(modifier = Modifier.width(1.5.dp).height(18.dp).background(Color(0xFF07C160)))
                    }
                }
            }
        }
        WeChatCircleIcon(palette.ink) {
            Canvas(modifier = Modifier.size(16.dp)) {
                drawCircle(palette.ink, 1.3.dp.toPx(), Offset(size.width * 0.32f, size.height * 0.36f))
                drawCircle(palette.ink, 1.3.dp.toPx(), Offset(size.width * 0.68f, size.height * 0.36f))
                drawArc(
                    color = palette.ink,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.22f, size.height * 0.26f),
                    size = Size(size.width * 0.56f, size.height * 0.48f),
                    style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        WeChatCircleIcon(palette.ink) {
            Canvas(modifier = Modifier.size(14.dp)) {
                drawLine(palette.ink, Offset(size.width / 2f, 2f), Offset(size.width / 2f, size.height - 2f), 1.4.dp.toPx(), StrokeCap.Round)
                drawLine(palette.ink, Offset(2f, size.height / 2f), Offset(size.width - 2f, size.height / 2f), 1.4.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun WeChatCircleIcon(borderColor: Color, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .border(1.3.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun WeChatBubbleWithTail(
    bubbleBg: Color,
    isSent: Boolean,
    content: @Composable () -> Unit,
) {
    Row(verticalAlignment = Alignment.Top) {
        if (!isSent) {
            Canvas(modifier = Modifier.padding(top = 14.dp).size(width = 5.dp, height = 9.dp)) {
                val p = Path().apply {
                    moveTo(size.width, 0f)
                    lineTo(0f, size.height / 2f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(p, color = bubbleBg)
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(bubbleBg),
        ) {
            content()
        }
        if (isSent) {
            Canvas(modifier = Modifier.padding(top = 14.dp).size(width = 5.dp, height = 9.dp)) {
                val p = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, size.height / 2f)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(p, color = bubbleBg)
            }
        }
    }
}

private fun formatWeChatSystemLine(msg: WeChatGroupMessage, payload: WeChatGroupChatPayload, zh: Boolean): String {
    if (msg.systemAction == WeChatSystemAction.CUSTOM) return msg.text
    fun nameOf(id: String): String = when (id) {
        "me" -> if (zh) "你" else "You"
        else -> payload.members.find { it.id == id }?.name ?: payload.members.firstOrNull()?.name ?: (if (zh) "成员" else "Member")
    }
    val a = nameOf(msg.systemActor)
    val b = nameOf(msg.systemTarget)
    val t = msg.text.ifBlank { payload.groupName }
    return if (zh) {
        when (msg.systemAction) {
            WeChatSystemAction.INVITED -> "${a}邀请${b}加入了群聊"
            WeChatSystemAction.QR -> "${b}通过扫描${a}分享的二维码加入群聊"
            WeChatSystemAction.REMOVED -> "${a}将${b}移出了群聊"
            WeChatSystemAction.RENAMED -> "${a}修改群名为“$t”"
            WeChatSystemAction.RECALLED -> "${a}撤回了一条消息"
            WeChatSystemAction.PATTED -> "${a}拍了拍${b}"
            WeChatSystemAction.OWNER -> "${a}已成为新群主"
            WeChatSystemAction.CUSTOM -> msg.text
        }
    } else {
        when (msg.systemAction) {
            WeChatSystemAction.INVITED -> "$a invited $b to the group chat"
            WeChatSystemAction.QR -> "$b joined via the QR code shared by $a"
            WeChatSystemAction.REMOVED -> "$a removed $b from the group chat"
            WeChatSystemAction.RENAMED -> "$a changed the group name to \"$t\""
            WeChatSystemAction.RECALLED -> "$a recalled a message"
            WeChatSystemAction.PATTED -> "$a patted $b"
            WeChatSystemAction.OWNER -> "$a is now the group owner"
            WeChatSystemAction.CUSTOM -> msg.text
        }
    }
}

private fun highlightUrls(text: String, linkColor: Color) = buildAnnotatedString {
    append(text)
    Regex("""(https?://\S+|www\.\S+)""").findAll(text).forEach { match ->
        addStyle(SpanStyle(color = linkColor), match.range.first, match.range.last + 1)
    }
}
