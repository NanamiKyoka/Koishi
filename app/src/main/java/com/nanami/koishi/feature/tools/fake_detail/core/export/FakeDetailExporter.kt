package com.nanami.koishi.feature.tools.fake_detail.core.export

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.graphics.createBitmap
import com.nanami.koishi.core.util.AlbumFolders
import com.nanami.koishi.feature.tools.fake_detail.core.model.ExportFormat
import com.nanami.koishi.feature.tools.fake_detail.core.model.ExportOptions
import com.nanami.koishi.feature.tools.fake_detail.core.model.ExportRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object FakeDetailExporter {

    private const val MAX_OUTPUT_PIXELS = 28_000_000L
    private const val MAX_HEIGHT_PX = 16_384

    suspend fun captureComposable(
        context: Context,
        logicalWidthDp: Int,
        logicalHeightDp: Int,
        options: ExportOptions,
        scaleFactor: Float = 2.5f,
        content: @Composable () -> Unit,
    ): Bitmap? = withContext(Dispatchers.Main) {
        val activity = context.findActivity() ?: return@withContext null
        val decorView = activity.window?.decorView as? ViewGroup ?: return@withContext null
        val density = context.resources.displayMetrics.density
        val widthPx = (logicalWidthDp * density).roundToInt().coerceAtLeast(1)
        val viewportHeightPx = (logicalHeightDp * density).roundToInt().coerceAtLeast(1)

        val host = FrameLayout(context).apply {
            alpha = 0f
            isClickable = false
            isFocusable = false
        }
        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent(content)
        }
        val layoutHeight = if (options.range == ExportRange.VIEWPORT_SCREEN) {
            viewportHeightPx
        } else {
            ViewGroup.LayoutParams.WRAP_CONTENT
        }
        host.addView(composeView, FrameLayout.LayoutParams(widthPx, layoutHeight))
        decorView.addView(host, ViewGroup.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT))

        try {
            repeat(3) { delay(32) }
            val widthSpec = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
            val heightSpec = if (options.range == ExportRange.VIEWPORT_SCREEN) {
                View.MeasureSpec.makeMeasureSpec(viewportHeightPx, View.MeasureSpec.EXACTLY)
            } else {
                View.MeasureSpec.makeMeasureSpec(MAX_HEIGHT_PX, View.MeasureSpec.AT_MOST)
            }
            composeView.measure(widthSpec, heightSpec)
            val measuredW = composeView.measuredWidth.coerceAtLeast(1)
            val measuredH = composeView.measuredHeight.coerceIn(1, MAX_HEIGHT_PX)
            composeView.layout(0, 0, measuredW, measuredH)
            delay(32)

            val desiredScale = (scaleFactor / density).coerceIn(1f, 3f)
            val totalPixels = measuredW.toLong() * measuredH.toLong() * desiredScale * desiredScale
            val safeScale = if (totalPixels > MAX_OUTPUT_PIXELS) {
                min(desiredScale, sqrt(MAX_OUTPUT_PIXELS.toDouble() / (measuredW.toLong() * measuredH.toLong())).toFloat())
            } else {
                desiredScale
            }.coerceAtLeast(0.5f)

            val outW = (measuredW * safeScale).roundToInt().coerceAtLeast(1)
            val outH = (measuredH * safeScale).roundToInt().coerceAtLeast(1)
            val bitmap = createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.scale(safeScale, safeScale)
            composeView.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            null
        } finally {
            decorView.removeView(host)
        }
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        prefix: String,
        options: ExportOptions,
    ): Boolean = withContext(Dispatchers.IO) {
        val filename = buildFileName(prefix, options.format.extension)
        val compressFormat = when (options.format) {
            ExportFormat.PNG -> Bitmap.CompressFormat.PNG
            ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }
        val quality = if (options.format == ExportFormat.PNG) 100 else options.quality.coerceIn(50, 100)

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, options.format.mimeType)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/${AlbumFolders.FAKE_DETAIL}")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = context.contentResolver.insert(collection, values) ?: return@runCatching false
                val ok = context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(compressFormat, quality, out)
                } ?: false
                if (!ok) {
                    context.contentResolver.delete(uri, null, null)
                    return@runCatching false
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                true
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    AlbumFolders.FAKE_DETAIL,
                )
                if (!dir.exists() && !dir.mkdirs()) return@runCatching false
                FileOutputStream(File(dir, filename)).use { out ->
                    bitmap.compress(compressFormat, quality, out)
                }
            }
        }.getOrDefault(false)
    }

    private fun buildFileName(prefix: String, ext: String): String {
        val date = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "${prefix}_${date}.$ext"
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
