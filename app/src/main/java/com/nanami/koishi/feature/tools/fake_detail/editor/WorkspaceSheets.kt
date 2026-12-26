package com.nanami.koishi.feature.tools.fake_detail.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.fake_detail.core.model.ExportFormat
import com.nanami.koishi.feature.tools.fake_detail.core.model.ExportOptions
import com.nanami.koishi.feature.tools.fake_detail.core.model.ExportRange
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailProject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedDraftsSheetContent(
    activeProject: FakeDetailProject,
    projects: List<FakeDetailProject>,
    onSelectProject: (String) -> Unit,
    onCreateNew: (String) -> Unit,
    onRenameActive: (String) -> Unit,
    onDuplicateActive: () -> Unit,
    onDeleteProject: (String) -> Unit,
    onRequestReset: () -> Unit,
) {
    val colors = KlickTheme.colors
    var renameText by remember(activeProject.id) { mutableStateOf(activeProject.name) }
    var newDraftName by remember { mutableStateOf("") }
    val sameGeneratorProjects = remember(projects, activeProject.generatorId) {
        projects.filter { it.generatorId == activeProject.generatorId }
    }
    val dateFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    LaunchedEffect(activeProject.name) {
        renameText = activeProject.name
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KlickTextField(
                value = renameText,
                onValueChange = { renameText = it },
                label = stringResource(R.string.fd_current_draft_name),
                modifier = Modifier.weight(1f),
            )
            KlickIconButton(
                icon = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.fd_save_changes),
                onClick = { onRenameActive(renameText) },
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            KlickButton(
                text = stringResource(R.string.fd_duplicate),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.ContentCopy,
                onClick = onDuplicateActive,
                modifier = Modifier.weight(1f),
            )
            KlickButton(
                text = stringResource(R.string.fd_reset_sample),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.RestartAlt,
                onClick = onRequestReset,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KlickTextField(
                value = newDraftName,
                onValueChange = { newDraftName = it },
                label = stringResource(R.string.fd_new_draft),
                placeholder = stringResource(R.string.fd_new_draft_hint),
                modifier = Modifier.weight(1f),
            )
            KlickButton(
                text = stringResource(R.string.fd_create),
                leadingIcon = Icons.Rounded.Add,
                onClick = {
                    onCreateNew(newDraftName)
                    newDraftName = ""
                },
            )
        }

        KlickText(
            text = stringResource(R.string.fd_saved_drafts_count, sameGeneratorProjects.size),
            style = KlickTextStyle.LabelMedium,
            color = colors.onSurfaceMuted,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sameGeneratorProjects.forEach { proj ->
                val isCurrent = proj.id == activeProject.id
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = if (isCurrent) colors.surfaceElevated else colors.surface,
                    borderColor = if (isCurrent) colors.outlineFocus else colors.outline,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(remember { MutableInteractionSource() }, null) {
                                    onSelectProject(proj.id)
                                },
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            KlickText(
                                text = proj.name,
                                style = KlickTextStyle.LabelLarge,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val updatedText = if (proj.updatedAt > 0L) dateFmt.format(Date(proj.updatedAt)) else ""
                            KlickText(
                                text = if (isCurrent) "${stringResource(R.string.fd_active_badge)} · $updatedText" else updatedText,
                                style = KlickTextStyle.LabelSmall,
                                color = colors.onSurfaceMuted,
                            )
                        }
                        KlickIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.fd_delete),
                            onClick = { onDeleteProject(proj.id) },
                            size = 34.dp,
                            iconSize = 18.dp,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportSheetContent(
    options: ExportOptions,
    isExporting: Boolean,
    onChangeOptions: (ExportOptions) -> Unit,
    onExportPreview: () -> Unit,
    onDirectSave: () -> Unit,
) {
    val colors = KlickTheme.colors
    val qualities = listOf(50, 75, 95, 100)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val fullRangeLbl = stringResource(R.string.fd_range_full)
            val screenRangeLbl = stringResource(R.string.fd_range_screen)
            KlickText(text = stringResource(R.string.fd_export_range), style = KlickTextStyle.LabelLarge, color = colors.onSurface)
            KlickSegmentedControl(
                options = ExportRange.entries,
                selectedOption = options.range,
                onOptionSelected = { range -> onChangeOptions(options.copy(range = range)) },
                optionLabel = {
                    when (it) {
                        ExportRange.FULL_LENGTH -> fullRangeLbl
                        ExportRange.VIEWPORT_SCREEN -> screenRangeLbl
                    }
                },
            )
        }

        EditorSwitchRow(
            label = stringResource(R.string.fd_export_with_frame),
            checked = options.includeDeviceFrame,
            onCheckedChange = { include -> onChangeOptions(options.copy(includeDeviceFrame = include)) },
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KlickText(text = stringResource(R.string.fd_export_format), style = KlickTextStyle.LabelLarge, color = colors.onSurface)
            KlickSegmentedControl(
                options = ExportFormat.entries,
                selectedOption = options.format,
                onOptionSelected = { fmt -> onChangeOptions(options.copy(format = fmt)) },
                optionLabel = { it.name },
            )
        }

        if (options.format != ExportFormat.PNG) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KlickText(text = stringResource(R.string.fd_export_quality), style = KlickTextStyle.LabelLarge, color = colors.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    qualities.forEach { q ->
                        KlickChip(
                            label = "$q%",
                            selected = options.quality == q,
                            onClick = { onChangeOptions(options.copy(quality = q)) },
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KlickButton(
                text = if (isExporting) stringResource(R.string.fd_exporting) else stringResource(R.string.fd_export_preview),
                leadingIcon = Icons.Rounded.Image,
                enabled = !isExporting,
                onClick = onExportPreview,
                modifier = Modifier.weight(1f),
            )
            KlickButton(
                text = stringResource(R.string.fd_save_gallery),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.Download,
                enabled = !isExporting,
                onClick = onDirectSave,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
