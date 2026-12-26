package com.nanami.koishi.feature.tools.fake_detail.generators.ai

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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.koishi.feature.tools.fake_detail.canvas.BrandLogoGlyph
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailIcon
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailUiIcon
import com.nanami.koishi.feature.tools.fake_detail.canvas.UniversalStatusBar
import com.nanami.koishi.feature.tools.fake_detail.canvas.VirtualKeyboardOverlay
import com.nanami.koishi.feature.tools.fake_detail.canvas.resolveCanvasFontFamily
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiFileKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiScreenMode
import com.nanami.koishi.feature.tools.fake_detail.core.model.BrandId
import com.nanami.koishi.feature.tools.fake_detail.core.model.DisplaySettings
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailProject
import com.nanami.koishi.feature.tools.fake_detail.core.model.GeneratorId
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.storage.FakeDetailTimeUtils
import com.nanami.koishi.feature.tools.fake_detail.generators.im.CanvasAvatar
import com.nanami.koishi.feature.tools.fake_detail.generators.im.CanvasClickTarget
import com.nanami.koishi.feature.tools.fake_detail.generators.im.HomeIndicatorBar
import com.nanami.koishi.feature.tools.fake_detail.generators.im.IMessageChatCanvas
import com.nanami.koishi.feature.tools.fake_detail.generators.im.IMessageGroupChatCanvas
import com.nanami.koishi.feature.tools.fake_detail.generators.im.QqChatCanvas
import com.nanami.koishi.feature.tools.fake_detail.generators.im.QqGroupChatCanvas
import com.nanami.koishi.feature.tools.fake_detail.generators.im.WeChatChatCanvas
import com.nanami.koishi.feature.tools.fake_detail.generators.im.WeChatGroupChatCanvas

private data class AiSkinColors(
    val brandId: BrandId,
    val brandTitle: String,
    val bg: Color,
    val sidebarBg: Color,
    val chromeBg: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    val activeRowBg: Color,
    val userBubbleBg: Color,
    val userBubbleText: Color,
    val userBubbleCorner: Dp,
    val cardBg: Color,
    val cardInnerBg: Color,
    val composerBg: Color,
    val line: Color,
    val accent: Color,
    val goButtonBg: Color,
    val goButtonInk: Color,
    val codeBg: Color,
    val codeInk: Color,
    val inlineCodeBg: Color,
    val preferSerifBody: Boolean = false,
)

