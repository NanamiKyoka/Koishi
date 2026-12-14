package com.nanami.koishi.feature.tools.worth_calculator.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.lists.KlickSwipeAction
import com.nanami.klickui.components.lists.KlickSwipeActionItem
import com.nanami.klickui.components.lists.KlickSwipeActionState
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.worth_calculator.engine.WorthAssessmentLevel
import com.nanami.koishi.feature.tools.worth_calculator.engine.WorthRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorthFormulaDialog(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.worth_formula_dialog_title),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_confirm),
            showDismissButton = false,
            onConfirm = onDismiss,
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.small,
                backgroundColor = colors.canvas,
                borderColor = colors.outline,
                shadowEnabled = false,
                contentPadding = PaddingValues(spacing.gutterMd)
            ) {
                KlickText(
                    text = stringResource(R.string.worth_formula_equation),
                    style = KlickTextStyle.LabelMedium,
                    color = colors.onSurface,
                    fontFamily = FontFamily.Monospace
                )
            }

            KlickText(
                text = stringResource(R.string.worth_formula_explanation),
                style = KlickTextStyle.BodyMedium,
                muted = true
            )
        }
    }
}

@Composable
fun WorthSaveDialog(
    visible: Boolean,
    initialTitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(visible, initialTitle) { mutableStateOf(initialTitle) }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.worth_save_dialog_title),
        subtitle = stringResource(R.string.worth_save_dialog_desc),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            onConfirm = {
                onConfirm(title.ifBlank { initialTitle })
                onDismiss()
            },
        )
    ) {
        KlickTextField(
            value = title,
            onValueChange = { title = it },
            label = stringResource(R.string.worth_save_dialog_name_hint),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun WorthHistorySheet(
    visible: Boolean,
    records: List<WorthRecord>,
    onSelectRecord: (WorthRecord) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val spacing = KlickTheme.spacing

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.worth_history_title),
        footer = if (records.isNotEmpty()) {
            {
                KlickButton(
                    text = stringResource(R.string.worth_history_clear),
                    onClick = onClearAll,
                    variant = KlickButtonVariant.Destructive,
                    leadingIcon = Icons.Rounded.DeleteOutline,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            null
        }
    ) {
        if (records.isEmpty()) {
            KlickEmptyState(
                title = stringResource(R.string.worth_history_empty),
                icon = Icons.Rounded.History,
                accent = KlickAccent.ElectricPurple,
                bordered = false
            )
        } else {
            val shadowOffset = KlickTheme.elevation.shadowOffset
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                items(records, key = { it.id }) { record ->
                    HistoryRecordItem(
                        record = record,
                        onClick = { onSelectRecord(record) },
                        onDelete = { onDeleteRecord(record.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRecordItem(
    record: WorthRecord,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val assessment = WorthAssessmentLevel.entries.find { it.id == record.assessmentId }
        ?: WorthAssessmentLevel.AVERAGE

    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
    val formattedTime = remember(record.timestamp) { dateFormat.format(Date(record.timestamp)) }
    val swipeState = remember(record.id) { KlickSwipeActionState() }
    val deleteLabel = stringResource(R.string.worth_delete)
    val endActions = remember(record.id, colors, deleteLabel, onDelete) {
        listOf(
            KlickSwipeAction(
                label = deleteLabel,
                icon = Icons.Rounded.DeleteOutline,
                containerColor = colors.accents.coral,
                contentColor = colors.contentColorFor(colors.accents.coral),
                onClick = onDelete,
            )
        )
    }

    KlickSwipeActionItem(
        state = swipeState,
        endActions = endActions,
    ) {
        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.medium,
            backgroundColor = colors.canvas,
            borderColor = colors.outline,
            onClick = onClick,
            contentPadding = PaddingValues(spacing.gutterMd)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    KlickText(
                        text = record.title,
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    KlickStatusBadge(
                        text = stringResource(assessment.titleRes),
                        accent = assessment.toKlickAccent()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
                    KlickText(
                        text = stringResource(
                            R.string.worth_record_score_format,
                            String.format(Locale.US, "%.2f", record.score)
                        ),
                        style = KlickTextStyle.LabelMedium,
                        color = colors.onSurface,
                        fontFamily = FontFamily.Monospace
                    )
                    KlickText(
                        text = "${record.salaryText} · ${record.dailySalaryText}",
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                }

                KlickText(
                    text = formattedTime,
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }
        }
    }
}
