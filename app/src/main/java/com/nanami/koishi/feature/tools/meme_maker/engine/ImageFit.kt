package com.nanami.koishi.feature.tools.meme_maker.engine

import kotlin.math.min

data class ImageFitRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
    val shortSide: Float get() = min(width, height)

    fun canvasX(normalizedX: Float): Float =
        left + normalizedX.coerceIn(0f, 1f) * width

    fun canvasY(normalizedY: Float): Float =
        top + normalizedY.coerceIn(0f, 1f) * height

    fun normalizedX(canvasX: Float): Float =
        ((canvasX - left) / width).coerceIn(0f, 1f)

    fun normalizedY(canvasY: Float): Float =
        ((canvasY - top) / height).coerceIn(0f, 1f)
}

fun calculateImageFitRect(
    sourceWidth: Int,
    sourceHeight: Int,
    targetWidth: Int,
    targetHeight: Int
): ImageFitRect {
    if (sourceWidth <= 0 || sourceHeight <= 0 || targetWidth <= 0 || targetHeight <= 0) {
        return ImageFitRect(0f, 0f, targetWidth.coerceAtLeast(1).toFloat(), targetHeight.coerceAtLeast(1).toFloat())
    }

    val scale = min(
        targetWidth.toFloat() / sourceWidth,
        targetHeight.toFloat() / sourceHeight
    )
    val width = sourceWidth * scale
    val height = sourceHeight * scale
    return ImageFitRect(
        left = (targetWidth - width) / 2f,
        top = (targetHeight - height) / 2f,
        width = width,
        height = height
    )
}
