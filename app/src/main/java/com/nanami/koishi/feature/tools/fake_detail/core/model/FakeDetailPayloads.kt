package com.nanami.koishi.feature.tools.fake_detail.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface FakeDetailPayload {
    fun referencedMediaIds(): Set<String>
}

@Serializable
data class GroupMember(
    val id: String,
    val name: String,
    val avatar: AvatarSpec = AvatarSpec(),
)

@Serializable
enum class WeChatChatMode {
    SINGLE,
    GROUP,
}

@Serializable
enum class WeChatMessageKind {
    TEXT,
    PHOTO,
    VOICE,
    STICKER,
    TIME,
    NOTICE,
}

@Serializable
data class WeChatMessage(
    val id: String,
    val from: String = "me",
    val kind: WeChatMessageKind = WeChatMessageKind.TEXT,
    val text: String = "",
    val imageId: String? = null,
    val placeholderTone: Int = 0,
    val voiceSeconds: Int = 8,
)

@Serializable
@SerialName("wechat_chat")
data class WeChatChatPayload(
    val mode: WeChatChatMode = WeChatChatMode.SINGLE,
    val chatName: String = "Lily",
    val memberCount: Int = 9,
    val showMemberNames: Boolean = false,
    val peerAvatar: AvatarSpec = AvatarSpec(),
    val selfAvatar: AvatarSpec = AvatarSpec(),
    val members: List<GroupMember> = emptyList(),
    val messages: List<WeChatMessage> = emptyList(),
) : FakeDetailPayload {
    override fun referencedMediaIds(): Set<String> = buildSet {
        peerAvatar.imageId?.let(::add)
        selfAvatar.imageId?.let(::add)
        members.forEach { it.avatar.imageId?.let(::add) }
        messages.forEach { it.imageId?.let(::add) }
    }
}

@Serializable
enum class WeChatGroupScreen {
    CHAT,
    INFO,
}

@Serializable
enum class WeChatGroupMessageKind {
    TEXT,
    PHOTO,
    VIDEO,
    VOICE,
    STICKER,
    FILE,
    LOCATION,
    LINK,
    HISTORY,
    SYSTEM,
    TIME,
}

@Serializable
enum class WeChatSystemAction {
    INVITED,
    QR,
    REMOVED,
    RENAMED,
    RECALLED,
    PATTED,
    OWNER,
    CUSTOM,
}

@Serializable
data class WeChatGroupMessage(
    val id: String,
    val from: String = "me",
    val kind: WeChatGroupMessageKind = WeChatGroupMessageKind.TEXT,
    val text: String = "",
    val imageId: String? = null,
    val placeholderTone: Int = 0,
    val voiceSeconds: Int = 8,
    val voiceUnread: Boolean = false,
    val videoDuration: String = "0:15",
    val fileName: String = "",
    val fileSize: String = "",
    val title: String = "",
    val desc: String = "",
    val source: String = "",
    val place: String = "",
    val address: String = "",
    val lines: String = "",
    val systemAction: WeChatSystemAction = WeChatSystemAction.INVITED,
    val systemActor: String = "me",
    val systemTarget: String = "",
    val replyToId: String = "",
)

@Serializable
@SerialName("wechat_group_chat")
data class WeChatGroupChatPayload(
    val groupName: String = "周末出游群",
    val memberCount: Int = 9,
    val showMemberNames: Boolean = true,
    val screen: WeChatGroupScreen = WeChatGroupScreen.CHAT,
    val notice: String = "",
    val remarks: String = "",
    val myAlias: String = "",
    val muteNotifications: Boolean = false,
    val stickyOnTop: Boolean = false,
    val saveToContacts: Boolean = true,
    val myName: String = "Kevin",
    val selfAvatar: AvatarSpec = AvatarSpec(),
    val members: List<GroupMember> = emptyList(),
    val messages: List<WeChatGroupMessage> = emptyList(),
) : FakeDetailPayload {
    override fun referencedMediaIds(): Set<String> = buildSet {
        selfAvatar.imageId?.let(::add)
        members.forEach { it.avatar.imageId?.let(::add) }
        messages.forEach { it.imageId?.let(::add) }
    }
}

@Serializable
enum class QqOnlineStatus {
    ONLINE,
    FIVE_G,
    FOUR_G,
    WIFI,
    TYPING,
    CUSTOM,
    NONE,
}