private fun aiSkinColors(generatorId: GeneratorId, isDark: Boolean): AiSkinColors = when (generatorId) {
    GeneratorId.CLAUDE_CHAT -> if (isDark) {
        AiSkinColors(
            brandId = BrandId.CLAUDE,
            brandTitle = "Claude",
            bg = Color(0xFF191919),
            sidebarBg = Color(0xFF1F1F1F),
            chromeBg = Color(0xFF1F1F1F),
            text = Color(0xEDFFFFFF),
            text2 = Color(0x91FFFFFF),
            text3 = Color(0x66FFFFFF),
            activeRowBg = Color(0x26FFFFFF),
            userBubbleBg = Color(0x0DFFFFFF),
            userBubbleText = Color(0xEDFFFFFF),
            userBubbleCorner = 12.dp,
            cardBg = Color(0xFF212121),
            cardInnerBg = Color(0xFF2A2A2A),
            composerBg = Color(0xFF303030),
            line = Color(0x1AFFFFFF),
            accent = Color(0xFFD97757),
            goButtonBg = Color(0xFFD97757),
            goButtonInk = Color.White,
            codeBg = Color(0xFF1E1E1E),
            codeInk = Color(0xFFEAECF0),
            inlineCodeBg = Color(0x13FFFFFF),
            preferSerifBody = true,
        )
    } else {
        AiSkinColors(
            brandId = BrandId.CLAUDE,
            brandTitle = "Claude",
            bg = Color.White,
            sidebarBg = Color(0xFFFAFAFA),
            chromeBg = Color(0xFFFAFAFA),
            text = Color(0xE6000000),
            text2 = Color(0x99000000),
            text3 = Color(0x77000000),
            activeRowBg = Color(0x1A000000),
            userBubbleBg = Color(0x0D0B0B0B),
            userBubbleText = Color(0xE6000000),
            userBubbleCorner = 12.dp,
            cardBg = Color(0xFFF6F6F6),
            cardInnerBg = Color.White,
            composerBg = Color.White,
            line = Color(0x14000000),
            accent = Color(0xFFD97757),
            goButtonBg = Color(0xFFD97757),
            goButtonInk = Color.White,
            codeBg = Color(0xFFFAFAFA),
            codeInk = Color(0xFF14181F),
            inlineCodeBg = Color(0x0D000000),
            preferSerifBody = true,
        )
    }

    GeneratorId.GEMINI_CHAT -> if (isDark) {
        AiSkinColors(
            brandId = BrandId.GEMINI,
            brandTitle = "Gemini",
            bg = Color(0xFF0F0F0F),
            sidebarBg = Color(0xFF171717),
            chromeBg = Color(0xFF171717),
            text = Color(0xFFE3E3E3),
            text2 = Color(0xFFC4C7C5),
            text3 = Color(0x99FFFFFF),
            activeRowBg = Color(0xFF282A2C),
            userBubbleBg = Color(0xFF171717),
            userBubbleText = Color(0xFFE3E3E3),
            userBubbleCorner = 24.dp,
            cardBg = Color(0xFF1E1F20),
            cardInnerBg = Color(0xFF282A2C),
            composerBg = Color(0xFF1E1F20),
            line = Color(0xFF444746),
            accent = Color(0xFFA8C7FA),
            goButtonBg = Color(0xFFA8C7FA),
            goButtonInk = Color(0xFF062E6F),
            codeBg = Color(0xFF171717),
            codeInk = Color.White,
            inlineCodeBg = Color(0xFF282A2C),
        )
    } else {
        AiSkinColors(
            brandId = BrandId.GEMINI,
            brandTitle = "Gemini",
            bg = Color(0xFFFAF9F9),
            sidebarBg = Color.White,
            chromeBg = Color.White,
            text = Color(0xFF1F1F1F),
            text2 = Color(0xFF444746),
            text3 = Color(0x8C000000),
            activeRowBg = Color(0xFFE9EEF6),
            userBubbleBg = Color(0xFFF2F0F0),
            userBubbleText = Color(0xFF1F1F1F),
            userBubbleCorner = 24.dp,
            cardBg = Color(0xFFF0F4F9),
            cardInnerBg = Color.White,
            composerBg = Color.White,
            line = Color(0xFFC4C7C5),
            accent = Color(0xFF0B57D0),
            goButtonBg = Color(0xFF0B57D0),
            goButtonInk = Color.White,
            codeBg = Color(0xFF141414),
            codeInk = Color.White,
            inlineCodeBg = Color(0xFFF2F0F0),
        )
    }

    GeneratorId.CODEX_CHAT -> if (isDark) {
        AiSkinColors(
            brandId = BrandId.CODEX,
            brandTitle = "Codex",
            bg = Color.Black,
            sidebarBg = Color.Black,
            chromeBg = Color(0xFF0D0D0D),
            text = Color(0xFFEDEDED),
            text2 = Color(0xFFCDCDCD),
            text3 = Color(0xFFAFAFAF),
            activeRowBg = Color(0xFF303030),
            userBubbleBg = Color(0xFF303030),
            userBubbleText = Color(0xFFEDEDED),
            userBubbleCorner = 18.dp,
            cardBg = Color(0xFF171717),
            cardInnerBg = Color(0xFF262626),
            composerBg = Color(0xFF1F1F1F),
            line = Color(0x1AFFFFFF),
            accent = Color(0xFF48AAFF),
            goButtonBg = Color(0xFFEDEDED),
            goButtonInk = Color(0xFF0D0D0D),
            codeBg = Color(0xFF171717),
            codeInk = Color(0xFFEDEDED),
            inlineCodeBg = Color(0x1AFFFFFF),
        )
    } else {
        AiSkinColors(
            brandId = BrandId.CODEX,
            brandTitle = "Codex",
            bg = Color.White,
            sidebarBg = Color.White,
            chromeBg = Color(0xFFFAFAFA),
            text = Color(0xFF0D0D0D),
            text2 = Color(0xFF5D5D5D),
            text3 = Color(0xFF8F8F8F),
            activeRowBg = Color(0xFFF3F3F3),
            userBubbleBg = Color(0xFFF3F3F3),
            userBubbleText = Color(0xFF0D0D0D),
            userBubbleCorner = 18.dp,
            cardBg = Color(0xFFF9F9F9),
            cardInnerBg = Color.White,
            composerBg = Color.White,
            line = Color(0xFFE5E5E5),
            accent = Color(0xFF0169CC),
            goButtonBg = Color(0xFF0D0D0D),
            goButtonInk = Color.White,
            codeBg = Color(0xFFF9F9F9),
            codeInk = Color(0xFF0D0D0D),
            inlineCodeBg = Color(0x0D000000),
        )
    }

    else -> if (isDark) {
        AiSkinColors(
            brandId = BrandId.CHATGPT,
            brandTitle = "ChatGPT",
            bg = Color.Black,
            sidebarBg = Color.Black,
            chromeBg = Color.Black,
            text = Color(0xFFEDEDED),
            text2 = Color(0xFFCDCDCD),
            text3 = Color(0xFFAFAFAF),
            activeRowBg = Color(0x1AFFFFFF),
            userBubbleBg = Color(0xFF173E76),
            userBubbleText = Color(0xFFF6FAFE),
            userBubbleCorner = 22.dp,
            cardBg = Color(0xFF212121),
            cardInnerBg = Color(0xFF2C2C2C),
            composerBg = Color(0xFF1B1B1B),
            line = Color(0x26FFFFFF),
            accent = Color(0xFF2C67C5),
            goButtonBg = Color(0xFF2C67C5),
            goButtonInk = Color.White,
            codeBg = Color(0xFF303030),
            codeInk = Color(0xFFEDEDED),
            inlineCodeBg = Color(0xD1212121),
        )
    } else {
        AiSkinColors(
            brandId = BrandId.CHATGPT,
            brandTitle = "ChatGPT",
            bg = Color(0xFFFCFCFC),
            sidebarBg = Color(0xFFFCFCFC),
            chromeBg = Color(0xFFFCFCFC),
            text = Color(0xFF0D0D0D),
            text2 = Color(0xFF5D5D5D),
            text3 = Color(0xFF8F8F8F),
            activeRowBg = Color(0x0D000000),
            userBubbleBg = Color(0xFFE8F3FE),
            userBubbleText = Color(0xFF0C274A),
            userBubbleCorner = 22.dp,
            cardBg = Color.White,
            cardInnerBg = Color(0xFFF6F6F6),
            composerBg = Color.White,
            line = Color(0x1A000000),
            accent = Color(0xFF2C67C5),
            goButtonBg = Color(0xFF2C67C5),
            goButtonInk = Color.White,
            codeBg = Color(0xFFF3F3F3),
            codeInk = Color(0xFF0D0D0D),
            inlineCodeBg = Color(0xD1F3F3F3),
        )
    }
}

