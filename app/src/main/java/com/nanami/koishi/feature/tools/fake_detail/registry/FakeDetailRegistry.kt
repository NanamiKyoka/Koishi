package com.nanami.koishi.feature.tools.fake_detail.registry

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiFileKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiScreenMode
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarSpec
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarType
import com.nanami.koishi.feature.tools.fake_detail.core.model.BrandId
import com.nanami.koishi.feature.tools.fake_detail.core.model.DisplaySettings
import com.nanami.koishi.feature.tools.fake_detail.core.model.EditorCapability
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailCategory
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailProject
import com.nanami.koishi.feature.tools.fake_detail.core.model.GeneratorId
import com.nanami.koishi.feature.tools.fake_detail.core.model.GroupMember
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageDeliveryStatus
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageEntry
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageService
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
import com.nanami.koishi.feature.tools.fake_detail.core.model.TapbackItem
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatChatMode
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupMessageKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatMessage
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatMessageKind
import java.util.UUID

data class BrandSpec(
    val id: BrandId,
    val nameZh: String,
    val nameEn: String,
    val category: FakeDetailCategory,
    val accentColor: Color,
    val tintColor: Color,
    @DrawableRes val brandIconRes: Int,
    val tintBrandIcon: Boolean = false,
) {
    fun displayName(isChinese: Boolean): String = if (isChinese) nameZh else nameEn
}

data class GeneratorSpec(
    val id: GeneratorId,
    val brandId: BrandId,
    val category: FakeDetailCategory,
    val titleZh: String,
    val titleEn: String,
    val shortTabZh: String,
    val shortTabEn: String,
    val descZh: String,
    val descEn: String,
    val supportedViewports: List<ViewportMode>,
    val defaultViewport: ViewportMode,
    val capabilities: Set<EditorCapability>,
    val exportPrefix: String,
) {
    fun title(isChinese: Boolean): String = if (isChinese) titleZh else titleEn
    fun shortTab(isChinese: Boolean): String = if (isChinese) shortTabZh else shortTabEn
    fun description(isChinese: Boolean): String = if (isChinese) descZh else descEn
}

object FakeDetailRegistry {

    val brands: List<BrandSpec> = listOf(
        BrandSpec(
            id = BrandId.WECHAT,
            nameZh = "微信",
            nameEn = "WeChat",
            category = FakeDetailCategory.MESSAGING,
            accentColor = Color(0xFF07C160),
            tintColor = Color(0xFFE6F8EE),
            brandIconRes = R.drawable.ic_fake_detail_brand_wechat,
        ),
        BrandSpec(
            id = BrandId.QQ,
            nameZh = "QQ",
            nameEn = "QQ",
            category = FakeDetailCategory.MESSAGING,
            accentColor = Color(0xFF0099FF),
            tintColor = Color(0xFFE5F4FF),
            brandIconRes = R.drawable.ic_fake_detail_brand_qq,
        ),
        BrandSpec(
            id = BrandId.IMESSAGE,
            nameZh = "信息",
            nameEn = "iMessage",
            category = FakeDetailCategory.MESSAGING,
            accentColor = Color(0xFF34C759),
            tintColor = Color(0xFFE9F9ED),
            brandIconRes = R.drawable.ic_fake_detail_brand_imessage,
        ),
        BrandSpec(
            id = BrandId.CHATGPT,
            nameZh = "ChatGPT",
            nameEn = "ChatGPT",
            category = FakeDetailCategory.AI_TOOLS,
            accentColor = Color(0xFF10A37F),
            tintColor = Color(0xFFE6F5F1),
            brandIconRes = R.drawable.ic_fake_detail_brand_chatgpt,
            tintBrandIcon = true,
        ),
        BrandSpec(
            id = BrandId.CLAUDE,
            nameZh = "Claude",
            nameEn = "Claude",
            category = FakeDetailCategory.AI_TOOLS,
            accentColor = Color(0xFFD97757),
            tintColor = Color(0xFFFBF0EC),
            brandIconRes = R.drawable.ic_fake_detail_brand_claude,
        ),
        BrandSpec(
            id = BrandId.GEMINI,
            nameZh = "Gemini",
            nameEn = "Gemini",
            category = FakeDetailCategory.AI_TOOLS,
            accentColor = Color(0xFF1A73E8),
            tintColor = Color(0xFFE8F0FE),
            brandIconRes = R.drawable.ic_fake_detail_brand_gemini,
        ),
        BrandSpec(
            id = BrandId.CODEX,
            nameZh = "Codex",
            nameEn = "Codex",
            category = FakeDetailCategory.AI_TOOLS,
            accentColor = Color(0xFF1F2328),
            tintColor = Color(0xFFECEEF1),
            brandIconRes = R.drawable.ic_fake_detail_brand_codex,
        ),
    )

    private val imBaseCapabilities = setOf(
        EditorCapability.STATUS_BAR,
        EditorCapability.HIDE_FOOTER,
        EditorCapability.SCREEN_PRESETS,
        EditorCapability.FONT_SETTINGS,
    )

