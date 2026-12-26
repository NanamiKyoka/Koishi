package com.nanami.koishi.feature.tools.fake_detail.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class FakeDetailCategory {
    ALL,
    MESSAGING,
    AI_TOOLS,
}

@Serializable
enum class BrandId {
    WECHAT,
    QQ,
    IMESSAGE,
    CHATGPT,
    CLAUDE,
    GEMINI,
    CODEX,
}

@Serializable
enum class GeneratorId {
    WECHAT_CHAT,
    WECHAT_GROUP_CHAT,
    QQ_CHAT,
    QQ_GROUP_CHAT,
    IMESSAGE_CHAT,
    IMESSAGE_GROUP_CHAT,
    CHATGPT_CHAT,
    CLAUDE_CHAT,
    GEMINI_CHAT,
    CODEX_CHAT,
}

enum class EditorCapability {
    STATUS_BAR,
    HIDE_FOOTER,
    VIRTUAL_KEYBOARD,
    SCREEN_PRESETS,
    FONT_SETTINGS,
    DESKTOP_SIDEBAR,
    MARKDOWN_TOOLBAR,
}

@Serializable
data class FakeDetailProject(
    val id: String,
    val generatorId: GeneratorId,
    val name: String,
    val updatedAt: Long = 0L,
    val display: DisplaySettings = DisplaySettings(),
    val payload: FakeDetailPayload,
)

@Serializable
data class FakeDetailStorageData(
    val projects: List<FakeDetailProject> = emptyList(),
    val activeProjectIds: Map<String, String> = emptyMap(),
    val lastGeneratorId: GeneratorId? = null,
)
