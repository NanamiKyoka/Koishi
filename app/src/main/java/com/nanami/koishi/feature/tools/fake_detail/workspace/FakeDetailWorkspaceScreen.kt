package com.nanami.koishi.feature.tools.fake_detail.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.klickShadowSafeHorizontalScroll
import com.nanami.klickui.components.foundation.klickShadowSafeVerticalScroll
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.LocalWindowLayoutMode
import com.nanami.koishi.core.designsystem.adaptive.WindowLayoutMode
import com.nanami.koishi.feature.tools.fake_detail.FakeDetailUiEvent
import com.nanami.koishi.feature.tools.fake_detail.FakeDetailUiState
import com.nanami.koishi.feature.tools.fake_detail.WorkspaceEditorTab
import com.nanami.koishi.feature.tools.fake_detail.WorkspaceSheet
import com.nanami.koishi.feature.tools.fake_detail.canvas.ScaledPreviewStage
import com.nanami.koishi.feature.tools.fake_detail.core.model.AiChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailProject
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.IMessageGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.QqGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatChatPayload
import com.nanami.koishi.feature.tools.fake_detail.core.model.WeChatGroupChatPayload
import com.nanami.koishi.feature.tools.fake_detail.editor.AiMessagesEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.AiProfileEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.DisplaySettingsPane
import com.nanami.koishi.feature.tools.fake_detail.editor.ExportSheetContent
import com.nanami.koishi.feature.tools.fake_detail.editor.IMessageChatMessagesEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.IMessageChatProfileEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.IMessageGroupMessagesEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.IMessageGroupProfileEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.QqChatMessagesEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.QqChatProfileEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.QqGroupMessagesEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.QqGroupProfileEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.SavedDraftsSheetContent
import com.nanami.koishi.feature.tools.fake_detail.editor.WeChatChatMessagesEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.WeChatChatProfileEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.WeChatGroupMessagesEditor
import com.nanami.koishi.feature.tools.fake_detail.editor.WeChatGroupProfileEditor
import com.nanami.koishi.feature.tools.fake_detail.generators.ai.FakeDetailCanvasDispatcher
import com.nanami.koishi.feature.tools.fake_detail.registry.FakeDetailRegistry

