package com.nanami.koishi.feature.tools.exif_cleaner.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.display.KlickBanner
import com.nanami.klickui.components.display.KlickBannerTone
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.exif_cleaner.ExifImageItem
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifCleanMode
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifCleanerPolicy

@Composable
fun ExifCleanModeCard(
    mode: ExifCleanMode,
    items: List<ExifImageItem>,
    enabled: Boolean,
    onModeChange: (ExifCleanMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    val standardLabel = stringResource(R.string.exif_cleaner_mode_standard)
    val deepLabel = stringResource(R.string.exif_cleaner_mode_deep)
    val hasNonJpeg = items.any { !ExifCleanerPolicy.isJpegFormat(it.mimeType, it.displayName) }

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            KlickText(
                text = stringResource(R.string.exif_cleaner_mode_title),
                style = KlickTextStyle.TitleMedium
            )

            KlickSegmentedControl(
                options = ExifCleanMode.entries,
                selectedOption = mode,
                onOptionSelected = onModeChange,
                optionLabel = { option ->
                    when (option) {
                        ExifCleanMode.STANDARD -> standardLabel
                        ExifCleanMode.DEEP_REENCODE -> deepLabel
                    }
                },
                accent = KlickAccent.Coral,
                enabled = enabled
            )

            KlickText(
                text = stringResource(
                    when (mode) {
                        ExifCleanMode.STANDARD -> R.string.exif_cleaner_mode_standard_desc
                        ExifCleanMode.DEEP_REENCODE -> R.string.exif_cleaner_mode_deep_desc
                    }
                ),
                style = KlickTextStyle.LabelMedium,
                muted = true
            )

            if (mode == ExifCleanMode.STANDARD && hasNonJpeg) {
                KlickBanner(
                    message = stringResource(R.string.exif_cleaner_non_jpeg_fallback_hint),
                    tone = KlickBannerTone.Info
                )
            }
        }
    }
}