@Serializable
enum class QqComposerSlot {
    MASK,
    PACKET,
    NONE,
}

@Serializable
enum class QqCallState {
    ENDED,
    UNANSWERED,
    DECLINED,
}

@Serializable
enum class QqDayKind {
    TODAY,
    YESTERDAY,
    MON,
    TUE,
    WED,
    THU,
    FRI,
    SAT,
    SUN,
    DATE,
}

@Serializable
enum class QqMessageKind {
    TEXT,
    PHOTO,
    STICKER,
    VOICE,
    CALL,
    RECORD,
    LINK,
    TIME,
    RECALL,
    NOTE,
}

@Serializable
data class QqMessage(
    val id: String,
    val from: String = "me",
    val kind: QqMessageKind = QqMessageKind.TEXT,
    val text: String = "",
    val quoteText: String = "",
    val quoteFrom: String = "them",
    val quoteTime: String = "",
    val imageId: String? = null,
    val imageAspectRatio: Float = 1.2f,
    val voiceDuration: String = "0:05",
    val voicePlaying: Boolean = false,
    val callState: QqCallState = QqCallState.ENDED,
    val callDuration: String = "02:16",
    val title: String = "",
    val lines: String = "",
    val subtitle: String = "",
    val buttonText: String = "",
    val source: String = "",
    val recallCanEdit: Boolean = false,
    val noteLinkText: String = "",
    val dayKind: QqDayKind = QqDayKind.TODAY,
    val customDate: String = "",
    val timeText: String = "15:40",
)

@Serializable
@SerialName("qq_chat")
data class QqChatPayload(
    val peerName: String = "林夏",
    val peerAvatar: AvatarSpec = AvatarSpec(type = AvatarType.ALPHABET, colorHex = "#FF8A65"),
    val selfName: String = "周宇",
    val selfAvatar: AvatarSpec = AvatarSpec(type = AvatarType.ALPHABET, colorHex = "#42A5F5"),
    val backgroundImageId: String? = null,
    val onlineStatus: QqOnlineStatus = QqOnlineStatus.FIVE_G,
    val customStatusText: String = "",
    val unreadCount: String = "4",
    val earMode: Boolean = false,
    val draftText: String = "",
    val composerSlot: QqComposerSlot = QqComposerSlot.MASK,
    val messages: List<QqMessage> = emptyList(),
) : FakeDetailPayload {
    override fun referencedMediaIds(): Set<String> = buildSet {
        peerAvatar.imageId?.let(::add)
        selfAvatar.imageId?.let(::add)
        backgroundImageId?.let(::add)
        messages.forEach { it.imageId?.let(::add) }
    }
}

@Serializable
enum class QqGroupRole {
    MEMBER,
    ADMIN,
    OWNER,
}

@Serializable
enum class QqTagColor {
    AUTO,
    GREY,
    PURPLE,
    TEAL,
    YELLOW,
}

@Serializable
data class QqGroupMember(
    val id: String,
    val name: String,
    val avatar: AvatarSpec = AvatarSpec(type = AvatarType.ALPHABET, colorHex = "#5C6BC0"),
    val level: String = "",
    val role: QqGroupRole = QqGroupRole.MEMBER,
    val title: String = "",
    val tagColor: QqTagColor = QqTagColor.AUTO,
    val isBot: Boolean = false,
)

@Serializable
enum class QqGroupMessageKind {
    TEXT,
    PHOTO,
    STICKER,
    VOICE,
    VOTE,
    PK,
    RECORD,
    LINK,
    CALL,
    JOINED,
    RECALL,
    TIME,
    NOTE,
}

@Serializable
data class QqGroupMessage(
    val id: String,
    val from: String = "me",
    val kind: QqGroupMessageKind = QqGroupMessageKind.TEXT,
    val text: String = "",
    val quoteText: String = "",
    val quoteFrom: String = "me",
    val quoteTime: String = "",
    val imageId: String? = null,
    val imageAspectRatio: Float = 1.2f,
    val voiceDuration: String = "0:05",
    val voicePlaying: Boolean = false,
    val title: String = "",
    val lines: String = "",
    val subtitle: String = "",
    val buttonText: String = "",
    val source: String = "",
    val pkSide1: String = "",
    val pkSide2: String = "",
    val pkVotes1: String = "",
    val pkVotes2: String = "",
    val myVoteIndex: String = "0",
    val voteDaysLeft: String = "",
    val reactions: String = "",
    val recallCanEdit: Boolean = false,
    val noteLinkText: String = "",
    val dayKind: QqDayKind = QqDayKind.TODAY,
    val customDate: String = "",
    val timeText: String = "18:20",
)

