package com.nanami.koishi.core.image.crop

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.WbSunny
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.foundation.klickShadowSafeHorizontalScroll
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

enum class CropToolTab(@StringRes val titleRes: Int, val icon: ImageVector) {
    ROTATE(R.string.crop_tab_rotate, Icons.AutoMirrored.Rounded.RotateRight),
    SCALE(R.string.crop_tab_scale, Icons.Rounded.Crop),
    BRIGHTNESS(R.string.crop_tab_brightness, Icons.Rounded.WbSunny),
    CONTRAST(R.string.crop_tab_contrast, Icons.Rounded.Contrast),
    SATURATION(R.string.crop_tab_saturation, Icons.Rounded.ColorLens)
}

private enum class CropDragHandle {
    NONE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, LEFT, TOP, RIGHT, BOTTOM, INSIDE
}

private fun detectCropHandle(touch: Offset, rect: RectF, touchRadius: Float): CropDragHandle {
    val tx = touch.x
    val ty = touch.y
    val r = touchRadius

    // 优先匹配 4 个角落
    val cornerRadius = r * 1.25f
    if (hypot(tx - rect.left, ty - rect.top) <= cornerRadius) return CropDragHandle.TOP_LEFT
    if (hypot(tx - rect.right, ty - rect.top) <= cornerRadius) return CropDragHandle.TOP_RIGHT
    if (hypot(tx - rect.left, ty - rect.bottom) <= cornerRadius) return CropDragHandle.BOTTOM_LEFT
    if (hypot(tx - rect.right, ty - rect.bottom) <= cornerRadius) return CropDragHandle.BOTTOM_RIGHT

    // 匹配 4 条边缘
    if (kotlin.math.abs(tx - rect.left) <= r && ty in (rect.top - r)..(rect.bottom + r)) return CropDragHandle.LEFT
    if (kotlin.math.abs(tx - rect.right) <= r && ty in (rect.top - r)..(rect.bottom + r)) return CropDragHandle.RIGHT
    if (kotlin.math.abs(ty - rect.top) <= r && tx in (rect.left - r)..(rect.right + r)) return CropDragHandle.TOP
    if (kotlin.math.abs(ty - rect.bottom) <= r && tx in (rect.left - r)..(rect.right + r)) return CropDragHandle.BOTTOM

    // 内部拖动移动整个框
    if (rect.contains(tx, ty)) return CropDragHandle.INSIDE

    return CropDragHandle.NONE
}

/**
 * 专业 MD3 图片裁剪与调整界面 (支持 1:1 正方形裁剪与全图自适应自由拉伸裁剪)
 */
