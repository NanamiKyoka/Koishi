package com.nanami.koishi.feature.tools.meme_maker.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.ByteBufferExtractor
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.components.containers.NormalizedKeypoint
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.interactivesegmenter.InteractiveSegmenter
import com.google.mediapipe.tasks.vision.interactivesegmenter.InteractiveSegmenterOptions
import com.google.mediapipe.tasks.vision.interactivesegmenter.Stroke
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.nio.ByteOrder
import kotlin.math.roundToInt

class MemeSmartSelectionEngine(private val context: Context) : Closeable {

    private val mutex = Mutex()

    private var segmenter: InteractiveSegmenter? = null

    suspend fun select(background: Bitmap, point: NormalizedPoint): Bitmap? =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                try {
                    val input = BitmapImageBuilder(background).build()
                    try {
                        val engine = ensureSegmenter()
                        engine.setImage(input)
                        val stroke = Stroke.builder()
                            .setBrushMode(Stroke.BrushMode.POSITIVE)
                            .setPoints(listOf(NormalizedKeypoint.create(point.x, point.y)))
                            .setCompleted(true)
                            .build()
                        val result = engine.segment(listOf(stroke))
                        try {
                            extractMask(result)
                        } finally {
                            result.close()
                        }
                    } finally {
                        input.close()
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Throwable) {
                    closeSegmenter()
                    null
                }
            }
        }

    override fun close() {
        closeSegmenter()
    }

    private fun ensureSegmenter(): InteractiveSegmenter =
        segmenter ?: InteractiveSegmenter.createFromOptions(
            context,
            InteractiveSegmenterOptions.builder()
                .setBaseOptions(
                    BaseOptions.builder()
                        .setModelAssetPath(MODEL_FILE)
                        .build()
                )
                .build()
        ).also { segmenter = it }

    private fun closeSegmenter() {
        runCatching { segmenter?.close() }
        segmenter = null
    }

    private fun extractMask(source: MPImage): Bitmap? {
        val width = source.width
        val height = source.height
        if (width <= 0 || height <= 0) return null
        val buffer = ByteBufferExtractor.extract(source).order(ByteOrder.nativeOrder())
        buffer.rewind()
        if (buffer.remaining() < width * height * Float.SIZE_BYTES) return null

        val floats = buffer.asFloatBuffer()
        val pixels = IntArray(width * height)
        repeat(pixels.size) { index ->
            val confidence = floats.get(index).coerceIn(0f, 1f)
            pixels[index] = Color.argb((confidence * 255).roundToInt(), 255, 255, 255)
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    companion object {
        private const val MODEL_FILE = "magic_touch.tflite"
    }
}
