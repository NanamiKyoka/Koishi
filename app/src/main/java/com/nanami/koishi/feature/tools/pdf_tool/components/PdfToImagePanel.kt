package com.nanami.koishi.feature.tools.pdf_tool.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.display.KlickBanner
import com.nanami.klickui.components.display.KlickBannerTone
import com.nanami.klickui.components.display.KlickFileDropzone
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.display.KlickResultCard
import com.nanami.klickui.components.display.KlickSelectedFile
import com.nanami.klickui.components.display.KlickSkeletonBox
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.pdf_tool.PdfToolUiEvent
import com.nanami.koishi.feature.tools.pdf_tool.PdfToolUiState
import com.nanami.koishi.feature.tools.pdf_tool.engine.PageRangeError
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfExportScope
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfImageFormat
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfOpenError
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfRenderScale
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfToolEngine
import com.nanami.koishi.feature.tools.pdf_tool.engine.PdfToolMath

@Composable
fun PdfToImagePanel(
    state: PdfToolUiState,
    onEvent: (PdfToolUiEvent) -> Unit,
    onPickPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val elevation = KlickTheme.elevation
    val shadowOffset = elevation.shadowOffset
    val scopeAllLabel = stringResource(R.string.pdf_tool_scope_all)
    val scopeCustomLabel = stringResource(R.string.pdf_tool_scope_custom)

    val selectedFile = state.loadedPdf?.let { loaded ->
        KlickSelectedFile(
            name = loaded.fileName,
            sizeLabel = PdfToolMath.formatFileSize(loaded.sizeBytes),
            typeTag = stringResource(R.string.pdf_tool_page_count_tag, loaded.pageCount)
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
    ) {
        KlickFileDropzone(
            selectedFile = selectedFile,
            onPickFile = onPickPdf,
            onClearFile = { onEvent(PdfToolUiEvent.OnClearPdf) },
            emptyTitle = stringResource(R.string.pdf_tool_pick_pdf_title),
            emptyAccent = KlickAccent.Blue,
            selectedAccent = KlickAccent.Mint,
            enabled = !state.isInspectingPdf && !state.isExportingImages
        )

        state.pdfOpenError?.let { error ->
            when (error) {
                PdfOpenError.ENCRYPTED -> KlickBanner(
                    title = stringResource(R.string.pdf_tool_error_encrypted_title),
                    message = stringResource(R.string.pdf_tool_error_encrypted_desc),
                    tone = KlickBannerTone.Warning,
                    icon = Icons.Rounded.Lock
                )

                PdfOpenError.CORRUPTED -> KlickBanner(
                    title = stringResource(R.string.pdf_tool_error_corrupted_title),
                    message = stringResource(R.string.pdf_tool_error_corrupted_desc),
                    tone = KlickBannerTone.Error,
                    icon = Icons.Rounded.Warning
                )
            }
        }

        if (state.isInspectingPdf) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                repeat(3) {
                    KlickSkeletonBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(128.dp)
                    )
                }
            }
        }

        state.loadedPdf?.let { loaded ->
            if (loaded.thumbnails.isNotEmpty()) {
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.medium,
                    backgroundColor = colors.surface,
                    contentPadding = PaddingValues(vertical = spacing.gutterMd)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.gutterLg),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KlickText(
                                text = stringResource(R.string.pdf_tool_preview_title),
                                style = KlickTextStyle.TitleMedium
                            )
                            if (loaded.pageCount > PdfToolEngine.MAX_THUMBNAIL_PREVIEW_PAGES) {
                                KlickText(
                                    text = stringResource(
                                        R.string.pdf_tool_preview_limit_hint,
                                        PdfToolEngine.MAX_THUMBNAIL_PREVIEW_PAGES
                                    ),
                                    style = KlickTextStyle.LabelSmall,
                                    muted = true
                                )
                            }
                        }

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = spacing.gutterLg,
                                end = spacing.gutterLg + shadowOffset,
                                bottom = shadowOffset
                            ),
                            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                        ) {
                            items(
                                items = loaded.thumbnails,
                                key = { it.pageNumber }
                            ) { thumb ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Image(
                                        bitmap = thumb.bitmap,
                                        contentDescription = stringResource(
                                            R.string.pdf_tool_page_number_format,
                                            thumb.pageNumber
                                        ),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .width(84.dp)
                                            .aspectRatio(0.72f)
                                            .background(Color.White, KlickTheme.shapes.small)
                                            .border(
                                                elevation.borderWidth,
                                                colors.outline,
                                                KlickTheme.shapes.small
                                            )
                                            .clip(KlickTheme.shapes.small)
                                    )
                                    KlickStatusBadge(
                                        text = "${thumb.pageNumber}",
                                        backgroundColor = colors.surfaceSubtle
                                    )
                                }
                            }
                        }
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
                            text = stringResource(R.string.pdf_tool_export_scope_label),
                            style = KlickTextStyle.TitleMedium
                        )
                        KlickSegmentedControl(
                            options = PdfExportScope.entries,
                            selectedOption = state.exportScope,
                            onOptionSelected = { onEvent(PdfToolUiEvent.OnExportScopeChange(it)) },
                            optionLabel = { scope ->
                                when (scope) {
                                    PdfExportScope.ALL -> scopeAllLabel
                                    PdfExportScope.CUSTOM -> scopeCustomLabel
                                }
                            },
                            accent = KlickAccent.Blue,
                            enabled = !state.isExportingImages
                        )
                    }

                    if (state.exportScope == PdfExportScope.CUSTOM) {
                        val rangeErrorMsg = state.pageRangeError?.let { err ->
                            when (err) {
                                PageRangeError.EMPTY -> stringResource(R.string.pdf_tool_range_error_empty)
                                PageRangeError.INVALID_FORMAT -> stringResource(R.string.pdf_tool_range_error_format)
                                PageRangeError.OUT_OF_BOUNDS -> stringResource(
                                    R.string.pdf_tool_range_error_bounds,
                                    loaded.pageCount
                                )
                            }
                        }
                        val rangeSupporting = rangeErrorMsg ?: stringResource(
                            R.string.pdf_tool_range_hint_count,
                            state.parsedPageCount,
                            loaded.pageCount
                        )
                        KlickTextField(
                            value = state.customPageRangeInput,
                            onValueChange = { onEvent(PdfToolUiEvent.OnCustomPageRangeChange(it)) },
                            label = stringResource(R.string.pdf_tool_range_input_label),
                            placeholder = stringResource(R.string.pdf_tool_range_input_placeholder),
                            supportingText = rangeSupporting,
                            isError = state.pageRangeError != null,
                            singleLine = true,
                            enabled = !state.isExportingImages
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)) {
                        KlickText(
                            text = stringResource(R.string.pdf_tool_image_format_label),
                            style = KlickTextStyle.TitleMedium
                        )
                        KlickSegmentedControl(
                            options = PdfImageFormat.entries,
                            selectedOption = state.imageFormat,
                            onOptionSelected = { onEvent(PdfToolUiEvent.OnImageFormatChange(it)) },
                            optionLabel = { it.name },
                            accent = KlickAccent.Mint,
                            enabled = !state.isExportingImages
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)) {
                        KlickText(
                            text = stringResource(R.string.pdf_tool_render_scale_label),
                            style = KlickTextStyle.TitleMedium
                        )
                        KlickSegmentedControl(
                            options = PdfRenderScale.entries,
                            selectedOption = state.renderScale,
                            onOptionSelected = { onEvent(PdfToolUiEvent.OnRenderScaleChange(it)) },
                            optionLabel = { it.label },
                            accent = KlickAccent.Yellow,
                            enabled = !state.isExportingImages
                        )
                    }
                }
            }

            if (state.isExportingImages) {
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
                                text = stringResource(R.string.pdf_tool_exporting_images),
                                style = KlickTextStyle.LabelLarge
                            )
                            KlickText(
                                text = "${state.exportImageCurrent}/${state.exportImageTotal}",
                                style = KlickTextStyle.LabelLarge,
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum"
                            )
                        }
                        KlickProgressBar(
                            progress = state.exportImageProgress,
                            accent = KlickAccent.Mint
                        )
                    }
                }
            }

            val canExport = !state.isExportingImages &&
                (state.exportScope == PdfExportScope.ALL ||
                    (state.pageRangeError == null && state.parsedPageCount > 0))

            KlickButton(
                text = stringResource(R.string.pdf_tool_export_images_button),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Mint,
                leadingIcon = Icons.Rounded.Image,
                enabled = canExport,
                loading = state.isExportingImages,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onEvent(PdfToolUiEvent.OnExportPdfImages) }
            )

            state.exportedImages?.let { exported ->
                KlickResultCard(
                    title = stringResource(R.string.pdf_tool_export_images_done_title)
                ) {
                    KlickText(
                        text = stringResource(
                            R.string.pdf_tool_export_images_done_desc,
                            exported.exportedCount
                        ),
                        style = KlickTextStyle.BodyMedium
                    )
                    KlickText(
                        text = exported.folderPath,
                        style = KlickTextStyle.LabelSmall,
                        fontFamily = FontFamily.Monospace,
                        muted = true
                    )
                }
            }
        }
    }
}