@Composable
fun FakeDetailWorkspaceScreen(
    state: FakeDetailUiState,
    isChinese: Boolean,
    onEvent: (FakeDetailUiEvent) -> Unit,
    onExportPreview: () -> Unit,
    onDirectSave: () -> Unit,
) {
    val project = state.activeProject ?: return
    val spec = FakeDetailRegistry.specOf(project.generatorId)
    val siblings = FakeDetailRegistry.generatorsForBrand(spec.brandId)
    val isExpanded = LocalWindowLayoutMode.current == WindowLayoutMode.EXPANDED
    val colors = KlickTheme.colors
    val shadowOffset = KlickTheme.elevation.shadowOffset

    KlickScaffold(
        topBar = {
            KlickTopBar(
                title = spec.title(isChinese),
                onNavigateBack = { onEvent(FakeDetailUiEvent.OnBackToHub) },
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.FolderOpen,
                        contentDescription = stringResource(R.string.fd_drafts_title),
                        onClick = { onEvent(FakeDetailUiEvent.OnOpenSheet(WorkspaceSheet.DRAFTS)) },
                    )
                    KlickIconButton(
                        icon = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.fd_export_title),
                        onClick = { onEvent(FakeDetailUiEvent.OnOpenSheet(WorkspaceSheet.EXPORT)) },
                    )
                },
            )
        },
        bottomBar = if (!isExpanded) {
            {
                CompactEditorDock(
                    selectedTab = state.selectedEditorTab,
                    onSelectTab = { tab ->
                        onEvent(FakeDetailUiEvent.OnSelectEditorTab(tab, openDrawerIfCompact = true))
                    },
                )
            }
        } else {
            null
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .klickShadowSafeHorizontalScroll(rememberScrollState(), shadowOffset)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (siblings.size > 1) {
                    siblings.forEach { sib ->
                        KlickChip(
                            label = sib.shortTab(isChinese),
                            selected = sib.id == project.generatorId,
                            onClick = {
                                if (sib.id != project.generatorId) {
                                    onEvent(FakeDetailUiEvent.OnOpenGenerator(sib.id, isChinese))
                                }
                            },
                        )
                    }
                }
                if (spec.supportedViewports.size > 1) {
                    spec.supportedViewports.forEach { vp ->
                        val vpLabel = when (vp) {
                            ViewportMode.IOS -> "iOS"
                            ViewportMode.ANDROID -> "Android"
                            ViewportMode.DESKTOP -> stringResource(R.string.fd_viewport_desktop)
                        }
                        KlickChip(
                            label = vpLabel,
                            selected = project.display.viewport == vp,
                            onClick = { onEvent(FakeDetailUiEvent.OnUpdateDisplay { it.copy(viewport = vp) }) },
                        )
                    }
                }
                KlickChip(
                    label = if (project.display.isDark) stringResource(R.string.fd_theme_dark) else stringResource(R.string.fd_theme_light),
                    leadingIcon = if (project.display.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    selected = project.display.isDark,
                    onClick = { onEvent(FakeDetailUiEvent.OnUpdateDisplay { it.copy(isDark = !it.isDark) }) },
                )
                KlickChip(
                    label = stringResource(R.string.fd_reset),
                    leadingIcon = Icons.Rounded.RestartAlt,
                    selected = false,
                    onClick = { onEvent(FakeDetailUiEvent.OnToggleResetConfirm(true)) },
                )
            }

            if (isExpanded) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .width(410.dp)
                            .fillMaxHeight()
                            .background(colors.surface)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        EditorTabBar(
                            selectedTab = state.selectedEditorTab,
                            onSelectTab = { onEvent(FakeDetailUiEvent.OnSelectEditorTab(it, openDrawerIfCompact = false)) },
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .klickShadowSafeVerticalScroll(rememberScrollState(), shadowOffset),
                        ) {
                            WorkspaceEditorBody(
                                state = state,
                                project = project,
                                onEvent = onEvent,
                            )
                        }
                    }
                    KlickDivider(modifier = Modifier.fillMaxHeight().width(1.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(colors.canvas)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ScaledPreviewStage(
                            display = project.display,
                            showDeviceFrame = state.showDeviceFrameInPreview,
                        ) {
                            FakeDetailCanvasDispatcher(
                                project = project,
                                bitmaps = state.bitmaps,
                                isExportFullLength = false,
                                isChinese = isChinese,
                                onTargetClick = { target ->
                                    onEvent(FakeDetailUiEvent.OnCanvasTargetClick(target, isCompact = false))
                                },
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ScaledPreviewStage(
                        display = project.display,
                        showDeviceFrame = state.showDeviceFrameInPreview,
                    ) {
                        FakeDetailCanvasDispatcher(
                            project = project,
                            bitmaps = state.bitmaps,
                            isExportFullLength = false,
                            isChinese = isChinese,
                            onTargetClick = { target ->
                                onEvent(FakeDetailUiEvent.OnCanvasTargetClick(target, isCompact = true))
                            },
                        )
                    }
                }
            }
        }
    }

    KlickBottomDrawer(
        visible = !isExpanded && state.activeSheet == WorkspaceSheet.EDITOR,
        onDismissRequest = { onEvent(FakeDetailUiEvent.OnDismissSheet) },
        title = editorTabTitle(state.selectedEditorTab),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorTabBar(
                selectedTab = state.selectedEditorTab,
                onSelectTab = { onEvent(FakeDetailUiEvent.OnSelectEditorTab(it, openDrawerIfCompact = true)) },
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .klickShadowSafeVerticalScroll(rememberScrollState(), shadowOffset),
            ) {
                WorkspaceEditorBody(
                    state = state,
                    project = project,
                    onEvent = onEvent,
                )
            }
        }
    }

    KlickBottomDrawer(
        visible = state.activeSheet == WorkspaceSheet.DRAFTS,
        onDismissRequest = { onEvent(FakeDetailUiEvent.OnDismissSheet) },
        title = stringResource(R.string.fd_drafts_title),
    ) {
        val copySuffix = stringResource(R.string.fd_copy_suffix)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .klickShadowSafeVerticalScroll(rememberScrollState(), shadowOffset),
        ) {
            SavedDraftsSheetContent(
                activeProject = project,
                projects = state.savedProjects,
                onSelectProject = { onEvent(FakeDetailUiEvent.OnOpenSavedProject(it)) },
                onCreateNew = { name -> onEvent(FakeDetailUiEvent.OnCreateNewDraft(name, isChinese)) },
                onRenameActive = { name -> onEvent(FakeDetailUiEvent.OnRenameActiveDraft(name)) },
                onDuplicateActive = { onEvent(FakeDetailUiEvent.OnDuplicateActiveDraft(copySuffix)) },
                onDeleteProject = { id -> onEvent(FakeDetailUiEvent.OnDeleteDraft(id, isChinese)) },
                onRequestReset = {
                    onEvent(FakeDetailUiEvent.OnDismissSheet)
                    onEvent(FakeDetailUiEvent.OnToggleResetConfirm(true))
                },
            )
        }
    }

    KlickBottomDrawer(
        visible = state.activeSheet == WorkspaceSheet.EXPORT,
        onDismissRequest = { onEvent(FakeDetailUiEvent.OnDismissSheet) },
        title = stringResource(R.string.fd_export_title),
    ) {
        ExportSheetContent(
            options = state.exportOptions,
            isExporting = state.isExporting,
            onChangeOptions = { onEvent(FakeDetailUiEvent.OnUpdateExportOptions(it)) },
            onExportPreview = onExportPreview,
            onDirectSave = onDirectSave,
        )
    }
}