@Serializable
@SerialName("qq_group_chat")
data class QqGroupChatPayload(
    val groupName: String = "火锅委员会",
    val memberCount: String = "26",
    val unreadCount: String = "7",
    val showTags: Boolean = true,
    val showScrollDown: Boolean = false,
    val draftText: String = "",
    val composerSlot: QqComposerSlot = QqComposerSlot.PACKET,
    val backgroundImageId: String? = null,
    val selfMember: QqGroupMember = QqGroupMember(
        id = "me",
        name = "周宇",
        level = "12",
        avatar = AvatarSpec(type = AvatarType.ALPHABET, colorHex = "#42A5F5"),
    ),
    val members: List<QqGroupMember> = emptyList(),
    val messages: List<QqGroupMessage> = emptyList(),
) : FakeDetailPayload {
    override fun referencedMediaIds(): Set<String> = buildSet {
        backgroundImageId?.let(::add)
        selfMember.avatar.imageId?.let(::add)
        members.forEach { it.avatar.imageId?.let(::add) }
        messages.forEach { it.imageId?.let(::add) }
    }
}

@Serializable
enum class IMessageService {
    IMESSAGE,
    RCS,
    SMS,
}

@Serializable
enum class IMessageDeliveryStatus {
    NONE,
    DELIVERED,
    READ,
    KEEP,
    NOT_DELIVERED,
    SENT_AS_TEXT,
}

@Serializable
enum class IMessageMessageKind {
    TEXT,
    PHOTO,
    MUSIC,
    STICKER,
    AUDIO,
    DATE,
    NOTIFICATION,
}

@Serializable
data class IMessageEntry(
    val id: String,
    val isSent: Boolean = true,
    val kind: IMessageMessageKind = IMessageMessageKind.TEXT,
    val service: IMessageService = IMessageService.IMESSAGE,
    val text: String = "",
    val timeText: String = "09:41",
    val status: IMessageDeliveryStatus = IMessageDeliveryStatus.NONE,
    val reactionEmoji: String = "",
    val imageId: String? = null,
    val isVideo: Boolean = false,
    val videoDuration: String = "0:15",
    val musicTitle: String = "",
    val musicArtist: String = "",
    val audioDuration: String = "0:08",
    val audioTranscript: String = "",
    val dateText: String = "Today 9:41 AM",
    val replyToId: String = "",
)

@Serializable
@SerialName("imessage_chat")
data class IMessageChatPayload(
    val peerName: String = "Alex",
    val peerAvatar: AvatarSpec = AvatarSpec(type = AvatarType.ALPHABET, colorHex = "#8E8E93"),
    val unreadCount: Int = 0,
    val defaultService: IMessageService = IMessageService.IMESSAGE,
    val encrypted: Boolean = true,
    val hideCallIcon: Boolean = false,
    val hideVideoIcon: Boolean = false,
    val background: IosBackgroundSpec = IosBackgroundSpec(),
    val autoStepMinutes: Int = 2,
    val autoStepEnabled: Boolean = true,
    val messages: List<IMessageEntry> = emptyList(),
) : FakeDetailPayload {
    override fun referencedMediaIds(): Set<String> = buildSet {
        peerAvatar.imageId?.let(::add)
        background.imageId?.let(::add)
        messages.forEach { it.imageId?.let(::add) }
    }
}

@Serializable
enum class IMessageGroupKind {
    TEXT,
    PHOTO,
    MUSIC,
    VIDEO,
    AUDIO,
    STICKER,
    LINK,
    LOCATION,
    CONTACT,
    POLL,
    TIME,
    EVENT,
    UNSENT,
}

@Serializable
enum class IMessageGroupEvent {
    NAMED,
    PHOTO,
    ADDED,
    REMOVED,
    LEFT,
    CUSTOM,
}

