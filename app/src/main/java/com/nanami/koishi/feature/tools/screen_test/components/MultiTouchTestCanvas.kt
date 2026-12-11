package com.nanami.koishi.feature.tools.screen_test.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.klickui.components.foundation.KlickIcon
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.koishi.R
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private data class ActivePointerState(
    val id: Long,
    val slot: Int,
    val position: Offset
)

private data class PointerTrail(
    val slot: Int,
    val points: MutableList<Offset>
)

private val TouchPalette = listOf(
    Color(0xFF00E5FF),
    Color(0xFFFF4081),
    Color(0xFF76FF03),
    Color(0xFFFFD740),
    Color(0xFFB388FF),
    Color(0xFFFF6E40),
    Color(0xFF64FFDA),
    Color(0xFF40C4FF),
    Color(0xFFEEFF41),
    Color(0xFFFF80AB)
)

@Composable
fun MultiTouchTestCanvas(
    activeTouchCount: Int,
    maxTouchCount: Int,
    onTouchCountChanged: (Int) -> Unit,
    onReset: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePointers = remember { LinkedHashMap<Long, ActivePointerState>() }
    val pointerTrails = remember { LinkedHashMap<Long, PointerTrail>() }
    val assignedSlots = remember { LinkedHashMap<Long, Int>() }
    var nextSlotCounter by remember { mutableIntStateOf(0) }
    var redrawTick by remember { mutableIntStateOf(0) }
    var lastReportedCount by remember { mutableIntStateOf(-1) }
    var showLongPressPrompt by remember { mutableStateOf(false) }

    val latestOnTouchCountChanged by rememberUpdatedState(onTouchCountChanged)
    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(showLongPressPrompt) {
        if (showLongPressPrompt) {
            delay(1600L)
            showLongPressPrompt = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090B10))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            event.changes.forEach { change ->
                                val pointerId = change.id.value
                                if (change.pressed) {
                                    val slot = assignedSlots.getOrPut(pointerId) {
                                        val allocated = nextSlotCounter
                                        nextSlotCounter += 1
                                        allocated
                                    }
                                    activePointers[pointerId] = ActivePointerState(
                                        id = pointerId,
                                        slot = slot,
                                        position = change.position
                                    )
                                    val trail = pointerTrails.getOrPut(pointerId) {
                                        if (pointerTrails.size >= 16) {
                                            val oldestKey = pointerTrails.keys.firstOrNull { !activePointers.containsKey(it) }
                                                ?: pointerTrails.keys.firstOrNull()
                                            if (oldestKey != null) pointerTrails.remove(oldestKey)
                                        }
                                        PointerTrail(slot = slot, points = mutableListOf())
                                    }
                                    val lastPoint = trail.points.lastOrNull()
                                    if (lastPoint == null ||
                                        hypot(change.position.x - lastPoint.x, change.position.y - lastPoint.y) >= 4f
                                    ) {
                                        if (trail.points.size >= 240) {
                                            trail.points.removeAt(0)
                                        }
                                        trail.points.add(change.position)
                                    }
                                } else {
                                    activePointers.remove(pointerId)
                                }
                                change.consume()
                            }

                            val currentActiveIds = event.changes.filter { it.pressed }.map { it.id.value }.toSet()
                            activePointers.keys.retainAll(currentActiveIds)

                            val count = activePointers.size
                            if (count != lastReportedCount) {
                                lastReportedCount = count
                                latestOnTouchCountChanged(count)
                            }
                            redrawTick += 1
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            redrawTick

            val ringRadius = 44.dp.toPx()
            val innerRingRadius = 18.dp.toPx()
            val trailStroke = 3.dp.toPx()
            val ringStroke = 3.dp.toPx()
            val crosshairStroke = 1.dp.toPx()

            pointerTrails.values.forEach { trail ->
                if (trail.points.size >= 2) {
                    val color = TouchPalette[trail.slot % TouchPalette.size]
                    val path = Path().apply {
                        moveTo(trail.points.first().x, trail.points.first().y)
                        for (index in 1 until trail.points.size) {
                            val pt = trail.points[index]
                            lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = color.copy(alpha = 0.55f),
                        style = Stroke(
                            width = trailStroke,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            activePointers.values.forEachIndexed { displayIndex, pointer ->
                val color = TouchPalette[pointer.slot % TouchPalette.size]
                val pos = pointer.position

                drawLine(
                    color = color.copy(alpha = 0.42f),
                    start = Offset(0f, pos.y),
                    end = Offset(size.width, pos.y),
                    strokeWidth = crosshairStroke
                )
                drawLine(
                    color = color.copy(alpha = 0.42f),
                    start = Offset(pos.x, 0f),
                    end = Offset(pos.x, size.height),
                    strokeWidth = crosshairStroke
                )

                drawCircle(
                    color = color.copy(alpha = 0.16f),
                    radius = ringRadius,
                    center = pos
                )
                drawCircle(
                    color = color,
                    radius = ringRadius,
                    center = pos,
                    style = Stroke(width = ringStroke)
                )
                drawCircle(
                    color = Color.White,
                    radius = innerRingRadius,
                    center = pos,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = color,
                    radius = 5.dp.toPx(),
                    center = pos
                )

                val label = String.format(
                    Locale.US,
                    "#%d (%d, %d)",
                    displayIndex + 1,
                    pos.x.roundToInt(),
                    pos.y.roundToInt()
                )
                val layoutResult = textMeasurer.measure(
                    text = label,
                    style = TextStyle(
                        color = color,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                )
                val margin = 8.dp.toPx()
                val labelX = (pos.x - layoutResult.size.width / 2f)
                    .coerceIn(margin, (size.width - layoutResult.size.width - margin).coerceAtLeast(margin))
                val preferredAboveY = pos.y - ringRadius - layoutResult.size.height - 8.dp.toPx()
                val labelY = if (preferredAboveY >= margin) {
                    preferredAboveY
                } else {
                    (pos.y + ringRadius + 8.dp.toPx())
                        .coerceAtMost((size.height - layoutResult.size.height - margin).coerceAtLeast(margin))
                }
                drawText(
                    textLayoutResult = layoutResult,
                    topLeft = Offset(labelX, labelY)
                )
            }
        }

        if (activeTouchCount == 0 && maxTouchCount == 0) {
            KlickText(
                text = stringResource(R.string.screen_test_touch_empty_prompt),
                style = KlickTextStyle.TitleMedium,
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.statusBars))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            KlickSurface(
                shape = CircleShape,
                backgroundColor = Color(0xCC16181D),
                contentColor = Color.White,
                borderColor = Color.White.copy(alpha = 0.25f),
                shadowEnabled = false,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                KlickText(
                    text = stringResource(
                        R.string.screen_test_touch_hud_format,
                        activeTouchCount,
                        maxTouchCount
                    ),
                    style = KlickTextStyle.LabelMedium,
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KlickSurface(
                    shape = CircleShape,
                    backgroundColor = Color(0xCC16181D),
                    contentColor = Color.White,
                    borderColor = Color.White.copy(alpha = 0.25f),
                    shadowEnabled = false,
                    onClick = {
                        activePointers.clear()
                        pointerTrails.clear()
                        assignedSlots.clear()
                        nextSlotCounter = 0
                        lastReportedCount = 0
                        redrawTick += 1
                        onReset()
                    },
                    role = Role.Button,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KlickIcon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        KlickText(
                            text = stringResource(R.string.screen_test_touch_reset),
                            style = KlickTextStyle.LabelMedium,
                            color = Color.White
                        )
                    }
                }

                KlickSurface(
                    shape = CircleShape,
                    backgroundColor = Color(0xCC16181D),
                    contentColor = Color.White,
                    borderColor = Color.White.copy(alpha = 0.25f),
                    shadowEnabled = false,
                    onClick = { showLongPressPrompt = true },
                    onLongClick = onExit,
                    role = Role.Button,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KlickIcon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        KlickText(
                            text = stringResource(R.string.screen_test_touch_exit_long_press),
                            style = KlickTextStyle.LabelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showLongPressPrompt,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 40.dp)
        ) {
            KlickSurface(
                shape = CircleShape,
                backgroundColor = Color(0xCC16181D),
                contentColor = Color.White,
                borderColor = Color.White.copy(alpha = 0.25f),
                shadowEnabled = false,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
            ) {
                KlickText(
                    text = stringResource(R.string.screen_test_touch_long_press_hint),
                    style = KlickTextStyle.LabelMedium,
                    color = Color.White
                )
            }
        }
    }
}
