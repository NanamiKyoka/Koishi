package com.nanami.koishi.feature.tools.fake_detail.editor

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.controls.KlickColorPickerDialog
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.controls.KlickSegmentedControl
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.foundation.klickShadowSafeHorizontalScroll
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.fake_detail.canvas.IosBackgroundPresets
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarSpec
import com.nanami.koishi.feature.tools.fake_detail.core.model.AvatarType
import com.nanami.koishi.feature.tools.fake_detail.core.model.IosBackgroundKind
import com.nanami.koishi.feature.tools.fake_detail.core.model.IosBackgroundSpec
import com.nanami.koishi.feature.tools.fake_detail.generators.im.CanvasAvatar
import java.util.Locale

@Composable
fun EditorSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = KlickTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            KlickText(text = label, style = KlickTextStyle.LabelLarge, color = colors.onSurface)
            if (!subtitle.isNullOrBlank()) {
                KlickText(text = subtitle, style = KlickTextStyle.LabelSmall, color = colors.onSurfaceMuted)
            }
        }
        KlickSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun AvatarEditorRow(
    label: String,
    name: String,
    spec: AvatarSpec,
    bitmaps: Map<String, Bitmap>,
    onChangeSpec: (AvatarSpec) -> Unit,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KlickTheme.colors
    var showColorDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KlickText(text = label, style = KlickTextStyle.LabelLarge, color = colors.onSurface)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CanvasAvatar(
                spec = spec,
                name = name,
                bitmaps = bitmaps,
                size = 44.dp,
                shape = CircleShape,
                isDark = colors.isDark,
            )
            val defaultAvatarLbl = stringResource(R.string.fd_avatar_default)
            val letterAvatarLbl = stringResource(R.string.fd_avatar_letter)
            val photoAvatarLbl = stringResource(R.string.fd_avatar_photo)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KlickSegmentedControl(
                    options = AvatarType.entries,
                    selectedOption = spec.type,
                    onOptionSelected = { next ->
                        if (next == AvatarType.IMAGE && spec.imageId == null) {
                            onPickPhoto()
                        } else {
                            onChangeSpec(spec.copy(type = next))
                        }
                    },
                    optionLabel = {
                        when (it) {
                            AvatarType.DEFAULT -> defaultAvatarLbl
                            AvatarType.ALPHABET -> letterAvatarLbl
                            AvatarType.IMAGE -> photoAvatarLbl
                        }
                    },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (spec.type == AvatarType.ALPHABET) {
                KlickButton(
                    text = stringResource(R.string.fd_pick_color),
                    onClick = { showColorDialog = true },
                    variant = KlickButtonVariant.Surface,
                    leadingIcon = Icons.Rounded.Palette,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            KlickButton(
                text = stringResource(R.string.fd_choose_image),
                onClick = onPickPhoto,
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.AddPhotoAlternate,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            )
            if (spec.imageId != null) {
                KlickButton(
                    text = stringResource(R.string.fd_clear),
                    onClick = { onChangeSpec(spec.copy(type = AvatarType.DEFAULT, imageId = null)) },
                    variant = KlickButtonVariant.Ghost,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }

    KlickColorPickerDialog(
        visible = showColorDialog,
        onDismissRequest = { showColorDialog = false },
        initialColor = IosBackgroundPresets.parseHexColor(spec.colorHex),
        onConfirm = { picked ->
            val hex = String.format(Locale.US, "#%06X", picked.toArgb() and 0xFFFFFF)
            onChangeSpec(spec.copy(type = AvatarType.ALPHABET, colorHex = hex))
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IosBackgroundEditorSection(
    spec: IosBackgroundSpec,
    onChange: (IosBackgroundSpec) -> Unit,
    onPickPhoto: () -> Unit,
) {
    val colors = KlickTheme.colors
    var editingColorIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        KlickText(text = stringResource(R.string.fd_background_style), style = KlickTextStyle.LabelLarge, color = colors.onSurface)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IosBackgroundKind.entries.forEach { kind ->
                val label = when (kind) {
                    IosBackgroundKind.NONE -> stringResource(R.string.fd_bg_none)
                    IosBackgroundKind.COLOR -> stringResource(R.string.fd_bg_color)
                    IosBackgroundKind.SKY -> stringResource(R.string.fd_bg_sky)
                    IosBackgroundKind.WATER -> stringResource(R.string.fd_bg_water)
                    IosBackgroundKind.AURORA -> stringResource(R.string.fd_bg_aurora)
                    IosBackgroundKind.PHOTO -> stringResource(R.string.fd_bg_photo)
                }
                KlickChip(
                    label = label,
                    selected = spec.kind == kind,
                    onClick = {
                        if (kind == IosBackgroundKind.PHOTO && spec.imageId == null) {
                            onPickPhoto()
                        } else {
                            val defaultVar = when (kind) {
                                IosBackgroundKind.SKY -> "clear"
                                IosBackgroundKind.WATER -> "light"
                                IosBackgroundKind.AURORA -> "green"
                                else -> spec.variant
                            }
                            onChange(spec.copy(kind = kind, variant = defaultVar))
                        }
                    },
                )
            }
        }

        val variants = when (spec.kind) {
            IosBackgroundKind.SKY -> IosBackgroundPresets.skyVariants
            IosBackgroundKind.WATER -> IosBackgroundPresets.waterVariants
            IosBackgroundKind.AURORA -> IosBackgroundPresets.auroraVariants
            else -> emptyList()
        }
        if (variants.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                variants.forEach { variant ->
                    val grad = IosBackgroundPresets.gradientColorsFor(spec.copy(variant = variant))
                    val selected = spec.variant == variant
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) colors.primary else colors.surface)
                            .border(1.5.dp, if (selected) colors.outlineStrong else colors.outline, CircleShape)
                            .clickable(remember { MutableInteractionSource() }, null) {
                                onChange(spec.copy(variant = variant))
                            }
                            .padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(grad)),
                        )
                        KlickText(
                            text = variant.replaceFirstChar { it.uppercase() },
                            style = KlickTextStyle.LabelSmall,
                            color = if (selected) colors.contentColorFor(colors.primary) else colors.onSurface,
                        )
                    }
                }
            }
        }

        if (spec.kind == IosBackgroundKind.COLOR) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KlickButton(
                    text = "${stringResource(R.string.fd_color_1)} ${spec.colorHex}",
                    onClick = { editingColorIndex = 1 },
                    variant = KlickButtonVariant.Surface,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                )
                KlickButton(
                    text = "${stringResource(R.string.fd_color_2)} ${spec.color2Hex}",
                    onClick = { editingColorIndex = 2 },
                    variant = KlickButtonVariant.Surface,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }

        if (spec.kind == IosBackgroundKind.PHOTO) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KlickButton(
                    text = stringResource(R.string.fd_choose_image),
                    onClick = onPickPhoto,
                    variant = KlickButtonVariant.Surface,
                    leadingIcon = Icons.Rounded.AddPhotoAlternate,
                )
                if (spec.imageId != null) {
                    KlickButton(
                        text = stringResource(R.string.fd_clear),
                        onClick = { onChange(spec.copy(kind = IosBackgroundKind.NONE, imageId = null)) },
                        variant = KlickButtonVariant.Ghost,
                    )
                }
            }
        }
    }

    val idx = editingColorIndex
    KlickColorPickerDialog(
        visible = idx != null,
        onDismissRequest = { editingColorIndex = null },
        initialColor = IosBackgroundPresets.parseHexColor(if (idx == 2) spec.color2Hex else spec.colorHex),
        onConfirm = { picked ->
            val hex = String.format(Locale.US, "#%06X", picked.toArgb() and 0xFFFFFF)
            if (idx == 2) onChange(spec.copy(color2Hex = hex)) else onChange(spec.copy(colorHex = hex))
        },
    )
}