@Composable
fun ImageCropScreen(
    sourceBitmap: Bitmap?,
    isSquare: Boolean,
    onCancel: () -> Unit,
    onConfirm: (
        cropRectOnScreen: RectF,
        viewportWidth: Float,
        viewportHeight: Float,
        scale: Float,
        rotationDegrees: Float,
        panX: Float,
        panY: Float,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        baseScale: Float
    ) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val elevation = KlickTheme.elevation

    if (sourceBitmap == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas),
            contentAlignment = Alignment.Center
        ) {
            KlickLoadingIndicator(size = 36.dp, accent = KlickAccent.Coral)
        }
        return
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val marginPx = with(density) { 28.dp.toPx() }
    val touchRadius = with(density) { 30.dp.toPx() }
    val minSize = with(density) { 48.dp.toPx() }
    val boundPadding = with(density) { 16.dp.toPx() }
    val primaryColor = colors.primary
    var activeTab by remember { mutableStateOf(CropToolTab.ROTATE) }

    var constrainToImage by remember { mutableStateOf(CropPreferences.isConstrainToImage(context)) }

    var baseRotateSteps by remember { mutableFloatStateOf(0f) }
    var fineAngle by remember { mutableFloatStateOf(0f) }
    val totalRotation = (baseRotateSteps + fineAngle)

    var scaleFactor by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0f) }

    var viewportSizePx by remember { mutableStateOf(Size.Zero) }
    var cropRectPx by remember { mutableStateOf(RectF()) }
    var freeCropRect by remember { mutableStateOf<RectF?>(null) }
    var currentBaseScale by remember { mutableFloatStateOf(1f) }

    val colorFilter = remember(brightness, contrast, saturation) {
        ImageAdjustmentEngine.createComposeColorFilter(brightness, contrast, saturation)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RectangleShape,
            backgroundColor = colors.surface,
            borderWidth = 0.dp,
            shadowEnabled = false,
            contentPadding = PaddingValues(horizontal = spacing.pageMargin, vertical = spacing.gutterSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KlickIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.dialog_cancel),
                    onClick = onCancel
                )

                KlickText(
                    text = stringResource(R.string.crop_title),
                    style = KlickTextStyle.HeadlineMedium,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = spacing.gutterSm)
                )

                KlickIconButton(
                    icon = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.crop_confirm),
                    backgroundColor = colors.accents.mint,
                    onClick = {
                        onConfirm(
                            cropRectPx,
                            viewportSizePx.width,
                            viewportSizePx.height,
                            scaleFactor,
                            totalRotation,
                            panOffset.x,
                            panOffset.y,
                            brightness,
                            contrast,
                            saturation,
                            currentBaseScale
                        )
                    }
                )
            }
        }

        KlickDivider(thickness = elevation.borderWidth, color = colors.outline)

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RectangleShape,
            backgroundColor = colors.canvas,
            borderWidth = 0.dp,
            shadowEnabled = false,
            contentPadding = PaddingValues(horizontal = spacing.pageMargin, vertical = spacing.gutterSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = spacing.gutterSm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    KlickIcon(
                        imageVector = Icons.Rounded.FitScreen,
                        contentDescription = null,
                        tint = if (constrainToImage) colors.primary else colors.onSurfaceMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        KlickText(
                            text = stringResource(R.string.crop_constrain_to_image),
                            style = KlickTextStyle.LabelLarge,
                            color = colors.onSurface
                        )
                        KlickText(
                            text = stringResource(
                                if (constrainToImage) R.string.crop_constrain_desc_on else R.string.crop_constrain_desc_off
                            ),
                            style = KlickTextStyle.LabelSmall,
                            muted = true
                        )
                    }
                }

                KlickSwitch(
                    checked = constrainToImage,
                    checkedAccent = KlickAccent.Mint,
                    onCheckedChange = { checked ->
                        constrainToImage = checked
                        CropPreferences.setConstrainToImage(context, checked)
                        if (checked && cropRectPx.width() > 0f) {
                            val (clampedPan, clampedScale) = ImageAdjustmentEngine.clampPanAndScale(
                                pan = panOffset,
                                scale = scaleFactor,
                                rotationDegrees = totalRotation,
                                sourceWidth = sourceBitmap.width.toFloat(),
                                sourceHeight = sourceBitmap.height.toFloat(),
                                cropBoxWidth = cropRectPx.width(),
                                cropBoxHeight = cropRectPx.height(),
                                constrainToImage = true
                            )
                            panOffset = clampedPan
                            scaleFactor = clampedScale
                        }
                    }
                )
            }
        }

        // 2. 核心九宫格裁剪视口
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            val viewWidth = constraints.maxWidth.toFloat()
            val viewHeight = constraints.maxHeight.toFloat()
            if (viewWidth <= 0f || viewHeight <= 0f) return@BoxWithConstraints

            viewportSizePx = Size(viewWidth, viewHeight)

            val srcW = sourceBitmap.width.toFloat()
            val srcH = sourceBitmap.height.toFloat()

            // 考虑 90°/270° 旋转对视口适配的影响
            val isRotatedSideways = ((baseRotateSteps / 90f).toInt() % 2 != 0)
            val effectiveSrcW = if (isRotatedSideways) srcH else srcW
            val effectiveSrcH = if (isRotatedSideways) srcW else srcH

            val initialCropRect = remember(viewWidth, viewHeight, effectiveSrcW, effectiveSrcH, isSquare) {
                if (isSquare) {
                    val squareSide = min(viewWidth, viewHeight) * 0.82f
                    val squareLeft = (viewWidth - squareSide) / 2f
                    val squareTop = (viewHeight - squareSide) / 2f
                    RectF(squareLeft, squareTop, squareLeft + squareSide, squareTop + squareSide)
                } else {
                    val availWidth = (viewWidth - marginPx * 2).coerceAtLeast(1f)
                    val availHeight = (viewHeight - marginPx * 2).coerceAtLeast(1f)
                    val fitScale = minOf(availWidth / effectiveSrcW, availHeight / effectiveSrcH)
                    val rectWidth = effectiveSrcW * fitScale
                    val rectHeight = effectiveSrcH * fitScale
                    val left = (viewWidth - rectWidth) / 2f
                    val top = (viewHeight - rectHeight) / 2f
                    RectF(left, top, left + rectWidth, top + rectHeight)
                }
            }

            val calculatedBaseScale = if (isSquare) {
                ImageAdjustmentEngine.calculateBaseScale(
                    sourceWidth = srcW,
                    sourceHeight = srcH,
                    cropBoxWidth = initialCropRect.width(),
                    cropBoxHeight = initialCropRect.height()
                )
            } else {
                val availWidth = (viewWidth - marginPx * 2).coerceAtLeast(1f)
                val availHeight = (viewHeight - marginPx * 2).coerceAtLeast(1f)
                minOf(availWidth / effectiveSrcW, availHeight / effectiveSrcH)
            }
            currentBaseScale = calculatedBaseScale

            val activeCropRect = if (isSquare) {
                initialCropRect
            } else {
                freeCropRect ?: initialCropRect
            }
            cropRectPx = activeCropRect

            val cLeft = activeCropRect.left
            val cTop = activeCropRect.top
            val cRight = activeCropRect.right
            val cBottom = activeCropRect.bottom
            val cWidth = activeCropRect.width()
            val cHeight = activeCropRect.height()

            // 绘制底图 (带 GPU 旋转、缩放、平移与色彩滤镜)
            val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = totalRotation
                        scaleX = scaleFactor
                        scaleY = scaleFactor
                        translationX = panOffset.x
                        translationY = panOffset.y
                    }
            ) {
                val drawW = srcW * calculatedBaseScale
                val drawH = srcH * calculatedBaseScale
                val topLeft = Offset((viewWidth - drawW) / 2f, (viewHeight - drawH) / 2f)

                drawImage(
                    image = imageBitmap,
                    dstOffset = androidx.compose.ui.unit.IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(drawW.roundToInt(), drawH.roundToInt()),
                    colorFilter = colorFilter
                )
            }

            // 绘制视口半透明遮罩与九宫格高亮框、拉伸操作手柄
            Canvas(modifier = Modifier.fillMaxSize()) {
                val scrimColor = Color.Black.copy(alpha = 0.62f)
                // 顶部遮罩
                drawRect(scrimColor, Offset.Zero, Size(viewWidth, cTop))
                // 底部遮罩
                drawRect(scrimColor, Offset(0f, cBottom), Size(viewWidth, viewHeight - cBottom))
                // 左侧遮罩
                drawRect(scrimColor, Offset(0f, cTop), Size(cLeft, cHeight))
                // 右侧遮罩
                drawRect(scrimColor, Offset(cRight, cTop), Size(viewWidth - cRight, cHeight))

                // 裁剪框白色外框 (2.dp)
                drawRect(
                    color = Color.White,
                    topLeft = Offset(cLeft, cTop),
                    size = Size(cWidth, cHeight),
                    style = Stroke(width = 2.dp.toPx())
                )

                // 3x3 经典九宫格网格细线
                val thirdW = cWidth / 3f
                val thirdH = cHeight / 3f
                val gridColor = Color.White.copy(alpha = 0.38f)
                val gridWidth = 1.dp.toPx()

                // 水平内网格
                drawLine(gridColor, Offset(cLeft, cTop + thirdH), Offset(cRight, cTop + thirdH), gridWidth)
                drawLine(gridColor, Offset(cLeft, cTop + thirdH * 2), Offset(cRight, cTop + thirdH * 2), gridWidth)
                // 垂直内网格
                drawLine(gridColor, Offset(cLeft + thirdW, cTop), Offset(cLeft + thirdW, cBottom), gridWidth)
                drawLine(gridColor, Offset(cLeft + thirdW * 2, cTop), Offset(cLeft + thirdW * 2, cBottom), gridWidth)

                // 4 个角落主题色强调角标
                val cornerLen = 22.dp.toPx()
                val cornerStroke = 4.dp.toPx()
                val handleColor = primaryColor

                // 左上角
                drawLine(handleColor, Offset(cLeft, cTop), Offset(cLeft + cornerLen, cTop), cornerStroke)
                drawLine(handleColor, Offset(cLeft, cTop), Offset(cLeft, cTop + cornerLen), cornerStroke)
                // 右上角
                drawLine(handleColor, Offset(cRight, cTop), Offset(cRight - cornerLen, cTop), cornerStroke)
                drawLine(handleColor, Offset(cRight, cTop), Offset(cRight, cTop + cornerLen), cornerStroke)
                // 左下角
                drawLine(handleColor, Offset(cLeft, cBottom), Offset(cLeft + cornerLen, cBottom), cornerStroke)
                drawLine(handleColor, Offset(cLeft, cBottom), Offset(cLeft, cBottom - cornerLen), cornerStroke)
                // 右下角
                drawLine(handleColor, Offset(cRight, cBottom), Offset(cRight - cornerLen, cBottom), cornerStroke)
                drawLine(handleColor, Offset(cRight, cBottom), Offset(cRight, cBottom - cornerLen), cornerStroke)

                // 非方形模式下，在四条边中点绘制拉伸指示条
                if (!isSquare) {
                    val edgeHandleLen = 28.dp.toPx()
                    val edgeHandleStroke = 4.5.dp.toPx()
                    // 顶部中点
                    drawLine(handleColor, Offset(cLeft + cWidth / 2f - edgeHandleLen / 2f, cTop), Offset(cLeft + cWidth / 2f + edgeHandleLen / 2f, cTop), edgeHandleStroke)
                    // 底部中点
                    drawLine(handleColor, Offset(cLeft + cWidth / 2f - edgeHandleLen / 2f, cBottom), Offset(cLeft + cWidth / 2f + edgeHandleLen / 2f, cBottom), edgeHandleStroke)
                    // 左侧中点
                    drawLine(handleColor, Offset(cLeft, cTop + cHeight / 2f - edgeHandleLen / 2f), Offset(cLeft, cTop + cHeight / 2f + edgeHandleLen / 2f), edgeHandleStroke)
                    // 右侧中点
                    drawLine(handleColor, Offset(cRight, cTop + cHeight / 2f - edgeHandleLen / 2f), Offset(cRight, cTop + cHeight / 2f + edgeHandleLen / 2f), edgeHandleStroke)
                }
            }

            var currentHandle by remember { mutableStateOf(CropDragHandle.NONE) }

            // 触摸手势交互层：支持手柄拉伸、框体整体移动与底图变换手势
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isSquare, viewWidth, viewHeight, constrainToImage, initialCropRect) {
                        if (isSquare) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val (clampedPan, clampedScale) = ImageAdjustmentEngine.clampPanAndScale(
                                    pan = panOffset + pan,
                                    scale = scaleFactor * zoom,
                                    rotationDegrees = totalRotation,
                                    sourceWidth = sourceBitmap.width.toFloat(),
                                    sourceHeight = sourceBitmap.height.toFloat(),
                                    cropBoxWidth = initialCropRect.width(),
                                    cropBoxHeight = initialCropRect.height(),
                                    constrainToImage = constrainToImage
                                )
                                scaleFactor = clampedScale
                                panOffset = clampedPan
                            }
                        } else {
                            detectDragGestures(
                                onDragStart = { touchOffset ->
                                    val currentRect = freeCropRect ?: initialCropRect
                                    currentHandle = detectCropHandle(touchOffset, currentRect, touchRadius)
                                },
                                onDrag = { change, dragAmount ->
                                    if (currentHandle != CropDragHandle.NONE) {
                                        change.consume()
                                        val currentRect = freeCropRect ?: initialCropRect
                                        val newRect = RectF(currentRect)
                                        val bLeft = if (constrainToImage) initialCropRect.left else boundPadding
                                        val bTop = if (constrainToImage) initialCropRect.top else boundPadding
                                        val bRight = if (constrainToImage) initialCropRect.right else viewWidth - boundPadding
                                        val bBottom = if (constrainToImage) initialCropRect.bottom else viewHeight - boundPadding

                                        val dx = dragAmount.x
                                        val dy = dragAmount.y

                                        when (currentHandle) {
                                            CropDragHandle.TOP_LEFT -> {
                                                newRect.left = (newRect.left + dx).coerceIn(bLeft, newRect.right - minSize)
                                                newRect.top = (newRect.top + dy).coerceIn(bTop, newRect.bottom - minSize)
                                            }
                                            CropDragHandle.TOP_RIGHT -> {
                                                newRect.right = (newRect.right + dx).coerceIn(newRect.left + minSize, bRight)
                                                newRect.top = (newRect.top + dy).coerceIn(bTop, newRect.bottom - minSize)
                                            }
                                            CropDragHandle.BOTTOM_LEFT -> {
                                                newRect.left = (newRect.left + dx).coerceIn(bLeft, newRect.right - minSize)
                                                newRect.bottom = (newRect.bottom + dy).coerceIn(newRect.top + minSize, bBottom)
                                            }
                                            CropDragHandle.BOTTOM_RIGHT -> {
                                                newRect.right = (newRect.right + dx).coerceIn(newRect.left + minSize, bRight)
                                                newRect.bottom = (newRect.bottom + dy).coerceIn(newRect.top + minSize, bBottom)
                                            }
                                            CropDragHandle.LEFT -> {
                                                newRect.left = (newRect.left + dx).coerceIn(bLeft, newRect.right - minSize)
                                            }
                                            CropDragHandle.RIGHT -> {
                                                newRect.right = (newRect.right + dx).coerceIn(newRect.left + minSize, bRight)
                                            }
                                            CropDragHandle.TOP -> {
                                                newRect.top = (newRect.top + dy).coerceIn(bTop, newRect.bottom - minSize)
                                            }
                                            CropDragHandle.BOTTOM -> {
                                                newRect.bottom = (newRect.bottom + dy).coerceIn(newRect.top + minSize, bBottom)
                                            }
                                            CropDragHandle.INSIDE -> {
                                                val w = newRect.width()
                                                val h = newRect.height()
                                                var l = newRect.left + dx
                                                var t = newRect.top + dy
                                                if (l < bLeft) l = bLeft
                                                if (l + w > bRight) l = bRight - w
                                                if (t < bTop) t = bTop
                                                if (t + h > bBottom) t = bBottom - h
                                                newRect.set(l, t, l + w, t + h)
                                            }
                                            CropDragHandle.NONE -> {}
                                        }
                                        freeCropRect = RectF(newRect)
                                    } else {
                                        panOffset += dragAmount
                                    }
                                },
                                onDragEnd = {
                                    currentHandle = CropDragHandle.NONE
                                },
                                onDragCancel = {
                                    currentHandle = CropDragHandle.NONE
                                }
                            )
                        }
                    }
            )
        }

        KlickDivider(thickness = elevation.borderWidth, color = colors.outline)

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RectangleShape,
            backgroundColor = colors.surface,
            borderWidth = 0.dp,
            shadowEnabled = false,
            contentPadding = PaddingValues(vertical = spacing.gutterSm)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.pageMargin),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    KlickIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.crop_reset),
                        size = 36.dp,
                        iconSize = 18.dp,
                        backgroundColor = colors.canvas,
                        onClick = {
                            when (activeTab) {
                                CropToolTab.ROTATE -> {
                                    fineAngle = 0f
                                    baseRotateSteps = 0f
                                    freeCropRect = null
                                }
                                CropToolTab.SCALE -> {
                                    scaleFactor = 1f
                                    panOffset = Offset.Zero
                                    freeCropRect = null
                                }
                                CropToolTab.BRIGHTNESS -> brightness = 0f
                                CropToolTab.CONTRAST -> contrast = 0f
                                CropToolTab.SATURATION -> saturation = 0f
                            }
                        }
                    )

                    val valueDisplay = when (activeTab) {
                        CropToolTab.ROTATE -> String.format("%.1f°", totalRotation)
                        CropToolTab.SCALE -> "${(scaleFactor * 100).roundToInt()}%"
                        CropToolTab.BRIGHTNESS -> "${brightness.roundToInt()}"
                        CropToolTab.CONTRAST -> "${contrast.roundToInt()}"
                        CropToolTab.SATURATION -> "${saturation.roundToInt()}"
                    }

                    KlickText(
                        text = valueDisplay,
                        style = KlickTextStyle.TitleMedium,
                        color = colors.primary,
                        fontFamily = FontFamily.Monospace
                    )

                    KlickIconButton(
                        icon = Icons.Rounded.Rotate90DegreesCw,
                        contentDescription = stringResource(R.string.crop_rotate_90),
                        size = 36.dp,
                        iconSize = 18.dp,
                        backgroundColor = colors.canvas,
                        onClick = {
                            val newRotate = (baseRotateSteps + 90f) % 360f
                            baseRotateSteps = newRotate
                            freeCropRect = null
                            if (constrainToImage && cropRectPx.width() > 0f) {
                                val (clampedPan, clampedScale) = ImageAdjustmentEngine.clampPanAndScale(
                                    pan = panOffset,
                                    scale = scaleFactor,
                                    rotationDegrees = newRotate + fineAngle,
                                    sourceWidth = sourceBitmap.width.toFloat(),
                                    sourceHeight = sourceBitmap.height.toFloat(),
                                    cropBoxWidth = cropRectPx.width(),
                                    cropBoxHeight = cropRectPx.height(),
                                    constrainToImage = true
                                )
                                panOffset = clampedPan
                                scaleFactor = clampedScale
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                when (activeTab) {
                    CropToolTab.ROTATE -> {
                        RulerSlider(
                            value = fineAngle,
                            onValueChange = { angle ->
                                fineAngle = angle
                                if (constrainToImage && cropRectPx.width() > 0f) {
                                    val (clampedPan, clampedScale) = ImageAdjustmentEngine.clampPanAndScale(
                                        pan = panOffset,
                                        scale = scaleFactor,
                                        rotationDegrees = baseRotateSteps + angle,
                                        sourceWidth = sourceBitmap.width.toFloat(),
                                        sourceHeight = sourceBitmap.height.toFloat(),
                                        cropBoxWidth = cropRectPx.width(),
                                        cropBoxHeight = cropRectPx.height(),
                                        constrainToImage = true
                                    )
                                    panOffset = clampedPan
                                    scaleFactor = clampedScale
                                }
                            },
                            valueRange = -45f..45f,
                            step = 0.5f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    CropToolTab.SCALE -> {
                        val minSliderScale = if (constrainToImage) 100f else 50f
                        RulerSlider(
                            value = (scaleFactor * 100f).coerceIn(minSliderScale, 300f),
                            onValueChange = { targetVal ->
                                val targetScale = targetVal / 100f
                                if (cropRectPx.width() > 0f) {
                                    val (clampedPan, clampedScale) = ImageAdjustmentEngine.clampPanAndScale(
                                        pan = panOffset,
                                        scale = targetScale,
                                        rotationDegrees = totalRotation,
                                        sourceWidth = sourceBitmap.width.toFloat(),
                                        sourceHeight = sourceBitmap.height.toFloat(),
                                        cropBoxWidth = cropRectPx.width(),
                                        cropBoxHeight = cropRectPx.height(),
                                        constrainToImage = constrainToImage
                                    )
                                    panOffset = clampedPan
                                    scaleFactor = clampedScale
                                } else {
                                    scaleFactor = targetScale
                                }
                            },
                            valueRange = minSliderScale..300f,
                            step = 2f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    CropToolTab.BRIGHTNESS -> {
                        RulerSlider(
                            value = brightness,
                            onValueChange = { brightness = it },
                            valueRange = -100f..100f,
                            step = 1f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    CropToolTab.CONTRAST -> {
                        RulerSlider(
                            value = contrast,
                            onValueChange = { contrast = it },
                            valueRange = -100f..100f,
                            step = 1f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    CropToolTab.SATURATION -> {
                        RulerSlider(
                            value = saturation,
                            onValueChange = { saturation = it },
                            valueRange = -100f..100f,
                            step = 1f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        KlickDivider(thickness = elevation.borderWidth, color = colors.outline.copy(alpha = 0.25f))

        KlickSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RectangleShape,
            backgroundColor = colors.canvas,
            borderWidth = 0.dp,
            shadowEnabled = false
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .klickShadowSafeHorizontalScroll(
                        state = rememberScrollState(),
                        shadowOffset = elevation.shadowOffset,
                    )
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CropToolTab.entries.forEach { tab ->
                    KlickChip(
                        label = stringResource(tab.titleRes),
                        selected = activeTab == tab,
                        leadingIcon = tab.icon,
                        selectedAccent = KlickAccent.Coral,
                        onClick = { activeTab = tab }
                    )
                }
            }
        }
    }
}