    private val aiBaseCapabilities = setOf(
        EditorCapability.STATUS_BAR,
        EditorCapability.HIDE_FOOTER,
        EditorCapability.SCREEN_PRESETS,
        EditorCapability.FONT_SETTINGS,
        EditorCapability.DESKTOP_SIDEBAR,
        EditorCapability.MARKDOWN_TOOLBAR,
    )

    val generators: List<GeneratorSpec> = listOf(
        GeneratorSpec(
            id = GeneratorId.WECHAT_CHAT,
            brandId = BrandId.WECHAT,
            category = FakeDetailCategory.MESSAGING,
            titleZh = "微信聊天",
            titleEn = "WeChat Chat",
            shortTabZh = "单/群聊",
            shortTabEn = "Chat",
            descZh = "支持单聊/群聊切换、语音条、图片、贴纸、时间与系统提示",
            descEn = "Single & group chat with voice, photos, stickers, timestamps and notices",
            supportedViewports = listOf(ViewportMode.IOS, ViewportMode.ANDROID),
            defaultViewport = ViewportMode.IOS,
            capabilities = imBaseCapabilities + EditorCapability.VIRTUAL_KEYBOARD,
            exportPrefix = "wechat_chat",
        ),
        GeneratorSpec(
            id = GeneratorId.WECHAT_GROUP_CHAT,
            brandId = BrandId.WECHAT,
            category = FakeDetailCategory.MESSAGING,
            titleZh = "微信群聊",
            titleEn = "WeChat Group Chat",
            shortTabZh = "高级群聊",
            shortTabEn = "Group Chat",
            descZh = "完整群聊与群信息页，支持视频、文件、位置、链接、聊天记录与拍一拍",
            descEn = "Full group chat & Chat Info screen with video, files, location, links and system events",
            supportedViewports = listOf(ViewportMode.IOS, ViewportMode.ANDROID),
            defaultViewport = ViewportMode.IOS,
            capabilities = imBaseCapabilities + EditorCapability.VIRTUAL_KEYBOARD,
            exportPrefix = "wechat_group",
        ),
        GeneratorSpec(
            id = GeneratorId.QQ_CHAT,
            brandId = BrandId.QQ,
            category = FakeDetailCategory.MESSAGING,
            titleZh = "QQ 聊天",
            titleEn = "QQ Chat",
            shortTabZh = "单聊",
            shortTabEn = "Chat",
            descZh = "支持在线状态、引用回复、通话记录、聊天记录卡、链接卡与撤回重新编辑",
            descEn = "Online status, reply quotes, calls, chat records, link cards and recalled messages",
            supportedViewports = listOf(ViewportMode.IOS, ViewportMode.ANDROID),
            defaultViewport = ViewportMode.IOS,
            capabilities = imBaseCapabilities,
            exportPrefix = "qq_chat",
        ),
        GeneratorSpec(
            id = GeneratorId.QQ_GROUP_CHAT,
            brandId = BrandId.QQ,
            category = FakeDetailCategory.MESSAGING,
            titleZh = "QQ 群聊",
            titleEn = "QQ Group Chat",
            shortTabZh = "群聊",
            shortTabEn = "Group Chat",
            descZh = "支持群主/管理员/头衔与等级标签、群投票、PK 投票、@提及与表情表态",
            descEn = "Member roles, levels & custom titles, group votes, PK polls, @mentions and reactions",
            supportedViewports = listOf(ViewportMode.IOS, ViewportMode.ANDROID),
            defaultViewport = ViewportMode.IOS,
            capabilities = imBaseCapabilities,
            exportPrefix = "qq_group",
        ),
        GeneratorSpec(
            id = GeneratorId.IMESSAGE_CHAT,
            brandId = BrandId.IMESSAGE,
            category = FakeDetailCategory.MESSAGING,
            titleZh = "iMessage 短信",
            titleEn = "iMessage Chat",
            shortTabZh = "单聊",
            shortTabEn = "Chat",
            descZh = "蓝绿气泡混排、已读/未送达回执、Tapback、线程回复、音乐卡与动态背景",
            descEn = "iMessage/RCS/SMS bubbles, receipts, Tapbacks, inline threads, Apple Music & backgrounds",
            supportedViewports = listOf(ViewportMode.IOS, ViewportMode.ANDROID),
            defaultViewport = ViewportMode.IOS,
            capabilities = imBaseCapabilities + EditorCapability.VIRTUAL_KEYBOARD,
            exportPrefix = "imessage_chat",
        ),
        GeneratorSpec(
            id = GeneratorId.IMESSAGE_GROUP_CHAT,
            brandId = BrandId.IMESSAGE,
            category = FakeDetailCategory.MESSAGING,
            titleZh = "iMessage 群聊",
            titleEn = "iMessage Group Chat",
            shortTabZh = "群聊",
            shortTabEn = "Group Chat",
            descZh = "iOS 群聊拼图头像、原生 Tapback、投票、定位、名片、撤回与正在输入状态",
            descEn = "iOS group avatars, Tapbacks, polls, locations, contacts, events and typing bubbles",
            supportedViewports = listOf(ViewportMode.IOS),
            defaultViewport = ViewportMode.IOS,
            capabilities = imBaseCapabilities + EditorCapability.VIRTUAL_KEYBOARD,
            exportPrefix = "imessage_group",
        ),
        GeneratorSpec(
            id = GeneratorId.CHATGPT_CHAT,
            brandId = BrandId.CHATGPT,
            category = FakeDetailCategory.AI_TOOLS,
            titleZh = "ChatGPT 对话",
            titleEn = "ChatGPT Chat",
            shortTabZh = "对话",
            shortTabEn = "Chat",
            descZh = "桌面/移动 6 视图、Markdown 表格与代码块、文件附件、Think 按钮与侧边栏",
            descEn = "Desktop & mobile views, Markdown tables & code, attachments, Think pill and sidebar",
            supportedViewports = listOf(ViewportMode.IOS, ViewportMode.ANDROID, ViewportMode.DESKTOP),
            defaultViewport = ViewportMode.IOS,
            capabilities = aiBaseCapabilities + EditorCapability.VIRTUAL_KEYBOARD,
            exportPrefix = "chatgpt",
        ),
        GeneratorSpec(
            id = GeneratorId.CLAUDE_CHAT,
            brandId = BrandId.CLAUDE,
            category = FakeDetailCategory.AI_TOOLS,
            titleZh = "Claude 对话",
            titleEn = "Claude Chat",
            shortTabZh = "对话",
            shortTabEn = "Chat",
            descZh = "衬线正文排版、Artifact 作品卡片、思考摘要行、快捷芯片与模型标签",
            descEn = "Serif replies, Artifact cards, thinking notes, quick chips, models and sidebar",
            supportedViewports = listOf(ViewportMode.IOS, ViewportMode.ANDROID, ViewportMode.DESKTOP),
            defaultViewport = ViewportMode.IOS,
            capabilities = aiBaseCapabilities,
            exportPrefix = "claude",
        ),
        GeneratorSpec(
            id = GeneratorId.GEMINI_CHAT,
            brandId = BrandId.GEMINI,
            category = FakeDetailCategory.AI_TOOLS,
            titleZh = "Gemini 对话",
            titleEn = "Gemini Chat",
            shortTabZh = "对话",
            shortTabEn = "Chat",
            descZh = "Google 圆润胶囊风、Show thinking 折叠头、推荐提示词、暗色代码块与模型切换",
            descEn = "Pill bubbles, Show thinking header, suggestions, dark code blocks and model picker",
            supportedViewports = listOf(ViewportMode.IOS, ViewportMode.ANDROID, ViewportMode.DESKTOP),
            defaultViewport = ViewportMode.IOS,
            capabilities = aiBaseCapabilities,
            exportPrefix = "gemini",
        ),
        GeneratorSpec(
            id = GeneratorId.CODEX_CHAT,
            brandId = BrandId.CODEX,
            category = FakeDetailCategory.AI_TOOLS,
            titleZh = "Codex 对话",
            titleEn = "Codex Chat",
            shortTabZh = "工作台",
            shortTabEn = "Chat",
            descZh = "macOS 窗口栏与图标轨、文件变更 Diff 统计卡、执行审批卡与推理强度",
            descEn = "macOS window & rail, file diff cards, approval cards, effort level & projects",
            supportedViewports = listOf(ViewportMode.IOS, ViewportMode.ANDROID, ViewportMode.DESKTOP),
            defaultViewport = ViewportMode.DESKTOP,
            capabilities = aiBaseCapabilities,
            exportPrefix = "codex",
        ),
    )

