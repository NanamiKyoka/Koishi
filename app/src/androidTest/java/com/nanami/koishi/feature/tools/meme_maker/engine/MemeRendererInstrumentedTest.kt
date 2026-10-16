package com.nanami.koishi.feature.tools.meme_maker.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.min

@RunWith(AndroidJUnit4::class)
class MemeRendererInstrumentedTest {

    @Test
    fun foregroundOverlay_coversStickerOnlyInsideMask() {
        val size = 80
        val background = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }
        val sticker = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLUE)
        }
        val stickerSource = StickerSource.Local("test:sticker")
        val placedSticker = PlacedSticker(
            kind = StickerKind.IMAGE,
            transform = StickerTransform(scale = 1f),
            source = stickerSource
        )
        val mask = ForegroundMask(
            id = "mask",
            operations = listOf(
                MaskOperation.Paint(
                    points = listOf(NormalizedPoint(0.5f, 0.5f)),
                    radius = 0.2f
                )
            )
        )

        val overlay = MemeRenderer.renderForegroundOverlay(background, mask, size, size)
        val output = MemeRenderer.render(
            background = background,
            stickers = listOf(placedSticker),
            width = size,
            height = size,
            stickerBitmaps = mapOf(stickerSource.key to sticker),
            foregroundOverlay = overlay
        )

        assertEquals(Color.RED, output.getPixel(size / 2, size / 2))
        assertEquals(Color.BLUE, output.getPixel(2, 2))

        overlay?.recycle()
        output.recycle()
        sticker.recycle()
        background.recycle()
    }

    @Test
    fun eraseOperation_revealsStickerAgain() {
        val size = 80
        val background = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }
        val sticker = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLUE)
        }
        val stickerSource = StickerSource.Local("test:sticker-erase")
        val placedSticker = PlacedSticker(
            kind = StickerKind.IMAGE,
            transform = StickerTransform(scale = 1f),
            source = stickerSource
        )
        val coverAll = MaskOperation.Paint(
            points = listOf(NormalizedPoint(0.5f, 0.5f)),
            radius = min(size, size).toFloat() / size
        )
        val eraseCenter = MaskOperation.Erase(
            points = listOf(NormalizedPoint(0.5f, 0.5f)),
            radius = 0.15f
        )
        val overlay = MemeRenderer.renderForegroundOverlay(
            background = background,
            mask = ForegroundMask("erase-mask", listOf(coverAll, eraseCenter)),
            width = size,
            height = size
        )
        val output = MemeRenderer.render(
            background = background,
            stickers = listOf(placedSticker),
            width = size,
            height = size,
            stickerBitmaps = mapOf(stickerSource.key to sticker),
            foregroundOverlay = overlay
        )

        assertEquals(Color.BLUE, output.getPixel(size / 2, size / 2))
        assertEquals(Color.RED, output.getPixel(3, 3))

        overlay?.recycle()
        output.recycle()
        sticker.recycle()
        background.recycle()
    }

    @Test
    fun penPath_coversStickerInsideClosedPath() {
        val size = 80
        val background = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }
        val sticker = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLUE)
        }
        val stickerSource = StickerSource.Local("test:sticker-pen")
        val stickerLayer = PlacedSticker(
            kind = StickerKind.IMAGE,
            transform = StickerTransform(scale = 1f),
            source = stickerSource
        )
        val path = VectorPath(
            anchors = listOf(
                VectorAnchor(NormalizedPoint(0.2f, 0.2f)),
                VectorAnchor(NormalizedPoint(0.8f, 0.2f)),
                VectorAnchor(NormalizedPoint(0.8f, 0.8f)),
                VectorAnchor(NormalizedPoint(0.2f, 0.8f))
            ),
            closed = true
        )
        val overlay = MemeRenderer.renderForegroundOverlay(
            background = background,
            mask = ForegroundMask("pen-mask", listOf(MaskOperation.PenPath(path))),
            width = size,
            height = size
        )
        val output = MemeRenderer.render(
            background = background,
            stickers = listOf(stickerLayer),
            width = size,
            height = size,
            stickerBitmaps = mapOf(stickerSource.key to sticker),
            foregroundOverlay = overlay
        )

        assertEquals(Color.RED, output.getPixel(size / 2, size / 2))
        assertEquals(Color.BLUE, output.getPixel(3, 3))

        overlay?.recycle()
        output.recycle()
        sticker.recycle()
        background.recycle()
    }

    @Test
    fun smartSelectionMask_coversStickerWithSoftEdges() {
        val size = 80
        val background = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }
        val sticker = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLUE)
        }
        val smartMask = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            val canvas = Canvas(this)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawCircle(size / 2f, size / 2f, size / 4f, paint)
        }
        val stickerSource = StickerSource.Local("test:sticker-smart")
        val stickerLayer = PlacedSticker(
            kind = StickerKind.IMAGE,
            transform = StickerTransform(scale = 1f),
            source = stickerSource
        )
        val overlay = MemeRenderer.renderForegroundOverlay(
            background = background,
            mask = ForegroundMask(
                "smart-mask",
                listOf(MaskOperation.SmartSelection(smartMask))
            ),
            width = size,
            height = size
        )
        val output = MemeRenderer.render(
            background = background,
            stickers = listOf(stickerLayer),
            width = size,
            height = size,
            stickerBitmaps = mapOf(stickerSource.key to sticker),
            foregroundOverlay = overlay
        )

        assertEquals(Color.RED, output.getPixel(size / 2, size / 2))
        assertEquals(Color.BLUE, output.getPixel(2, 2))

        overlay?.recycle()
        output.recycle()
        smartMask.recycle()
        sticker.recycle()
        background.recycle()
    }
}
