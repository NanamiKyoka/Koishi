package com.nanami.koishi.feature.tools.decision_maker.dice

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

internal class Dice3DRenderer {
    private val keyLight = DiceVec3(-0.42f, 0.56f, 0.72f).normalized()
    private val rimLight = DiceVec3(0.68f, -0.44f, 0.58f).normalized()
    private val viewTiltQuat = DiceQuat.fromAxisAngle(DiceVec3.UNIT_X, 0.21f)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val pipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pipStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    private val customTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val polyPath = Path()
    private val workRect = RectF()
    private val homography = Matrix()
    private val srcQuad = floatArrayOf(
        -100f, -100f,
        100f, -100f,
        100f, 100f,
        -100f, 100f
    )
    private val dstQuad = FloatArray(8)

    private var worldVerts = Array(32) { DiceVec3.ZERO }
    private var projX = FloatArray(32)
    private var projY = FloatArray(32)
    private var faceOrder = IntArray(32)
    private var faceDepth = FloatArray(32)

    fun DrawScope.drawDie3D(
        type: DiceType,
        center: Offset,
        sizePx: Float,
        orientation: DiceQuat,
        customFaces: List<String>,
        palette: DicePalette,
        strokeWidthPx: Float,
        shadowOffsetPx: Float,
        isLocked: Boolean,
        lockColor: Color,
        highlightAlpha: Float,
        highlightColor: Color
    ) {
        val mesh = Dice3DMeshCatalog.meshFor(type)
        val renderQuat = (viewTiltQuat * orientation).normalized()
        val modelRadiusPx = when (type) {
            DiceType.D6, DiceType.CUSTOM -> sizePx * 0.80f
            DiceType.D4 -> sizePx * 0.62f
            else -> sizePx * 0.54f
        }
        val cameraDist = 12.5f

        val verts = mesh.vertices
        if (worldVerts.size < verts.size) {
            worldVerts = Array(verts.size) { DiceVec3.ZERO }
            projX = FloatArray(verts.size)
            projY = FloatArray(verts.size)
        }

        val zCenter = mesh.inradius
        for (i in verts.indices) {
            val rv = renderQuat.rotate(verts[i])
            val vz = rv.z + zCenter
            worldVerts[i] = DiceVec3(rv.x, rv.y, vz)
            val perspective = cameraDist / (cameraDist - vz).coerceAtLeast(2.5f)
            projX[i] = center.x + rv.x * perspective * modelRadiusPx
            projY[i] = center.y - rv.y * perspective * modelRadiusPx
        }

        val faces = mesh.faces
        if (faceOrder.size < faces.size) {
            faceOrder = IntArray(faces.size)
            faceDepth = FloatArray(faces.size)
        }

        var visibleCount = 0
        for (i in faces.indices) {
            val face = faces[i]
            val rNormal = renderQuat.rotate(face.normal)
            val rCenter = renderQuat.rotate(face.center)
            val fz = rCenter.z + zCenter
            val toCam = DiceVec3(-rCenter.x, -rCenter.y, cameraDist - fz)
            if (rNormal.dot(toCam) > 0.001f) {
                faceOrder[visibleCount] = i
                faceDepth[visibleCount] = fz
                visibleCount++
            }
        }

        for (i in 1 until visibleCount) {
            val keyIdx = faceOrder[i]
            val keyDepth = faceDepth[i]
            var j = i - 1
            while (j >= 0 && faceDepth[j] > keyDepth) {
                faceOrder[j + 1] = faceOrder[j]
                faceDepth[j + 1] = faceDepth[j]
                j--
            }
            faceOrder[j + 1] = keyIdx
            faceDepth[j + 1] = keyDepth
        }

        val faceBaseArgb = palette.face.toArgb()
        val bevelBaseArgb = palette.faceBevel.toArgb()
        val shadowTintArgb = palette.shadow.toArgb()
        val outlineArgb = (if (isLocked) lockColor else palette.stroke).toArgb()
        val facetLineArgb = palette.facetLine.toArgb()

        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas

            // Offset hard shadow behind the 3D silhouette
            if (visibleCount > 0) {
                nc.save()
                nc.translate(shadowOffsetPx, shadowOffsetPx)
                fillPaint.shader = null
                fillPaint.color = shadowTintArgb
                for (k in 0 until visibleCount) {
                    val face = faces[faceOrder[k]]
                    buildFacePath(face.vertexIndices)
                    nc.drawPath(polyPath, fillPaint)
                }
                nc.restore()
            }

            if (highlightAlpha > 0.01f) {
                fillPaint.shader = null
                fillPaint.color = highlightColor.copy(alpha = highlightAlpha).toArgb()
                val glowPad = 4f * density
                nc.drawCircle(center.x, center.y, sizePx * 0.56f + glowPad, fillPaint)
            }

            if (isLocked) {
                seamPaint.color = lockColor.toArgb()
                seamPaint.strokeWidth = 2.6f * density
                nc.drawCircle(center.x, center.y, sizePx * 0.58f, seamPaint)
            }

            for (k in 0 until visibleCount) {
                val face = faces[faceOrder[k]]
                val rNormal = renderQuat.rotate(face.normal)
                val rCenter = renderQuat.rotate(face.center)
                val fz = rCenter.z + zCenter
                val toCam = DiceVec3(-rCenter.x, -rCenter.y, cameraDist - fz).normalized()
                val facing = rNormal.dot(toCam).coerceIn(0f, 1f)

                val keyDot = rNormal.dot(keyLight).coerceAtLeast(0f)
                val rimDot = rNormal.dot(rimLight).coerceAtLeast(0f)
                val backFill = (-rNormal.z).coerceAtLeast(0f)
                val lightIntensity = (0.42f + 0.54f * keyDot + 0.16f * rimDot + 0.12f * backFill)
                    .coerceIn(0.32f, 1.12f)

                val halfVec = (keyLight + toCam).normalized()
                val specPow = rNormal.dot(halfVec).coerceAtLeast(0f).pow(18f)
                val specStrength = (specPow * 0.24f).coerceIn(0f, 0.30f)

                val baseColor = if (face.role == DiceFaceRole.PRIMARY) faceBaseArgb else bevelBaseArgb
                val shadedColor = shadeArgb(baseColor, shadowTintArgb, lightIntensity, specStrength)

                val bounds = buildFacePathWithBounds(face.vertexIndices)
                if (face.role == DiceFaceRole.PRIMARY && bounds.width() > 4f && bounds.height() > 4f) {
                    val lit = blendArgb(shadedColor, android.graphics.Color.WHITE, 0.08f)
                    val dim = blendArgb(shadedColor, shadowTintArgb, 0.10f)
                    fillPaint.color = android.graphics.Color.WHITE
                    fillPaint.shader = LinearGradient(
                        bounds.left,
                        bounds.top,
                        bounds.right,
                        bounds.bottom,
                        lit,
                        dim,
                        Shader.TileMode.CLAMP
                    )
                } else {
                    fillPaint.shader = null
                    fillPaint.color = shadedColor
                }
                nc.drawPath(polyPath, fillPaint)

                seamPaint.color = if (face.role == DiceFaceRole.PRIMARY) outlineArgb else facetLineArgb
                seamPaint.strokeWidth = if (face.role == DiceFaceRole.PRIMARY) {
                    strokeWidthPx * 0.85f
                } else {
                    (strokeWidthPx * 0.45f).coerceAtLeast(1f)
                }
                nc.drawPath(polyPath, seamPaint)

                if (face.role == DiceFaceRole.PRIMARY && facing > 0.08f) {
                    val alphaFrac = ((facing - 0.08f) / 0.18f).coerceIn(0f, 1f)
                    drawPrimaryFaceContent(
                        canvas = nc,
                        type = type,
                        face = face,
                        renderQuat = renderQuat,
                        zCenter = zCenter,
                        cameraDist = cameraDist,
                        center = center,
                        modelRadiusPx = modelRadiusPx,
                        customFaces = customFaces,
                        palette = palette,
                        alphaFrac = alphaFrac
                    )
                }
            }
        }
    }

    private fun buildFacePath(indices: IntArray) {
        polyPath.reset()
        for (i in indices.indices) {
            val vIdx = indices[i]
            val x = projX[vIdx]
            val y = projY[vIdx]
            if (i == 0) polyPath.moveTo(x, y) else polyPath.lineTo(x, y)
        }
        polyPath.close()
    }

    private fun buildFacePathWithBounds(indices: IntArray): RectF {
        polyPath.reset()
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (i in indices.indices) {
            val vIdx = indices[i]
            val x = projX[vIdx]
            val y = projY[vIdx]
            if (i == 0) polyPath.moveTo(x, y) else polyPath.lineTo(x, y)
            if (x < minX) minX = x
            if (y < minY) minY = y
            if (x > maxX) maxX = x
            if (y > maxY) maxY = y
        }
        polyPath.close()
        workRect.set(minX, minY, maxX, maxY)
        return workRect
    }

    private fun projectQuadCorner(
        worldPos: DiceVec3,
        dstOffset: Int,
        cameraDist: Float,
        center: Offset,
        modelRadiusPx: Float
    ) {
        val perspective = cameraDist / (cameraDist - worldPos.z).coerceAtLeast(2.5f)
        dstQuad[dstOffset] = center.x + worldPos.x * perspective * modelRadiusPx
        dstQuad[dstOffset + 1] = center.y - worldPos.y * perspective * modelRadiusPx
    }

    private fun drawPrimaryFaceContent(
        canvas: Canvas,
        type: DiceType,
        face: Dice3DFace,
        renderQuat: DiceQuat,
        zCenter: Float,
        cameraDist: Float,
        center: Offset,
        modelRadiusPx: Float,
        customFaces: List<String>,
        palette: DicePalette,
        alphaFrac: Float
    ) {
        val halfSpan = face.faceRadius * 0.92f
        val ru = renderQuat.rotate(face.uAxis) * halfSpan
        val rv = renderQuat.rotate(face.vAxis) * halfSpan
        val rc = renderQuat.rotate(face.center) + DiceVec3(0f, 0f, zCenter)

        projectQuadCorner(rc - ru + rv, 0, cameraDist, center, modelRadiusPx)
        projectQuadCorner(rc + ru + rv, 2, cameraDist, center, modelRadiusPx)
        projectQuadCorner(rc + ru - rv, 4, cameraDist, center, modelRadiusPx)
        projectQuadCorner(rc - ru - rv, 6, cameraDist, center, modelRadiusPx)

        val w1 = kotlin.math.hypot((dstQuad[4] - dstQuad[0]).toDouble(), (dstQuad[5] - dstQuad[1]).toDouble())
        val w2 = kotlin.math.hypot((dstQuad[6] - dstQuad[2]).toDouble(), (dstQuad[7] - dstQuad[3]).toDouble())
        if (w1 < 4.0 || w2 < 4.0) return
        if (!homography.setPolyToPoly(srcQuad, 0, dstQuad, 0, 4)) return

        val alphaInt = (alphaFrac * 255f).roundToInt().coerceIn(0, 255)
        canvas.save()
        canvas.concat(homography)
        when {
            type == DiceType.D6 -> drawD6FacePips(canvas, face.value, palette, alphaInt)
            type.isCustom -> drawCustomFace(canvas, face.value, customFaces, palette, alphaInt)
            else -> drawPolyNumber(canvas, type, face.value, palette, alphaInt)
        }
        canvas.restore()
    }

    private fun drawD6FacePips(
        canvas: Canvas,
        value: Int,
        palette: DicePalette,
        alpha: Int
    ) {
        if (value == 1) {
            pipPaint.shader = null
            pipPaint.color = withAlpha(palette.pipOneHalo.toArgb(), alpha)
            canvas.drawCircle(0f, 0f, 34f, pipPaint)
            pipPaint.color = withAlpha(palette.pipOneFill.toArgb(), alpha)
            canvas.drawCircle(0f, 0f, 27f, pipPaint)
            pipStrokePaint.color = withAlpha(palette.stroke.toArgb(), alpha)
            pipStrokePaint.strokeWidth = 4.5f
            canvas.drawCircle(0f, 0f, 27f, pipStrokePaint)
            return
        }

        pipPaint.shader = null
        pipPaint.color = withAlpha(palette.pip.toArgb(), alpha)
        val step = 48f
        val pipR = 17.5f
        when (value) {
            2 -> {
                canvas.drawCircle(step, -step, pipR, pipPaint)
                canvas.drawCircle(-step, step, pipR, pipPaint)
            }
            3 -> {
                canvas.drawCircle(-step, -step, pipR, pipPaint)
                canvas.drawCircle(0f, 0f, pipR, pipPaint)
                canvas.drawCircle(step, step, pipR, pipPaint)
            }
            4 -> {
                canvas.drawCircle(-step, -step, pipR, pipPaint)
                canvas.drawCircle(step, -step, pipR, pipPaint)
                canvas.drawCircle(-step, step, pipR, pipPaint)
                canvas.drawCircle(step, step, pipR, pipPaint)
            }
            5 -> {
                canvas.drawCircle(-step, -step, pipR, pipPaint)
                canvas.drawCircle(step, -step, pipR, pipPaint)
                canvas.drawCircle(0f, 0f, pipR, pipPaint)
                canvas.drawCircle(-step, step, pipR, pipPaint)
                canvas.drawCircle(step, step, pipR, pipPaint)
            }
            else -> {
                canvas.drawCircle(-step, -step, pipR, pipPaint)
                canvas.drawCircle(step, -step, pipR, pipPaint)
                canvas.drawCircle(-step, 0f, pipR, pipPaint)
                canvas.drawCircle(step, 0f, pipR, pipPaint)
                canvas.drawCircle(-step, step, pipR, pipPaint)
                canvas.drawCircle(step, step, pipR, pipPaint)
            }
        }
    }

    private fun drawCustomFace(
        canvas: Canvas,
        value: Int,
        customFaces: List<String>,
        palette: DicePalette,
        alpha: Int
    ) {
        val raw = customFaces.getOrNull(value - 1)?.trim().orEmpty().ifBlank { value.toString() }
        val lines = if (raw.length <= 3) {
            listOf(raw)
        } else {
            val mid = (raw.length + 1) / 2
            listOf(raw.substring(0, mid), raw.substring(mid))
        }
        val maxLineLen = lines.maxOf { it.length }
        val size = when {
            lines.size == 1 && maxLineLen <= 2 -> 54f
            lines.size == 1 && maxLineLen <= 3 -> 44f
            lines.size == 1 -> 34f
            maxLineLen <= 3 -> 40f
            else -> 32f
        }
        customTextPaint.textSize = size
        customTextPaint.color = withAlpha(palette.ink.toArgb(), alpha)
        val fm = customTextPaint.fontMetrics
        val lineHeight = (fm.descent - fm.ascent) * 1.05f
        val startY = -((lines.size - 1) * lineHeight) * 0.5f - (fm.ascent + fm.descent) * 0.5f
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, 0f, startY + idx * lineHeight, customTextPaint)
        }
    }

    private fun drawPolyNumber(
        canvas: Canvas,
        type: DiceType,
        value: Int,
        palette: DicePalette,
        alpha: Int
    ) {
        val text = value.toString()
        val twoDigits = text.length >= 2
        val textSize = when (type) {
            DiceType.D4 -> 92f
            DiceType.D8 -> 90f
            DiceType.D10 -> if (twoDigits) 74f else 90f
            DiceType.D12 -> if (twoDigits) 78f else 94f
            DiceType.D20 -> if (twoDigits) 70f else 88f
            else -> 88f
        }
        val yOffset = when (type) {
            DiceType.D4, DiceType.D10 -> 10f
            else -> 0f
        }
        textPaint.textSize = textSize
        textPaint.color = withAlpha(palette.ink.toArgb(), alpha)
        val fm = textPaint.fontMetrics
        val baselineY = yOffset - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(text, 0f, baselineY, textPaint)

        if (value == 6 || value == 9) {
            pipPaint.shader = null
            pipPaint.color = withAlpha(palette.ink.toArgb(), (alpha * 0.9f).roundToInt())
            val barY = baselineY + 12f
            workRect.set(-21f, barY, 21f, barY + 6.5f)
            canvas.drawRoundRect(workRect, 3.2f, 3.2f, pipPaint)
        }
    }

    private fun shadeArgb(base: Int, shadowTint: Int, light: Float, spec: Float): Int {
        var shaded = if (light < 1f) {
            val frac = ((1f - light) * 0.65f).coerceIn(0f, 0.65f)
            blendArgb(base, shadowTint, frac)
        } else {
            val frac = ((light - 1f) * 0.48f).coerceIn(0f, 0.24f)
            blendArgb(base, android.graphics.Color.WHITE, frac)
        }
        if (spec > 0.01f) {
            shaded = blendArgb(shaded, android.graphics.Color.WHITE, spec.coerceIn(0f, 0.45f))
        }
        return shaded
    }

    private fun blendArgb(c1: Int, c2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        val a = ((c1 ushr 24) and 0xFF) * inv + ((c2 ushr 24) and 0xFF) * t
        val r = ((c1 ushr 16) and 0xFF) * inv + ((c2 ushr 16) and 0xFF) * t
        val g = ((c1 ushr 8) and 0xFF) * inv + ((c2 ushr 8) and 0xFF) * t
        val b = (c1 and 0xFF) * inv + (c2 and 0xFF) * t
        return (a.roundToInt().coerceIn(0, 255) shl 24) or
            (r.roundToInt().coerceIn(0, 255) shl 16) or
            (g.roundToInt().coerceIn(0, 255) shl 8) or
            b.roundToInt().coerceIn(0, 255)
    }

    private fun withAlpha(argb: Int, alpha: Int): Int {
        val origA = (argb ushr 24) and 0xFF
        val combinedA = ((origA * alpha) / 255).coerceIn(0, 255)
        return (argb and 0x00FFFFFF) or (combinedA shl 24)
    }
}