    fun brandOf(brandId: BrandId): BrandSpec = brands.first { it.id == brandId }

    fun specOf(generatorId: GeneratorId): GeneratorSpec = generators.first { it.id == generatorId }

    fun generatorsForBrand(brandId: BrandId): List<GeneratorSpec> =
        generators.filter { it.brandId == brandId }

    fun createDefaultProject(generatorId: GeneratorId, isChinese: Boolean): FakeDetailProject {
        val spec = specOf(generatorId)
        val payload = defaultPayload(generatorId, isChinese)
        return FakeDetailProject(
            id = "proj_${generatorId.name.lowercase()}_${UUID.randomUUID().toString().take(8)}",
            generatorId = generatorId,
            name = spec.title(isChinese),
            updatedAt = System.currentTimeMillis(),
            display = DisplaySettings(viewport = spec.defaultViewport),
            payload = payload,
        )
    }

    fun defaultPayload(generatorId: GeneratorId, isChinese: Boolean): FakeDetailPayload = when (generatorId) {
        GeneratorId.WECHAT_CHAT -> defaultWeChatChat(isChinese)
        GeneratorId.WECHAT_GROUP_CHAT -> defaultWeChatGroup(isChinese)
        GeneratorId.QQ_CHAT -> defaultQqChat(isChinese)
        GeneratorId.QQ_GROUP_CHAT -> defaultQqGroup(isChinese)
        GeneratorId.IMESSAGE_CHAT -> defaultIMessageChat(isChinese)
        GeneratorId.IMESSAGE_GROUP_CHAT -> defaultIMessageGroup(isChinese)
        GeneratorId.CHATGPT_CHAT -> defaultChatGpt(isChinese)
        GeneratorId.CLAUDE_CHAT -> defaultClaude(isChinese)
        GeneratorId.GEMINI_CHAT -> defaultGemini(isChinese)
        GeneratorId.CODEX_CHAT -> defaultCodex(isChinese)
    }