@Serializable
data class TapbackItem(
    val key: String,
    val mine: Boolean = false,
)

@Serializable
data class PollOptionItem(
    val text: String,
    val voters: List<String> = emptyList(),
)

@Serializable
data class IMessageGroupMessage(
    val id: String,
    val from: String = "me",
    val kind: IMessageGroupKind = IMessageGroupKind.TEXT,
    val text: String = "",
    val imageId: String? = null,
    val duration: String = "0:07",
    val url: String = "",
    val title: String = "",
    val artist: String = "",
    val place: String = "",
    val placeSub: String = "",
    val contactName: String = "",
    val pollTitle: String = "",
    val pollOptions: List<PollOptionItem> = emptyList(),
    val dayLabel: String = "Today",
    val timeText: String = "09:41",
    val eventType: IMessageGroupEvent = IMessageGroupEvent.NAMED,
    val eventTarget: String = "",
    val replyToId: String = "",
    val tapbacks: List<TapbackItem> = emptyList(),
    val edited: Boolean = false,
    val failed: Boolean = false,
)

@Serializable
@SerialName("imessage_group_chat")
data class IMessageGroupChatPayload(
    val groupName: String = "Lake House Crew",
    val groupAvatar: AvatarSpec = AvatarSpec(),
    val service: IMessageService = IMessageService.IMESSAGE,
    val background: IosBackgroundSpec = IosBackgroundSpec(),
    val showDelivered: Boolean = true,
    val typingMemberId: String = "",
    val selfName: String = "Me",
    val selfAvatar: AvatarSpec = AvatarSpec(),
    val members: List<GroupMember> = emptyList(),
    val messages: List<IMessageGroupMessage> = emptyList(),
) : FakeDetailPayload {
    override fun referencedMediaIds(): Set<String> = buildSet {
        groupAvatar.imageId?.let(::add)
        background.imageId?.let(::add)
        selfAvatar.imageId?.let(::add)
        members.forEach { it.avatar.imageId?.let(::add) }
        messages.forEach { it.imageId?.let(::add) }
    }
}

@Serializable
enum class AiScreenMode {
    CHAT,
    NEW,
}

@Serializable
enum class AiMessageKind {
    TEXT,
    IMAGE,
    FILE,
    ARTIFACT,
    CHANGES,
    APPROVAL,
}

@Serializable
enum class AiFileKind {
    PDF,
    DOC,
    SHEET,
}

@Serializable
data class AiMessage(
    val id: String,
    val isUser: Boolean = true,
    val kind: AiMessageKind = AiMessageKind.TEXT,
    val text: String = "",
    val imageId: String? = null,
    val fileName: String = "",
    val fileKind: AiFileKind = AiFileKind.PDF,
    val fileTypeLabel: String = "",
    val note: String = "",
    val timeText: String = "",
    val diffFilesText: String = "",
    val approved: Boolean = false,
)

@Serializable
@SerialName("ai_chat")
data class AiChatPayload(
    val screen: AiScreenMode = AiScreenMode.CHAT,
    val title: String = "",
    val greeting: String = "",
    val suggestions: List<String> = emptyList(),
    val draft: String = "",
    val answering: Boolean = false,
    val showSidebar: Boolean = true,
    val showThinkPill: Boolean = true,
    val showPromptActions: Boolean = false,
    val showHelpfulPrompt: Boolean = false,
    val showQuickChips: Boolean = true,
    val showDisclaimer: Boolean = true,
    val modelName: String = "",
    val modelTag: String = "",
    val effortLevel: String = "",
    val projectName: String = "",
    val deviceName: String = "",
    val accountName: String = "Alex Morgan",
    val accountPlan: String = "Free",
    val accountAvatar: AvatarSpec = AvatarSpec(),
    val sidebarPinned: List<String> = emptyList(),
    val sidebarProjects: List<String> = emptyList(),
    val sidebarRecents: List<String> = emptyList(),
    val autoStepMinutes: Int = 2,
    val autoStepEnabled: Boolean = false,
    val messages: List<AiMessage> = emptyList(),
) : FakeDetailPayload {
    override fun referencedMediaIds(): Set<String> = buildSet {
        accountAvatar.imageId?.let(::add)
        messages.forEach { it.imageId?.let(::add) }
    }
}
