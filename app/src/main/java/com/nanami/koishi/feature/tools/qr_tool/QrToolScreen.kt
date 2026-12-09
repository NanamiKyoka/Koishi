package com.nanami.koishi.feature.tools.qr_tool

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Square
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickCheckbox
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.components.overlays.KlickPopupMenu
import com.nanami.klickui.components.overlays.KlickPopupMenuEntry
import com.nanami.klickui.components.display.KlickResultCard
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.core.image.crop.rememberCropImageLauncher
import com.nanami.koishi.core.image.preview.ImagePreviewDialog
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.qr_tool.components.ColorPickerDialog
import com.nanami.koishi.feature.tools.qr_tool.components.ThemePickerBottomSheet
import com.nanami.koishi.feature.tools.qr_tool.engine.QrDotStyle
import com.nanami.koishi.feature.tools.qr_tool.scan.QrScanActivity
import kotlinx.coroutines.launch

@Composable
fun QrToolRoute(
    viewModel: QrToolViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()
    var showPreview by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.userMessage) {
        val msg = uiState.userMessage ?: return@LaunchedEffect
        viewModel.onEvent(QrToolUiEvent.OnClearUserMessage)
        coroutineScope.launch {
            toastHost?.showToast(message = msg)
        }
    }

    val scanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scannedText = result.data?.getStringExtra(QrScanActivity.EXTRA_RESULT_TEXT)
            if (!scannedText.isNullOrBlank()) {
                viewModel.onEvent(QrToolUiEvent.OnContentChange(scannedText))
            }
        }
    }

    val logoCropLauncher = rememberCropImageLauncher { uri ->
        viewModel.onEvent(QrToolUiEvent.OnLogoSelected(uri))
    }
    val bgCropLauncher = rememberCropImageLauncher { uri ->
        viewModel.onEvent(QrToolUiEvent.OnBgSelected(uri))
    }

    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val resetLabel = stringResource(R.string.qr_menu_reset)
    val clearLogoLabel = stringResource(R.string.qr_menu_clear_logo)
    val clearBgLabel = stringResource(R.string.qr_menu_clear_bg)

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            var menuExpanded by remember { mutableStateOf(false) }
            val menuEntries = buildList {
                add(
                    KlickPopupMenuEntry.Item(
                        label = resetLabel,
                        icon = Icons.Rounded.RestartAlt,
                        onClick = { viewModel.onEvent(QrToolUiEvent.OnResetDefaults) }
                    )
                )
                if (uiState.logoBitmap != null) {
                    add(
                        KlickPopupMenuEntry.Item(
                            label = clearLogoLabel,
                            icon = Icons.Rounded.DeleteOutline,
                            destructive = true,
                            onClick = { viewModel.onEvent(QrToolUiEvent.OnClearLogo) }
                        )
                    )
                }
                if (uiState.bgBitmap != null) {
                    add(
                        KlickPopupMenuEntry.Item(
                            label = clearBgLabel,
                            icon = Icons.Rounded.DeleteOutline,
                            destructive = true,
                            onClick = { viewModel.onEvent(QrToolUiEvent.OnClearBg) }
                        )
                    )
                }
            }

            KlickTopBar(
                title = stringResource(R.string.tool_qr_code_name),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.qr_btn_save),
                        backgroundColor = colors.accents.yellow,
                        onClick = { viewModel.onEvent(QrToolUiEvent.OnSaveToGallery) }
                    )
                    KlickIconButton(
                        icon = Icons.Rounded.QrCodeScanner,
                        contentDescription = stringResource(R.string.qr_btn_scan),
                        onClick = {
                            try {
                                val intent = Intent(context, QrScanActivity::class.java)
                                scanLauncher.launch(intent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                                coroutineScope.launch {
                                    toastHost?.showToast(
                                        message = context.getString(R.string.qr_scan_launch_failed, e.localizedMessage ?: ""),
                                        tone = KlickToastTone.Error
                                    )
                                }
                            }
                        }
                    )
                    Box {
                        KlickIconButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.qr_btn_more),
                            onClick = { menuExpanded = true }
                        )
                        KlickPopupMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            entries = menuEntries,
                            horizontalAlignment = Alignment.End
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 1200.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
            ) {
                KlickResultCard(
                    title = stringResource(R.string.tool_qr_code_name),
                    onExport = { viewModel.onEvent(QrToolUiEvent.OnSaveToGallery) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.gutterXs),
                        contentAlignment = Alignment.Center
                    ) {
                        KlickSurface(
                            modifier = Modifier
                                .size(204.dp)
                                .aspectRatio(1f),
                            shape = KlickTheme.shapes.medium,
                            backgroundColor = colors.surface,
                            borderColor = colors.outline,
                            shadowEnabled = uiState.qrBitmap != null,
                            onClick = if (uiState.qrBitmap != null) {
                                { showPreview = true }
                            } else {
                                null
                            },
                            contentPadding = PaddingValues(spacing.gutterSm),
                            contentAlignment = Alignment.Center
                        ) {
                            uiState.qrBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = stringResource(R.string.tool_qr_code_name),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(KlickTheme.shapes.small)
                                )
                            } ?: KlickLoadingIndicator(
                                size = 32.dp,
                                accent = KlickAccent.Mint
                            )
                        }
                    }
                }

                KlickTextField(
                    value = uiState.content,
                    onValueChange = { viewModel.onEvent(QrToolUiEvent.OnContentChange(it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.qr_content_label),
                    placeholder = stringResource(R.string.qr_content_placeholder),
                    singleLine = false,
                    maxLines = 5,
                    leadingIcon = {
                        KlickIcon(
                            imageVector = Icons.AutoMirrored.Rounded.Notes,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (uiState.content.isNotEmpty()) {
                        {
                            KlickIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.clear_search_desc),
                                size = 28.dp,
                                iconSize = 16.dp,
                                backgroundColor = colors.canvas,
                                onClick = { viewModel.onEvent(QrToolUiEvent.OnClearContent) }
                            )
                        }
                    } else {
                        null
                    }
                )

                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.large,
                    backgroundColor = colors.surface,
                    contentPadding = PaddingValues(spacing.gutterLg)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                        ) {
                            ColorCapsuleButton(
                                label = stringResource(R.string.qr_color_dark),
                                color = uiState.darkColor,
                                enabled = !uiState.isPickFromBg,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    viewModel.onEvent(QrToolUiEvent.OnOpenColorPicker(ColorPickerTarget.DARK))
                                }
                            )
                            ColorCapsuleButton(
                                label = stringResource(R.string.qr_color_light),
                                color = uiState.lightColor,
                                enabled = !uiState.isPickFromBg,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    viewModel.onEvent(QrToolUiEvent.OnOpenColorPicker(ColorPickerTarget.LIGHT))
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ColorCapsuleButton(
                                label = stringResource(R.string.qr_color_bg),
                                color = uiState.backgroundColor,
                                enabled = true,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    viewModel.onEvent(QrToolUiEvent.OnOpenColorPicker(ColorPickerTarget.BACKGROUND))
                                }
                            )
                            KlickButton(
                                text = stringResource(R.string.qr_select_theme),
                                variant = KlickButtonVariant.Surface,
                                leadingIcon = Icons.Rounded.Palette,
                                trailingIcon = Icons.Rounded.ChevronRight,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                onClick = { viewModel.onEvent(QrToolUiEvent.OnOpenThemePicker) }
                            )
                        }

                        KlickCheckbox(
                            checked = uiState.isPickFromBg,
                            onCheckedChange = { viewModel.onEvent(QrToolUiEvent.OnTogglePickFromBg(it)) },
                            label = stringResource(R.string.qr_extract_from_bg),
                            checkedAccent = KlickAccent.Mint
                        )
                    }
                }

                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.large,
                    backgroundColor = colors.surface,
                    contentPadding = PaddingValues(spacing.gutterLg)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            KlickText(
                                text = stringResource(R.string.qr_dot_style),
                                style = KlickTextStyle.TitleMedium
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                                KlickChip(
                                    label = stringResource(R.string.qr_style_square),
                                    selected = uiState.dotStyle == QrDotStyle.SQUARE,
                                    leadingIcon = Icons.Rounded.Square,
                                    selectedAccent = KlickAccent.Mint,
                                    onClick = { viewModel.onEvent(QrToolUiEvent.OnDotStyleChange(QrDotStyle.SQUARE)) }
                                )
                                KlickChip(
                                    label = stringResource(R.string.qr_style_circle),
                                    selected = uiState.dotStyle == QrDotStyle.CIRCLE,
                                    leadingIcon = Icons.Rounded.Circle,
                                    selectedAccent = KlickAccent.Mint,
                                    onClick = { viewModel.onEvent(QrToolUiEvent.OnDotStyleChange(QrDotStyle.CIRCLE)) }
                                )
                            }
                        }

                        KlickDivider(color = colors.outline.copy(alpha = 0.2f))

                        KlickLabeledSlider(
                            label = stringResource(R.string.qr_dot_scale),
                            value = uiState.dotScale,
                            onValueChange = { viewModel.onEvent(QrToolUiEvent.OnDotScaleChange(it)) },
                            valueRange = 0.3f..1.0f,
                            steps = 14,
                            valueFormatter = { "${(it * 100).toInt()}%" },
                            accent = KlickAccent.Mint
                        )

                        KlickLabeledSlider(
                            label = stringResource(R.string.qr_bg_alpha),
                            value = uiState.bgAlpha,
                            onValueChange = { viewModel.onEvent(QrToolUiEvent.OnBgAlphaChange(it)) },
                            valueRange = 0.0f..1.0f,
                            steps = 20,
                            valueFormatter = { "${(it * 100).toInt()}%" },
                            accent = KlickAccent.Yellow
                        )

                        KlickLabeledSlider(
                            label = stringResource(R.string.qr_margin),
                            value = uiState.marginDp,
                            onValueChange = { viewModel.onEvent(QrToolUiEvent.OnMarginChange(it)) },
                            valueRange = 0f..32f,
                            steps = 16,
                            valueFormatter = { "${it.toInt()}dp" },
                            accent = KlickAccent.Blue
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                ) {
                    KlickButton(
                        text = stringResource(
                            if (uiState.logoBitmap != null) R.string.qr_btn_change_logo else R.string.qr_btn_set_logo
                        ),
                        variant = KlickButtonVariant.Accent,
                        accent = KlickAccent.Mint,
                        leadingIcon = Icons.Rounded.AddPhotoAlternate,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        onClick = { logoCropLauncher.launch(isSquare = true, target = "logo") }
                    )

                    KlickButton(
                        text = stringResource(
                            if (uiState.bgBitmap != null) R.string.qr_btn_change_bg else R.string.qr_btn_set_bg
                        ),
                        variant = KlickButtonVariant.Accent,
                        accent = KlickAccent.Yellow,
                        leadingIcon = Icons.Rounded.AddPhotoAlternate,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        onClick = { bgCropLauncher.launch(isSquare = true, target = "bg") }
                    )
                }

                Spacer(modifier = Modifier.height(spacing.gutterMd))
            }

            ThemePickerBottomSheet(
                visible = uiState.showThemePicker,
                onDismissRequest = { viewModel.onEvent(QrToolUiEvent.OnDismissThemePicker) },
                onThemeSelected = { preset -> viewModel.onEvent(QrToolUiEvent.OnThemeSelected(preset)) }
            )

            uiState.activeColorPicker?.let { target ->
                val (title, currentColor) = when (target) {
                    ColorPickerTarget.DARK -> stringResource(R.string.qr_color_dark) to uiState.darkColor
                    ColorPickerTarget.LIGHT -> stringResource(R.string.qr_color_light) to uiState.lightColor
                    ColorPickerTarget.BACKGROUND -> stringResource(R.string.qr_color_bg) to uiState.backgroundColor
                }
                ColorPickerDialog(
                    title = title,
                    initialColor = currentColor,
                    onDismissRequest = { viewModel.onEvent(QrToolUiEvent.OnDismissColorPicker) },
                    onColorSelected = { selected ->
                        when (target) {
                            ColorPickerTarget.DARK -> viewModel.onEvent(QrToolUiEvent.OnDarkColorChange(selected))
                            ColorPickerTarget.LIGHT -> viewModel.onEvent(QrToolUiEvent.OnLightColorChange(selected))
                            ColorPickerTarget.BACKGROUND -> viewModel.onEvent(QrToolUiEvent.OnBackgroundColorChange(selected))
                        }
                    }
                )
            }

            if (showPreview && uiState.qrBitmap != null) {
                ImagePreviewDialog(
                    bitmap = uiState.qrBitmap,
                    title = stringResource(R.string.tool_qr_code_name),
                    albumFolder = AlbumFolders.QR_CODE,
                    onDismissRequest = { showPreview = false }
                )
            }
        }
    }
}

@Composable
private fun ColorCapsuleButton(
    label: String,
    color: Color,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = KlickTheme.colors
    KlickSurface(
        modifier = modifier,
        shape = CircleShape,
        backgroundColor = if (enabled) colors.surface else colors.canvas,
        contentColor = if (enabled) colors.onSurface else colors.onSurfaceMuted,
        borderColor = colors.outline,
        shadowEnabled = enabled,
        enabled = enabled,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (enabled) color else color.copy(alpha = 0.35f))
                    .border(
                        width = 1.dp,
                        color = colors.outline.copy(alpha = if (enabled) 1f else 0.45f),
                        shape = CircleShape
                    )
            )
            KlickText(
                text = label,
                style = KlickTextStyle.LabelMedium,
                color = if (enabled) colors.onSurface else colors.onSurfaceMuted,
                maxLines = 1
            )
        }
    }
}