    private fun defaultWeChatChat(zh: Boolean) = WeChatChatPayload(
        mode = WeChatChatMode.SINGLE,
        chatName = if (zh) "林夏" else "Lily",
        memberCount = 9,
        showMemberNames = false,
        peerAvatar = AvatarSpec(type = AvatarType.ALPHABET, colorHex = "#6C9BD2"),
        selfAvatar = AvatarSpec(type = AvatarType.ALPHABET, colorHex = "#07C160"),
        members = listOf(
            GroupMember("mb_1", if (zh) "林夏" else "Lily", AvatarSpec(AvatarType.ALPHABET, "#6C9BD2")),
            GroupMember("mb_2", if (zh) "陈维" else "Chen Wei", AvatarSpec(AvatarType.ALPHABET, "#E57373")),
            GroupMember("mb_3", if (zh) "米娅" else "Mia", AvatarSpec(AvatarType.ALPHABET, "#81C784")),
        ),
        messages = listOf(
            WeChatMessage("m1", from = "me", kind = WeChatMessageKind.TIME, text = "10:24"),
            WeChatMessage(
                "m2",
                from = "friend",
                kind = WeChatMessageKind.TEXT,
                text = if (zh) "周六去徒步你来吗？🏞️" else "Are you coming on the hike on Saturday? 🏞️",
            ),
            WeChatMessage(
                "m3",
                from = "me",
                kind = WeChatMessageKind.TEXT,
                text = if (zh) "必须去！几点在哪集合？" else "Definitely! What time do we meet?",
            ),
            WeChatMessage("m4", from = "friend", kind = WeChatMessageKind.PHOTO, placeholderTone = 2),
            WeChatMessage(
                "m5",
                from = "me",
                kind = WeChatMessageKind.TEXT,
                text = if (zh) "这风景绝了 😍 那周六九点见" else "Wow, that view! 😍 See you at 9 then",
            ),
        ),
    )

    private fun defaultWeChatGroup(zh: Boolean) = WeChatGroupChatPayload(
        groupName = if (zh) "周末出游小分队" else "Hanging Out",
        memberCount = 9,
        showMemberNames = true,
        notice = if (zh) "周六早上 9 点在湖边集合 🚣" else "Meet at the lake at 9 am on Saturday 🚣",
        myName = if (zh) "凯文" else "Kevin",
        selfAvatar = AvatarSpec(AvatarType.ALPHABET, "#07C160"),
        members = listOf(
            GroupMember("mb_1", if (zh) "安娜" else "Anna", AvatarSpec(AvatarType.ALPHABET, "#F06292")),
            GroupMember("mb_2", if (zh) "陈默" else "James", AvatarSpec(AvatarType.ALPHABET, "#64B5F6")),
            GroupMember("mb_3", if (zh) "里奥" else "Leo", AvatarSpec(AvatarType.ALPHABET, "#FFB74D")),
        ),
        messages = listOf(
            WeChatGroupMessage("g1", kind = WeChatGroupMessageKind.TIME, text = if (zh) "周六 09:41" else "Saturday 9:41"),
            WeChatGroupMessage("g2", from = "mb_1", kind = WeChatGroupMessageKind.VOICE, voiceSeconds = 30, voiceUnread = true),
            WeChatGroupMessage(
                "g3",
                from = "mb_2",
                kind = WeChatGroupMessageKind.TEXT,
                text = if (zh) "我们具体去哪一段湖边？" else "Where should we go?",
            ),
            WeChatGroupMessage(
                "g4",
                from = "me",
                kind = WeChatGroupMessageKind.TEXT,
                text = if (zh) "一起出发！这趟肯定超好玩" else "Definitely coming together! This is going to be an awesome trip!",
                replyToId = "g3",
            ),
            WeChatGroupMessage("g5", from = "mb_3", kind = WeChatGroupMessageKind.PHOTO, placeholderTone = 3),
        ),
    )