@Composable
fun MarkdownQuickToolbar(
    onInsertSnippet: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snippets = listOf(
        "H2" to "\n## Heading\n",
        "B" to "**bold**",
        "I" to "*italic*",
        "`code`" to "`code`",
        "```" to "\n```python\nprint(\"Hello\")\n```\n",
        "• List" to "\n- Item 1\n- Item 2\n",
        "1. List" to "\n1. Step one\n2. Step two\n",
        "Quote" to "\n> Quoted text\n",
        "Table" to "\n| Col A | Col B |\n|---|---|\n| 1 | 2 |\n",
        "---" to "\n---\n",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .klickShadowSafeHorizontalScroll(rememberScrollState(), KlickTheme.elevation.shadowOffset),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        snippets.forEach { (label, snippet) ->
            KlickChip(
                label = label,
                selected = false,
                onClick = { onInsertSnippet(snippet) },
            )
        }
    }
}

@Composable
fun MessageSummaryRow(
    senderLabel: String,
    bodyPreview: String,
    isSent: Boolean,
    isCenterLabel: Boolean,
    isEditing: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = KlickTheme.colors
    val badgeBg = when {
        isCenterLabel -> colors.surfaceSubtle
        isSent -> colors.accents.mint
        else -> colors.accents.blue
    }
    val badgeFg = colors.contentColorFor(badgeBg)

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = if (isEditing) colors.surfaceElevated else colors.surface,
        borderColor = if (isEditing) colors.outlineFocus else colors.outline,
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
                    .clickable(remember { MutableInteractionSource() }, null, onClick = onEdit),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        KlickText(text = senderLabel, style = KlickTextStyle.LabelSmall, color = badgeFg, maxLines = 1)
                    }
                }
                KlickText(
                    text = bodyPreview.ifBlank { "—" },
                    style = KlickTextStyle.BodyMedium,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                KlickIconButton(
                    icon = Icons.Rounded.ArrowUpward,
                    contentDescription = stringResource(R.string.fd_move_up),
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    size = 32.dp,
                    iconSize = 16.dp,
                )
                KlickIconButton(
                    icon = Icons.Rounded.ArrowDownward,
                    contentDescription = stringResource(R.string.fd_move_down),
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    size = 32.dp,
                    iconSize = 16.dp,
                )
                KlickIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.fd_duplicate),
                    onClick = onDuplicate,
                    size = 32.dp,
                    iconSize = 16.dp,
                )
                KlickIconButton(
                    icon = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.fd_edit),
                    onClick = onEdit,
                    size = 32.dp,
                    iconSize = 16.dp,
                )
                KlickIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.fd_delete),
                    onClick = onDelete,
                    size = 32.dp,
                    iconSize = 16.dp,
                )
            }
        }
    }
}

fun <T> List<T>.moveItem(fromIndex: Int, toIndex: Int): List<T> {
    if (fromIndex !in indices || toIndex !in indices || fromIndex == toIndex) return this
    val mutable = toMutableList()
    val item = mutable.removeAt(fromIndex)
    mutable.add(toIndex, item)
    return mutable
}
