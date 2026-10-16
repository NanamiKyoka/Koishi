package com.nanami.koishi.feature.tools.meme_maker.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.meme_maker.MemeEditMode
import com.nanami.koishi.feature.tools.meme_maker.MemeMaskTool
import com.nanami.koishi.feature.tools.meme_maker.engine.MaskOperation
import com.nanami.koishi.feature.tools.meme_maker.engine.MemeTextFont
import com.nanami.koishi.feature.tools.meme_maker.engine.NormalizedPoint
import com.nanami.koishi.feature.tools.meme_maker.engine.calculateImageFitRect
import com.nanami.koishi.feature.tools.meme_maker.engine.PlacedSticker
import com.nanami.koishi.feature.tools.meme_maker.engine.StickerKind
import com.nanami.koishi.feature.tools.meme_maker.engine.StickerTransform
import com.nanami.koishi.feature.tools.meme_maker.engine.TextStickerSpec
import com.nanami.koishi.feature.tools.meme_maker.engine.VectorAnchor
import com.nanami.koishi.feature.tools.meme_maker.engine.VectorPath
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 贴纸编辑画布。
 *
 * 单指拖动、双指缩放旋转，点击贴纸选中、点击空白处预览成图。
 * 手势过程中的变换值只在画布内部流转，抬手后才回写，避免拖动时整页重组。
 */
