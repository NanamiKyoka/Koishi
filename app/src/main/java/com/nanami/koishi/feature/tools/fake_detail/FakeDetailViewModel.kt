package com.nanami.koishi.feature.tools.fake_detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarType
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailProject
import com.nanami.koishi.feature.tools.fake_detail.core.model.GeneratorId
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.IosBackgroundKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.storage.FakeDetailMediaStore
import com.nanami.koishi.feature.tools.fake_detail.core.storage.FakeDetailRepository
import com.nanami.koishi.feature.tools.fake_detail.generators.im.CanvasClickTarget
import com.nanami.koishi.feature.tools.fake_detail.registry.FakeDetailRegistry
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class FakeDetailViewModel(
    private val repository: FakeDetailRepository,
    private val mediaStore: FakeDetailMediaStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FakeDetailUiState())
    val uiState: StateFlow<FakeDetailUiState> = _uiState.asStateFlow()

    private var activeProjectIdMap: Map<String, String> = emptyMap()
    private var persistJob: Job? = null

    init {
        viewModelScope.launch {
            val stored = repository.currentData()
            activeProjectIdMap = stored.activeProjectIds
            val mediaIds = stored.projects.flatMap { it.payload.referencedMediaIds() }.toSet()
            val loadedBitmaps = mediaStore.loadBitmaps(mediaIds)
            _uiState.update {
                it.copy(
                    savedProjects = stored.projects,
                    bitmaps = loadedBitmaps,
                    isInitialized = true,
                )
            }
        }
    }

    fun onEvent(event: FakeDetailUiEvent) {
        when (event) {
            is FakeDetailUiEvent.OnHubSearchChange -> _uiState.update { it.copy(hubSearchQuery = event.query) }
            is FakeDetailUiEvent.OnSelectHubCategory -> _uiState.update {
                it.copy(hubCategory = event.category, hubSelectedBrand = null)
            }
            is FakeDetailUiEvent.OnSelectHubBrand -> _uiState.update {
                val next = if (it.hubSelectedBrand == event.brandId) null else event.brandId
                it.copy(hubSelectedBrand = next)
            }
            is FakeDetailUiEvent.OnOpenGenerator -> openGenerator(event.generatorId, event.isChinese)
            is FakeDetailUiEvent.OnOpenSavedProject -> openSavedProject(event.projectId)
            FakeDetailUiEvent.OnBackToHub -> {
                flushPersist()
                _uiState.update {
                    it.copy(
                        screenMode = FakeDetailScreenMode.HUB,
                        activeSheet = WorkspaceSheet.NONE,
                        editingMessageId = null,
                        pendingDraftMediaId = null,
                    )
                }
            }
            is FakeDetailUiEvent.OnSelectEditorTab -> _uiState.update {
                it.copy(
                    selectedEditorTab = event.tab,
                    activeSheet = if (event.openDrawerIfCompact) WorkspaceSheet.EDITOR else it.activeSheet,
                )
            }
            is FakeDetailUiEvent.OnOpenSheet -> _uiState.update { it.copy(activeSheet = event.sheet) }
            FakeDetailUiEvent.OnDismissSheet -> _uiState.update {
                it.copy(activeSheet = WorkspaceSheet.NONE)
            }
            is FakeDetailUiEvent.OnCanvasTargetClick -> handleCanvasClick(event.target, event.isCompact)
            is FakeDetailUiEvent.OnTogglePreviewFrame -> _uiState.update { it.copy(showDeviceFrameInPreview = event.show) }
            is FakeDetailUiEvent.OnUpdateDisplay -> updateActiveProject { proj ->
                val spec = FakeDetailRegistry.specOf(proj.generatorId)
                val updated = event.transform(proj.display)
                val safeViewport = if (updated.viewport in spec.supportedViewports) updated.viewport else spec.defaultViewport
                proj.copy(display = updated.copy(viewport = safeViewport))
            }
            is FakeDetailUiEvent.OnUpdatePayload -> updateActiveProject { proj ->
                proj.copy(payload = event.transform(proj.payload))
            }
            is FakeDetailUiEvent.OnStartEditMessage -> _uiState.update {
                it.copy(editingMessageId = event.messageId, pendingDraftMediaId = null)
            }
            FakeDetailUiEvent.OnClearPendingDraftMedia -> _uiState.update { it.copy(pendingDraftMediaId = null) }
            is FakeDetailUiEvent.OnCreateNewDraft -> createNewDraft(event.name, event.isChinese)
            is FakeDetailUiEvent.OnRenameActiveDraft -> updateActiveProject { proj ->
                proj.copy(name = event.name.trim().ifEmpty { proj.name })
            }
            is FakeDetailUiEvent.OnDuplicateActiveDraft -> duplicateActiveDraft(event.copySuffix)
            is FakeDetailUiEvent.OnDeleteDraft -> deleteDraft(event.projectId, event.isChinese)
            is FakeDetailUiEvent.OnToggleResetConfirm -> _uiState.update { it.copy(showResetConfirm = event.show) }
            is FakeDetailUiEvent.OnConfirmReset -> resetActiveProject(event.isChinese)
            is FakeDetailUiEvent.OnUpdateExportOptions -> _uiState.update { it.copy(exportOptions = event.options) }
            is FakeDetailUiEvent.OnSetExporting -> _uiState.update { it.copy(isExporting = event.exporting) }
            is FakeDetailUiEvent.OnExportFinished -> _uiState.update {
                it.copy(isExporting = false, exportedBitmap = event.bitmap, activeSheet = WorkspaceSheet.NONE)
            }
            FakeDetailUiEvent.OnDismissExportedPreview -> _uiState.update { it.copy(exportedBitmap = null) }
            is FakeDetailUiEvent.OnRequestImagePick -> _uiState.update { it.copy(pendingImagePick = event.target) }
            FakeDetailUiEvent.OnCancelImagePick -> _uiState.update { it.copy(pendingImagePick = null) }
        }
    }

    fun onImagePicked(uri: Uri) {
        val target = _uiState.value.pendingImagePick ?: return
        _uiState.update { it.copy(pendingImagePick = null) }
        viewModelScope.launch {
            val maxDim = when (target) {
                ImagePickTarget.Wallpaper -> 1600
                is ImagePickTarget.MessageMedia -> 1280
                else -> 512
            }
            val imported = mediaStore.importUri(uri, maxDimension = maxDim, preserveAlpha = true) ?: return@launch
            val (mediaId, bitmap) = imported
            _uiState.update { it.copy(bitmaps = it.bitmaps + (mediaId to bitmap)) }
            applyImportedMedia(target, mediaId)
        }
    }

    private fun applyImportedMedia(target: ImagePickTarget, mediaId: String) {
        when (target) {
            is ImagePickTarget.MessageMedia -> {
                if (target.messageId == null) {
                    _uiState.update { it.copy(pendingDraftMediaId = mediaId) }
                } else {
                    updateActiveProject { proj ->
                        proj.copy(payload = attachMessageMedia(proj.payload, target.messageId, mediaId))
                    }
                }
            }
            else -> updateActiveProject { proj ->
                proj.copy(payload = applyProfileMedia(proj.payload, target, mediaId))
            }
        }
    }

    private fun applyProfileMedia(payload: FakeDetailPayload, target: ImagePickTarget, mediaId: String): FakeDetailPayload =
        when (payload) {
            is WeChatChatPayload -> when (target) {
                ImagePickTarget.PeerAvatar -> payload.copy(peerAvatar = payload.peerAvatar.copy(type = AvatarType.IMAGE, imageId = mediaId))
                ImagePickTarget.SelfAvatar -> payload.copy(selfAvatar = payload.selfAvatar.copy(type = AvatarType.IMAGE, imageId = mediaId))
                is ImagePickTarget.MemberAvatar -> payload.copy(
                    members = payload.members.map {
                        if (it.id == target.memberId) it.copy(avatar = it.avatar.copy(type = AvatarType.IMAGE, imageId = mediaId)) else it
                    },
                )
                else -> payload
            }
            is WeChatGroupChatPayload -> when (target) {
                ImagePickTarget.SelfAvatar -> payload.copy(selfAvatar = payload.selfAvatar.copy(type = AvatarType.IMAGE, imageId = mediaId))
                is ImagePickTarget.MemberAvatar -> payload.copy(
                    members = payload.members.map {
                        if (it.id == target.memberId) it.copy(avatar = it.avatar.copy(type = AvatarType.IMAGE, imageId = mediaId)) else it
                    },
                )
                else -> payload
            }
            is QqChatPayload -> when (target) {
                ImagePickTarget.PeerAvatar -> payload.copy(peerAvatar = payload.peerAvatar.copy(type = AvatarType.IMAGE, imageId = mediaId))
                ImagePickTarget.SelfAvatar -> payload.copy(selfAvatar = payload.selfAvatar.copy(type = AvatarType.IMAGE, imageId = mediaId))
                ImagePickTarget.Wallpaper -> payload.copy(backgroundImageId = mediaId)
                else -> payload
            }
            is QqGroupChatPayload -> when (target) {
                ImagePickTarget.SelfAvatar -> payload.copy(selfMember = payload.selfMember.copy(avatar = payload.selfMember.avatar.copy(type = AvatarType.IMAGE, imageId = mediaId)))
                ImagePickTarget.Wallpaper -> payload.copy(backgroundImageId = mediaId)
                is ImagePickTarget.MemberAvatar -> payload.copy(
                    members = payload.members.map {
                        if (it.id == target.memberId) it.copy(avatar = it.avatar.copy(type = AvatarType.IMAGE, imageId = mediaId)) else it
                    },
                )
                else -> payload
            }
            is IMessageChatPayload -> when (target) {
                ImagePickTarget.PeerAvatar -> payload.copy(peerAvatar = payload.peerAvatar.copy(type = AvatarType.IMAGE, imageId = mediaId))
                ImagePickTarget.Wallpaper -> payload.copy(background = payload.background.copy(kind = IosBackgroundKind.PHOTO, imageId = mediaId))
                else -> payload
            }
            is IMessageGroupChatPayload -> when (target) {
                ImagePickTarget.GroupAvatar -> payload.copy(groupAvatar = payload.groupAvatar.copy(type = AvatarType.IMAGE, imageId = mediaId))
                ImagePickTarget.SelfAvatar -> payload.copy(selfAvatar = payload.selfAvatar.copy(type = AvatarType.IMAGE, imageId = mediaId))
                ImagePickTarget.Wallpaper -> payload.copy(background = payload.background.copy(kind = IosBackgroundKind.PHOTO, imageId = mediaId))
                is ImagePickTarget.MemberAvatar -> payload.copy(
                    members = payload.members.map {
                        if (it.id == target.memberId) it.copy(avatar = it.avatar.copy(type = AvatarType.IMAGE, imageId = mediaId)) else it
                    },
                )
                else -> payload
            }
            is AiChatPayload -> when (target) {
                ImagePickTarget.AccountAvatar -> payload.copy(accountAvatar = payload.accountAvatar.copy(type = AvatarType.IMAGE, imageId = mediaId))
                else -> payload
            }
        }

    private fun attachMessageMedia(payload: FakeDetailPayload, msgId: String, mediaId: String): FakeDetailPayload =
        when (payload) {
            is WeChatChatPayload -> payload.copy(messages = payload.messages.map { if (it.id == msgId) it.copy(imageId = mediaId) else it })
            is WeChatGroupChatPayload -> payload.copy(messages = payload.messages.map { if (it.id == msgId) it.copy(imageId = mediaId) else it })
            is QqChatPayload -> payload.copy(messages = payload.messages.map { if (it.id == msgId) it.copy(imageId = mediaId) else it })
            is QqGroupChatPayload -> payload.copy(messages = payload.messages.map { if (it.id == msgId) it.copy(imageId = mediaId) else it })
            is IMessageChatPayload -> payload.copy(messages = payload.messages.map { if (it.id == msgId) it.copy(imageId = mediaId) else it })
            is IMessageGroupChatPayload -> payload.copy(messages = payload.messages.map { if (it.id == msgId) it.copy(imageId = mediaId) else it })
            is AiChatPayload -> payload.copy(messages = payload.messages.map { if (it.id == msgId) it.copy(imageId = mediaId) else it })
        }

    private fun openGenerator(generatorId: GeneratorId, isChinese: Boolean) {
        flushPersist()
        val state = _uiState.value
        val activeId = activeProjectIdMap[generatorId.name]
        val existing = state.savedProjects.firstOrNull { it.id == activeId && it.generatorId == generatorId }
            ?: state.savedProjects.firstOrNull { it.generatorId == generatorId }
        val project = existing ?: FakeDetailRegistry.createDefaultProject(generatorId, isChinese)
        val nextList = if (existing != null) state.savedProjects else listOf(project) + state.savedProjects
        activeProjectIdMap = activeProjectIdMap + (generatorId.name to project.id)
        _uiState.update {
            it.copy(
                screenMode = FakeDetailScreenMode.WORKSPACE,
                activeProject = project,
                savedProjects = nextList,
                editingMessageId = null,
                pendingDraftMediaId = null,
                activeSheet = WorkspaceSheet.NONE,
            )
        }
        viewModelScope.launch {
            val saved = repository.upsertProject(project, setAsActive = true)
            activeProjectIdMap = saved.activeProjectIds
            _uiState.update { it.copy(savedProjects = saved.projects) }
        }
    }

    private fun openSavedProject(projectId: String) {
        flushPersist()
        val target = _uiState.value.savedProjects.firstOrNull { it.id == projectId } ?: return
        activeProjectIdMap = activeProjectIdMap + (target.generatorId.name to target.id)
        _uiState.update {
            it.copy(
                screenMode = FakeDetailScreenMode.WORKSPACE,
                activeProject = target,
                editingMessageId = null,
                pendingDraftMediaId = null,
                activeSheet = WorkspaceSheet.NONE,
            )
        }
        viewModelScope.launch {
            val saved = repository.selectActiveProject(target.generatorId, target.id)
            activeProjectIdMap = saved.activeProjectIds
        }
    }

    private fun handleCanvasClick(target: CanvasClickTarget, isCompact: Boolean) {
        val nextTab = when (target) {
            CanvasClickTarget.StatusBar -> WorkspaceEditorTab.DISPLAY
            CanvasClickTarget.ProfileHeader, CanvasClickTarget.Composer, is CanvasClickTarget.Member -> WorkspaceEditorTab.PROFILE
            is CanvasClickTarget.Message -> WorkspaceEditorTab.MESSAGES
        }
        val editMsgId = (target as? CanvasClickTarget.Message)?.messageId
        _uiState.update {
            it.copy(
                selectedEditorTab = nextTab,
                editingMessageId = editMsgId,
                pendingDraftMediaId = null,
                activeSheet = if (isCompact) WorkspaceSheet.EDITOR else it.activeSheet,
            )
        }
    }

    private fun createNewDraft(name: String, isChinese: Boolean) {
        val current = _uiState.value.activeProject ?: return
        val fresh = FakeDetailRegistry.createDefaultProject(current.generatorId, isChinese).copy(
            name = name.trim().ifEmpty { FakeDetailRegistry.specOf(current.generatorId).title(isChinese) },
            display = current.display,
        )
        _uiState.update {
            it.copy(
                activeProject = fresh,
                savedProjects = listOf(fresh) + it.savedProjects,
                editingMessageId = null,
                pendingDraftMediaId = null,
                activeSheet = WorkspaceSheet.NONE,
            )
        }
        viewModelScope.launch {
            val saved = repository.upsertProject(fresh, setAsActive = true)
            activeProjectIdMap = saved.activeProjectIds
            _uiState.update { it.copy(savedProjects = saved.projects) }
        }
    }

    private fun duplicateActiveDraft(copySuffix: String) {
        val current = _uiState.value.activeProject ?: return
        val copy = current.copy(
            id = "proj_${current.generatorId.name.lowercase()}_${UUID.randomUUID().toString().take(8)}",
            name = "${current.name} $copySuffix",
            updatedAt = System.currentTimeMillis(),
        )
        _uiState.update {
            it.copy(
                activeProject = copy,
                savedProjects = listOf(copy) + it.savedProjects,
                activeSheet = WorkspaceSheet.NONE,
            )
        }
        viewModelScope.launch {
            val saved = repository.upsertProject(copy, setAsActive = true)
            activeProjectIdMap = saved.activeProjectIds
            _uiState.update { it.copy(savedProjects = saved.projects) }
        }
    }

    private fun deleteDraft(projectId: String, isChinese: Boolean) {
        viewModelScope.launch {
            val saved = repository.deleteProject(projectId)
            activeProjectIdMap = saved.activeProjectIds
            val current = _uiState.value.activeProject
            val nextActive = if (current?.id == projectId) {
                saved.projects.firstOrNull { it.generatorId == current.generatorId }
                    ?: FakeDetailRegistry.createDefaultProject(current.generatorId, isChinese)
            } else {
                current
            }
            if (current?.id == projectId && nextActive != null && saved.projects.none { it.id == nextActive.id }) {
                repository.upsertProject(nextActive, setAsActive = true)
            }
            val latest = repository.currentData()
            activeProjectIdMap = latest.activeProjectIds
            _uiState.update {
                it.copy(
                    savedProjects = latest.projects,
                    activeProject = nextActive,
                )
            }
            val allRefs = latest.projects.flatMap { it.payload.referencedMediaIds() }.toSet()
            mediaStore.pruneUnreferenced(allRefs)
        }
    }

    private fun resetActiveProject(isChinese: Boolean) {
        val current = _uiState.value.activeProject ?: return
        val reset = current.copy(
            payload = FakeDetailRegistry.defaultPayload(current.generatorId, isChinese),
            updatedAt = System.currentTimeMillis(),
        )
        _uiState.update {
            it.copy(
                activeProject = reset,
                editingMessageId = null,
                pendingDraftMediaId = null,
                showResetConfirm = false,
            )
        }
        schedulePersist(reset)
    }

    private fun updateActiveProject(transform: (FakeDetailProject) -> FakeDetailProject) {
        val current = _uiState.value.activeProject ?: return
        val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
        _uiState.update { state ->
            state.copy(
                activeProject = updated,
                savedProjects = state.savedProjects.map { if (it.id == updated.id) updated else it }
                    .let { list -> if (list.any { it.id == updated.id }) list else listOf(updated) + list },
            )
        }
        schedulePersist(updated)
    }

    private fun schedulePersist(project: FakeDetailProject) {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(280)
            val saved = repository.upsertProject(project, setAsActive = true)
            activeProjectIdMap = saved.activeProjectIds
        }
    }

    private fun flushPersist() {
        val proj = _uiState.value.activeProject ?: return
        persistJob?.cancel()
        viewModelScope.launch {
            val saved = repository.upsertProject(proj, setAsActive = true)
            activeProjectIdMap = saved.activeProjectIds
            _uiState.update { it.copy(savedProjects = saved.projects) }
        }
    }
}