@Composable
fun FakeDetailCanvasDispatcher(
    project: FakeDetailProject,
    bitmaps: Map<String, Bitmap>,
    isExportFullLength: Boolean,
    isChinese: Boolean,
    onTargetClick: ((CanvasClickTarget) -> Unit)? = null,
) {
    when (val payload = project.payload) {
        is WeChatChatPayload -> WeChatChatCanvas(payload, project.display, bitmaps, isExportFullLength, isChinese, onTargetClick)
        is WeChatGroupChatPayload -> WeChatGroupChatCanvas(payload, project.display, bitmaps, isExportFullLength, isChinese, onTargetClick)
        is QqChatPayload -> QqChatCanvas(payload, project.display, bitmaps, isExportFullLength, isChinese, onTargetClick)
        is QqGroupChatPayload -> QqGroupChatCanvas(payload, project.display, bitmaps, isExportFullLength, isChinese, onTargetClick)
        is IMessageChatPayload -> IMessageChatCanvas(payload, project.display, bitmaps, isExportFullLength, isChinese, onTargetClick)
        is IMessageGroupChatPayload -> IMessageGroupChatCanvas(payload, project.display, bitmaps, isExportFullLength, isChinese, onTargetClick)
        is AiChatPayload -> AiChatCanvas(project.generatorId, payload, project.display, bitmaps, isExportFullLength, isChinese, onTargetClick)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiChatCanvas(
    generatorId: GeneratorId,
    payload: AiChatPayload,
    display: DisplaySettings,
    bitmaps: Map<String, Bitmap>,
    isExportFullLength: Boolean,
    isChinese: Boolean,
    onTargetClick: ((CanvasClickTarget) -> Unit)? = null,
) {
    val skin = aiSkinColors(generatorId, display.isDark)
    val uiFont = resolveCanvasFontFamily(display.fontFamily)
    val bodyFont = resolveCanvasFontFamily(display.fontFamily, preferSerif = skin.preferSerifBody)
    val isDesktop = display.viewport == ViewportMode.DESKTOP
    val isIos = display.viewport == ViewportMode.IOS
    val showSide = isDesktop && payload.showSidebar

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isExportFullLength) Modifier else Modifier.fillMaxSize())
            .background(skin.bg),
    ) {
        if (!isDesktop) {
            UniversalStatusBar(
                display = display,
                backgroundColor = skin.bg,
                contentColor = skin.text,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.StatusBar) } },
            )
        } else if (generatorId == GeneratorId.CODEX_CHAT) {
            CodexDesktopWindowBar(
                title = if (payload.screen == AiScreenMode.NEW) "" else payload.title,
                skin = skin,
                uiFont = uiFont,
                onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
            )
        }

        val shellMod = if (isExportFullLength) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth()
        Row(modifier = shellMod) {
            if (isDesktop && generatorId == GeneratorId.CODEX_CHAT) {
                CodexIconRail(skin = skin)
            }
            if (showSide) {
                AiDesktopSidebar(
                    generatorId = generatorId,
                    payload = payload,
                    skin = skin,
                    uiFont = uiFont,
                    bitmaps = bitmaps,
                    isDark = display.isDark,
                    isChinese = isChinese,
                    isExportFullLength = isExportFullLength,
                    onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(if (isExportFullLength) Modifier else Modifier.fillMaxHeight())
                    .background(skin.bg),
            ) {
                AiMainHeader(
                    generatorId = generatorId,
                    payload = payload,
                    isDesktop = isDesktop,
                    showSidebar = showSide,
                    skin = skin,
                    uiFont = uiFont,
                    onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
                )

                val bodyMod = if (isExportFullLength) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                }

                if (payload.screen == AiScreenMode.NEW) {
                    AiNewScreenBody(
                        generatorId = generatorId,
                        payload = payload,
                        isDesktop = isDesktop,
                        skin = skin,
                        uiFont = uiFont,
                        bodyFont = bodyFont,
                        isChinese = isChinese,
                        modifier = bodyMod,
                        onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.ProfileHeader) } },
                    )
                } else {
                    AiMessagesBody(
                        generatorId = generatorId,
                        payload = payload,
                        isDesktop = isDesktop,
                        skin = skin,
                        uiFont = uiFont,
                        bodyFont = bodyFont,
                        bitmaps = bitmaps,
                        isChinese = isChinese,
                        modifier = bodyMod,
                        onMessageClick = onTargetClick?.let { cb -> { id -> cb(CanvasClickTarget.Message(id)) } },
                    )
                }

                if (!display.hideFooter) {
                    AiComposerFooter(
                        generatorId = generatorId,
                        payload = payload,
                        isDesktop = isDesktop,
                        skin = skin,
                        uiFont = uiFont,
                        isChinese = isChinese,
                        onClick = onTargetClick?.let { cb -> { cb(CanvasClickTarget.Composer) } },
                    )
                    if (!isDesktop && generatorId == GeneratorId.CHATGPT_CHAT && display.showKeyboard) {
                        VirtualKeyboardOverlay(isIos = isIos, isDark = display.isDark)
                    } else if (!isDesktop) {
                        HomeIndicatorBar(isIos = isIos, isDark = display.isDark, backgroundColor = skin.bg)
                    }
                }
            }
        }
    }
}

@Composable
private fun CodexDesktopWindowBar(
    title: String,
    skin: AiSkinColors,
    uiFont: FontFamily,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(skin.chromeBg)
            .then(clickMod)
            .padding(horizontal = 14.dp),
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(Color(0xFFFF5F57)))
            Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(Color(0xFFFEBC2E)))
            Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(Color(0xFF28C840)))
            Spacer(modifier = Modifier.width(12.dp))
            FakeDetailIcon(FakeDetailUiIcon.CHEVRON_LEFT, skin.text3, 15.dp)
            FakeDetailIcon(FakeDetailUiIcon.CHEVRON_RIGHT, skin.text3, 15.dp)
        }
        if (title.isNotBlank()) {
            BasicText(
                text = title,
                style = TextStyle(color = skin.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 120.dp),
            )
        }
        FakeDetailIcon(
            icon = FakeDetailUiIcon.PLUS,
            tint = skin.text2,
            size = 17.dp,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
private fun CodexIconRail(skin: AiSkinColors) {
    Column(
        modifier = Modifier
            .width(44.dp)
            .fillMaxHeight()
            .background(skin.chromeBg)
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(skin.activeRowBg),
            contentAlignment = Alignment.Center,
        ) {
            BrandLogoGlyph(BrandId.CODEX, skin.text, 18.dp)
        }
        listOf(
            FakeDetailUiIcon.CHAT,
            FakeDetailUiIcon.CLOCK,
            FakeDetailUiIcon.SIDEBAR,
            FakeDetailUiIcon.MORE_HORIZ,
        ).forEach { icon ->
            FakeDetailIcon(icon, skin.text2, 17.dp)
        }
    }
}