    private fun defaultQqChat(zh: Boolean) = QqChatPayload(
        peerName = if (zh) "林夏" else "Lin Xia",
        peerAvatar = AvatarSpec(AvatarType.ALPHABET, "#FF8A65"),
        selfName = if (zh) "周宇" else "Zhou Yu",
        selfAvatar = AvatarSpec(AvatarType.ALPHABET, "#42A5F5"),
        onlineStatus = QqOnlineStatus.FIVE_G,
        unreadCount = "4",
        composerSlot = QqComposerSlot.MASK,
        messages = listOf(
            QqMessage("q1", kind = QqMessageKind.TIME, dayKind = QqDayKind.YESTERDAY, timeText = "21:44"),
            QqMessage("q2", from = "them", text = if (zh) "还没睡吗？" else "Are you still awake?"),
            QqMessage("q3", from = "me", text = if (zh) "刚准备睡，怎么啦？" else "Barely. Why?"),
            QqMessage(
                "q4",
                from = "them",
                text = if (zh) "夜市今晚开到十二点" else "The night market is open until midnight",
            ),
            QqMessage(
                "q5",
                from = "me",
                quoteText = if (zh) "夜市今晚开到十二点" else "The night market is open until midnight",
                quoteFrom = "them",
                quoteTime = "21:45",
                text = if (zh) "等我十分钟这就出门" else "Give me ten minutes",
            ),
            QqMessage("q6", from = "them", kind = QqMessageKind.VOICE, voiceDuration = "0:05"),
            QqMessage("q7", from = "me", kind = QqMessageKind.CALL, callState = QqCallState.ENDED, callDuration = "02:16"),
            QqMessage("q8", kind = QqMessageKind.TIME, dayKind = QqDayKind.TODAY, timeText = "15:40"),
            QqMessage(
                "q9",
                from = "them",
                text = if (zh) "你昨天吃了四串结果在公交上秒睡" else "You ate four skewers and fell asleep on the bus",
            ),
            QqMessage("q10", from = "me", text = if (zh) "那是我睡过最香的一觉" else "Best nap of my life"),
        ),
    )

    private fun defaultQqGroup(zh: Boolean) = QqGroupChatPayload(
        groupName = if (zh) "火锅委员会" else "Hotpot Committee",
        memberCount = "26",
        unreadCount = "7",
        showTags = true,
        composerSlot = QqComposerSlot.PACKET,
        selfMember = QqGroupMember(
            id = "me",
            name = if (zh) "周宇" else "Zhou Yu",
            avatar = AvatarSpec(AvatarType.ALPHABET, "#42A5F5"),
            level = "12",
            role = QqGroupRole.MEMBER,
        ),
        members = listOf(
            QqGroupMember(
                id = "u_1",
                name = if (zh) "陈默" else "Chen Mo",
                avatar = AvatarSpec(AvatarType.ALPHABET, "#FFB300"),
                level = "58",
                role = QqGroupRole.OWNER,
            ),
            QqGroupMember(
                id = "u_2",
                name = if (zh) "唐梨" else "Tang Li",
                avatar = AvatarSpec(AvatarType.ALPHABET, "#26A69A"),
                level = "45",
                role = QqGroupRole.ADMIN,
            ),
            QqGroupMember(
                id = "u_3",
                name = if (zh) "徐南" else "Xu Nan",
                avatar = AvatarSpec(AvatarType.ALPHABET, "#AB47BC"),
                level = "31",
                title = if (zh) "干饭专家" else "Rice expert",
                tagColor = QqTagColor.PURPLE,
            ),
            QqGroupMember(
                id = "u_4",
                name = if (zh) "何一" else "He Yi",
                avatar = AvatarSpec(AvatarType.ALPHABET, "#78909C"),
                level = "4",
            ),
        ),
        messages = listOf(
            QqGroupMessage("qg1", kind = QqGroupMessageKind.TIME, timeText = "18:20"),
            QqGroupMessage("qg2", from = "u_1", text = if (zh) "周五晚饭谁来拍板。" else "Friday. Somebody decide."),
            QqGroupMessage(
                "qg3",
                from = "u_1",
                kind = QqGroupMessageKind.VOTE,
                title = if (zh) "周五去吃什么？" else "Where do we eat?",
                lines = if (zh) "重庆火锅 | 12\n兰州拉面 | 5\n自己做饭 | 1" else "Hotpot | 12\nNoodles | 5\nSomeone cooks | 1",
                myVoteIndex = "1",
            ),
            QqGroupMessage(
                "qg4",
                from = "u_2",
                text = if (zh) "@陈默 第三个选项是你自己加的吧" else "@Chen Mo you added the third one yourself",
                reactions = "😂 6, 👍 2",
            ),
            QqGroupMessage("qg5", from = "me", text = if (zh) "其实我可以下厨" else "I could cook"),
            QqGroupMessage(
                "qg6",
                from = "u_3",
                quoteText = if (zh) "其实我可以下厨" else "I could cook",
                quoteFrom = "me",
                quoteTime = "18:24",
                text = if (zh) "上次的蛋炒饭我们还历历在目" else "We remember the rice",
            ),
            QqGroupMessage("qg7", from = "u_4", kind = QqGroupMessageKind.RECALL),
            QqGroupMessage("qg8", from = "me", text = if (zh) "那就火锅了！" else "Hotpot it is", reactions = "🎉 9"),
        ),
    )

