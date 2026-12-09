package com.nanami.koishi.feature.tools.prism_tank

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.navigation.KlickTabRow
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.picker.ImageSourceCard
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.prism_tank.engine.PrismTankFill
import com.nanami.koishi.feature.tools.prism_tank.engine.PrismTankParams
import com.nanami.koishi.feature.tools.prism_tank.engine.PrismTankRevealConfig
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PrismTankRoute(
    viewModel: PrismTankViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { message ->
            viewModel.onEvent(PrismTankUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = message)
            }
        }
    }

    PrismTankScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun PrismTankScreen(
    uiState: PrismTankUiState,
    onEvent: (PrismTankUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var previewImages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var previewIndex by remember { mutableIntStateOf(0) }

    val innerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { onEvent(PrismTankUiEvent.OnInnerImageSelected(it)) }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { onEvent(PrismTankUiEvent.OnCoverImageSelected(it)) }
    }
    val sourcePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { onEvent(PrismTankUiEvent.OnSourceImageSelected(it)) }
    }

    PrismTankHelpDialog(
        visible = uiState.isHelpDialogOpen,
        onDismiss = { onEvent(PrismTankUiEvent.OnToggleHelpDialog(false)) }
    )

    if (previewImages.isNotEmpty()) {
        ImagePreviewDialog(
            images = previewImages,
            initialIndex = previewIndex,
            albumFolder = AlbumFolders.PRISM_TANK,
            onDismissRequest = { previewImages = emptyList() }
        )
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.prism_tank_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    if (uiState.panel == PrismTankPanel.CREATE &&
                        (uiState.innerImage != null || uiState.coverImage != null)
                    ) {
                        KlickIconButton(
                            icon = Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.prism_tank_swap_images),
                            onClick = { onEvent(PrismTankUiEvent.OnSwapImages) }
                        )
                    }
                    KlickIconButton(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = stringResource(R.string.help),
                        onClick = { onEvent(PrismTankUiEvent.OnToggleHelpDialog(true)) }
                    )
                }
            )
        }
    ) { innerPadding ->
        AdaptiveContentWidth(
            maxWidth = 1200.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                KlickTabRow(
                    tabs = listOf(
                        stringResource(R.string.prism_tank_tab_create),
                        stringResource(R.string.prism_tank_tab_reveal)
                    ),
                    selectedIndex = if (uiState.panel == PrismTankPanel.CREATE) 0 else 1,
                    accent = KlickAccent.Coral,
                    onSelect = { index ->
                        onEvent(
                            PrismTankUiEvent.OnPanelChanged(
                                if (index == 0) PrismTankPanel.CREATE else PrismTankPanel.REVEAL
                            )
                        )
                    }
                )

                when (uiState.panel) {
                    PrismTankPanel.CREATE -> CreatePanel(
                        uiState = uiState,
                        onEvent = onEvent,
                        onPickInner = {
                            innerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickCover = {
                            coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPreview = {
                            previewImages = listOfNotNull(uiState.resultBitmap)
                            previewIndex = 0
                        }
                    )

                    PrismTankPanel.REVEAL -> RevealPanel(
                        uiState = uiState,
                        onEvent = onEvent,
                        onPickSource = {
                            sourcePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPreview = { index ->
                            previewImages = listOfNotNull(uiState.revealedInner, uiState.revealedCover)
                            previewIndex = index
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatePanel(
    uiState: PrismTankUiState,
    onEvent: (PrismTankUiEvent) -> Unit,
    onPickInner: () -> Unit,
    onPickCover: () -> Unit,
    onPreview: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            ImageSourceCard(
                title = stringResource(R.string.prism_tank_inner_image),
                subTitle = stringResource(R.string.prism_tank_inner_image_desc),
                badgeColor = colors.accents.coral,
                bitmap = uiState.innerImage?.bitmap,
                placeholderText = stringResource(R.string.prism_tank_tap_to_pick),
                onPick = onPickInner,
                onClear = { onEvent(PrismTankUiEvent.OnClearInnerImage) },
                modifier = Modifier.weight(1f)
            )
            ImageSourceCard(
                title = stringResource(R.string.prism_tank_cover_image),
                subTitle = stringResource(R.string.prism_tank_cover_image_desc),
                badgeColor = colors.accents.blue,
                bitmap = uiState.coverImage?.bitmap,
                placeholderText = stringResource(R.string.prism_tank_tap_to_pick),
                onPick = onPickCover,
                onClear = { onEvent(PrismTankUiEvent.OnClearCoverImage) },
                modifier = Modifier.weight(1f)
            )
        }

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.large,
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(spacing.gutterLg)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickText(
                        text = stringResource(R.string.prism_tank_params),
                        style = KlickTextStyle.TitleMedium
                    )
                    KlickButton(
                        text = stringResource(R.string.prism_tank_reset_params),
                        variant = KlickButtonVariant.Ghost,
                        leadingIcon = Icons.Rounded.Refresh,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = { onEvent(PrismTankUiEvent.OnResetParams) }
                    )
                }

                IntSlider(
                    label = stringResource(R.string.prism_tank_inner_threshold),
                    value = uiState.params.innerThreshold,
                    range = PrismTankParams.MIN_THRESHOLD..PrismTankParams.MAX_THRESHOLD,
                    onValueChange = { onEvent(PrismTankUiEvent.OnInnerThresholdChanged(it)) }
                )
                IntSlider(
                    label = stringResource(R.string.prism_tank_cover_threshold),
                    value = uiState.params.coverThreshold,
                    range = PrismTankParams.MIN_THRESHOLD..PrismTankParams.MAX_THRESHOLD,
                    onValueChange = { onEvent(PrismTankUiEvent.OnCoverThresholdChanged(it)) }
                )
                IntSlider(
                    label = stringResource(R.string.prism_tank_gap),
                    value = uiState.params.gap,
                    range = PrismTankParams.MIN_GAP..PrismTankParams.MAX_GAP,
                    onValueChange = { onEvent(PrismTankUiEvent.OnGapChanged(it)) }
                )
                IntSlider(
                    label = stringResource(R.string.prism_tank_slope),
                    value = uiState.params.slope,
                    range = PrismTankParams.MIN_SLOPE..PrismTankParams.MAX_SLOPE,
                    onValueChange = { onEvent(PrismTankUiEvent.OnSlopeChanged(it)) }
                )

                SwitchRow(
                    label = stringResource(R.string.prism_tank_inner_gray),
                    checked = uiState.params.isInnerGray,
                    onCheckedChange = { onEvent(PrismTankUiEvent.OnInnerGrayToggled(it)) }
                )
                SwitchRow(
                    label = stringResource(R.string.prism_tank_cover_gray),
                    checked = uiState.params.isCoverGray,
                    onCheckedChange = { onEvent(PrismTankUiEvent.OnCoverGrayToggled(it)) }
                )
                SwitchRow(
                    label = stringResource(R.string.prism_tank_reverse),
                    checked = uiState.params.isReverse,
                    onCheckedChange = { onEvent(PrismTankUiEvent.OnReverseToggled(it)) }
                )
            }
        }

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.large,
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(spacing.gutterLg)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                KlickText(
                    text = stringResource(R.string.prism_tank_preview_title),
                    style = KlickTextStyle.TitleMedium
                )

                val previewShape = KlickTheme.shapes.medium
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.6f)
                        .clip(previewShape)
                        .background(colors.canvas)
                        .border(
                            width = KlickTheme.elevation.borderWidth,
                            color = colors.outline,
                            shape = previewShape
                        )
                        .clickable(enabled = uiState.resultBitmap != null) { onPreview() },
                    contentAlignment = Alignment.Center
                ) {
                    val result = uiState.resultBitmap
                    if (result != null) {
                        Image(
                            bitmap = result.asImageBitmap(),
                            contentDescription = stringResource(R.string.prism_tank_preview_title),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                            colorFilter = exposureFilter(uiState.exposureGain)
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(spacing.gutterLg)
                        ) {
                            KlickIcon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = colors.onSurfaceMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(spacing.gutterSm))
                            KlickText(
                                text = if (uiState.hasBothImages) {
                                    stringResource(R.string.prism_tank_hint_ready)
                                } else {
                                    stringResource(R.string.prism_tank_hint_pick_both)
                                },
                                style = KlickTextStyle.BodyMedium,
                                muted = true,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (uiState.isProcessing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.scrim),
                            contentAlignment = Alignment.Center
                        ) {
                            KlickLoadingIndicator(accent = KlickAccent.Coral)
                        }
                    }
                }

                FloatSlider(
                    label = stringResource(R.string.prism_tank_exposure),
                    value = uiState.exposureGain,
                    range = PrismTankUiState.MIN_EXPOSURE_GAIN..PrismTankUiState.MAX_EXPOSURE_GAIN,
                    display = { String.format(Locale.US, "%.1fx", it) },
                    onValueChange = { onEvent(PrismTankUiEvent.OnExposureGainChanged(it)) }
                )
                KlickText(
                    text = stringResource(R.string.prism_tank_exposure_hint),
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.gutterLg),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickButton(
                text = stringResource(R.string.prism_tank_generate),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.AutoAwesome,
                enabled = uiState.hasBothImages && !uiState.isProcessing,
                modifier = Modifier.weight(1f),
                onClick = { onEvent(PrismTankUiEvent.OnGenerateTank) }
            )

            KlickButton(
                text = stringResource(R.string.prism_tank_save_lossless),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Coral,
                leadingIcon = Icons.Rounded.SaveAlt,
                enabled = uiState.canSave,
                loading = uiState.isSaving,
                modifier = Modifier.weight(1.2f),
                onClick = { onEvent(PrismTankUiEvent.OnSaveTank) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RevealPanel(
    uiState: PrismTankUiState,
    onEvent: (PrismTankUiEvent) -> Unit,
    onPickSource: () -> Unit,
    onPreview: (Int) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)) {
        ImageSourceCard(
            title = stringResource(R.string.prism_tank_source_image),
            subTitle = stringResource(R.string.prism_tank_source_desc),
            badgeColor = colors.accents.coral,
            bitmap = uiState.sourceImage?.bitmap,
            placeholderText = stringResource(R.string.prism_tank_tap_to_pick),
            onPick = onPickSource,
            onClear = { onEvent(PrismTankUiEvent.OnClearSourceImage) },
            modifier = Modifier.fillMaxWidth(fraction = 0.5f)
        )

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.large,
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(spacing.gutterLg)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickText(
                        text = stringResource(R.string.prism_tank_reveal_band),
                        style = KlickTextStyle.TitleMedium
                    )
                    KlickButton(
                        text = stringResource(R.string.prism_tank_reset_params),
                        variant = KlickButtonVariant.Ghost,
                        leadingIcon = Icons.Rounded.Refresh,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = { onEvent(PrismTankUiEvent.OnResetRevealConfig) }
                    )
                }

                IntSlider(
                    label = stringResource(R.string.prism_tank_reveal_lower),
                    value = uiState.revealConfig.lowerThreshold,
                    range = PrismTankRevealConfig.MIN_LOWER_THRESHOLD..PrismTankRevealConfig.MAX_THRESHOLD,
                    onValueChange = { onEvent(PrismTankUiEvent.OnRevealLowerChanged(it)) }
                )
                IntSlider(
                    label = stringResource(R.string.prism_tank_reveal_upper),
                    value = uiState.revealConfig.higherThreshold,
                    range = PrismTankRevealConfig.MIN_LOWER_THRESHOLD..PrismTankRevealConfig.MAX_THRESHOLD,
                    onValueChange = { onEvent(PrismTankUiEvent.OnRevealUpperChanged(it)) }
                )
                FloatSlider(
                    label = stringResource(R.string.prism_tank_reveal_contrast),
                    value = uiState.revealConfig.contrast,
                    range = PrismTankRevealConfig.MIN_CONTRAST..PrismTankRevealConfig.MAX_CONTRAST,
                    display = { String.format(Locale.US, "%.2f", it) },
                    onValueChange = { onEvent(PrismTankUiEvent.OnRevealContrastChanged(it)) }
                )

                KlickText(
                    text = stringResource(R.string.prism_tank_reveal_fill),
                    style = KlickTextStyle.LabelLarge
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    KlickChip(
                        label = stringResource(R.string.prism_tank_fill_black),
                        selected = uiState.revealConfig.fill == PrismTankFill.BLACK,
                        selectedAccent = KlickAccent.Coral,
                        onClick = { onEvent(PrismTankUiEvent.OnRevealFillChanged(PrismTankFill.BLACK)) }
                    )
                    KlickChip(
                        label = stringResource(R.string.prism_tank_fill_white),
                        selected = uiState.revealConfig.fill == PrismTankFill.WHITE,
                        selectedAccent = KlickAccent.Coral,
                        onClick = { onEvent(PrismTankUiEvent.OnRevealFillChanged(PrismTankFill.WHITE)) }
                    )
                    KlickChip(
                        label = stringResource(R.string.prism_tank_fill_transparent),
                        selected = uiState.revealConfig.fill == PrismTankFill.TRANSPARENT,
                        selectedAccent = KlickAccent.Coral,
                        onClick = { onEvent(PrismTankUiEvent.OnRevealFillChanged(PrismTankFill.TRANSPARENT)) }
                    )
                    KlickChip(
                        label = stringResource(R.string.prism_tank_fill_neighbor),
                        selected = uiState.revealConfig.fill == PrismTankFill.NEIGHBOR_AVG,
                        selectedAccent = KlickAccent.Coral,
                        onClick = { onEvent(PrismTankUiEvent.OnRevealFillChanged(PrismTankFill.NEIGHBOR_AVG)) }
                    )
                }
            }
        }

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.large,
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(spacing.gutterLg)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
                KlickText(
                    text = stringResource(R.string.prism_tank_preview_title),
                    style = KlickTextStyle.TitleMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                ) {
                    ResultThumb(
                        title = stringResource(R.string.prism_tank_result_inner),
                        bitmap = uiState.revealedInner,
                        onClick = { onPreview(0) },
                        modifier = Modifier.weight(1f)
                    )
                    ResultThumb(
                        title = stringResource(R.string.prism_tank_result_cover),
                        bitmap = uiState.revealedCover,
                        onClick = { onPreview(1) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (uiState.revealedInner == null && uiState.revealedCover == null) {
                    KlickText(
                        text = stringResource(R.string.prism_tank_hint_pick_source),
                        style = KlickTextStyle.BodyMedium,
                        muted = true
                    )
                }

                if (uiState.isProcessing) {
                    KlickLoadingIndicator(
                        size = 24.dp,
                        accent = KlickAccent.Coral,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.gutterLg),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickButton(
                text = stringResource(R.string.prism_tank_save_inner),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.SaveAlt,
                enabled = uiState.revealedInner != null && !uiState.isSaving,
                modifier = Modifier.weight(1f),
                onClick = { onEvent(PrismTankUiEvent.OnSaveRevealedInner) }
            )

            KlickButton(
                text = stringResource(R.string.prism_tank_save_cover),
                variant = KlickButtonVariant.Accent,
                accent = KlickAccent.Coral,
                leadingIcon = Icons.Rounded.SaveAlt,
                enabled = uiState.revealedCover != null && !uiState.isSaving,
                loading = uiState.isSaving,
                modifier = Modifier.weight(1f),
                onClick = { onEvent(PrismTankUiEvent.OnSaveRevealedCover) }
            )
        }
    }
}

@Composable
private fun ResultThumb(
    title: String,
    bitmap: Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val thumbShape = KlickTheme.shapes.small

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        KlickText(
            text = title,
            style = KlickTextStyle.LabelLarge
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(thumbShape)
                .background(colors.canvas)
                .border(
                    width = KlickTheme.elevation.borderWidth,
                    color = colors.outline,
                    shape = thumbShape
                )
                .clickable(enabled = bitmap != null) { onClick() },
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                KlickIcon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = colors.onSurfaceMuted.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        KlickText(
            text = label,
            style = KlickTextStyle.BodyMedium,
            modifier = Modifier.weight(1f)
        )
        KlickSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            checkedAccent = KlickAccent.Coral
        )
    }
}

@Composable
private fun IntSlider(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit
) {
    KlickLabeledSlider(
        label = label,
        value = value.toFloat(),
        onValueChange = { onValueChange(it.roundToInt()) },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        steps = (range.last - range.first - 1).coerceAtLeast(0),
        valueFormatter = { it.roundToInt().toString() },
        accent = KlickAccent.Coral
    )
}

@Composable
private fun FloatSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: (Float) -> String,
    onValueChange: (Float) -> Unit
) {
    KlickLabeledSlider(
        label = label,
        value = value.coerceIn(range.start, range.endInclusive),
        onValueChange = onValueChange,
        valueRange = range,
        valueFormatter = display,
        accent = KlickAccent.Coral
    )
}

@Composable
private fun PrismTankHelpDialog(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.prism_tank_help_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.help),
            showDismissButton = false,
            confirmAccent = KlickAccent.Coral,
            onConfirm = onDismiss,
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm)) {
            KlickText(
                text = stringResource(R.string.prism_tank_help_p1),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )
            KlickText(
                text = stringResource(R.string.prism_tank_help_p2),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )
            KlickText(
                text = stringResource(R.string.prism_tank_help_p3),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )
        }
    }
}

private fun exposureFilter(gain: Float): ColorFilter {
    val factor = gain.coerceAtLeast(0f)
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                factor, 0f, 0f, 0f, 0f,
                0f, factor, 0f, 0f, 0f,
                0f, 0f, factor, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}
