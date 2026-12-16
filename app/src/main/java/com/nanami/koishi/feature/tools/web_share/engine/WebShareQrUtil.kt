package com.nanami.koishi.feature.tools.web_share.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import qrcode.raw.ErrorCorrectionLevel
import qrcode.raw.QRCodeProcessor

object WebShareQrUtil {

    fun generateBitmap(content: String, sizePx: Int = 512): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val matrix = QRCodeProcessor(
                data = content,
                errorCorrectionLevel = ErrorCorrectionLevel.MEDIUM
            ).encode()
            val matrixSize = matrix.size
            val targetSize = sizePx.coerceAtLeast(256)
            val quietZoneModules = 2
            val totalModules = matrixSize + quietZoneModules * 2
            val cellSize = targetSize.toFloat() / totalModules.toFloat()

            val bitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)

            val darkPaint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.FILL
                isAntiAlias = false
            }

            for (row in 0 until matrixSize) {
                val line = matrix[row]
                val top = (row + quietZoneModules) * cellSize
                val bottom = (row + quietZoneModules + 1) * cellSize
                for (col in 0 until matrixSize) {
                    if (line[col].dark) {
                        val left = (col + quietZoneModules) * cellSize
                        val right = (col + quietZoneModules + 1) * cellSize
                        canvas.drawRect(left, top, right, bottom, darkPaint)
                    }
                }
            }
            bitmap
        }.getOrNull()
    }
}