    private fun defaultIMessageChat(zh: Boolean) = IMessageChatPayload(
        peerName = if (zh) "Alex" else "Alex",
        peerAvatar = AvatarSpec(AvatarType.ALPHABET, "#5E8BFF"),
        defaultService = IMessageService.IMESSAGE,
        encrypted = true,
        messages = listOf(
            IMessageEntry("im1", kind = IMessageMessageKind.NOTIFICATION, service = IMessageService.IMESSAGE),
            IMessageEntry("im2", kind = IMessageMessageKind.DATE, dateText = if (zh) "今天 09:41" else "Today 9:41 AM"),
            IMessageEntry(
                "im3",
                isSent = false,
                text = if (zh) "这趟旅行玩得怎么样？🌴" else "Hey! How was the trip? 🌴",
                timeText = "09:41",
            ),
            IMessageEntry(
                "im4",
                isSent = true,
                text = if (zh) "超棒，海边日落拍了好多照片！" else "Amazing! Got tons of sunset shots by the coast.",
                timeText = "09:42",
                reactionEmoji = "❤️",
            ),
            IMessageEntry(
                "im5",
                isSent = false,
                text = if (zh) "快发我看看，下回带我一起" else "Send them over! Count me in next time.",
                timeText = "09:44",
                replyToId = "im4",
            ),
            IMessageEntry(
                "im6",
                isSent = true,
                text = if (zh) "一言为定 🙌" else "Deal! 🙌",
                timeText = "09:46",
                status = IMessageDeliveryStatus.READ,
            ),
        ),
    )

    private fun defaultIMessageGroup(zh: Boolean) = IMessageGroupChatPayload(
        groupName = if (zh) "湖畔小屋小队" else "Lake House Crew",
        service = IMessageService.IMESSAGE,
        selfName = if (zh) "我" else "Me",
        members = listOf(
            GroupMember("mb_1", if (zh) "玛雅" else "Maya Patel", AvatarSpec(AvatarType.ALPHABET, "#FF6B6B")),
            GroupMember("mb_2", if (zh) "乔丹" else "Jordan Lee", AvatarSpec(AvatarType.ALPHABET, "#4ECDC4")),
            GroupMember("mb_3", if (zh) "山姆" else "Sam Rivera", AvatarSpec(AvatarType.ALPHABET, "#FFA94D")),
        ),
        messages = listOf(
            IMessageGroupMessage("ig1", kind = IMessageGroupKind.TIME, dayLabel = if (zh) "今天" else "Today", timeText = "09:41"),
            IMessageGroupMessage(
                "ig2",
                from = "mb_1",
                text = if (zh) "这周末去湖边木屋有谁报名？🏡" else "Who’s in for the lake house this weekend? 🏡",
            ),
            IMessageGroupMessage(
                "ig3",
                from = "mb_1",
                text = if (zh) "我可以开车接大家 🚗" else "I can drive 🚗",
                tapbacks = listOf(TapbackItem("heart", mine = true), TapbackItem("like", mine = false)),
            ),
            IMessageGroupMessage(
                "ig4",
                from = "mb_2",
                text = if (zh) "周六上午出发没问题！" else "Saturday morning works for me!",
                replyToId = "ig2",
            ),
            IMessageGroupMessage(
                "ig5",
                from = "me",
                text = if (zh) "算我一个，我负责带零食 🍿" else "Count me in. I’ll bring snacks 🍿",
                tapbacks = listOf(TapbackItem("haha", mine = false)),
            ),
        ),
    )

    private fun defaultChatGpt(zh: Boolean) = AiChatPayload(
        screen = AiScreenMode.CHAT,
        title = if (zh) "里斯本周末两日游" else "Weekend trip to Lisbon",
        greeting = if (zh) "我们从哪里开始？" else "Where should we begin?",
        showSidebar = true,
        showThinkPill = true,
        accountName = "Alex Morgan",
        accountPlan = "Plus",
        sidebarProjects = if (zh) listOf("旅行计划", "工作笔记") else listOf("Travel plans", "Work notes"),
        sidebarRecents = if (zh) {
            listOf("Python 列表排序技巧", "给房东的续租邮件", "一周备餐食谱", "通俗解释黑洞", "简历要点润色")
        } else {
            listOf("Python list sorting", "Email to the landlord", "Meal prep for the week", "Explain black holes simply", "Resume bullet points")
        },
        messages = listOf(
            AiMessage(
                id = "c1",
                isUser = true,
                kind = AiMessageKind.FILE,
                fileName = "trip-budget.pdf",
                fileKind = AiFileKind.PDF,
                text = if (zh) "这是我们的预算表，帮我规划一份适合两人的里斯本两日行程。" else "Here is our budget. Plan a 2-day Lisbon trip for two that fits it.",
            ),
            AiMessage(
                id = "c2",
                isUser = false,
                text = if (zh) {
                    """## 里斯本两日精选

**€400** 预算完全够用，行程安排如下：

| 日期 | 上午 | 傍晚 |
|---|---|---|
| 周六 | 阿尔法玛老城与圣乔治城堡 | 巴洛阿尔托法朵晚餐 |
| 周日 | 贝伦塔与百年蛋挞店 | 格拉萨观景台日落 |

- **住宿**：拜萨区精品民宿，约 €90/晚
- **交通**：每人一张 24 小时公共交通通票"""
                } else {
                    """## Lisbon in 2 days

Your budget of **€400** works well. Here is a simple plan:

| Day | Morning | Evening |
|---|---|---|
| Saturday | Alfama and the castle | Fado dinner in Bairro Alto |
| Sunday | Belém Tower and pastéis de nata | Sunset at Miradouro da Graça |

- **Stay:** a guesthouse in Baixa, about €90 a night
- **Getting around:** a 24-hour transit card each"""
                },
            ),
            AiMessage(
                id = "c3",
                isUser = true,
                text = if (zh) "每天大概需要预留多少花费？" else "How much should we set aside per day?",
            ),
            AiMessage(
                id = "c4",
                isUser = false,
                text = if (zh) {
                    """两人每天大约 **€110**：

1. 餐饮与咖啡：€60
2. 景点与门票：€35
3. 交通与其他：€15

预算里还足够留出一顿精致晚餐。"""
                } else {
                    """About **€110 a day** for the two of you:

1. Food and coffee: €60
2. Sights and tickets: €35
3. Transit and extras: €15

That leaves room in the budget for one nice dinner."""
                },
            ),
        ),
    )