@Composable
fun StickerCanvas(
    background: Bitmap?,
    foregroundOverlay: Bitmap?,
    stickers: List<PlacedSticker>,
    stickerBitmaps: Map<String, Bitmap>,
    canvasWidth: Int,
    canvasHeight: Int,
    selectedStickerId: String?,
    editMode: MemeEditMode,
    maskTool: MemeMaskTool,
    maskBrushSize: Float,
    penPath: VectorPath?,
    onSelectSticker: (String?) -> Unit,
    onTransformSticker: (String, StickerTransform) -> Unit,
    onCommitMaskOperation: (MaskOperation) -> Unit,
    onPenPathChanged: (VectorPath?) -> Unit,
    onSmartSelect: (NormalizedPoint) -> Unit,
    onRequestPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()

        val availableWidth = constraints.maxWidth.toFloat()
        val availableHeight = constraints.maxHeight.toFloat()
        val canvasW = canvasWidth.coerceAtLeast(1).toFloat()
        val canvasH = canvasHeight.coerceAtLeast(1).toFloat()
        val widthScale = if (availableWidth > 0f) availableWidth / canvasW else Float.MAX_VALUE
        val heightScale = if (availableHeight > 0f) availableHeight / canvasH else Float.MAX_VALUE
        // 等比缩放到容器内并保持不放大，画布一旦溢出容器，贴纸的命中区域就会和绘制位置错位
        val fitScale = min(widthScale, heightScale)
            .takeIf { it.isFinite() && it > 0f }
            ?.coerceAtMost(1f)
            ?: 0f
        val drawWidth = canvasW * fitScale
        val drawHeight = canvasH * fitScale
        val shortSide = min(drawWidth, drawHeight)
        val backgroundFit = background?.let {
            calculateImageFitRect(
                sourceWidth = it.width,
                sourceHeight = it.height,
                targetWidth = drawWidth.roundToInt(),
                targetHeight = drawHeight.roundToInt()
            )
        }
        val maskPreviewColor = MaterialTheme.colorScheme.primary
        val penHitRadius = with(density) { 22.dp.toPx() }
        val smartTapSlop = with(density) { 12.dp.toPx() }

        val currentStickers by rememberUpdatedState(stickers)
        val bitmaps by rememberUpdatedState(stickerBitmaps)
        val selectedId by rememberUpdatedState(selectedStickerId)
        val transformCallback by rememberUpdatedState(onTransformSticker)
        val selectCallback by rememberUpdatedState(onSelectSticker)
        val previewCallback by rememberUpdatedState(onRequestPreview)

        var gestureOverride by remember { mutableStateOf<GestureOverride?>(null) }
        var draftMaskPoints by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
        var localPenPath by remember { mutableStateOf<VectorPath?>(null) }
        var penGestureActive by remember { mutableStateOf(false) }
        var selectedPenAnchorIndex by remember { mutableStateOf<Int?>(null) }

        LaunchedEffect(penPath, penGestureActive) {
            if (!penGestureActive) localPenPath = penPath
        }

        LaunchedEffect(editMode) {
            if (editMode != MemeEditMode.FOREGROUND) {
                draftMaskPoints = emptyList()
            }
        }

        LaunchedEffect(stickers, gestureOverride) {
            val pending = gestureOverride ?: return@LaunchedEffect
            val committed = stickers.find { it.id == pending.stickerId }?.transform
            if (committed == pending.transform) {
                gestureOverride = null
            }
        }

        fun effectiveTransform(sticker: PlacedSticker): StickerTransform =
            gestureOverride?.takeIf { it.stickerId == sticker.id }?.transform ?: sticker.transform

        fun stickerSize(sticker: PlacedSticker, transform: StickerTransform): Pair<Float, Float> =
            when (sticker.kind) {
                StickerKind.IMAGE -> {
                    val bitmap = sticker.source?.let { bitmaps[it.key] }
                    if (bitmap == null || bitmap.width <= 0 || bitmap.isRecycled) {
                        0f to 0f
                    } else {
                        val width = max(1f, transform.scale * shortSide)
                        width to (width * bitmap.height / bitmap.width)
                    }
                }

                StickerKind.TEXT -> {
                    val spec = sticker.text
                    val textSizePx = max(8f, transform.scale * shortSide)
                    if (spec == null || spec.text.isBlank()) {
                        // 文字被清空时仍保留占位尺寸，否则贴纸既画不出来也点不中，会变成删不掉的幽灵图层
                        textSizePx * EMPTY_TEXT_WIDTH_RATIO to textSizePx * EMPTY_TEXT_HEIGHT_RATIO
                    } else {
                        val layout = textMeasurer.measure(
                            text = AnnotatedString(spec.text),
                            style = previewTextStyle(spec, textSizePx, density),
                            constraints = Constraints()
                        )
                        layout.size.width.toFloat() to layout.size.height.toFloat()
                    }
                }
            }

        fun hitTest(position: Offset): String? {
            for (sticker in currentStickers.asReversed()) {
                val transform = effectiveTransform(sticker)
                val (width, height) = stickerSize(sticker, transform)
                if (width <= 0f || height <= 0f) continue

                val dx = position.x - transform.centerX * drawWidth
                val dy = position.y - transform.centerY * drawHeight
                val radians = Math.toRadians(-transform.rotation.toDouble())
                val localX = (dx * cos(radians) - dy * sin(radians)).toFloat()
                val localY = (dx * sin(radians) + dy * cos(radians)).toFloat()

                if (abs(localX) <= width / 2f + HIT_PADDING_PX && abs(localY) <= height / 2f + HIT_PADDING_PX) {
                    return sticker.id
                }
            }
            return null
        }

        fun toNormalized(position: Offset): NormalizedPoint =
            NormalizedPoint(
                x = backgroundFit?.normalizedX(position.x) ?: 0f,
                y = backgroundFit?.normalizedY(position.y) ?: 0f
            )

        fun anchorOffset(anchor: VectorAnchor): Offset =
            Offset(
                backgroundFit?.canvasX(anchor.position.x) ?: 0f,
                backgroundFit?.canvasY(anchor.position.y) ?: 0f
            )

        fun handleOffset(handle: NormalizedPoint): Offset =
            Offset(
                backgroundFit?.canvasX(handle.x) ?: 0f,
                backgroundFit?.canvasY(handle.y) ?: 0f
            )

        fun nearestAnchor(path: VectorPath?, position: Offset): Int? {
            val anchors = path?.anchors.orEmpty()
            return anchors.indices
                .map { index -> index to (anchorOffset(anchors[index]) - position).getDistance() }
                .filter { (_, distance) -> distance <= penHitRadius }
                .minByOrNull { (_, distance) -> distance }
                ?.first
        }

        fun nearestHandle(path: VectorPath?, position: Offset): PenHandle? {
            val index = selectedPenAnchorIndex ?: return null
            val anchor = path?.anchors?.getOrNull(index) ?: return null
            val handles = listOfNotNull(
                anchor.outHandle?.let { PenHandle(index, out = true, position = handleOffset(it)) },
                anchor.inHandle?.let { PenHandle(index, out = false, position = handleOffset(it)) }
            )
            return handles
                .map { it to (it.position - position).getDistance() }
                .filter { (_, distance) -> distance <= penHitRadius }
                .minByOrNull { (_, distance) -> distance }
                ?.first
        }

        fun nearestSegment(path: VectorPath?, position: Offset): Int? {
            val currentPath = path ?: return null
            val anchors = currentPath.anchors
            if (anchors.size < 2) return null
            val segmentCount = if (currentPath.closed) anchors.size else anchors.lastIndex
            return (0 until segmentCount)
                .map { index ->
                    val start = anchorOffset(anchors[index])
                    val end = anchorOffset(anchors[(index + 1) % anchors.size])
                    index to distanceToSegment(position, start, end)
                }
                .filter { (_, distance) -> distance <= penHitRadius }
                .minByOrNull { (_, distance) -> distance }
                ?.first
        }

        fun replaceAnchor(path: VectorPath, index: Int, anchor: VectorAnchor): VectorPath =
            path.copy(anchors = path.anchors.toMutableList().also { it[index] = anchor })

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(
                    width = with(density) { drawWidth.toDp() },
                    height = with(density) { drawHeight.toDp() }
                )
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .pointerInput(drawWidth, drawHeight, shortSide, editMode, maskTool, maskBrushSize, backgroundFit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val fit = backgroundFit
                        if (editMode == MemeEditMode.FOREGROUND && fit != null) {
                            when (maskTool) {
                                MemeMaskTool.SMART -> {
                                    val point = toNormalized(down.position)
                                    var moved = false
                                    down.consume()
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if ((change.position - down.position).getDistance() > smartTapSlop) {
                                            moved = true
                                        }
                                        if (change.positionChanged()) change.consume()
                                        if (!change.pressed) break
                                    }
                                    if (!moved) onSmartSelect(point)
                                    return@awaitEachGesture
                                }

                                MemeMaskTool.PEN -> {
                                    var working = localPenPath ?: VectorPath()
                                    var draggedAnchorIndex: Int? = null
                                    var draggedHandle: PenHandle? = null
                                    var addedAnchor = false
                                    val anchorHit = nearestAnchor(working, down.position)
                                    val handleHit = nearestHandle(working, down.position)

                                    if (working.closed) {
                                        when {
                                            handleHit != null -> draggedHandle = handleHit
                                            anchorHit != null -> {
                                                selectedPenAnchorIndex = anchorHit
                                                draggedAnchorIndex = anchorHit
                                            }

                                            else -> {
                                                val segment = nearestSegment(working, down.position)
                                                if (segment != null) {
                                                    val point = toNormalized(down.position)
                                                    val anchors = working.anchors.toMutableList()
                                                    val insertIndex = segment + 1
                                                    anchors.add(insertIndex, VectorAnchor(point))
                                                    working = working.copy(anchors = anchors)
                                                    selectedPenAnchorIndex = insertIndex
                                                    draggedAnchorIndex = insertIndex
                                                    addedAnchor = true
                                                }
                                            }
                                        }
                                    } else {
                                        when {
                                            anchorHit == 0 && working.anchors.size >= 3 -> {
                                                working = working.copy(closed = true)
                                                selectedPenAnchorIndex = 0
                                            }

                                            handleHit != null -> draggedHandle = handleHit
                                            anchorHit != null -> {
                                                selectedPenAnchorIndex = anchorHit
                                                draggedAnchorIndex = anchorHit
                                            }

                                            else -> {
                                                val point = toNormalized(down.position)
                                                working = working.copy(
                                                    anchors = working.anchors + VectorAnchor(point)
                                                )
                                                selectedPenAnchorIndex = working.anchors.lastIndex
                                                draggedAnchorIndex = working.anchors.lastIndex
                                                addedAnchor = true
                                            }
                                        }
                                    }

                                    localPenPath = working
                                    penGestureActive = true
                                    down.consume()

                                    while (draggedAnchorIndex != null || draggedHandle != null) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (change.pressed) {
                                            val point = toNormalized(change.position)
                                            val anchorIndex = draggedAnchorIndex
                                            if (anchorIndex != null) {
                                                val original = working.anchors[anchorIndex]
                                                val updated = if (addedAnchor) {
                                                    val dragged = point
                                                    val hasHandle = distance(original.position, dragged) > MIN_PEN_HANDLE_DISTANCE
                                                    original.copy(
                                                        inHandle = if (hasHandle) mirror(dragged, original.position) else null,
                                                        outHandle = if (hasHandle) dragged else null
                                                    )
                                                } else {
                                                    val deltaX = point.x - original.position.x
                                                    val deltaY = point.y - original.position.y
                                                    original.copy(
                                                        position = point,
                                                        inHandle = original.inHandle?.shift(deltaX, deltaY),
                                                        outHandle = original.outHandle?.shift(deltaX, deltaY)
                                                    )
                                                }
                                                working = replaceAnchor(working, anchorIndex, updated)
                                            }
                                            draggedHandle?.let { handle ->
                                                val anchor = working.anchors[handle.index]
                                                val updated = if (handle.out) {
                                                    anchor.copy(
                                                        outHandle = point,
                                                        inHandle = mirror(point, anchor.position)
                                                    )
                                                } else {
                                                    anchor.copy(
                                                        inHandle = point,
                                                        outHandle = mirror(point, anchor.position)
                                                    )
                                                }
                                                working = replaceAnchor(working, handle.index, updated)
                                            }
                                            localPenPath = working
                                        }
                                        if (change.positionChanged()) change.consume()
                                        if (!change.pressed) break
                                    }

                                    localPenPath = working
                                    penGestureActive = false
                                    onPenPathChanged(working)
                                    return@awaitEachGesture
                                }

                                MemeMaskTool.PAINT,
                                MemeMaskTool.ERASE -> {
                                    draftMaskPoints = listOf(toNormalized(down.position))
                                    down.consume()

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        event.changes.forEach { change ->
                                            if (change.pressed) {
                                                val point = toNormalized(change.position)
                                                val previous = draftMaskPoints.lastOrNull()
                                                if (previous == null || distance(previous, point) >= MIN_MASK_POINT_DISTANCE) {
                                                    draftMaskPoints = draftMaskPoints + point
                                                }
                                            }
                                            if (change.positionChanged()) change.consume()
                                        }
                                        if (event.changes.none { it.pressed }) break
                                    }

                                    val points = draftMaskPoints
                                    if (points.isNotEmpty()) {
                                        val operation = if (maskTool == MemeMaskTool.ERASE) {
                                            MaskOperation.Erase(points = points, radius = maskBrushSize)
                                        } else {
                                            MaskOperation.Paint(points = points, radius = maskBrushSize)
                                        }
                                        onCommitMaskOperation(operation)
                                    }
                                    draftMaskPoints = emptyList()
                                    return@awaitEachGesture
                                }
                            }
                        }

                        val hitId = hitTest(down.position)
                        val target = hitId?.let { id -> currentStickers.find { it.id == id } }

                        if (target == null) {
                            gestureOverride = null
                        }

                        val start = target?.let { sticker ->
                            gestureOverride?.takeIf { it.stickerId == sticker.id }?.transform ?: sticker.transform
                        }

                        var panTotal = Offset.Zero
                        var zoomTotal = 1f
                        var rotationTotal = 0f
                        var transformed = false

                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.any { it.isConsumed }) break

                            val pan = event.calculatePan()
                            val zoom = event.calculateZoom()
                            val rotation = event.calculateRotation()

                            if (start != null && (pan != Offset.Zero || zoom != 1f || rotation != 0f)) {
                                transformed = true
                            }

                            panTotal += pan
                            zoomTotal *= zoom
                            rotationTotal += rotation

                            if (transformed && target != null && start != null) {
                                gestureOverride = GestureOverride(
                                    stickerId = target.id,
                                    transform = start.copy(
                                        centerX = (start.centerX + panTotal.x / drawWidth)
                                            .coerceIn(MIN_CENTER_RATIO, MAX_CENTER_RATIO),
                                        centerY = (start.centerY + panTotal.y / drawHeight)
                                            .coerceIn(MIN_CENTER_RATIO, MAX_CENTER_RATIO),
                                        scale = (start.scale * zoomTotal)
                                            .coerceIn(MIN_STICKER_SCALE, MAX_STICKER_SCALE),
                                        rotation = start.rotation + rotationTotal
                                    )
                                )
                            }

                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                            if (event.changes.none { it.pressed }) break
                        }

                        when {
                            target != null && transformed -> {
                                val finalTransform = gestureOverride
                                    ?.takeIf { it.stickerId == target.id }
                                    ?.transform
                                if (finalTransform != null) {
                                    transformCallback(target.id, finalTransform)
                                }
                                selectCallback(target.id)
                            }

                            target != null -> selectCallback(target.id)

                            transformed -> selectCallback(null)

                            else -> previewCallback()
                        }
                    }
                }
        ) {
            background?.let { bitmap ->
                if (!bitmap.isRecycled) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            stickers.forEach { sticker ->
                val transform = effectiveTransform(sticker)
                val (width, height) = stickerSize(sticker, transform)
                if (width <= 0f || height <= 0f) return@forEach

                StickerItem(
                    sticker = sticker,
                    transform = transform,
                    bitmaps = bitmaps,
                    width = width,
                    height = height,
                    left = transform.centerX * drawWidth - width / 2f,
                    top = transform.centerY * drawHeight - height / 2f,
                    textSizePx = max(8f, transform.scale * shortSide),
                    density = density,
                    isSelected = sticker.id == selectedStickerId
                )
            }

            foregroundOverlay?.let { bitmap ->
                if (!bitmap.isRecycled) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            if (editMode == MemeEditMode.FOREGROUND && backgroundFit != null) {
                val handleColor = MaterialTheme.colorScheme.tertiary
                when (maskTool) {
                    MemeMaskTool.PAINT,
                    MemeMaskTool.ERASE -> {
                        if (draftMaskPoints.isNotEmpty()) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val points = draftMaskPoints.map { point ->
                                    Offset(backgroundFit.canvasX(point.x), backgroundFit.canvasY(point.y))
                                }
                                val strokeWidth = maskBrushSize * backgroundFit.shortSide * 2f
                                val color = maskPreviewColor.copy(alpha = MASK_PREVIEW_ALPHA)
                                if (points.size == 1) {
                                    drawCircle(color = color, radius = strokeWidth / 2f, center = points.first())
                                } else {
                                    val path = Path().apply {
                                        moveTo(points.first().x, points.first().y)
                                        points.drop(1).forEach { point -> lineTo(point.x, point.y) }
                                    }
                                    drawPath(
                                        path = path,
                                        color = color,
                                        style = Stroke(
                                            width = strokeWidth,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }
                    }

                    MemeMaskTool.PEN -> {
                        localPenPath?.let { path ->
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val composePath = buildComposePath(path, backgroundFit)
                                val nodeRadius = 5.dp.toPx()
                                val selectedRadius = 7.dp.toPx()
                                val lineWidth = 2.dp.toPx()
                                drawPath(
                                    path = composePath,
                                    color = maskPreviewColor.copy(alpha = PATH_FILL_ALPHA),
                                    style = androidx.compose.ui.graphics.drawscope.Fill
                                )
                                drawPath(
                                    path = composePath,
                                    color = maskPreviewColor,
                                    style = Stroke(width = lineWidth)
                                )

                                selectedPenAnchorIndex
                                    ?.let { index -> path.anchors.getOrNull(index) }
                                    ?.let { anchor ->
                                        val center = Offset(
                                            backgroundFit.canvasX(anchor.position.x),
                                            backgroundFit.canvasY(anchor.position.y)
                                        )
                                        listOfNotNull(
                                            anchor.inHandle?.let { it to false },
                                            anchor.outHandle?.let { it to true }
                                        ).forEach { (handle, _) ->
                                            val handlePosition = Offset(
                                                backgroundFit.canvasX(handle.x),
                                                backgroundFit.canvasY(handle.y)
                                            )
                                            drawLine(
                                                color = handleColor,
                                                start = center,
                                                end = handlePosition,
                                                strokeWidth = lineWidth
                                            )
                                            drawCircle(
                                                color = handleColor,
                                                radius = nodeRadius,
                                                center = handlePosition
                                            )
                                        }
                                    }

                                path.anchors.forEachIndexed { index, anchor ->
                                    val center = Offset(
                                        backgroundFit.canvasX(anchor.position.x),
                                        backgroundFit.canvasY(anchor.position.y)
                                    )
                                    drawCircle(
                                        color = if (index == selectedPenAnchorIndex) handleColor else maskPreviewColor,
                                        radius = if (index == selectedPenAnchorIndex) selectedRadius else nodeRadius,
                                        center = center
                                    )
                                }
                            }
                        }
                    }

                    MemeMaskTool.SMART -> Unit
                }
            }
        }
    }
}

private data class PenHandle(
    val index: Int,
    val out: Boolean,
    val position: Offset
)

private fun buildComposePath(path: VectorPath, fit: com.nanami.koishi.feature.tools.meme_maker.engine.ImageFitRect): Path {
    val anchors = path.anchors
    return Path().apply {
        if (anchors.isEmpty()) return@apply
        val first = anchors.first().position
        moveTo(fit.canvasX(first.x), fit.canvasY(first.y))
        val segmentCount = if (path.closed) anchors.size else anchors.lastIndex
        repeat(segmentCount) { index ->
            val start = anchors[index]
            val end = anchors[(index + 1) % anchors.size]
            val outHandle = start.outHandle
            val inHandle = end.inHandle
            if (outHandle == null && inHandle == null) {
                lineTo(fit.canvasX(end.position.x), fit.canvasY(end.position.y))
            } else {
                cubicTo(
                    fit.canvasX(outHandle?.x ?: start.position.x),
                    fit.canvasY(outHandle?.y ?: start.position.y),
                    fit.canvasX(inHandle?.x ?: end.position.x),
                    fit.canvasY(inHandle?.y ?: end.position.y),
                    fit.canvasX(end.position.x),
                    fit.canvasY(end.position.y)
                )
            }
        }
        if (path.closed) close()
    }
}

private fun mirror(point: NormalizedPoint, center: NormalizedPoint): NormalizedPoint =
    NormalizedPoint(center.x * 2f - point.x, center.y * 2f - point.y)

private fun NormalizedPoint.shift(deltaX: Float, deltaY: Float): NormalizedPoint =
    NormalizedPoint(x + deltaX, y + deltaY)

private fun distanceToSegment(point: Offset, start: Offset, end: Offset): Float {
    val dx = end.x - start.x
    val dy = end.y - start.y
    if (dx == 0f && dy == 0f) return (point - start).getDistance()
    val t = (((point.x - start.x) * dx + (point.y - start.y) * dy) / (dx * dx + dy * dy))
        .coerceIn(0f, 1f)
    val projection = Offset(start.x + t * dx, start.y + t * dy)
    return (point - projection).getDistance()
}

private fun distance(first: NormalizedPoint, second: NormalizedPoint): Float {
    val dx = first.x - second.x
    val dy = first.y - second.y
    return kotlin.math.sqrt(dx * dx + dy * dy)
}

@Composable
private fun StickerItem(
    sticker: PlacedSticker,
    transform: StickerTransform,
    bitmaps: Map<String, Bitmap>,
    width: Float,
    height: Float,
    left: Float,
    top: Float,
    textSizePx: Float,
    density: Density,
    isSelected: Boolean
) {
    Box(
        modifier = Modifier
            .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
            .graphicsLayer {
                rotationZ = transform.rotation
                alpha = transform.alpha
                scaleX = if (transform.flipHorizontal) -1f else 1f
            }
            .size(
                width = with(density) { width.toDp() },
                height = with(density) { height.toDp() }
            )
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(6.dp)
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when (sticker.kind) {
            StickerKind.IMAGE -> {
                val bitmap = sticker.source?.let { bitmaps[it.key] }
                if (bitmap != null && !bitmap.isRecycled) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            StickerKind.TEXT -> {
                val spec = sticker.text
                if (spec == null || spec.text.isBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(4.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.meme_text_placeholder),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                } else {
                    val baseStyle = previewTextStyle(spec, textSizePx, density)
                    if (spec.strokeEnabled) {
                        Text(
                            text = spec.text,
                            style = baseStyle.copy(
                                color = Color(spec.strokeColor),
                                drawStyle = Stroke(
                                    width = textSizePx * TEXT_STROKE_RATIO,
                                    join = StrokeJoin.Round,
                                    cap = StrokeCap.Round
                                )
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = spec.text,
                        style = baseStyle,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private fun previewTextStyle(spec: TextStickerSpec, textSizePx: Float, density: Density): TextStyle =
    TextStyle(
        color = Color(spec.color),
        fontSize = with(density) { textSizePx.toSp() },
        fontFamily = spec.font.fontFamily,
        fontWeight = spec.font.fontWeight,
        lineHeight = with(density) { (textSizePx * TEXT_LINE_SPACING).toSp() }
    )

private val MemeTextFont.fontFamily: FontFamily
    get() = when (this) {
        MemeTextFont.DEFAULT, MemeTextFont.BOLD -> FontFamily.Default
        MemeTextFont.SERIF -> FontFamily.Serif
        MemeTextFont.MONOSPACE -> FontFamily.Monospace
    }

private val MemeTextFont.fontWeight: FontWeight
    get() = if (this == MemeTextFont.BOLD) FontWeight.Bold else FontWeight.Normal

private data class GestureOverride(
    val stickerId: String,
    val transform: StickerTransform
)

private const val TEXT_STROKE_RATIO = 0.12f
private const val TEXT_LINE_SPACING = 1.15f
private const val EMPTY_TEXT_WIDTH_RATIO = 2.4f
private const val EMPTY_TEXT_HEIGHT_RATIO = 1.6f
private const val HIT_PADDING_PX = 16f
private const val MIN_CENTER_RATIO = -0.4f
private const val MAX_CENTER_RATIO = 1.4f
private const val MIN_STICKER_SCALE = 0.03f
private const val MAX_STICKER_SCALE = 3f
private const val MIN_MASK_POINT_DISTANCE = 0.003f
private const val MIN_PEN_HANDLE_DISTANCE = 0.012f
private const val MASK_PREVIEW_ALPHA = 0.55f
private const val PATH_FILL_ALPHA = 0.18f