@Composable
private fun AiDesktopSidebar(
    generatorId: GeneratorId,
    payload: AiChatPayload,
    skin: AiSkinColors,
    uiFont: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isDark: Boolean,
    isChinese: Boolean,
    isExportFullLength: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    val sideWidth = if (generatorId == GeneratorId.CHATGPT_CHAT) 260.dp else 248.dp

    Column(
        modifier = Modifier
            .width(sideWidth)
            .then(if (isExportFullLength) Modifier else Modifier.fillMaxHeight())
            .background(skin.sidebarBg)
            .border(0.5.dp, skin.line)
            .then(clickMod)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val logoTint = if (skin.brandId == BrandId.CHATGPT) skin.text else skin.accent
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrandLogoGlyph(skin.brandId, logoTint, 20.dp)
            BasicText(
                text = skin.brandTitle,
                style = TextStyle(color = skin.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = uiFont),
                modifier = Modifier.weight(1f),
            )
            FakeDetailIcon(FakeDetailUiIcon.SEARCH, skin.text3, 15.dp)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (payload.screen == AiScreenMode.NEW) skin.activeRowBg else Color.Transparent)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            FakeDetailIcon(FakeDetailUiIcon.NEW_CHAT, skin.text, 15.dp)
            BasicText(
                text = if (isChinese) "新建对话" else "New chat",
                style = TextStyle(color = skin.text, fontSize = 13.5.sp, fontFamily = uiFont),
            )
        }

        Column(
            modifier = if (isExportFullLength) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (payload.sidebarPinned.isNotEmpty()) {
                BasicText(
                    text = if (isChinese) "置顶" else "Pinned",
                    style = TextStyle(color = skin.text3, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                    modifier = Modifier.padding(top = 6.dp, start = 8.dp),
                )
                payload.sidebarPinned.take(6).forEach { item ->
                    BasicText(
                        text = item,
                        style = TextStyle(color = skin.text2, fontSize = 13.sp, fontFamily = uiFont),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (payload.sidebarProjects.isNotEmpty() && generatorId != GeneratorId.CODEX_CHAT) {
                BasicText(
                    text = if (isChinese) "项目" else "Projects",
                    style = TextStyle(color = skin.text3, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                    modifier = Modifier.padding(top = 6.dp, start = 8.dp),
                )
                payload.sidebarProjects.take(5).forEach { proj ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        FakeDetailIcon(FakeDetailUiIcon.FOLDER, skin.text2, 14.dp)
                        BasicText(
                            text = proj,
                            style = TextStyle(color = skin.text2, fontSize = 13.sp, fontFamily = uiFont),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            val recents = buildList {
                if (payload.screen == AiScreenMode.CHAT && payload.title.isNotBlank()) {
                    val currentLine = if (generatorId == GeneratorId.CODEX_CHAT && payload.projectName.isNotBlank()) {
                        "${payload.title} | ${payload.projectName}"
                    } else payload.title
                    add(currentLine)
                }
                payload.sidebarRecents.forEach { if (it != payload.title) add(it) }
            }.take(10)

            if (recents.isNotEmpty()) {
                BasicText(
                    text = if (isChinese) "最近" else "Recents",
                    style = TextStyle(color = skin.text3, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                    modifier = Modifier.padding(top = 6.dp, start = 8.dp),
                )
                recents.forEachIndexed { idx, row ->
                    val active = payload.screen == AiScreenMode.CHAT && idx == 0 && payload.title.isNotBlank()
                    val splitIdx = if (generatorId == GeneratorId.CODEX_CHAT) row.indexOf('|') else -1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) skin.activeRowBg else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val mainTitle = if (splitIdx > 0) row.substring(0, splitIdx).trim() else row
                        val projTag = if (splitIdx > 0) row.substring(splitIdx + 1).trim() else ""
                        BasicText(
                            text = mainTitle,
                            style = TextStyle(color = if (active) skin.text else skin.text2, fontSize = 13.sp, fontFamily = uiFont),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (projTag.isNotBlank()) {
                            BasicText(projTag, style = TextStyle(color = skin.text3, fontSize = 11.sp, fontFamily = uiFont))
                        }
                    }
                }
            }

            if (generatorId == GeneratorId.CODEX_CHAT && payload.sidebarProjects.isNotEmpty()) {
                BasicText(
                    text = if (isChinese) "项目" else "Projects",
                    style = TextStyle(color = skin.text3, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                    modifier = Modifier.padding(top = 6.dp, start = 8.dp),
                )
                payload.sidebarProjects.take(5).forEach { proj ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        FakeDetailIcon(FakeDetailUiIcon.FOLDER, skin.text2, 14.dp)
                        BasicText(
                            text = proj,
                            style = TextStyle(color = skin.text2, fontSize = 13.sp, fontFamily = uiFont),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (generatorId != GeneratorId.CODEX_CHAT) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CanvasAvatar(
                    spec = payload.accountAvatar,
                    name = payload.accountName,
                    bitmaps = bitmaps,
                    size = 26.dp,
                    shape = CircleShape,
                    isDark = isDark,
                    twoLetters = generatorId == GeneratorId.CHATGPT_CHAT,
                )
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = payload.accountName.ifBlank { "You" },
                        style = TextStyle(color = skin.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (payload.accountPlan.isNotBlank() && generatorId != GeneratorId.GEMINI_CHAT) {
                        BasicText(
                            text = payload.accountPlan,
                            style = TextStyle(color = skin.text2, fontSize = 11.sp, fontFamily = uiFont),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiMainHeader(
    generatorId: GeneratorId,
    payload: AiChatPayload,
    isDesktop: Boolean,
    showSidebar: Boolean,
    skin: AiSkinColors,
    uiFont: FontFamily,
    onClick: (() -> Unit)?,
) {
    if (isDesktop && generatorId == GeneratorId.CODEX_CHAT) return
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier

    if (!isDesktop && generatorId == GeneratorId.CODEX_CHAT) {
        if (payload.screen == AiScreenMode.NEW) return
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickMod)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                text = payload.title.ifBlank { "New chat" },
                style = TextStyle(color = skin.text, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = uiFont),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = listOf(payload.projectName, payload.deviceName).filter { it.isNotBlank() }.joinToString(" • ")
            if (sub.isNotBlank()) {
                BasicText(sub, style = TextStyle(color = skin.text3, fontSize = 12.sp, fontFamily = uiFont))
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(clickMod)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!isDesktop || !showSidebar) {
            val menuIcon = when {
                isDesktop -> FakeDetailUiIcon.SIDEBAR
                generatorId == GeneratorId.CHATGPT_CHAT || generatorId == GeneratorId.CODEX_CHAT -> FakeDetailUiIcon.TWO_BAR_MENU
                else -> FakeDetailUiIcon.MENU
            }
            FakeDetailIcon(menuIcon, skin.text2, 18.dp)
        }
        val titleText = when {
            generatorId == GeneratorId.GEMINI_CHAT -> {
                val model = payload.modelName.trim()
                if (model.isNotEmpty()) "Gemini  $model" else "Gemini"
            }
            payload.screen == AiScreenMode.NEW -> ""
            else -> payload.title.ifBlank { skin.brandTitle }
        }
        val showTitleChevron = when {
            generatorId == GeneratorId.GEMINI_CHAT -> payload.modelName.isNotBlank()
            else -> payload.screen != AiScreenMode.NEW
        }
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (titleText.isNotEmpty()) {
                BasicText(
                    text = titleText,
                    style = TextStyle(color = skin.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            if (showTitleChevron) {
                FakeDetailIcon(FakeDetailUiIcon.CHEVRON_DOWN, skin.text2, 14.dp)
            }
        }
        if (generatorId == GeneratorId.CLAUDE_CHAT && payload.screen == AiScreenMode.CHAT) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.8.dp, skin.line, RoundedCornerShape(8.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                FakeDetailIcon(FakeDetailUiIcon.SHARE, skin.text, 13.dp)
                BasicText("Share", style = TextStyle(color = skin.text, fontSize = 12.5.sp, fontFamily = uiFont))
            }
        } else {
            FakeDetailIcon(FakeDetailUiIcon.NEW_CHAT, skin.text2, 17.dp)
        }
    }
    if (generatorId == GeneratorId.CLAUDE_CHAT && payload.screen == AiScreenMode.CHAT) {
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(skin.line))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiNewScreenBody(
    generatorId: GeneratorId,
    payload: AiChatPayload,
    isDesktop: Boolean,
    skin: AiSkinColors,
    uiFont: FontFamily,
    bodyFont: FontFamily,
    isChinese: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    val defaultGreeting = when (generatorId) {
        GeneratorId.CLAUDE_CHAT -> if (isChinese) "今天我能帮你做什么？" else "How can I help you today?"
        GeneratorId.GEMINI_CHAT -> if (isChinese) "我们从哪里开始？" else "Where should we start?"
        GeneratorId.CODEX_CHAT -> if (isChinese) "今天想构建什么？" else "What should we build?"
        else -> if (isChinese) "我们从哪里开始？" else "Where should we begin?"
    }
    Box(
        modifier = modifier.then(clickMod).padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (generatorId != GeneratorId.CHATGPT_CHAT) {
                BrandLogoGlyph(skin.brandId, skin.accent, if (isDesktop) 38.dp else 32.dp)
            }
            BasicText(
                text = payload.greeting.ifBlank { defaultGreeting },
                style = TextStyle(
                    color = skin.text,
                    fontSize = if (isDesktop) 30.sp else 24.sp,
                    lineHeight = if (isDesktop) 38.sp else 30.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = bodyFont,
                    textAlign = TextAlign.Center,
                ),
            )
            if (generatorId == GeneratorId.CODEX_CHAT && payload.projectName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    FakeDetailIcon(FakeDetailUiIcon.FOLDER, skin.text3, 14.dp)
                    BasicText(
                        text = payload.projectName,
                        style = TextStyle(color = skin.text3, fontSize = 13.5.sp, fontFamily = uiFont),
                    )
                    FakeDetailIcon(FakeDetailUiIcon.CHEVRON_DOWN, skin.text3, 13.dp)
                }
            }
            if (generatorId == GeneratorId.CLAUDE_CHAT && payload.showQuickChips) {
                val chips = if (isChinese) listOf("写作", "学习", "编程", "职场规划", "随机灵感") else listOf("Write", "Learn", "Code", "Career chat", "Claude’s choice")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    chips.forEach { label ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(skin.activeRowBg)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            BasicText(label, style = TextStyle(color = skin.text2, fontSize = 13.sp, fontFamily = uiFont))
                        }
                    }
                }
            }
            if ((generatorId == GeneratorId.GEMINI_CHAT || generatorId == GeneratorId.CODEX_CHAT) && payload.suggestions.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    payload.suggestions.take(4).forEach { suggestion ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(skin.cardBg)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FakeDetailIcon(FakeDetailUiIcon.SPARKLES, skin.accent, 15.dp)
                            BasicText(
                                text = suggestion,
                                style = TextStyle(color = skin.text2, fontSize = 13.5.sp, fontFamily = uiFont),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiMessagesBody(
    generatorId: GeneratorId,
    payload: AiChatPayload,
    isDesktop: Boolean,
    skin: AiSkinColors,
    uiFont: FontFamily,
    bodyFont: FontFamily,
    bitmaps: Map<String, Bitmap>,
    isChinese: Boolean,
    modifier: Modifier = Modifier,
    onMessageClick: ((String) -> Unit)?,
) {
    val mdStyle = AiMarkdownStyle(
        textColor = skin.text,
        mutedColor = skin.text2,
        linkColor = skin.accent,
        inlineCodeBg = skin.inlineCodeBg,
        codeBlockBg = skin.codeBg,
        codeBlockInk = skin.codeInk,
        codeBlockBorder = skin.line,
        dividerColor = skin.line,
        bodyFont = bodyFont,
        bodySizeSp = if (isDesktop) 15.5f else 14.5f,
        lineHeightSp = if (isDesktop) 24f else 21.5f,
        codeCorner = if (generatorId == GeneratorId.GEMINI_CHAT) 20.dp else 12.dp,
    )

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = if (isDesktop) 740.dp else 460.dp)
                .fillMaxWidth()
                .padding(horizontal = if (isDesktop) 32.dp else 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            payload.messages.forEachIndexed { idx, msg ->
                val isLast = idx == payload.messages.lastIndex
                val clickMod = if (onMessageClick != null) {
                    Modifier.clickable(remember { MutableInteractionSource() }, null) { onMessageClick(msg.id) }
                } else Modifier

                if (msg.isUser) {
                    AiUserMessageRow(
                        generatorId = generatorId,
                        msg = msg,
                        showPromptActions = payload.showPromptActions && idx == payload.messages.indexOfLast { it.isUser },
                        skin = skin,
                        uiFont = uiFont,
                        bitmaps = bitmaps,
                        modifier = clickMod,
                    )
                } else {
                    val showBotActions = !(payload.answering && isLast) && (isLast || payload.messages.getOrNull(idx + 1)?.isUser == true)
                    AiAssistantMessageRow(
                        generatorId = generatorId,
                        msg = msg,
                        showActions = showBotActions,
                        mdStyle = mdStyle,
                        skin = skin,
                        uiFont = uiFont,
                        isChinese = isChinese,
                        modifier = clickMod,
                    )
                }
            }

            if (payload.answering) {
                val logoTint = if (skin.brandId == BrandId.CHATGPT) skin.text else skin.accent
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BrandLogoGlyph(skin.brandId, logoTint, 20.dp)
                    if (generatorId == GeneratorId.CODEX_CHAT) {
                        BasicText(if (isChinese) "思考中…" else "Thinking", style = TextStyle(color = skin.text3, fontSize = 13.5.sp, fontFamily = uiFont))
                    }
                }
            }

            if (generatorId == GeneratorId.CHATGPT_CHAT && payload.showHelpfulPrompt && !payload.answering && payload.messages.lastOrNull()?.isUser == false) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, skin.line, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BasicText(
                        text = if (isChinese) "目前为止这次对话有帮助吗？" else "Is this conversation helpful so far?",
                        style = TextStyle(color = skin.text2, fontSize = 13.sp, fontFamily = uiFont),
                    )
                    FakeDetailIcon(FakeDetailUiIcon.THUMB_UP, skin.text2, 14.dp)
                    FakeDetailIcon(FakeDetailUiIcon.THUMB_DOWN, skin.text2, 14.dp)
                }
            }

            if (generatorId == GeneratorId.CHATGPT_CHAT) {
                BasicText(
                    text = if (isChinese) "ChatGPT 可能会犯错，请核查重要信息。" else "ChatGPT can make mistakes. Check important info.",
                    style = TextStyle(color = skin.text3, fontSize = 11.5.sp, fontFamily = uiFont, textAlign = TextAlign.Center),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun AiUserMessageRow(
    generatorId: GeneratorId,
    msg: AiMessage,
    showPromptActions: Boolean,
    skin: AiSkinColors,
    uiFont: FontFamily,
    bitmaps: Map<String, Bitmap>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (generatorId == GeneratorId.CODEX_CHAT && msg.timeText.isNotBlank()) {
            BasicText(msg.timeText, style = TextStyle(color = skin.text3, fontSize = 12.sp, fontFamily = uiFont))
        }
        if (msg.kind == AiMessageKind.IMAGE) {
            val bmp = msg.imageId?.let { bitmaps[it] }
            Box(
                modifier = Modifier
                    .size(if (generatorId == GeneratorId.CHATGPT_CHAT) 92.dp else 148.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(skin.cardBg)
                    .border(0.8.dp, skin.line, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (bmp != null) {
                    Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    FakeDetailIcon(FakeDetailUiIcon.IMAGE, skin.text3, 28.dp)
                }
            }
        } else if (msg.kind == AiMessageKind.FILE) {
            val badgeColor = when (msg.fileKind) {
                AiFileKind.PDF -> Color(0xFFFF3B30)
                AiFileKind.DOC -> Color(0xFF0285FF)
                AiFileKind.SHEET -> Color(0xFF04B84C)
            }
            val typeLabel = msg.fileTypeLabel.ifBlank { FakeDetailTimeUtils.fileExtensionTag(msg.fileName) }
            Row(
                modifier = Modifier
                    .widthIn(min = 176.dp, max = 276.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(skin.cardBg)
                    .border(0.8.dp, skin.line, RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(badgeColor),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(typeLabel.take(3), style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                }
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = msg.fileName.ifBlank { "document.pdf" },
                        style = TextStyle(color = skin.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(typeLabel, style = TextStyle(color = skin.text2, fontSize = 11.5.sp, fontFamily = uiFont))
                }
            }
        }

        if (msg.text.isNotBlank()) {
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(skin.userBubbleCorner))
                    .background(skin.userBubbleBg)
                    .padding(horizontal = 15.dp, vertical = 10.dp),
            ) {
                BasicText(
                    text = msg.text,
                    style = TextStyle(color = skin.userBubbleText, fontSize = 14.5.sp, lineHeight = 21.sp, fontFamily = uiFont),
                )
            }
        }

        if (showPromptActions || (generatorId == GeneratorId.CLAUDE_CHAT && msg.timeText.isNotBlank())) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (msg.timeText.isNotBlank() && generatorId != GeneratorId.CODEX_CHAT) {
                    BasicText(msg.timeText, style = TextStyle(color = skin.text3, fontSize = 11.sp, fontFamily = uiFont))
                }
                if (showPromptActions) {
                    FakeDetailIcon(FakeDetailUiIcon.COPY, skin.text3, 13.dp)
                    FakeDetailIcon(FakeDetailUiIcon.EDIT, skin.text3, 13.dp)
                }
            }
        }
    }
}

@Composable
private fun AiAssistantMessageRow(
    generatorId: GeneratorId,
    msg: AiMessage,
    showActions: Boolean,
    mdStyle: AiMarkdownStyle,
    skin: AiSkinColors,
    uiFont: FontFamily,
    isChinese: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (generatorId == GeneratorId.CODEX_CHAT && msg.timeText.isNotBlank()) {
            BasicText(msg.timeText, style = TextStyle(color = skin.text3, fontSize = 12.sp, fontFamily = uiFont))
        }

        if (msg.note.isNotBlank() && generatorId != GeneratorId.CHATGPT_CHAT) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText(
                    text = msg.note,
                    style = TextStyle(color = skin.text2, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                )
                FakeDetailIcon(
                    icon = if (generatorId == GeneratorId.GEMINI_CHAT) FakeDetailUiIcon.CHEVRON_DOWN else FakeDetailUiIcon.CHEVRON_RIGHT,
                    tint = skin.text3,
                    size = 14.dp,
                )
            }
        }

        when (msg.kind) {
            AiMessageKind.ARTIFACT -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(skin.cardBg)
                        .border(0.8.dp, skin.line, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(7.dp)).background(skin.activeRowBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        FakeDetailIcon(FakeDetailUiIcon.FILE, skin.text2, 17.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = msg.fileName.ifBlank { "Untitled" },
                            style = TextStyle(color = skin.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        BasicText(
                            text = msg.fileTypeLabel.ifBlank { "Artifact" },
                            style = TextStyle(color = skin.text2, fontSize = 12.5.sp, fontFamily = uiFont),
                        )
                    }
                    FakeDetailIcon(FakeDetailUiIcon.ARROW_UP_RIGHT, skin.text2, 16.dp)
                }
            }

            AiMessageKind.CHANGES -> {
                val files = FakeDetailTimeUtils.parseCodexDiffFiles(msg.diffFilesText)
                val totalAdd = files.sumOf { it.additions }
                val totalDel = files.sumOf { it.deletions }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(skin.cardBg)
                        .border(0.8.dp, skin.line, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            val countLabel = if (isChinese) "已编辑 ${files.size} 个文件" else if (files.size == 1) "1 file edited" else "${files.size} files edited"
                            BasicText(countLabel, style = TextStyle(color = skin.text2, fontSize = 13.sp, fontFamily = uiFont))
                            BasicText("+$totalAdd", style = TextStyle(color = Color(0xFF1F8F3A), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace))
                            BasicText("-$totalDel", style = TextStyle(color = Color(0xFFE02E2A), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            BasicText(if (isChinese) "查看变更" else "Review", style = TextStyle(color = skin.text2, fontSize = 12.5.sp, fontFamily = uiFont))
                            FakeDetailIcon(FakeDetailUiIcon.ARROW_UP_RIGHT, skin.text2, 13.dp)
                        }
                    }
                    files.forEach { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(skin.cardInnerBg)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BasicText(
                                text = file.name,
                                style = TextStyle(color = skin.text, fontSize = 13.sp, fontFamily = FontFamily.Monospace),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            BasicText("+${file.additions}", style = TextStyle(color = Color(0xFF1F8F3A), fontSize = 12.sp, fontFamily = FontFamily.Monospace))
                            BasicText("-${file.deletions}", style = TextStyle(color = Color(0xFFE02E2A), fontSize = 12.sp, fontFamily = FontFamily.Monospace))
                        }
                    }
                }
            }

            AiMessageKind.APPROVAL -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(skin.cardBg)
                        .border(0.8.dp, skin.line, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FakeDetailIcon(FakeDetailUiIcon.TERMINAL, skin.text2, 14.dp)
                            BasicText(
                                text = if (isChinese) "允许 Codex 继续执行？" else "Allow Codex to continue?",
                                style = TextStyle(color = skin.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = uiFont),
                            )
                        }
                        FakeDetailIcon(
                            icon = if (msg.approved) FakeDetailUiIcon.CHECK else FakeDetailUiIcon.TRIANGLE_ALERT,
                            tint = if (msg.approved) Color(0xFF1F8F3A) else Color(0xFFE08A00),
                            size = 15.dp,
                        )
                    }
                    if (msg.text.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(skin.cardInnerBg)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            AiMarkdownContent(msg.text, mdStyle)
                        }
                    }
                    if (!msg.approved) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(skin.activeRowBg)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            BasicText(
                                text = if (isChinese) "批准执行" else "Approve",
                                style = TextStyle(color = skin.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = uiFont),
                            )
                        }
                    }
                }
            }

            else -> Unit
        }

        if (msg.kind != AiMessageKind.APPROVAL && msg.text.isNotBlank()) {
            AiMarkdownContent(msg.text, mdStyle)
        }

        if (showActions && msg.kind != AiMessageKind.APPROVAL) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                FakeDetailIcon(FakeDetailUiIcon.COPY, skin.text3, 14.dp)
                FakeDetailIcon(FakeDetailUiIcon.THUMB_UP, skin.text3, 14.dp)
                FakeDetailIcon(FakeDetailUiIcon.THUMB_DOWN, skin.text3, 14.dp)
                FakeDetailIcon(FakeDetailUiIcon.REFRESH, skin.text3, 14.dp)
                if (generatorId == GeneratorId.CLAUDE_CHAT && msg.timeText.isNotBlank()) {
                    BasicText(msg.timeText, style = TextStyle(color = skin.text3, fontSize = 11.sp, fontFamily = uiFont))
                }
            }
        }
    }
}

@Composable
private fun AiComposerFooter(
    generatorId: GeneratorId,
    payload: AiChatPayload,
    isDesktop: Boolean,
    skin: AiSkinColors,
    uiFont: FontFamily,
    isChinese: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickMod = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    val placeholder = when (generatorId) {
        GeneratorId.CLAUDE_CHAT -> if (isChinese) "给 Claude 发消息…" else "Write a message…"
        GeneratorId.GEMINI_CHAT -> if (isChinese) "问问 Gemini" else "Ask Gemini"
        GeneratorId.CODEX_CHAT -> if (isChinese) "输入任意任务…" else "Do anything. @ to use plugins"
        else -> if (isChinese) "向 ChatGPT 提问" else "Ask ChatGPT"
    }
    val goIcon = when {
        payload.answering && payload.screen == AiScreenMode.CHAT -> FakeDetailUiIcon.STOP
        payload.draft.isNotBlank() -> FakeDetailUiIcon.SEND_UP
        generatorId == GeneratorId.CHATGPT_CHAT -> FakeDetailUiIcon.VOICE_WAVE
        else -> FakeDetailUiIcon.SEND_UP
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickMod)
            .padding(horizontal = if (isDesktop) 28.dp else 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (generatorId == GeneratorId.CODEX_CHAT && isDesktop && payload.screen == AiScreenMode.NEW) {
                val tray = buildList {
                    payload.projectName.takeIf { it.isNotBlank() }?.let { add(FakeDetailUiIcon.FOLDER to it) }
                    payload.deviceName.takeIf { it.isNotBlank() }?.let { add(FakeDetailUiIcon.LAPTOP to it) }
                }
                if (tray.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                            .background(skin.activeRowBg)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        tray.forEach { (icon, label) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                FakeDetailIcon(icon, skin.text2, 13.dp)
                                BasicText(label, style = TextStyle(color = skin.text2, fontSize = 12.5.sp, fontFamily = uiFont))
                                FakeDetailIcon(FakeDetailUiIcon.CHEVRON_DOWN, skin.text2, 12.dp)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (generatorId == GeneratorId.CLAUDE_CHAT) 16.dp else 26.dp))
                    .background(skin.composerBg)
                    .border(1.dp, skin.line, RoundedCornerShape(if (generatorId == GeneratorId.CLAUDE_CHAT) 16.dp else 26.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText(
                    text = payload.draft.ifBlank { placeholder },
                    style = TextStyle(
                        color = if (payload.draft.isBlank()) skin.text3 else skin.text,
                        fontSize = 14.5.sp,
                        fontFamily = uiFont,
                    ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FakeDetailIcon(FakeDetailUiIcon.PLUS, skin.text2, 18.dp)
                    if (generatorId == GeneratorId.CHATGPT_CHAT && payload.showThinkPill && isDesktop) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(skin.activeRowBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            FakeDetailIcon(FakeDetailUiIcon.THINK, skin.text2, 13.dp)
                            BasicText(
                                text = if (isChinese) "思考" else "Think",
                                style = TextStyle(color = skin.text2, fontSize = 12.sp, fontFamily = uiFont),
                            )
                        }
                    }
                    if (generatorId == GeneratorId.CODEX_CHAT && payload.modelName.isNotBlank()) {
                        val effort = payload.effortLevel.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            BasicText(
                                text = "${payload.modelName}$effort",
                                style = TextStyle(color = skin.text2, fontSize = 12.sp, fontFamily = uiFont),
                            )
                            FakeDetailIcon(FakeDetailUiIcon.CHEVRON_DOWN, skin.text2, 12.dp)
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (generatorId == GeneratorId.GEMINI_CHAT && payload.modelName.isNotBlank() && isDesktop) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            BasicText(payload.modelName, style = TextStyle(color = skin.text2, fontSize = 12.5.sp, fontFamily = uiFont))
                            FakeDetailIcon(FakeDetailUiIcon.CHEVRON_DOWN, skin.text2, 12.dp)
                        }
                    }
                    if (generatorId == GeneratorId.CLAUDE_CHAT && payload.modelName.isNotBlank()) {
                        val tag = payload.modelTag.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                        BasicText("${payload.modelName}$tag", style = TextStyle(color = skin.text2, fontSize = 12.sp, fontFamily = uiFont))
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(skin.goButtonBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        FakeDetailIcon(
                            icon = goIcon,
                            tint = skin.goButtonInk,
                            size = if (goIcon == FakeDetailUiIcon.STOP) 12.dp else 15.dp,
                        )
                    }
                }
            }

            if ((generatorId == GeneratorId.CLAUDE_CHAT || generatorId == GeneratorId.GEMINI_CHAT) && payload.showDisclaimer) {
                val disc = if (generatorId == GeneratorId.CLAUDE_CHAT) {
                    if (isChinese) "Claude 是 AI，可能会犯错，请核对回复内容。" else "Claude is AI and can make mistakes. Please double-check responses."
                } else {
                    if (isChinese) "Gemini 是 AI，可能会犯错。" else "Gemini is AI and can make mistakes."
                }
                BasicText(
                    text = disc,
                    style = TextStyle(color = skin.text3, fontSize = 11.sp, fontFamily = uiFont, textAlign = TextAlign.Center),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
