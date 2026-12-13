package com.nanami.koishi.feature.tools.color_picker

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.ZoomIn
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.overlays.KlickAlertDialog
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.color_picker.components.ColorDetailsDialog
import com.nanami.koishi.feature.tools.color_picker.components.ColorFavoritesView
import com.nanami.koishi.feature.tools.color_picker.components.ColorLoupe
import com.nanami.koishi.feature.tools.color_picker.components.ColorPreviewCard
import com.nanami.koishi.feature.tools.color_picker.components.MagnificationSheet
import com.nanami.koishi.feature.tools.color_picker.components.RepeatingIconButton
import com.nanami.koishi.feature.tools.color_picker.engine.FavoriteColor
import kotlinx.coroutines.launch

@Composable
fun ColorPickerRoute(
    viewModel: ColorPickerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()

    val userMessage = uiState.userMessageRes?.let { res ->
        uiState.userMessageArg?.let { stringResource(res, it) } ?: stringResource(res)
    }

    LaunchedEffect(uiState.userMessageRes, userMessage) {
        if (userMessage != null) {
            val tone = resolveColorPickerToastTone(uiState.userMessageRes)
            viewModel.onEvent(ColorPickerUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = userMessage, tone = tone)
            }
        }
    }

    ColorPickerScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun ColorPickerScreen(
    state: ColorPickerUiState,
    onEvent: (ColorPickerUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onEvent(ColorPickerUiEvent.OnImageSelected(it)) }
    }

    val launchPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    var cachedFavorite by remember { mutableStateOf<FavoriteColor?>(null) }
    LaunchedEffect(state.selectedFavoriteForDetails) {
        if (state.selectedFavoriteForDetails != null) {
            cachedFavorite = state.selectedFavoriteForDetails
        }
    }

    MagnificationSheet(
        visible = state.showMagnificationSheet,
        magnification = state.magnification,
        onMagnificationChange = { onEvent(ColorPickerUiEvent.OnMagnificationChange(it)) },
        onDismissRequest = { onEvent(ColorPickerUiEvent.OnShowMagnificationSheet(false)) }
    )

    ColorDetailsDialog(
        visible = state.selectedFavoriteForDetails != null,
        favorite = state.selectedFavoriteForDetails ?: cachedFavorite,
        onDismissRequest = { onEvent(ColorPickerUiEvent.OnSelectFavoriteForDetails(null)) },
        onCopyText = { text, msgRes ->
            onEvent(ColorPickerUiEvent.OnCopyText(text, msgRes))
        }
    )

    KlickAlertDialog(
        visible = state.showClearFavoritesDialog,
        onDismissRequest = { onEvent(ColorPickerUiEvent.OnDismissClearFavoritesDialog) },
        title = stringResource(R.string.color_picker_clear_favorites),
        confirmText = stringResource(R.string.color_picker_confirm_clear),
        dismissText = stringResource(R.string.dialog_cancel),
        onConfirm = { onEvent(ColorPickerUiEvent.OnConfirmClearFavorites) }
    ) {
        KlickText(
            text = stringResource(R.string.color_picker_clear_favorites_confirm),
            style = KlickTextStyle.BodyMedium,
            muted = true
        )
    }

    val pickerTabLabel = stringResource(R.string.color_picker_tab_picker)
    val favoritesTabLabel = stringResource(R.string.color_picker_tab_favorites)

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.color_picker_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    if (state.currentTab == ColorPickerTab.PICKER) {
                        KlickIconButton(
                            icon = Icons.Rounded.ZoomIn,
                            contentDescription = stringResource(R.string.color_picker_zoom_title),
                            onClick = { onEvent(ColorPickerUiEvent.OnShowMagnificationSheet(true)) }
                        )
                        if (state.bitmap != null) {
                            KlickIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.color_picker_clear_image),
                                backgroundColor = colors.accents.coral,
                                onClick = { onEvent(ColorPickerUiEvent.OnClearImage) }
                            )
                        }
                    } else if (state.favorites.isNotEmpty()) {
                        KlickIconButton(
                            icon = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.color_picker_clear_favorites),
                            backgroundColor = colors.accents.coral,
                            onClick = { onEvent(ColorPickerUiEvent.OnShowClearFavoritesDialog) }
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
            ) {
                KlickSegmentedControl(
                    options = ColorPickerTab.entries,
                    selectedOption = state.currentTab,
                    onOptionSelected = { onEvent(ColorPickerUiEvent.OnSelectTab(it)) },
                    optionLabel = { tab ->
                        when (tab) {
                            ColorPickerTab.PICKER -> pickerTabLabel
                            ColorPickerTab.FAVORITES -> favoritesTabLabel
                        }
                    },
                    accent = KlickAccent.Coral,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm)
                )

                if (state.currentTab == ColorPickerTab.PICKER) {
                    ColorPreviewCard(
                        color = state.selectedColor,
                        hexString = state.hexString,
                        rgbString = state.rgbString,
                        coordinateString = state.pixelCoordinateString,
                        isFavorite = state.isCurrentColorFavorite,
                        onToggleFavorite = { onEvent(ColorPickerUiEvent.OnToggleFavoriteCurrentColor) },
                        onCopyHex = {
                            onEvent(
                                ColorPickerUiEvent.OnCopyText(
                                    state.hexString,
                                    R.string.color_picker_copied_hex
                                )
                            )
                        },
                        onCopyRgb = {
                            onEvent(
                                ColorPickerUiEvent.OnCopyText(
                                    "rgb(${state.rgbString})",
                                    R.string.color_picker_copied_rgb
                                )
                            )
                        }
                    )

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(if (state.bitmap == null) Modifier.navigationBarsPadding() else Modifier)
                            .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterXs),
                        contentAlignment = Alignment.Center
                    ) {
                        val containerWidth = constraints.maxWidth.toFloat()
                        val containerHeight = constraints.maxHeight.toFloat()
                        val bitmap = state.bitmap

                        if (bitmap == null) {
                            KlickEmptyState(
                                title = stringResource(R.string.color_picker_upload_title),
                                icon = Icons.Rounded.AddPhotoAlternate,
                                accent = KlickAccent.Coral,
                                actionText = stringResource(R.string.color_picker_select_image),
                                actionVariant = KlickButtonVariant.Accent,
                                onAction = launchPhotoPicker
                            )
                        } else {
                            val scale = minOf(
                                containerWidth / bitmap.width.toFloat(),
                                containerHeight / bitmap.height.toFloat()
                            )
                            val displayedWidth = bitmap.width.toFloat() * scale
                            val displayedHeight = bitmap.height.toFloat() * scale
                            val offsetX = (containerWidth - displayedWidth) / 2f
                            val offsetY = (containerHeight - displayedHeight) / 2f

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(KlickTheme.shapes.medium)
                                    .background(Color(0xFF141414))
                                    .border(
                                        width = KlickTheme.elevation.borderWidth,
                                        color = colors.outline,
                                        shape = KlickTheme.shapes.medium
                                    )
                            ) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(bitmap, displayedWidth, displayedHeight, offsetX, offsetY) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val updatePos: (Offset) -> Unit = { pos ->
                                                    val relX = (pos.x - offsetX).coerceIn(0f, displayedWidth - 0.001f)
                                                    val relY = (pos.y - offsetY).coerceIn(0f, displayedHeight - 0.001f)
                                                    val px = (relX / displayedWidth * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                                                    val py = (relY / displayedHeight * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
                                                    onEvent(ColorPickerUiEvent.OnCursorMove(px, py))
                                                }
                                                updatePos(down.position)
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull() ?: break
                                                    if (change.pressed) {
                                                        updatePos(change.position)
                                                        change.consume()
                                                    } else {
                                                        break
                                                    }
                                                }
                                            }
                                        }
                                )

                                ColorLoupe(
                                    bitmap = bitmap,
                                    cursorX = state.cursorX,
                                    cursorY = state.cursorY,
                                    selectedColor = state.selectedColor,
                                    magnification = state.magnification,
                                    displayedWidth = displayedWidth,
                                    displayedHeight = displayedHeight,
                                    offsetX = offsetX,
                                    offsetY = offsetY
                                )
                            }
                        }
                    }

                    if (state.bitmap != null) {
                        KlickSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
                            backgroundColor = colors.surface,
                            borderColor = colors.outline,
                            shadowEnabled = false,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = spacing.gutterLg, vertical = spacing.gutterSm),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KlickIconButton(
                                    icon = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = stringResource(R.string.color_picker_change_image),
                                    size = 44.dp,
                                    backgroundColor = colors.canvas,
                                    onClick = launchPhotoPicker
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RepeatingIconButton(
                                        onClick = { onEvent(ColorPickerUiEvent.OnNudgeCursor(Direction.UP)) },
                                        enabled = true
                                    ) {
                                        KlickIcon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.color_picker_nudge_up)
                                        )
                                    }

                                    RepeatingIconButton(
                                        onClick = { onEvent(ColorPickerUiEvent.OnNudgeCursor(Direction.DOWN)) },
                                        enabled = true
                                    ) {
                                        KlickIcon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = stringResource(R.string.color_picker_nudge_down)
                                        )
                                    }

                                    RepeatingIconButton(
                                        onClick = { onEvent(ColorPickerUiEvent.OnNudgeCursor(Direction.LEFT)) },
                                        enabled = true
                                    ) {
                                        KlickIcon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                            contentDescription = stringResource(R.string.color_picker_nudge_left)
                                        )
                                    }

                                    RepeatingIconButton(
                                        onClick = { onEvent(ColorPickerUiEvent.OnNudgeCursor(Direction.RIGHT)) },
                                        enabled = true
                                    ) {
                                        KlickIcon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = stringResource(R.string.color_picker_nudge_right)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    ColorFavoritesView(
                        favorites = state.favorites,
                        onSelectDetails = { onEvent(ColorPickerUiEvent.OnSelectFavoriteForDetails(it)) },
                        onDeleteFavorite = { onEvent(ColorPickerUiEvent.OnDeleteFavorite(it)) },
                        onCopyText = { text, msgRes ->
                            onEvent(ColorPickerUiEvent.OnCopyText(text, msgRes))
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                    )
                }
            }
        }
    }
}

private fun resolveColorPickerToastTone(@StringRes messageRes: Int?): KlickToastTone = when (messageRes) {
    R.string.color_picker_copied_hex,
    R.string.color_picker_copied_rgb,
    R.string.color_picker_copied_value,
    R.string.color_picker_favorite_added,
    R.string.color_picker_clear_favorites_cleared -> KlickToastTone.Success
    R.string.color_picker_favorite_removed -> KlickToastTone.Default
    else -> KlickToastTone.Default
}