    private fun defaultClaude(zh: Boolean) = AiChatPayload(
        screen = AiScreenMode.CHAT,
        title = if (zh) "里斯本周末两日游" else "Weekend trip to Lisbon",
        greeting = if (zh) "又见面了，Alex" else "Back at it, Alex",
        showQuickChips = true,
        showSidebar = true,
        showDisclaimer = true,
        modelName = "Opus 4.5",
        modelTag = "Extra",
        accountName = "Alex Morgan",
        accountPlan = "Pro plan",
        sidebarPinned = if (zh) listOf("旅行计划") else listOf("Travel plans"),
        sidebarRecents = if (zh) {
            listOf("Python 列表排序", "给房东的邮件", "一周备餐清单", "通俗解释黑洞")
        } else {
            listOf("Python list sorting", "Email to the landlord", "Meal prep for the week", "Explain black holes simply")
        },
        messages = listOf(
            AiMessage(
                id = "cl1",
                isUser = true,
                kind = AiMessageKind.FILE,
                fileName = "trip-budget.pdf",
                text = if (zh) "这是我们的预算，请帮忙规划一份两日行程。" else "Here is our budget. Plan a 2-day Lisbon trip for two that fits it.",
                timeText = if (zh) "2 分钟前" else "2 minutes ago",
            ),
            AiMessage(
                id = "cl2",
                isUser = false,
                note = if (zh) "已阅读预算表并规划两日行程" else "Read the budget, planned two days",
                text = if (zh) {
                    """## 里斯本两日游

**€400** 预算很充裕，推荐这样安排：

| 日期 | 上午 | 傍晚 |
|---|---|---|
| 周六 | 阿尔法玛老城与城堡 | 巴洛阿尔托晚餐 |
| 周日 | 贝伦塔与葡式蛋挞 | 格拉萨日落观景台 |

- **住宿**：拜萨区民宿，约 €90/晚
- **交通**：24 小时交通通票"""
                } else {
                    """## Lisbon in 2 days

Your budget of **€400** works well. Here is a simple plan:

| Day | Morning | Evening |
|---|---|---|
| Saturday | Alfama and the castle | Fado dinner in Bairro Alto |
| Sunday | Belém Tower and pastéis de nata | Sunset at Miradouro da Graça |

- **Stay:** a guesthouse in Baixa, about €90 a night
- **Getting around:** a 24-hour transit card each"""
                },
            ),
            AiMessage(
                id = "cl3",
                isUser = true,
                text = if (zh) "能帮我整理成一页行程单吗？" else "Can you turn it into a one-page itinerary?",
                timeText = if (zh) "刚刚" else "just now",
            ),
            AiMessage(
                id = "cl4",
                isUser = false,
                kind = AiMessageKind.ARTIFACT,
                fileName = if (zh) "里斯本周末行程单" else "Lisbon weekend itinerary",
                fileTypeLabel = if (zh) "文档 · MD" else "Document · MD",
                text = if (zh) "行程单已生成，包含具体时间、地址，并为晚餐留好了预算。" else "Here is your itinerary, with the times, the addresses and room in the budget for one nice dinner.",
            ),
        ),
    )

