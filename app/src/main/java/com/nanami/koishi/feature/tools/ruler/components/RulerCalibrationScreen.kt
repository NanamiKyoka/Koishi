package com.nanami.koishi.feature.tools.ruler.components

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickPopupMenu
import com.nanami.klickui.components.overlays.KlickPopupMenuEntry
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.ruler.engine.RulerPreferences

@Composable
fun RulerCalibrationScreen(
    onDismiss: () -> Unit,
    onCalibrationSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val basePxPerMm = remember { RulerPreferences.getBasePxPerMm(context) }
    var targetMm by remember { mutableFloatStateOf(RulerPreferences.getLastTargetMm(context)) }
    var currentBarX by remember { mutableFloatStateOf(targetMm * RulerPreferences.getCalibratedPxPerMm(context)) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var customInputText by remember { mutableStateOf(targetMm.toInt().toString()) }

    LaunchedEffect(targetMm) {
        currentBarX = targetMm * RulerPreferences.getCalibratedPxPerMm(context)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentBarX = offset.x.coerceIn(50f, size.width.toFloat())
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    currentBarX = (currentBarX + dragAmount.x).coerceIn(50f, size.width.toFloat())
                }
            }
    ) {
        val lineColor = Color(0xFF66BFA8)
        val thumbColor = Color(0xFF555E5B)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerY = size.height * 0.5f

            drawLine(
                color = lineColor,
                start = Offset(0f, centerY),
                end = Offset(currentBarX, centerY),
                strokeWidth = 4f,
                cap = StrokeCap.Square
            )

            val thumbWidth = 14f
            val thumbHeight = 64f
            val thumbPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = currentBarX - thumbWidth / 2,
                        top = centerY - thumbHeight / 2,
                        right = currentBarX + thumbWidth / 2,
                        bottom = centerY + thumbHeight / 2,
                        cornerRadius = CornerRadius(7f, 7f)
                    )
                )
            }
            drawPath(path = thumbPath, color = thumbColor)
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KlickIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.btn_back),
                size = 40.dp,
                shape = CircleShape,
                backgroundColor = colors.surface,
                onClick = onDismiss
            )
            Spacer(modifier = Modifier.width(10.dp))
            KlickText(
                text = stringResource(R.string.ruler_calibration_title),
                style = KlickTextStyle.TitleMedium,
                color = lineColor
            )
        }

        KlickSurface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 24.dp, top = 16.dp)
                .width(360.dp),
            shape = KlickTheme.shapes.medium,
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                KlickText(
                    text = stringResource(R.string.ruler_calibration_card_instruction),
                    style = KlickTextStyle.BodyMedium,
                    color = colors.onSurface
                )

                Spacer(modifier = Modifier.height(spacing.gutterMd))

                val id1ShortLabel = stringResource(R.string.ruler_calibration_id1_short)
                val id1LongLabel = stringResource(R.string.ruler_calibration_id1_long)
                val customLabel = stringResource(R.string.ruler_calibration_custom)
                val selectedLabel = when (targetMm) {
                    RulerPreferences.ID1_CARD_SHORT_MM -> id1ShortLabel
                    RulerPreferences.ID1_CARD_LONG_MM -> id1LongLabel
                    else -> "$customLabel (${targetMm.toInt()}mm)"
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    KlickText(
                        text = stringResource(R.string.ruler_calibration_method),
                        style = KlickTextStyle.LabelMedium,
                        color = lineColor
                    )
                    Box {
                        KlickButton(
                            text = selectedLabel,
                            variant = KlickButtonVariant.Surface,
                            trailingIcon = Icons.Rounded.ArrowDropDown,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = { dropdownExpanded = true }
                        )
                        KlickPopupMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            entries = listOf(
                                KlickPopupMenuEntry.Item(
                                    label = id1ShortLabel,
                                    highlighted = targetMm == RulerPreferences.ID1_CARD_SHORT_MM,
                                    onClick = { targetMm = RulerPreferences.ID1_CARD_SHORT_MM }
                                ),
                                KlickPopupMenuEntry.Item(
                                    label = id1LongLabel,
                                    highlighted = targetMm == RulerPreferences.ID1_CARD_LONG_MM,
                                    onClick = { targetMm = RulerPreferences.ID1_CARD_LONG_MM }
                                ),
                                KlickPopupMenuEntry.Item(
                                    label = customLabel,
                                    highlighted = targetMm != RulerPreferences.ID1_CARD_SHORT_MM &&
                                        targetMm != RulerPreferences.ID1_CARD_LONG_MM,
                                    onClick = {
                                        customInputText = targetMm.toInt().toString()
                                        showCustomDialog = true
                                    }
                                )
                            ),
                            accent = KlickAccent.Mint
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.gutterLg))

                KlickButton(
                    text = stringResource(R.string.ruler_calibration_finish),
                    variant = KlickButtonVariant.Accent,
                    accent = KlickAccent.Mint,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val calibratedPxPerMm = (currentBarX / targetMm).coerceAtLeast(1.0f)
                        val newScale = calibratedPxPerMm / basePxPerMm
                        RulerPreferences.setCalibrationScale(context, newScale)
                        RulerPreferences.setLastTargetMm(context, targetMm)
                        Toast.makeText(
                            context,
                            context.getString(R.string.ruler_calibration_success),
                            Toast.LENGTH_SHORT
                        ).show()
                        onCalibrationSaved()
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                KlickButton(
                    text = stringResource(R.string.ruler_calibration_reset),
                    variant = KlickButtonVariant.Ghost,
                    borderWidth = 0.dp,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    onClick = {
                        RulerPreferences.resetCalibration(context)
                        currentBarX = targetMm * basePxPerMm
                        Toast.makeText(
                            context,
                            context.getString(R.string.ruler_calibration_reset_success),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }

        KlickModalDialog(
            visible = showCustomDialog,
            onDismissRequest = { showCustomDialog = false },
            title = stringResource(R.string.ruler_calibration_custom_title),
            actions = KlickDialogActions(
                confirmText = stringResource(R.string.ruler_calibration_finish),
                dismissText = stringResource(android.R.string.cancel),
                confirmAccent = KlickAccent.Mint,
                onConfirm = {
                    val parsed = customInputText.toFloatOrNull()
                    if (parsed != null && parsed > 5.0f && parsed < 600.0f) {
                        targetMm = parsed
                    }
                    showCustomDialog = false
                },
            )
        ) {
            KlickTextField(
                value = customInputText,
                onValueChange = { customInputText = it },
                label = stringResource(R.string.ruler_calibration_custom_hint),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
