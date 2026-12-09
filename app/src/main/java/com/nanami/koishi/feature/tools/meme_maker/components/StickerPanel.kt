package com.nanami.koishi.feature.tools.meme_maker.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickProgressBar
import com.nanami.klickui.components.controls.KlickSlider
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.foundation.klickShadowSafeHorizontalScroll
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.meme_maker.MemeMaskTool
import com.nanami.koishi.feature.tools.meme_maker.data.MemeLocalSticker
import com.nanami.koishi.feature.tools.meme_maker.engine.MemeAssetPack
import com.nanami.koishi.feature.tools.meme_maker.engine.MemeStickerAsset
import com.nanami.koishi.feature.tools.meme_maker.engine.PlacedSticker
import com.nanami.koishi.feature.tools.meme_maker.engine.StickerKind
import com.nanami.koishi.feature.tools.meme_maker.engine.StickerTransform
import com.nanami.koishi.feature.tools.meme_maker.engine.VectorPath

@Composable
fun StickerLibraryPanel(
    packs: List<MemeAssetPack>,
    assets: List<MemeStickerAsset>,
    localStickers: List<MemeLocalSticker>,
    downloadingPackId: String?,
    downloadProgress: Float,
    onCollapse: () -> Unit,
    onDownloadPack: (String) -> Unit,
    onRemovePack: (String) -> Unit,
    onPickAsset: (MemeStickerAsset) -> Unit,
    onImportLocal: () -> Unit,
    onPickLocal: (MemeLocalSticker) -> Unit,
    onRemoveLocal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val localLabel = stringResource(R.string.meme_local_stickers)
    val tabs = remember(packs, localLabel) {
        packs.map { it.id to it.name } + listOf(LOCAL_TAB_ID to localLabel)
    }
    var selectedTabId by remember { mutableStateOf<String?>(null) }
    val activeTabId = selectedTabId?.takeIf { id -> tabs.any { it.first == id } }
        ?: tabs.firstOrNull()?.first

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KlickText(
                    text = stringResource(R.string.meme_sticker_library),
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                KlickIconButton(
                    icon = Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(R.string.meme_panel_collapse),
                    size = 32.dp,
                    iconSize = 18.dp,
                    backgroundColor = colors.canvas,
                    onClick = onCollapse
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .klickShadowSafeHorizontalScroll(
                        state = rememberScrollState(),
                        shadowOffset = KlickTheme.elevation.shadowOffset,
                    ),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                tabs.forEach { (id, label) ->
                    KlickChip(
                        label = label,
                        selected = id == activeTabId,
                        selectedAccent = KlickAccent.Coral,
                        onClick = { selectedTabId = id }
                    )
                }
            }

            if (activeTabId == LOCAL_TAB_ID) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickButton(
                        text = stringResource(R.string.meme_import_sticker),
                        variant = KlickButtonVariant.Surface,
                        leadingIcon = Icons.Rounded.AddPhotoAlternate,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        onClick = onImportLocal
                    )
                    Spacer(Modifier.weight(1f))
                    if (localStickers.isNotEmpty()) {
                        KlickText(
                            text = stringResource(R.string.meme_local_stickers_hint),
                            style = KlickTextStyle.LabelSmall,
                            muted = true
                        )
                    }
                }

                if (localStickers.isEmpty()) {
                    PanelPlaceholder(text = stringResource(R.string.meme_local_stickers_empty))
                } else {
                    StickerGrid(
                        items = localStickers,
                        keyOf = { it.uri },
                        modelOf = { it.uri },
                        labelOf = { it.name },
                        onPick = { onPickLocal(it) },
                        onLongPress = { onRemoveLocal(it.uri) }
                    )
                }
            } else {
                val pack = packs.find { it.id == activeTabId }
                val packAssets = assets.filter { it.packId == activeTabId }
                val isDownloading = downloadingPackId == activeTabId

                when {
                    isDownloading -> {
                        KlickProgressBar(
                            progress = downloadProgress,
                            accent = KlickAccent.Coral,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PanelPlaceholder(text = stringResource(R.string.meme_pack_downloading))
                    }

                    packAssets.isEmpty() -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KlickButton(
                                text = stringResource(R.string.meme_pack_download),
                                variant = KlickButtonVariant.Accent,
                                accent = KlickAccent.Coral,
                                leadingIcon = Icons.Rounded.Download,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                onClick = { pack?.let { onDownloadPack(it.id) } }
                            )
                        }
                        PanelPlaceholder(text = stringResource(R.string.meme_pack_not_downloaded))
                    }

                    else -> {
                        StickerGrid(
                            items = packAssets,
                            keyOf = { it.source.key },
                            modelOf = { it.file },
                            labelOf = { it.displayName },
                            onPick = { onPickAsset(it) }
                        )
                        KlickButton(
                            text = stringResource(R.string.meme_pack_remove),
                            variant = KlickButtonVariant.Ghost,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            onClick = { pack?.let { onRemovePack(it.id) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelPlaceholder(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(GRID_HEIGHT),
        contentAlignment = Alignment.Center
    ) {
        KlickText(
            text = text,
            style = KlickTextStyle.LabelSmall,
            muted = true
        )
    }
}

@Composable
private fun <T> StickerGrid(
    items: List<T>,
    keyOf: (T) -> String,
    modelOf: (T) -> Any,
    labelOf: (T) -> String,
    onPick: (T) -> Unit,
    onLongPress: ((T) -> Unit)? = null
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
        contentPadding = PaddingValues(vertical = 2.dp),
        modifier = Modifier.height(GRID_HEIGHT)
    ) {
        items(items, key = { keyOf(it) }) { item ->
            KlickSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                onClick = { onPick(item) },
                onLongClick = onLongPress?.let { callback -> { callback(item) } },
                contentPadding = PaddingValues(2.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = modelOf(item),
                    contentDescription = labelOf(item),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

@Composable
fun ForegroundMaskPanel(
    tool: MemeMaskTool,
    brushSize: Float,
    hasMask: Boolean,
    penPath: VectorPath?,
    onToolChanged: (MemeMaskTool) -> Unit,
    onBrushSizeChanged: (Float) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onClosePenPath: () -> Unit,
    onUndoPenAnchor: () -> Unit,
    onCommitPenPath: () -> Unit,
    onCancelPenPath: () -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterMd)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            KlickText(
                text = stringResource(
                    when (tool) {
                        MemeMaskTool.PEN -> R.string.meme_pen_hint
                        MemeMaskTool.PAINT,
                        MemeMaskTool.ERASE -> R.string.meme_foreground_hint
                    }
                ),
                style = KlickTextStyle.LabelSmall,
                muted = true
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .klickShadowSafeHorizontalScroll(
                        state = rememberScrollState(),
                        shadowOffset = KlickTheme.elevation.shadowOffset,
                    ),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickChip(
                    label = stringResource(R.string.meme_mask_paint),
                    selected = tool == MemeMaskTool.PAINT,
                    leadingIcon = Icons.Rounded.Brush,
                    selectedAccent = KlickAccent.Coral,
                    onClick = { onToolChanged(MemeMaskTool.PAINT) }
                )
                KlickChip(
                    label = stringResource(R.string.meme_mask_erase),
                    selected = tool == MemeMaskTool.ERASE,
                    leadingIcon = Icons.Rounded.Delete,
                    selectedAccent = KlickAccent.Coral,
                    onClick = { onToolChanged(MemeMaskTool.ERASE) }
                )
                KlickChip(
                    label = stringResource(R.string.meme_mask_pen),
                    selected = tool == MemeMaskTool.PEN,
                    leadingIcon = Icons.Rounded.Edit,
                    selectedAccent = KlickAccent.Coral,
                    onClick = { onToolChanged(MemeMaskTool.PEN) }
                )
            }

            when (tool) {
                MemeMaskTool.PAINT,
                MemeMaskTool.ERASE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KlickText(
                            text = stringResource(R.string.meme_mask_brush_size),
                            style = KlickTextStyle.LabelMedium,
                            muted = true,
                            modifier = Modifier.width(72.dp)
                        )
                        KlickSlider(
                            value = brushSize.coerceIn(MIN_MASK_BRUSH_SIZE, MAX_MASK_BRUSH_SIZE),
                            onValueChange = onBrushSizeChanged,
                            valueRange = MIN_MASK_BRUSH_SIZE..MAX_MASK_BRUSH_SIZE,
                            activeTrackColor = colors.accents.coral,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                MemeMaskTool.PEN -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KlickText(
                            text = stringResource(R.string.meme_pen_nodes, penPath?.anchors?.size ?: 0),
                            style = KlickTextStyle.LabelMedium,
                            muted = true
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        KlickButton(
                            text = stringResource(R.string.meme_pen_undo),
                            variant = KlickButtonVariant.Ghost,
                            enabled = penPath?.anchors?.isNotEmpty() == true,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            onClick = onUndoPenAnchor
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                    ) {
                        KlickButton(
                            text = stringResource(R.string.meme_pen_close),
                            variant = KlickButtonVariant.Surface,
                            enabled = (penPath?.anchors?.size ?: 0) >= 3,
                            modifier = Modifier.weight(1f),
                            onClick = onClosePenPath
                        )
                        KlickButton(
                            text = stringResource(R.string.meme_pen_commit),
                            variant = KlickButtonVariant.Accent,
                            accent = KlickAccent.Coral,
                            enabled = (penPath?.anchors?.size ?: 0) >= 2,
                            modifier = Modifier.weight(1f),
                            onClick = onCommitPenPath
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickIconButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = stringResource(R.string.meme_mask_undo),
                    enabled = hasMask,
                    size = 36.dp,
                    iconSize = 18.dp,
                    backgroundColor = colors.canvas,
                    onClick = onUndo
                )
                KlickIconButton(
                    icon = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(R.string.meme_mask_clear),
                    enabled = hasMask,
                    size = 36.dp,
                    iconSize = 18.dp,
                    backgroundColor = colors.canvas,
                    onClick = onClear
                )
                if (penPath != null) {
                    KlickButton(
                        text = stringResource(R.string.meme_pen_cancel),
                        variant = KlickButtonVariant.Ghost,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = onCancelPenPath
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                KlickButton(
                    text = stringResource(R.string.meme_cancel),
                    variant = KlickButtonVariant.Surface,
                    modifier = Modifier.weight(1f),
                    onClick = onCancel
                )
                KlickButton(
                    text = stringResource(R.string.meme_confirm),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Coral,
                    modifier = Modifier.weight(1f),
                    onClick = onConfirm
                )
            }
        }
    }
}

@Composable
fun StickerTuningPanel(
    sticker: PlacedSticker?,
    onTransformChanged: (StickerTransform) -> Unit,
    onEditText: () -> Unit,
    onFlip: () -> Unit,
    onDuplicate: () -> Unit,
    onBringToFront: () -> Unit,
    onSendToBack: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val hasSelection = sticker != null
    val transform = sticker?.transform ?: StickerTransform()

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(horizontal = spacing.gutterMd, vertical = spacing.gutterSm)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StickerAction(Icons.Rounded.VerticalAlignTop, R.string.meme_action_front, onBringToFront, hasSelection)
                StickerAction(Icons.Rounded.VerticalAlignBottom, R.string.meme_action_back, onSendToBack, hasSelection)
                StickerAction(Icons.Rounded.ContentCopy, R.string.meme_action_duplicate, onDuplicate, hasSelection)
                StickerAction(Icons.Rounded.Flip, R.string.meme_action_flip, onFlip, hasSelection)
                StickerAction(
                    icon = Icons.Rounded.TextFields,
                    labelRes = R.string.meme_action_edit_text,
                    onClick = onEditText,
                    enabled = sticker?.kind == StickerKind.TEXT
                )
                StickerAction(Icons.Rounded.Delete, R.string.meme_action_delete, onDelete, hasSelection)
            }

            TransformSlider(
                label = stringResource(R.string.meme_action_scale),
                value = transform.scale.coerceIn(MIN_SCALE, MAX_SCALE),
                valueRange = MIN_SCALE..MAX_SCALE,
                enabled = hasSelection,
                onChange = { onTransformChanged(transform.copy(scale = it)) }
            )
            TransformSlider(
                label = stringResource(R.string.meme_action_rotation),
                value = transform.rotation.coerceIn(MIN_ROTATION, MAX_ROTATION),
                valueRange = MIN_ROTATION..MAX_ROTATION,
                enabled = hasSelection,
                onChange = { onTransformChanged(transform.copy(rotation = it)) }
            )
            TransformSlider(
                label = stringResource(R.string.meme_action_alpha),
                value = transform.alpha.coerceIn(0f, 1f),
                valueRange = 0f..1f,
                enabled = hasSelection,
                onChange = { onTransformChanged(transform.copy(alpha = it)) }
            )
        }
    }
}

@Composable
private fun StickerAction(
    icon: ImageVector,
    labelRes: Int,
    onClick: () -> Unit,
    enabled: Boolean
) {
    val colors = KlickTheme.colors
    val label = stringResource(labelRes)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        KlickIconButton(
            icon = icon,
            contentDescription = label,
            enabled = enabled,
            size = 36.dp,
            iconSize = 18.dp,
            backgroundColor = colors.canvas,
            onClick = onClick
        )
        KlickText(
            text = label,
            style = KlickTextStyle.LabelSmall,
            color = if (enabled) colors.onSurfaceMuted else colors.onSurfaceMuted.copy(alpha = DISABLED_ALPHA),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TransformSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onChange: (Float) -> Unit
) {
    val colors = KlickTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KlickText(
            text = label,
            style = KlickTextStyle.LabelMedium,
            color = if (enabled) colors.onSurfaceMuted else colors.onSurfaceMuted.copy(alpha = DISABLED_ALPHA),
            modifier = Modifier.width(56.dp)
        )
        KlickSlider(
            value = value,
            onValueChange = onChange,
            valueRange = valueRange,
            enabled = enabled,
            activeTrackColor = colors.accents.coral,
            modifier = Modifier.weight(1f)
        )
    }
}

private const val LOCAL_TAB_ID = "local"
private val GRID_HEIGHT = 132.dp
private const val MIN_SCALE = 0.03f
private const val MAX_SCALE = 3f
private const val MIN_ROTATION = -180f
private const val MAX_ROTATION = 180f
private const val DISABLED_ALPHA = 0.38f

private const val MIN_MASK_BRUSH_SIZE = 0.005f
private const val MAX_MASK_BRUSH_SIZE = 0.15f
