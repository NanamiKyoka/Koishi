package com.nanami.koishi.feature.tools.decision_maker.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Restore
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.lists.KlickSwipeAction
import com.nanami.klickui.components.lists.KlickSwipeActionItem
import com.nanami.klickui.components.lists.KlickSwipeActionState
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.decision_maker.engine.DecisionTopic

private val CompactButtonPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)

@Composable
fun TopicManagerSheet(
    visible: Boolean,
    topics: List<DecisionTopic>,
    currentTopicId: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onEdit: (DecisionTopic) -> Unit,
    onDelete: (DecisionTopic) -> Unit,
    onCreate: () -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onRestoreBuiltIns: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.decision_topic_manage),
        footer = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    KlickButton(
                        text = stringResource(R.string.decision_topic_create),
                        variant = KlickButtonVariant.Accent,
                        accent = KlickAccent.Yellow,
                        leadingIcon = Icons.Rounded.Add,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                        contentPadding = CompactButtonPadding,
                        onClick = onCreate
                    )
                    KlickButton(
                        text = stringResource(R.string.decision_topic_import),
                        variant = KlickButtonVariant.Surface,
                        leadingIcon = Icons.Rounded.FileDownload,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                        contentPadding = CompactButtonPadding,
                        onClick = onImport
                    )
                    KlickButton(
                        text = stringResource(R.string.decision_topic_export),
                        variant = KlickButtonVariant.Surface,
                        leadingIcon = Icons.Rounded.FileUpload,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                        contentPadding = CompactButtonPadding,
                        onClick = onExport
                    )
                }

                KlickButton(
                    text = stringResource(R.string.decision_topic_restore_builtin),
                    variant = KlickButtonVariant.Ghost,
                    leadingIcon = Icons.Rounded.Restore,
                    borderWidth = 0.dp,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    onClick = onRestoreBuiltIns
                )
            }
        }
    ) {
        if (topics.isEmpty()) {
            KlickText(
                text = stringResource(R.string.decision_topic_empty),
                style = KlickTextStyle.BodyMedium,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp)
            )
        } else {
            val shadowOffset = KlickTheme.elevation.shadowOffset
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                contentPadding = PaddingValues(end = shadowOffset, bottom = shadowOffset),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                items(items = topics, key = { it.id }) { topic ->
                    TopicRow(
                        topic = topic,
                        selected = topic.id == currentTopicId,
                        onSelect = { onSelect(topic.id) },
                        onEdit = { onEdit(topic) },
                        onDelete = { onDelete(topic) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopicRow(
    topic: DecisionTopic,
    selected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = KlickTheme.colors
    val bgColor = if (selected) colors.accents.yellow else colors.canvas
    val fgColor = colors.contentColorFor(bgColor)
    val swipeState = remember(topic.id) { KlickSwipeActionState() }
    val editLabel = stringResource(R.string.decision_topic_edit)
    val deleteLabel = stringResource(R.string.decision_topic_delete)
    val endActions = remember(topic.id, colors, editLabel, deleteLabel, onEdit, onDelete) {
        listOf(
            KlickSwipeAction(
                label = editLabel,
                icon = Icons.Rounded.EditNote,
                containerColor = colors.accents.blue,
                contentColor = colors.contentColorFor(colors.accents.blue),
                onClick = onEdit,
            ),
            KlickSwipeAction(
                label = deleteLabel,
                icon = Icons.Rounded.DeleteOutline,
                containerColor = colors.accents.coral,
                contentColor = colors.contentColorFor(colors.accents.coral),
                onClick = onDelete,
            ),
        )
    }

    KlickSwipeActionItem(
        state = swipeState,
        endActions = endActions,
    ) {
        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = KlickTheme.shapes.medium,
            backgroundColor = bgColor,
            contentColor = fgColor,
            borderColor = colors.borderColorFor(bgColor),
            shadowEnabled = selected,
            onClick = onSelect,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selected) {
                        KlickIcon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    KlickText(
                        text = topic.title,
                        style = KlickTextStyle.TitleMedium,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                KlickText(
                    text = if (topic.isBuiltIn) {
                        stringResource(R.string.decision_topic_builtin_summary, topic.options.size)
                    } else {
                        stringResource(R.string.decision_topic_custom_summary, topic.options.size)
                    },
                    style = KlickTextStyle.LabelSmall,
                    color = if (selected) fgColor.copy(alpha = 0.8f) else colors.onSurfaceMuted
                )
            }
        }
    }
}