    private fun defaultGemini(zh: Boolean) = AiChatPayload(
        screen = AiScreenMode.CHAT,
        title = if (zh) "京都周末赏樱计划" else "Kyoto weekend plan",
        greeting = if (zh) "今天想从哪开始？" else "Where should we start?",
        suggestions = if (zh) {
            listOf("规划一次轻松的周末旅行", "帮我润色求职自荐信", "用通俗的话解释一个概念")
        } else {
            listOf("Plan a weekend trip", "Help me write a cover letter", "Explain a topic simply")
        },
        modelName = "Auto",
        showSidebar = true,
        showDisclaimer = true,
        accountName = "Alex Morgan",
        sidebarRecents = if (zh) {
            listOf("一周备餐灵感", "通俗讲透黑洞", "设计岗位求职信", "Python 排序技巧")
        } else {
            listOf("Weekly meal prep ideas", "Explain black holes simply", "Cover letter for a design job", "Python list sorting")
        },
        messages = listOf(
            AiMessage(
                id = "gm1",
                isUser = true,
                text = if (zh) "帮我规划一份 4 月两人的京都慢节奏两日行程。" else "Plan a relaxed 2-day trip to Kyoto in April for two people.",
            ),
            AiMessage(
                id = "gm2",
                isUser = false,
                note = if (zh) "显示思考过程" else "Show thinking",
                text = if (zh) {
                    """## 京都两日漫游

4 月正值樱花季，建议早起错峰出发。

| 日期 | 上午 | 下午 |
|---|---|---|
| 周六 | 伏见稻荷大社 | 祇园与八坂神社 |
| 周日 | 岚山竹林小径 | 哲学之道 |

- **住宿**：祇园附近传统町屋
- **交通**：准备一张 ICOCA 交通卡"""
                } else {
                    """## Kyoto in two days

April is cherry blossom season, so start early to beat the crowds.

| Day | Morning | Afternoon |
|---|---|---|
| Saturday | Fushimi Inari | Gion and Yasaka Shrine |
| Sunday | Arashiyama bamboo grove | Philosopher's Path |

- **Stay:** a ryokan near Gion
- **Getting around:** an ICOCA card for buses and trains"""
                },
            ),
            AiMessage(
                id = "gm3",
                isUser = true,
                text = if (zh) "写个简短的 Python 脚本平摊预算吧？" else "Can you write a quick Python script to split our budget?",
            ),
            AiMessage(
                id = "gm4",
                isUser = false,
                text = if (zh) {
                    """这是一个简洁的预算平摊脚本：

```python
def split_budget(total, people=2):
    share = total / people
    return round(share, 2)

print(split_budget(800))
```

输出结果是 **400.0**，即每人的分摊金额。"""
                } else {
                    """Here is a simple script:

```python
def split_budget(total, people=2):
    share = total / people
    return round(share, 2)

print(split_budget(800))
```

It prints **400.0**, the share for each of you."""
                },
            ),
        ),
    )

    private fun defaultCodex(zh: Boolean) = AiChatPayload(
        screen = AiScreenMode.CHAT,
        title = if (zh) "修复仪表盘加载态闪烁" else "Fix dashboard loading state",
        projectName = "dashboard",
        deviceName = "MacBook Pro",
        greeting = if (zh) "今天想构建什么？" else "What should we build?",
        suggestions = if (zh) {
            listOf("审查当前打开的 PR", "排查 CI 日志中的偶发失败测试", "整理本周发布日志")
        } else {
            listOf("Review the open pull request", "Find flaky tests in the CI log", "Write release notes for this week")
        },
        showSidebar = true,
        modelName = "6.2 Sol",
        effortLevel = if (zh) "中等" else "Medium",
        sidebarPinned = if (zh) listOf("发布检查清单") else listOf("Release checklist"),
        sidebarRecents = if (zh) {
            listOf("重构评审流程 | dashboard", "新增统计摘要面板 | dashboard", "优化视频导出体积 | ios-app", "修复圆角裁剪 | web")
        } else {
            listOf("Refactor review workflow | dashboard", "Add summary panel | dashboard", "Optimize video size | ios-app", "Fix corner radii | web")
        },
        sidebarProjects = listOf("dashboard", "ios-app", "web"),
        messages = listOf(
            AiMessage(
                id = "cx1",
                isUser = true,
                text = if (zh) "请求还在加载时，仪表盘会闪现“暂无数据”。请修复加载态并顺手整理空状态。" else "The dashboard flashes “No data yet” while the request is still loading. Fix the loading state and clean up the empty state.",
            ),
            AiMessage(
                id = "cx2",
                isUser = false,
                note = if (zh) "已工作 2m 30s" else "Worked for 2m 30s",
                timeText = "9:04 AM",
                text = if (zh) {
                    """已完成修复——原先接口尚未返回时就落入了空态分支，导致页面短暂闪现“暂无数据”。

- `first_run.tsx` 现已区分 **loading**、**error**、**empty** 与 **loaded** 四种状态
- `hero.tsx` 统一了加载与空态文案

本地启动开发服逐一验证通过。"""
                } else {
                    """Done — the dashboard showed the empty state before the API request had finished, so people briefly saw “No data yet” while results were still loading.

- `first_run.tsx` now keeps the **loading**, **error**, **empty** and **loaded** states apart
- `hero.tsx` uses the same copy for loading and empty

I ran the dev server and checked each state locally."""
                },
            ),
            AiMessage(
                id = "cx3",
                isUser = false,
                kind = AiMessageKind.CHANGES,
                diffFilesText = "first_run.tsx +23 -16\nhero.tsx +6 -8",
            ),
            AiMessage(
                id = "cx4",
                isUser = true,
                text = if (zh) "很棒，补一下测试。" else "Looks great, add tests.",
            ),
            AiMessage(
                id = "cx5",
                isUser = false,
                kind = AiMessageKind.APPROVAL,
                note = if (zh) "已工作 1m 12s" else "Worked for 1m 12s",
                text = if (zh) "运行 `npm test` 验证新的加载态与空态测试用例。" else "Run `npm test` to check the new loading and empty states.",
                approved = false,
            ),
        ),
    )
}
