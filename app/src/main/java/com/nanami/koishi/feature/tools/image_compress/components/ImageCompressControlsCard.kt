package com.nanami.koishi.feature.tools.image_compress.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.display.KlickBanner
import com.nanami.klickui.components.display.KlickBannerTone
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.foundation.KlickShadowSafeAnimatedVisibility
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.image_compress.ImageCompressUiEvent
import com.nanami.koishi.feature.tools.image_compress.ImageCompressUiState
import com.nanami.koishi.feature.tools.image_compress.engine.CompressMode
import com.nanami.koishi.feature.tools.image_compress.engine.CompressOutputFormat
import com.nanami.koishi.feature.tools.image_compress.engine.DimensionLimitPreset
import com.nanami.koishi.feature.tools.image_compress.engine.ImageCompressMath
import com.nanami.koishi.feature.tools.image_compress.engine.TargetSizePreset
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageCompressControlsCard(
    state: ImageCompressUiState,
    onEvent: (ImageCompressUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val enabled = !state.isProcessing

    val modeQualityLabel = stringResource(R.string.image_compress_mode_quality)
    val modeTargetLabel = stringResource(R.string.image_compress_mode_target_size)
    val customLabel = stringResource(R.string.image_compress_custom)
    val originalDimLabel = stringResource(R.string.image_compress_dimension_original)

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)) {
                KlickText(
                    text = stringResource(R.string.image_compress_format_label),
                    style = KlickTextStyle.TitleMedium
                )
                KlickSegmentedControl(
                    options = CompressOutputFormat.entries,
                    selectedOption = state.outputFormat,
                    onOptionSelected = { onEvent(ImageCompressUiEvent.OnFormatChange(it)) },
                    optionLabel = { it.label },
                    accent = KlickAccent.Coral,
                    enabled = enabled
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)) {
                KlickText(
                    text = stringResource(R.string.image_compress_mode_label),
                    style = KlickTextStyle.TitleMedium
                )
                KlickSegmentedControl(
                    options = CompressMode.entries,
                    selectedOption = state.compressMode,
                    onOptionSelected = { onEvent(ImageCompressUiEvent.OnModeChange(it)) },
                    optionLabel = { mode ->
                        when (mode) {
                            CompressMode.QUALITY -> modeQualityLabel
                            CompressMode.TARGET_SIZE -> modeTargetLabel
                        }
                    },
                    accent = KlickAccent.Coral,
                    enabled = enabled
                )
            }

            when (state.compressMode) {
                CompressMode.QUALITY -> {
                    if (state.outputFormat.isLosslessOnly) {
                        KlickBanner(
                            message = stringResource(R.string.image_compress_png_lossless_hint),
                            tone = KlickBannerTone.Info
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterXs)) {
                            KlickLabeledSlider(
                                label = stringResource(R.string.image_compress_quality_label),
                                value = state.qualityPercent.toFloat(),
                                onValueChange = {
                                    onEvent(ImageCompressUiEvent.OnQualityChange(it.roundToInt()))
                                },
                                valueRange = ImageCompressMath.MIN_QUALITY_PERCENT.toFloat()..
                                    ImageCompressMath.MAX_QUALITY_PERCENT.toFloat(),
                                steps = 17,
                                valueFormatter = { "${it.roundToInt()}%" },
                                accent = KlickAccent.Coral,
                                enabled = enabled
                            )
                            if (state.outputFormat == CompressOutputFormat.WEBP &&
                                state.qualityPercent == ImageCompressMath.MAX_QUALITY_PERCENT
                            ) {
                                KlickText(
                                    text = stringResource(R.string.image_compress_webp_lossless_hint),
                                    style = KlickTextStyle.LabelSmall,
                                    muted = true
                                )
                            }
                        }
                    }
                }

                CompressMode.TARGET_SIZE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                        KlickText(
                            text = stringResource(R.string.image_compress_target_size_label),
                            style = KlickTextStyle.TitleMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                        ) {
                            TargetSizePreset.entries.forEach { preset ->
                                val label = when (preset) {
                                    TargetSizePreset.KB_200 -> "200 KB"
                                    TargetSizePreset.KB_500 -> "500 KB"
                                    TargetSizePreset.MB_1 -> "1 MB"
                                    TargetSizePreset.MB_2 -> "2 MB"
                                    TargetSizePreset.CUSTOM -> customLabel
                                }
                                KlickChip(
                                    label = label,
                                    selected = state.targetSizePreset == preset,
                                    onClick = {
                                        onEvent(ImageCompressUiEvent.OnTargetSizePresetChange(preset))
                                    },
                                    enabled = enabled,
                                    selectedAccent = KlickAccent.Coral
                                )
                            }
                        }

                        KlickShadowSafeAnimatedVisibility(
                            visible = state.targetSizePreset == TargetSizePreset.CUSTOM
                        ) {
                            KlickTextField(
                                value = state.customTargetKbInput,
                                onValueChange = {
                                    onEvent(ImageCompressUiEvent.OnCustomTargetKbChange(it))
                                },
                                label = stringResource(R.string.image_compress_target_kb_input_label),
                                placeholder = stringResource(R.string.image_compress_target_kb_placeholder),
                                supportingText = if (state.isTargetKbInvalid) {
                                    stringResource(
                                        R.string.image_compress_target_kb_error,
                                        ImageCompressMath.MIN_TARGET_SIZE_KB,
                                        ImageCompressMath.MAX_TARGET_SIZE_KB
                                    )
                                } else {
                                    null
                                },
                                isError = state.isTargetKbInvalid,
                                enabled = enabled,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                trailingIcon = {
                                    KlickText(
                                        text = "KB",
                                        style = KlickTextStyle.LabelMedium,
                                        muted = true
                                    )
                                }
                            )
                        }
                    }
                }
            }

            KlickDivider()

            Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                KlickText(
                    text = stringResource(R.string.image_compress_dimension_label),
                    style = KlickTextStyle.TitleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    DimensionLimitPreset.entries.forEach { preset ->
                        val label = when (preset) {
                            DimensionLimitPreset.ORIGINAL -> originalDimLabel
                            DimensionLimitPreset.PX_2048 -> "2048 px"
                            DimensionLimitPreset.PX_1440 -> "1440 px"
                            DimensionLimitPreset.PX_1080 -> "1080 px"
                            DimensionLimitPreset.CUSTOM -> customLabel
                        }
                        KlickChip(
                            label = label,
                            selected = state.dimensionPreset == preset,
                            onClick = {
                                onEvent(ImageCompressUiEvent.OnDimensionPresetChange(preset))
                            },
                            enabled = enabled,
                            selectedAccent = KlickAccent.Coral
                        )
                    }
                }

                KlickShadowSafeAnimatedVisibility(
                    visible = state.dimensionPreset == DimensionLimitPreset.CUSTOM
                ) {
                    KlickTextField(
                        value = state.customMaxEdgeInput,
                        onValueChange = {
                            onEvent(ImageCompressUiEvent.OnCustomMaxEdgeChange(it))
                        },
                        label = stringResource(R.string.image_compress_dimension_input_label),
                        placeholder = stringResource(R.string.image_compress_dimension_placeholder),
                        supportingText = if (state.isMaxEdgeInvalid) {
                            stringResource(
                                R.string.image_compress_dimension_error,
                                ImageCompressMath.MIN_DIMENSION_PX,
                                ImageCompressMath.MAX_DIMENSION_PX
                            )
                        } else {
                            null
                        },
                        isError = state.isMaxEdgeInvalid,
                        enabled = enabled,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            KlickText(
                                text = "px",
                                style = KlickTextStyle.LabelMedium,
                                muted = true
                            )
                        }
                    )
                }
            }

            KlickDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    KlickText(
                        text = stringResource(R.string.image_compress_strip_exif_title),
                        style = KlickTextStyle.TitleMedium
                    )
                    KlickText(
                        text = stringResource(R.string.image_compress_strip_exif_desc),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }
                KlickSwitch(
                    checked = state.stripExif,
                    onCheckedChange = { onEvent(ImageCompressUiEvent.OnStripExifChange(it)) },
                    enabled = enabled,
                    checkedAccent = KlickAccent.Coral
                )
            }
        }
    }
}
