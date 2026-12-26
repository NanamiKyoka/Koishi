package com.nanami.koishi.feature.tools.fake_detail

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import com.nanami.koishi.feature.tools.fake_detail.core.model.BrandId
import com.nanami.koishi.feature.tools.fake_detail.core.model.DisplaySettings
import com.nanami.koishi.feature.tools.fake_detail.core.model.ExportOptions
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailCategory
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailProject
import com.nanami.koishi.feature.tools.fake_detail.core.model.GeneratorId
import com.nanami.koishi.feature.tools.fake_detail.generators.im.CanvasClickTarget

enum class FakeDetailScreenMode {
    HUB,
    WORKSPACE,
}

enum class WorkspaceEditorTab {
    DISPLAY,
    MESSAGES,
    PROFILE,
}

enum class WorkspaceSheet {
    NONE,
    EDITOR,
    DRAFTS,
    EXPORT,
}

sealed interface ImagePickTarget {
    data object PeerAvatar : ImagePickTarget
    data object SelfAvatar : ImagePickTarget
    data object GroupAvatar : ImagePickTarget
    data object Wallpaper : ImagePickTarget
    data object AccountAvatar : ImagePickTarget
    data class MemberAvatar(val memberId: String) : ImagePickTarget
    data class MessageMedia(val messageId: String?) : ImagePickTarget
}

@Immutable
data class FakeDetailUiState(
    val screenMode: FakeDetailScreenMode = FakeDetailScreenMode.HUB,
    val hubSearchQuery: String = "",
    val hubCategory: FakeDetailCategory = FakeDetailCategory.ALL,
    val hubSelectedBrand: BrandId? = null,
    val activeProject: FakeDetailProject? = null,
    val savedProjects: List<FakeDetailProject> = emptyList(),
    val bitmaps: Map<String, Bitmap> = emptyMap(),
    val selectedEditorTab: WorkspaceEditorTab = WorkspaceEditorTab.MESSAGES,
    val activeSheet: WorkspaceSheet = WorkspaceSheet.NONE,
    val editingMessageId: String? = null,
    val pendingDraftMediaId: String? = null,
    val showDeviceFrameInPreview: Boolean = true,
    val exportOptions: ExportOptions = ExportOptions(),
    val isExporting: Boolean = false,
    val exportedBitmap: Bitmap? = null,
    val showResetConfirm: Boolean = false,
    val pendingImagePick: ImagePickTarget? = null,
    val isInitialized: Boolean = false,
)

sealed interface FakeDetailUiEvent {
    data class OnHubSearchChange(val query: String) : FakeDetailUiEvent
    data class OnSelectHubCategory(val category: FakeDetailCategory) : FakeDetailUiEvent
    data class OnSelectHubBrand(val brandId: BrandId?) : FakeDetailUiEvent
    data class OnOpenGenerator(val generatorId: GeneratorId, val isChinese: Boolean) : FakeDetailUiEvent
    data class OnOpenSavedProject(val projectId: String) : FakeDetailUiEvent
    data object OnBackToHub : FakeDetailUiEvent

    data class OnSelectEditorTab(val tab: WorkspaceEditorTab, val openDrawerIfCompact: Boolean = true) : FakeDetailUiEvent
    data class OnOpenSheet(val sheet: WorkspaceSheet) : FakeDetailUiEvent
    data object OnDismissSheet : FakeDetailUiEvent
    data class OnCanvasTargetClick(val target: CanvasClickTarget, val isCompact: Boolean) : FakeDetailUiEvent
    data class OnTogglePreviewFrame(val show: Boolean) : FakeDetailUiEvent

    data class OnUpdateDisplay(val transform: (DisplaySettings) -> DisplaySettings) : FakeDetailUiEvent
    data class OnUpdatePayload(val transform: (FakeDetailPayload) -> FakeDetailPayload) : FakeDetailUiEvent
    data class OnStartEditMessage(val messageId: String?) : FakeDetailUiEvent
    data object OnClearPendingDraftMedia : FakeDetailUiEvent

    data class OnCreateNewDraft(val name: String, val isChinese: Boolean) : FakeDetailUiEvent
    data class OnRenameActiveDraft(val name: String) : FakeDetailUiEvent
    data class OnDuplicateActiveDraft(val copySuffix: String) : FakeDetailUiEvent
    data class OnDeleteDraft(val projectId: String, val isChinese: Boolean) : FakeDetailUiEvent
    data class OnToggleResetConfirm(val show: Boolean) : FakeDetailUiEvent
    data class OnConfirmReset(val isChinese: Boolean) : FakeDetailUiEvent

    data class OnUpdateExportOptions(val options: ExportOptions) : FakeDetailUiEvent
    data class OnExportFinished(val bitmap: Bitmap?) : FakeDetailUiEvent
    data class OnSetExporting(val exporting: Boolean) : FakeDetailUiEvent
    data object OnDismissExportedPreview : FakeDetailUiEvent

    data class OnRequestImagePick(val target: ImagePickTarget) : FakeDetailUiEvent
    data object OnCancelImagePick : FakeDetailUiEvent
}
