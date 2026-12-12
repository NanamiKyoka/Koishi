package com.nanami.koishi.feature.tools.pdf_tool.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.display.KlickFileDropzone
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickResultCard
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.pdf_tool.PdfToolUiEvent
import com.nanami.koishi.feature.tools.pdf_tool.PdfToolUiState
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfPageMargin
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfPageSize
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfToolMath
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageToPdfPanel(
    state: PdfToolUiState,
    onEvent: (PdfToolUiEvent) -> Unit,
    onPickPhotos: () -> Unit,
    onPickImageFiles: () -> Unit,
    onOpenPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val adaptiveLabel = stringResource(R.string.pdf_tool_page_size_adaptive)
    val a4Label = stringResource(R.string.pdf_tool_page_size_a4)
    val marginNoneLabel = stringResource(R.string.pdf_tool_margin_none)
    val marginMediumLabel = stringResource(R.string.pdf_tool_margin_medium)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
    ) {
        if (state.pickedImages.isEmpty()) {
            KlickFileDropzone(
                selectedFile = null,
                onPickFile = onPickPhotos,
                onClearFile = {},
                emptyTitle = stringResource(R.string.pdf_tool_pick_images_title),
                emptyAccent = KlickAccent.Blue,
                enabled = !state.isGeneratingPdf
            )
            KlickButton(
                text = stringResource(R.string.pdf_tool_pick_from_files),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.FolderOpen,
                enabled = !state.isGeneratingPdf,
                modifier = Modifier.fillMaxWidth(),
                onClick = onPickImageFiles
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickStatusBadge(
                        text = stringResource(
                            R.string.pdf_tool_selected_images_count,
                            state.pickedImages.size
                        ),
                        accent = KlickAccent.Blue
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterXs),
                        verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)
                    ) {
                        KlickButton(
                            text = stringResource(R.string.pdf_tool_add_more),
                            variant = KlickButtonVariant.Surface,
                            leadingIcon = Icons.Rounded.AddPhotoAlternate,
                            enabled = !state.isGeneratingPdf,
                            onClick = onPickPhotos
                        )
                        KlickButton(
                            text = stringResource(R.string.pdf_tool_clear_images),
                            variant = KlickButtonVariant.Ghost,
                            leadingIcon = Icons.Rounded.DeleteSweep,
                            enabled = !state.isGeneratingPdf,
                            onClick = { onEvent(PdfToolUiEvent.OnClearImages) }
                        )
                    }
                }

                state.pickedImages.forEachIndexed { index, item ->
                    PdfImageItemCard(
                        item = item,
                        index = index,
                        totalCount = state.pickedImages.size,
                        enabled = !state.isGeneratingPdf,
                        onMoveUp = { onEvent(PdfToolUiEvent.OnMoveImageUp(index)) },
                        onMoveDown = { onEvent(PdfToolUiEvent.OnMoveImageDown(index)) },
                        onRemove = { onEvent(PdfToolUiEvent.OnRemoveImage(index)) }
                    )
                }
            }
        }

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.medium,
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(spacing.gutterLg)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)) {
                    KlickText(
                        text = stringResource(R.string.pdf_tool_page_size_label),
                        style = KlickTextStyle.TitleMedium
                    )
                    KlickSegmentedControl(
                        options = PdfPageSize.entries,
                        selectedOption = state.pageSize,
                        onOptionSelected = { onEvent(PdfToolUiEvent.OnPageSizeChange(it)) },
                        optionLabel = { size ->
                            when (size) {
                                PdfPageSize.ADAPTIVE -> adaptiveLabel
                                PdfPageSize.A4_PORTRAIT -> a4Label
                            }
                        },
                        accent = KlickAccent.Blue,
                        enabled = !state.isGeneratingPdf
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)) {
                    KlickText(
                        text = stringResource(R.string.pdf_tool_margin_label),
                        style = KlickTextStyle.TitleMedium
                    )
                    KlickSegmentedControl(
                        options = PdfPageMargin.entries,
                        selectedOption = state.pageMargin,
                        onOptionSelected = { onEvent(PdfToolUiEvent.OnPageMarginChange(it)) },
                        optionLabel = { margin ->
                            when (margin) {
                                PdfPageMargin.NONE -> marginNoneLabel
                                PdfPageMargin.MEDIUM -> marginMediumLabel
                            }
                        },
                        accent = KlickAccent.Mint,
                        enabled = !state.isGeneratingPdf
                    )
                }

                KlickLabeledSlider(
                    label = stringResource(R.string.pdf_tool_quality_label),
                    value = state.qualityPercent.toFloat(),
                    onValueChange = { onEvent(PdfToolUiEvent.OnQualityChange(it.roundToInt())) },
                    valueRange = PdfToolUiState.MIN_QUALITY_PERCENT.toFloat()..
                        PdfToolUiState.MAX_QUALITY_PERCENT.toFloat(),
                    steps = 7,
                    valueFormatter = { "${it.roundToInt()}%" },
                    accent = KlickAccent.Blue,
                    enabled = !state.isGeneratingPdf
                )

                KlickTextField(
                    value = state.outputFileName,
                    onValueChange = { onEvent(PdfToolUiEvent.OnOutputFileNameChange(it)) },
                    label = stringResource(R.string.pdf_tool_output_name_label),
                    placeholder = stringResource(R.string.pdf_tool_output_name_placeholder),
                    singleLine = true,
                    enabled = !state.isGeneratingPdf
                )
            }
        }

        if (state.isGeneratingPdf) {
            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.medium,
                backgroundColor = colors.surface,
                contentPadding = PaddingValues(spacing.gutterLg)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        KlickText(
                            text = stringResource(R.string.pdf_tool_generating),
                            style = KlickTextStyle.LabelLarge
                        )
                        KlickText(
                            text = "${state.generateCurrent}/${state.generateTotal}",
                            style = KlickTextStyle.LabelLarge,
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        )
                    }
                    KlickProgressBar(
                        progress = state.generateProgress,
                        accent = KlickAccent.Blue
                    )
                }
            }
        }

        KlickButton(
            text = stringResource(R.string.pdf_tool_generate_button),
            variant = KlickButtonVariant.Accent,
            accent = KlickAccent.Blue,
            leadingIcon = Icons.Rounded.PictureAsPdf,
            enabled = state.pickedImages.isNotEmpty() && !state.isGeneratingPdf,
            loading = state.isGeneratingPdf,
            modifier = Modifier.fillMaxWidth(),
            onClick = { onEvent(PdfToolUiEvent.OnGeneratePdf) }
        )

        state.generatedPdf?.let { result ->
            KlickResultCard(
                title = result.fileName,
                onShare = { onSharePdf(result.cacheFile) }
            ) {
                KlickText(
                    text = stringResource(
                        R.string.pdf_tool_result_summary,
                        result.pageCount,
                        PdfToolMath.formatFileSize(result.fileSizeBytes)
                    ),
                    style = KlickTextStyle.BodyMedium
                )
                KlickText(
                    text = result.relativePath,
                    style = KlickTextStyle.LabelSmall,
                    fontFamily = FontFamily.Monospace,
                    muted = true
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    KlickButton(
                        text = stringResource(R.string.pdf_tool_open_pdf),
                        variant = KlickButtonVariant.Accent,
                        accent = KlickAccent.Mint,
                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = { onOpenPdf(result.cacheFile) }
                    )
                    KlickButton(
                        text = stringResource(R.string.pdf_tool_share_pdf),
                        variant = KlickButtonVariant.Surface,
                        leadingIcon = Icons.Rounded.Share,
                        onClick = { onSharePdf(result.cacheFile) }
                    )
                }
            }
        }
    }
}
