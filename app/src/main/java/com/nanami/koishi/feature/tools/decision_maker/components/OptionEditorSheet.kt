package com.nanami.koishi.feature.tools.decision_maker.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.foundation.klickShadowSafeVerticalScroll
import com.nanami.klickui.components.controls.KlickLabeledSlider
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionIds
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionOption
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionTopic
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionWeight
import com.nanami.koishi.feature.tools.decision_maker.engine.sanitized

@Composable
fun OptionEditorSheet(
    visible: Boolean,
    topic: DecisionTopic?,
    onDismiss: () -> Unit,
    onSave: (DecisionTopic) -> Unit
) {
    val activeTopic = topic ?: return
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    var title by remember(activeTopic.id, visible) { mutableStateOf(activeTopic.title) }
    var options by remember(activeTopic.id, visible) { mutableStateOf(activeTopic.options) }
    var bulkInput by remember(activeTopic.id, visible) { mutableStateOf("") }

    LaunchedEffect(activeTopic.id, visible) {
        if (visible) {
            title = activeTopic.title
            options = activeTopic.options
            bulkInput = ""
        }
    }

    val bulkCandidates = remember(bulkInput) { parseBulkOptions(bulkInput) }
    val validCount = options.count { it.text.isNotBlank() }
    val canSave = title.isNotBlank() && validCount > 0

    fun updateOption(id: String, transform: (DecisionOption) -> DecisionOption) {
        options = options.map { if (it.id == id) transform(it) else it }
    }

    fun appendBulk() {
        val existing = options.map { it.text.trim() }.toMutableSet()
        val appended = bulkCandidates
            .filter { existing.add(it) }
            .map { DecisionOption(id = DecisionIds.newOptionId(), text = it, weight = DecisionWeight.MIN) }
        if (appended.isNotEmpty()) {
            options = options + appended
            bulkInput = ""
        }
    }

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.decision_editor_title),
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                KlickButton(
                    text = stringResource(R.string.dialog_cancel),
                    variant = KlickButtonVariant.Surface,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss
                )
                KlickButton(
                    text = stringResource(R.string.decision_editor_save),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Yellow,
                    enabled = canSave,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onSave(activeTopic.copy(title = title, options = options).sanitized())
                    }
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp)
                .klickShadowSafeVerticalScroll(
                    state = rememberScrollState(),
                    shadowOffset = KlickTheme.elevation.shadowOffset,
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.decision_editor_topic_name),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
            )

            KlickText(
                text = stringResource(R.string.decision_editor_weight_hint),
                style = KlickTextStyle.LabelSmall,
                muted = true
            )

            options.forEach { option ->
                OptionRow(
                    option = option,
                    onTextChange = { text -> updateOption(option.id) { it.copy(text = text) } },
                    onWeightChange = { weight ->
                        updateOption(option.id) { it.copy(weight = DecisionWeight.clamp(weight)) }
                    },
                    onRemove = { options = options.filterNot { it.id == option.id } }
                )
            }

            KlickButton(
                text = stringResource(R.string.decision_editor_add_option),
                variant = KlickButtonVariant.Surface,
                leadingIcon = Icons.Rounded.Add,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    options = options + DecisionOption(
                        id = DecisionIds.newOptionId(),
                        text = "",
                        weight = DecisionWeight.MIN
                    )
                }
            )

            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.medium,
                backgroundColor = colors.canvas,
                shadowEnabled = false,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    KlickText(
                        text = stringResource(R.string.decision_editor_bulk_title),
                        style = KlickTextStyle.TitleMedium
                    )
                    KlickTextField(
                        value = bulkInput,
                        onValueChange = { bulkInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = stringResource(R.string.decision_editor_bulk_hint),
                        singleLine = false,
                        maxLines = 6
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KlickText(
                            text = stringResource(
                                R.string.decision_editor_bulk_parsed,
                                bulkCandidates.size
                            ),
                            style = KlickTextStyle.LabelSmall,
                            muted = true,
                            modifier = Modifier.weight(1f)
                        )
                        KlickButton(
                            text = stringResource(R.string.decision_editor_bulk_add),
                            variant = KlickButtonVariant.Accent,
                            accent = KlickAccent.Mint,
                            enabled = bulkCandidates.isNotEmpty(),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            onClick = { appendBulk() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    option: DecisionOption,
    onTextChange: (String) -> Unit,
    onWeightChange: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = colors.canvas,
        shadowEnabled = false,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                KlickTextField(
                    value = option.text,
                    onValueChange = onTextChange,
                    modifier = Modifier.weight(1f),
                    placeholder = stringResource(R.string.decision_editor_option_hint),
                    singleLine = true
                )
                KlickIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.decision_editor_remove_option),
                    size = 36.dp,
                    iconSize = 18.dp,
                    backgroundColor = colors.surface,
                    iconTint = colors.accents.coral,
                    onClick = onRemove
                )
            }
            KlickLabeledSlider(
                label = stringResource(R.string.decision_editor_weight, option.weight),
                value = option.weight.toFloat(),
                onValueChange = { onWeightChange(it.toInt()) },
                valueRange = DecisionWeight.MIN.toFloat()..DecisionWeight.MAX.toFloat(),
                steps = DecisionWeight.MAX - DecisionWeight.MIN - 1,
                valueFormatter = { "${it.toInt()}x" },
                accent = KlickAccent.Yellow
            )
        }
    }
}

private fun parseBulkOptions(raw: String): List<String> {
    val seen = LinkedHashSet<String>()
    raw.split('\n').forEach { line ->
        val text = line.trim()
        if (text.isNotEmpty()) seen.add(text)
    }
    return seen.toList()
}
