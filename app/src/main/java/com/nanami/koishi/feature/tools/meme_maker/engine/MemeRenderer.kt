package com.nanami.koishi.feature.tools.meme_maker.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min

/**
 * 表情包合成引擎。
 *
 * 所有贴纸的位置、尺寸、字号都以画布短边为基准做归一化换算，
 * 因此低分辨率预览与全分辨率导出得到的结果完全一致。
 */
object MemeRenderer {

    const val DEFAULT_CANVAS_SIZE = 1080

    private const val TEXT_STROKE_RATIO = 0.12f
    private const val TEXT_LINE_SPACING = 1.15f

    fun render(
        background: Bitmap?,
        stickers: List<PlacedSticker>,
        width: Int,
        height: Int,
        stickerBitmaps: Map<String, Bitmap>,
        foregroundOverlay: Bitmap? = null
    ): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val shortSide = min(width, height).toFloat()

        if (background != null && !background.isRecycled) {
            drawFit(canvas, background, width, height)
        }

        stickers.forEach { sticker ->
            when (sticker.kind) {
                StickerKind.IMAGE -> drawImageSticker(canvas, sticker, stickerBitmaps, width, height, shortSide)
                StickerKind.TEXT -> drawTextSticker(canvas, sticker, width, height, shortSide)
            }
        }

        if (foregroundOverlay != null && !foregroundOverlay.isRecycled) {
            canvas.drawBitmap(foregroundOverlay, 0f, 0f, null)
        }

        return output
    }

    fun renderForegroundOverlay(
        background: Bitmap,
        masks: List<ForegroundMask>,
        width: Int,
        height: Int
    ): Bitmap? {
        if (background.isRecycled || width <= 0 || height <= 0) return null

        val operations = masks
            .filter { it.enabled }
            .flatMap { it.operations }
        if (operations.isEmpty()) return null

        val fitRect = calculateImageFitRect(background.width, background.height, width, height)
        val maskBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(maskBitmap)

        operations.forEach { operation ->
            drawMaskOperation(maskCanvas, operation, fitRect)
        }

        val overlay = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val overlayCanvas = Canvas(overlay)
        drawFit(overlayCanvas, background, width, height)
        overlayCanvas.drawBitmap(
            maskBitmap,
            0f,
            0f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
        )
        maskBitmap.recycle()
        return overlay
    }

    /**
     * 文字贴纸在给定画布尺寸下的实际显示尺寸，供命中测试与手势换算使用
     */
    fun measureText(spec: TextStickerSpec, scale: Float, shortSide: Float): Pair<Float, Float> {
        if (spec.text.isBlank()) return 0f to 0f
        val paint = buildTextPaint(spec, max(8f, scale * shortSide))
        val lines = spec.text.split('\n')
        val width = lines.maxOf { paint.measureText(it) }
        val metrics = paint.fontMetrics
        val lineHeight = (metrics.descent - metrics.ascent) * TEXT_LINE_SPACING
        return width to lineHeight * lines.size
    }

    fun imageStickerSize(bitmap: Bitmap, scale: Float, shortSide: Float): Pair<Float, Float> {
        val width = max(1f, scale * shortSide)
        val height = if (bitmap.width <= 0) width else width * bitmap.height / bitmap.width
        return width to height
    }

    /**
     * 等比缩放并居中绘制，保证底图内容完整可见、四周留白而不是被裁掉
     */
    private fun drawFit(canvas: Canvas, source: Bitmap, width: Int, height: Int) {
        if (source.width <= 0 || source.height <= 0) return
        val fitRect = calculateImageFitRect(source.width, source.height, width, height)
        val destination = RectF(fitRect.left, fitRect.top, fitRect.right, fitRect.bottom)
        canvas.drawBitmap(source, null, destination, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawMaskOperation(
        canvas: Canvas,
        operation: MaskOperation,
        fitRect: ImageFitRect
    ) {
        if (operation.points.isEmpty()) return
        val radius = max(1f, operation.radius * fitRect.shortSide)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = radius * 2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            if (operation is MaskOperation.Erase) {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
        }

        if (operation.points.size == 1) {
            val point = operation.points.first()
            canvas.drawCircle(fitRect.canvasX(point.x), fitRect.canvasY(point.y), radius, paint)
            return
        }

        val path = Path().apply {
            val first = operation.points.first()
            moveTo(fitRect.canvasX(first.x), fitRect.canvasY(first.y))
            operation.points.drop(1).forEach { point ->
                lineTo(fitRect.canvasX(point.x), fitRect.canvasY(point.y))
            }
        }
        canvas.drawPath(path, paint)
    }

    private fun drawImageSticker(
        canvas: Canvas,
        sticker: PlacedSticker,
        stickerBitmaps: Map<String, Bitmap>,
        width: Int,
        height: Int,
        shortSide: Float
    ) {
        val source = sticker.source ?: return
        val bitmap = stickerBitmaps[source.key] ?: return
        if (bitmap.isRecycled || bitmap.width <= 0) return

        val (targetWidth, targetHeight) = imageStickerSize(bitmap, sticker.transform.scale, shortSide)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (sticker.transform.alpha.coerceIn(0f, 1f) * 255).toInt()
        }

        canvas.save()
        canvas.translate(sticker.transform.centerX * width, sticker.transform.centerY * height)
        canvas.rotate(sticker.transform.rotation)
        if (sticker.transform.flipHorizontal) canvas.scale(-1f, 1f)
        canvas.drawBitmap(
            bitmap,
            null,
            RectF(-targetWidth / 2f, -targetHeight / 2f, targetWidth / 2f, targetHeight / 2f),
            paint
        )
        canvas.restore()
    }

    private fun drawTextSticker(
        canvas: Canvas,
        sticker: PlacedSticker,
        width: Int,
        height: Int,
        shortSide: Float
    ) {
        val spec = sticker.text ?: return
        if (spec.text.isBlank()) return

        val textSize = max(8f, sticker.transform.scale * shortSide)
        val safeAlpha = (sticker.transform.alpha.coerceIn(0f, 1f) * 255).toInt()
        val fillPaint = buildTextPaint(spec, textSize).apply { alpha = safeAlpha }
        val strokePaint = if (spec.strokeEnabled) Paint(fillPaint).apply {
            style = Paint.Style.STROKE
            strokeWidth = textSize * TEXT_STROKE_RATIO
            color = spec.strokeColor
            alpha = safeAlpha
        } else {
            null
        }

        val lines = spec.text.split('\n')
        val metrics = fillPaint.fontMetrics
        val lineHeight = (metrics.descent - metrics.ascent) * TEXT_LINE_SPACING
        val firstBaseline = -(lineHeight * lines.size) / 2f - metrics.ascent

        canvas.save()
        canvas.translate(sticker.transform.centerX * width, sticker.transform.centerY * height)
        canvas.rotate(sticker.transform.rotation)
        if (sticker.transform.flipHorizontal) canvas.scale(-1f, 1f)
        lines.forEachIndexed { index, line ->
            val baseline = firstBaseline + index * lineHeight
            strokePaint?.let { canvas.drawText(line, 0f, baseline, it) }
            canvas.drawText(line, 0f, baseline, fillPaint)
        }
        canvas.restore()
    }

    private fun buildTextPaint(spec: TextStickerSpec, textSize: Float): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.color
            this.textSize = textSize
            typeface = spec.font.typeface
            textAlign = Paint.Align.CENTER
        }
}