@Composable
private fun CompactEditorDock(
    selectedTab: WorkspaceEditorTab,
    onSelectTab: (WorkspaceEditorTab) -> Unit,
) {
    val colors = KlickTheme.colors
    KlickSurface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DockTabButton(
                label = stringResource(R.string.fd_tab_display),
                icon = Icons.Rounded.Tune,
                selected = selectedTab == WorkspaceEditorTab.DISPLAY,
                onClick = { onSelectTab(WorkspaceEditorTab.DISPLAY) },
                modifier = Modifier.weight(1f),
            )
            DockTabButton(
                label = stringResource(R.string.fd_tab_messages),
                icon = Icons.AutoMirrored.Rounded.Chat,
                selected = selectedTab == WorkspaceEditorTab.MESSAGES,
                onClick = { onSelectTab(WorkspaceEditorTab.MESSAGES) },
                modifier = Modifier.weight(1f),
            )
            DockTabButton(
                label = stringResource(R.string.fd_tab_profile),
                icon = Icons.Rounded.Person,
                selected = selectedTab == WorkspaceEditorTab.PROFILE,
                onClick = { onSelectTab(WorkspaceEditorTab.PROFILE) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DockTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KlickButton(
        text = label,
        leadingIcon = icon,
        variant = if (selected) KlickButtonVariant.Primary else KlickButtonVariant.Surface,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        modifier = modifier,
    )
}

@Composable
private fun EditorTabBar(
    selectedTab: WorkspaceEditorTab,
    onSelectTab: (WorkspaceEditorTab) -> Unit,
) {
    val tabLabels = mapOf(
        WorkspaceEditorTab.DISPLAY to stringResource(R.string.fd_tab_display),
        WorkspaceEditorTab.MESSAGES to stringResource(R.string.fd_tab_messages),
        WorkspaceEditorTab.PROFILE to stringResource(R.string.fd_tab_profile),
    )
    KlickSegmentedControl(
        options = WorkspaceEditorTab.entries,
        selectedOption = selectedTab,
        onOptionSelected = onSelectTab,
        optionLabel = { tabLabels[it] ?: it.name },
    )
}

@Composable
private fun editorTabTitle(tab: WorkspaceEditorTab): String = when (tab) {
    WorkspaceEditorTab.DISPLAY -> stringResource(R.string.fd_tab_display)
    WorkspaceEditorTab.MESSAGES -> stringResource(R.string.fd_tab_messages)
    WorkspaceEditorTab.PROFILE -> stringResource(R.string.fd_tab_profile)
}

@Composable
private fun WorkspaceEditorBody(
    state: FakeDetailUiState,
    project: FakeDetailProject,
    onEvent: (FakeDetailUiEvent) -> Unit,
) {
    val spec = FakeDetailRegistry.specOf(project.generatorId)
    val is24Hour = project.display.statusBar.is24Hour

    when (state.selectedEditorTab) {
        WorkspaceEditorTab.DISPLAY -> {
            DisplaySettingsPane(
                spec = spec,
                display = project.display,
                showDeviceFrame = state.showDeviceFrameInPreview,
                onToggleDeviceFrame = { onEvent(FakeDetailUiEvent.OnTogglePreviewFrame(it)) },
                onUpdateDisplay = { transform -> onEvent(FakeDetailUiEvent.OnUpdateDisplay(transform)) },
            )
        }

        WorkspaceEditorTab.MESSAGES -> {
            when (val payload = project.payload) {
                is WeChatChatPayload -> WeChatChatMessagesEditor(
                    payload = payload,
                    editingMessageId = state.editingMessageId,
                    pendingDraftMediaId = state.pendingDraftMediaId,
                    onStartEdit = { onEvent(FakeDetailUiEvent.OnStartEditMessage(it)) },
                    onClearPendingMedia = { onEvent(FakeDetailUiEvent.OnClearPendingDraftMedia) },
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is WeChatChatPayload) fn(p) else p }) },
                )

                is WeChatGroupChatPayload -> WeChatGroupMessagesEditor(
                    payload = payload,
                    editingMessageId = state.editingMessageId,
                    pendingDraftMediaId = state.pendingDraftMediaId,
                    onStartEdit = { onEvent(FakeDetailUiEvent.OnStartEditMessage(it)) },
                    onClearPendingMedia = { onEvent(FakeDetailUiEvent.OnClearPendingDraftMedia) },
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is WeChatGroupChatPayload) fn(p) else p }) },
                )

                is QqChatPayload -> QqChatMessagesEditor(
                    payload = payload,
                    editingMessageId = state.editingMessageId,
                    pendingDraftMediaId = state.pendingDraftMediaId,
                    onStartEdit = { onEvent(FakeDetailUiEvent.OnStartEditMessage(it)) },
                    onClearPendingMedia = { onEvent(FakeDetailUiEvent.OnClearPendingDraftMedia) },
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is QqChatPayload) fn(p) else p }) },
                )

                is QqGroupChatPayload -> QqGroupMessagesEditor(
                    payload = payload,
                    editingMessageId = state.editingMessageId,
                    pendingDraftMediaId = state.pendingDraftMediaId,
                    onStartEdit = { onEvent(FakeDetailUiEvent.OnStartEditMessage(it)) },
                    onClearPendingMedia = { onEvent(FakeDetailUiEvent.OnClearPendingDraftMedia) },
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is QqGroupChatPayload) fn(p) else p }) },
                )

                is IMessageChatPayload -> IMessageChatMessagesEditor(
                    payload = payload,
                    is24Hour = is24Hour,
                    editingMessageId = state.editingMessageId,
                    pendingDraftMediaId = state.pendingDraftMediaId,
                    onStartEdit = { onEvent(FakeDetailUiEvent.OnStartEditMessage(it)) },
                    onClearPendingMedia = { onEvent(FakeDetailUiEvent.OnClearPendingDraftMedia) },
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is IMessageChatPayload) fn(p) else p }) },
                )

                is IMessageGroupChatPayload -> IMessageGroupMessagesEditor(
                    payload = payload,
                    editingMessageId = state.editingMessageId,
                    pendingDraftMediaId = state.pendingDraftMediaId,
                    onStartEdit = { onEvent(FakeDetailUiEvent.OnStartEditMessage(it)) },
                    onClearPendingMedia = { onEvent(FakeDetailUiEvent.OnClearPendingDraftMedia) },
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is IMessageGroupChatPayload) fn(p) else p }) },
                )

                is AiChatPayload -> AiMessagesEditor(
                    generatorId = project.generatorId,
                    payload = payload,
                    is24Hour = is24Hour,
                    editingMessageId = state.editingMessageId,
                    pendingDraftMediaId = state.pendingDraftMediaId,
                    onStartEdit = { onEvent(FakeDetailUiEvent.OnStartEditMessage(it)) },
                    onClearPendingMedia = { onEvent(FakeDetailUiEvent.OnClearPendingDraftMedia) },
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is AiChatPayload) fn(p) else p }) },
                )
            }
        }

        WorkspaceEditorTab.PROFILE -> {
            when (val payload = project.payload) {
                is WeChatChatPayload -> WeChatChatProfileEditor(
                    payload = payload,
                    bitmaps = state.bitmaps,
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is WeChatChatPayload) fn(p) else p }) },
                )

                is WeChatGroupChatPayload -> WeChatGroupProfileEditor(
                    payload = payload,
                    bitmaps = state.bitmaps,
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is WeChatGroupChatPayload) fn(p) else p }) },
                )

                is QqChatPayload -> QqChatProfileEditor(
                    payload = payload,
                    bitmaps = state.bitmaps,
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is QqChatPayload) fn(p) else p }) },
                )

                is QqGroupChatPayload -> QqGroupProfileEditor(
                    payload = payload,
                    bitmaps = state.bitmaps,
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is QqGroupChatPayload) fn(p) else p }) },
                )

                is IMessageChatPayload -> IMessageChatProfileEditor(
                    payload = payload,
                    bitmaps = state.bitmaps,
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is IMessageChatPayload) fn(p) else p }) },
                )

                is IMessageGroupChatPayload -> IMessageGroupProfileEditor(
                    payload = payload,
                    bitmaps = state.bitmaps,
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is IMessageGroupChatPayload) fn(p) else p }) },
                )

                is AiChatPayload -> AiProfileEditor(
                    generatorId = project.generatorId,
                    payload = payload,
                    bitmaps = state.bitmaps,
                    onRequestImagePick = { onEvent(FakeDetailUiEvent.OnRequestImagePick(it)) },
                    onUpdatePayload = { fn -> onEvent(FakeDetailUiEvent.OnUpdatePayload { p -> if (p is AiChatPayload) fn(p) else p }) },
                )
            }
        }
    }
}
