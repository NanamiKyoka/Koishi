package com.nanami.koishi.feature.tools.pdf_tool.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface
import com.nanami.koishi.core.data.cache.TempImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PdfToolMode {
    IMAGE_TO_PDF,
    PDF_TO_IMAGE
}

enum class PdfPageSize {
    ADAPTIVE,
    A4_PORTRAIT
}

enum class PdfPageMargin(val marginPoints: Int) {
    NONE(0),
    MEDIUM(36)
}

enum class PdfExportScope {
    ALL,
    CUSTOM
}

enum class PdfImageFormat(val extension: String, val mimeType: String) {
    PNG("png", "image/png"),
    JPEG("jpg", "image/jpeg")
}

enum class PdfRenderScale(val multiplier: Float, val label: String) {
    X1(1f, "1x"),
    X2(2f, "2x"),
    X3(3f, "3x")
}

enum class PageRangeError {
    EMPTY,
    INVALID_FORMAT,
    OUT_OF_BOUNDS
}

sealed interface PageRangeParseResult {
    data class Valid(val pages: List<Int>) : PageRangeParseResult
    data class Invalid(val error: PageRangeError) : PageRangeParseResult
}

enum class PdfOpenError {
    ENCRYPTED,
    CORRUPTED
}

class PdfOpenException(
    val error: PdfOpenError,
    cause: Throwable? = null
) : Exception(error.name, cause)

data class PdfPageLayout(
    val pageWidth: Int,
    val pageHeight: Int,
    val drawLeft: Float,
    val drawTop: Float,
    val drawWidth: Float,
    val drawHeight: Float
)

@Immutable
data class PickedPdfImage(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long
)

@Immutable
data class PdfPageThumbnail(
    val pageNumber: Int,
    val bitmap: ImageBitmap
)

@Immutable
data class LoadedPdfDocument(
    val uri: Uri,
    val fileName: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val thumbnails: List<PdfPageThumbnail>
)

@Immutable
data class GeneratedPdfResult(
    val fileName: String,
    val relativePath: String,
    val cacheFile: File,
    val pageCount: Int,
    val fileSizeBytes: Long
)

@Immutable
data class PdfImageExportResult(
    val exportedCount: Int,
    val folderPath: String
)

object PdfToolMath {

    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842
    const val MAX_ADAPTIVE_PAGE_EDGE = 1600
    const val MAX_RENDER_BITMAP_EDGE = 4096

    fun parsePageRanges(input: String, totalPages: Int): PageRangeParseResult {
        if (totalPages <= 0) return PageRangeParseResult.Invalid(PageRangeError.OUT_OF_BOUNDS)
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return PageRangeParseResult.Invalid(PageRangeError.EMPTY)

        val tokens = trimmed.replace('，', ',')
            .split(',')
            .map { it.trim() }

        if (tokens.any { it.isEmpty() }) {
            return PageRangeParseResult.Invalid(PageRangeError.INVALID_FORMAT)
        }

        val pages = sortedSetOf<Int>()
        for (token in tokens) {
            if (token.contains('-')) {
                val parts = token.split('-')
                if (parts.size != 2) {
                    return PageRangeParseResult.Invalid(PageRangeError.INVALID_FORMAT)
                }
                val start = parts[0].trim().toIntOrNull()
                    ?: return PageRangeParseResult.Invalid(PageRangeError.INVALID_FORMAT)
                val end = parts[1].trim().toIntOrNull()
                    ?: return PageRangeParseResult.Invalid(PageRangeError.INVALID_FORMAT)
                if (start > end) {
                    return PageRangeParseResult.Invalid(PageRangeError.INVALID_FORMAT)
                }
                if (start < 1 || end > totalPages) {
                    return PageRangeParseResult.Invalid(PageRangeError.OUT_OF_BOUNDS)
                }
                for (page in start..end) {
                    pages.add(page)
                }
            } else {
                val page = token.toIntOrNull()
                    ?: return PageRangeParseResult.Invalid(PageRangeError.INVALID_FORMAT)
                if (page < 1 || page > totalPages) {
                    return PageRangeParseResult.Invalid(PageRangeError.OUT_OF_BOUNDS)
                }
                pages.add(page)
            }
        }

        return PageRangeParseResult.Valid(pages.toList())
    }

    fun calculatePageLayout(
        imageWidth: Int,
        imageHeight: Int,
        pageSize: PdfPageSize,
        margin: PdfPageMargin
    ): PdfPageLayout {
        val safeW = imageWidth.coerceAtLeast(1)
        val safeH = imageHeight.coerceAtLeast(1)
        val m = margin.marginPoints.toFloat()

        return when (pageSize) {
            PdfPageSize.A4_PORTRAIT -> {
                val contentW = (A4_WIDTH_PT - m * 2f).coerceAtLeast(1f)
                val contentH = (A4_HEIGHT_PT - m * 2f).coerceAtLeast(1f)
                val scale = min(contentW / safeW.toFloat(), contentH / safeH.toFloat())
                val drawW = safeW * scale
                val drawH = safeH * scale
                val drawLeft = m + (contentW - drawW) / 2f
                val drawTop = m + (contentH - drawH) / 2f
                PdfPageLayout(
                    pageWidth = A4_WIDTH_PT,
                    pageHeight = A4_HEIGHT_PT,
                    drawLeft = drawLeft,
                    drawTop = drawTop,
                    drawWidth = drawW,
                    drawHeight = drawH
                )
            }

            PdfPageSize.ADAPTIVE -> {
                val maxEdge = max(safeW, safeH)
                val scale = if (maxEdge > MAX_ADAPTIVE_PAGE_EDGE) {
                    MAX_ADAPTIVE_PAGE_EDGE.toFloat() / maxEdge.toFloat()
                } else {
                    1f
                }
                val contentW = (safeW * scale).roundToInt().coerceAtLeast(1)
                val contentH = (safeH * scale).roundToInt().coerceAtLeast(1)
                val marginInt = margin.marginPoints
                PdfPageLayout(
                    pageWidth = contentW + marginInt * 2,
                    pageHeight = contentH + marginInt * 2,
                    drawLeft = m,
                    drawTop = m,
                    drawWidth = contentW.toFloat(),
                    drawHeight = contentH.toFloat()
                )
            }
        }
    }

    fun calculateDecodeSampleSize(srcWidth: Int, srcHeight: Int, maxEdge: Int): Int {
        val safeMax = maxEdge.coerceAtLeast(1)
        var width = srcWidth.coerceAtLeast(1)
        var height = srcHeight.coerceAtLeast(1)
        var sampleSize = 1
        while (width > safeMax || height > safeMax) {
            sampleSize *= 2
            width /= 2
            height /= 2
        }
        return sampleSize
    }

    fun calculateRenderBitmapSize(
        pageWidthPt: Int,
        pageHeightPt: Int,
        scale: Float,
        maxEdgePx: Int = MAX_RENDER_BITMAP_EDGE
    ): Pair<Int, Int> {
        val safeW = pageWidthPt.coerceAtLeast(1).toFloat()
        val safeH = pageHeightPt.coerceAtLeast(1).toFloat()
        val safeScale = scale.coerceAtLeast(0.1f)
        var targetW = safeW * safeScale
        var targetH = safeH * safeScale
        val maxTarget = max(targetW, targetH)
        if (maxTarget > maxEdgePx) {
            val clampFactor = maxEdgePx.toFloat() / maxTarget
            targetW *= clampFactor
            targetH *= clampFactor
        }
        return targetW.roundToInt().coerceAtLeast(1) to targetH.roundToInt().coerceAtLeast(1)
    }

    fun sanitizePdfOutputName(rawName: String, fallbackPrefix: String = "koishi_pdf"): String {
        val withoutExt = rawName.trim().removeSuffix(".pdf").removeSuffix(".PDF")
        val cleaned = buildString(withoutExt.length) {
            for (ch in withoutExt) {
                when {
                    ch.isISOControl() -> Unit
                    ch in "\\/:*?\"<>|" -> append('_')
                    else -> append(ch)
                }
            }
        }.trim().trim('_', '.')
        val base = cleaned.ifBlank { fallbackPrefix }
        return "$base.pdf"
    }

    fun buildDefaultPdfName(nowMs: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(nowMs))
        return "Koishi_$stamp.pdf"
    }

    fun formatFileSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
        }
    }
}

class PdfToolEngine(private val context: Context) {

    suspend fun resolvePickedImages(uris: List<Uri>): List<PickedPdfImage> = withContext(Dispatchers.IO) {
        uris.mapIndexed { index, uri ->
            val meta = queryUriMeta(uri)
            PickedPdfImage(
                id = "${uri}_${System.nanoTime()}_$index",
                uri = uri,
                displayName = meta.first ?: "image_${index + 1}",
                sizeBytes = meta.second
            )
        }
    }

    suspend fun generatePdfFromImages(
        images: List<PickedPdfImage>,
        pageSize: PdfPageSize,
        margin: PdfPageMargin,
        qualityPercent: Int,
        outputFileName: String,
        onProgress: (Int, Int) -> Unit
    ): Result<GeneratedPdfResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(images.isNotEmpty()) { "No images selected" }
            val maxEdge = mapQualityToMaxEdge(qualityPercent)
            val safeFileName = PdfToolMath.sanitizePdfOutputName(outputFileName)
            val shareDir = TempImageStore.sharedPdfsDir(context)
            val cacheFile = File(shareDir, safeFileName)
            TempImageStore.pruneDirectory(shareDir, keepRecentCount = 1, exclude = cacheFile)
            val document = PdfDocument()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            var renderedPages = 0

            try {
                images.forEachIndexed { index, item ->
                    val bitmap = decodeOrientedBitmap(item.uri, maxEdge)
                        ?: error("Failed to decode image: ${item.displayName}")
                    try {
                        val layout = PdfToolMath.calculatePageLayout(
                            imageWidth = bitmap.width,
                            imageHeight = bitmap.height,
                            pageSize = pageSize,
                            margin = margin
                        )
                        val pageInfo = PdfDocument.PageInfo.Builder(
                            layout.pageWidth,
                            layout.pageHeight,
                            renderedPages + 1
                        ).create()
                        val page = document.startPage(pageInfo)
                        try {
                            val canvas = page.canvas
                            canvas.drawColor(Color.WHITE)
                            val dest = RectF(
                                layout.drawLeft,
                                layout.drawTop,
                                layout.drawLeft + layout.drawWidth,
                                layout.drawTop + layout.drawHeight
                            )
                            canvas.drawBitmap(bitmap, null, dest, paint)
                        } finally {
                            document.finishPage(page)
                        }
                        renderedPages += 1
                    } finally {
                        bitmap.recycle()
                    }
                    onProgress(index + 1, images.size)
                }

                FileOutputStream(cacheFile).use { out ->
                    document.writeTo(out)
                }
            } finally {
                document.close()
            }

            copyPdfToDownloads(cacheFile, safeFileName)

            GeneratedPdfResult(
                fileName = safeFileName,
                relativePath = "$DOWNLOAD_RELATIVE_DIR/$safeFileName",
                cacheFile = cacheFile,
                pageCount = renderedPages,
                fileSizeBytes = cacheFile.length().coerceAtLeast(0L)
            )
        }
    }

    suspend fun inspectPdf(uri: Uri): Result<LoadedPdfDocument> = withContext(Dispatchers.IO) {
        runCatching {
            val meta = queryUriMeta(uri)
            val fileName = meta.first ?: "document.pdf"
            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: throw PdfOpenException(PdfOpenError.CORRUPTED)

            try {
                val renderer = try {
                    PdfRenderer(pfd)
                } catch (sec: SecurityException) {
                    throw PdfOpenException(PdfOpenError.ENCRYPTED, sec)
                } catch (t: Throwable) {
                    throw PdfOpenException(PdfOpenError.CORRUPTED, t)
                }

                try {
                    val pageCount = renderer.pageCount
                    if (pageCount <= 0) {
                        throw PdfOpenException(PdfOpenError.CORRUPTED)
                    }
                    val previewCount = min(pageCount, MAX_THUMBNAIL_PREVIEW_PAGES)
                    val thumbnails = ArrayList<PdfPageThumbnail>(previewCount)

                    for (pageIndex in 0 until previewCount) {
                        val page = renderer.openPage(pageIndex)
                        try {
                            val (thumbW, thumbH) = PdfToolMath.calculateRenderBitmapSize(
                                pageWidthPt = page.width,
                                pageHeightPt = page.height,
                                scale = 1f,
                                maxEdgePx = THUMBNAIL_MAX_EDGE_PX
                            )
                            val bitmap = Bitmap.createBitmap(thumbW, thumbH, Bitmap.Config.ARGB_8888)
                            Canvas(bitmap).drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            thumbnails.add(
                                PdfPageThumbnail(
                                    pageNumber = pageIndex + 1,
                                    bitmap = bitmap.asImageBitmap()
                                )
                            )
                        } finally {
                            page.close()
                        }
                    }

                    LoadedPdfDocument(
                        uri = uri,
                        fileName = fileName,
                        sizeBytes = meta.second,
                        pageCount = pageCount,
                        thumbnails = thumbnails
                    )
                } finally {
                    renderer.close()
                }
            } finally {
                pfd.close()
            }
        }
    }

    suspend fun exportPdfToImages(
        uri: Uri,
        baseName: String,
        pages: List<Int>,
        format: PdfImageFormat,
        scale: PdfRenderScale,
        onProgress: (Int, Int) -> Unit
    ): Result<PdfImageExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(pages.isNotEmpty()) { "No pages selected" }
            val safeBase = sanitizeImagePrefix(baseName.removeSuffix(".pdf").removeSuffix(".PDF"))
            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: throw PdfOpenException(PdfOpenError.CORRUPTED)

            try {
                val renderer = try {
                    PdfRenderer(pfd)
                } catch (sec: SecurityException) {
                    throw PdfOpenException(PdfOpenError.ENCRYPTED, sec)
                } catch (t: Throwable) {
                    throw PdfOpenException(PdfOpenError.CORRUPTED, t)
                }

                try {
                    val totalPages = renderer.pageCount
                    pages.forEachIndexed { index, pageNumber ->
                        val pageIndex = pageNumber - 1
                        require(pageIndex in 0 until totalPages) { "Invalid page number: $pageNumber" }

                        val page = renderer.openPage(pageIndex)
                        try {
                            val (bmpW, bmpH) = PdfToolMath.calculateRenderBitmapSize(
                                pageWidthPt = page.width,
                                pageHeightPt = page.height,
                                scale = scale.multiplier
                            )
                            val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                            try {
                                Canvas(bitmap).drawColor(Color.WHITE)
                                page.render(
                                    bitmap,
                                    null,
                                    null,
                                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                                )
                                val imageName = "${safeBase}_p${pageNumber}.${format.extension}"
                                val saved = saveRenderedBitmap(bitmap, imageName, format)
                                check(saved) { "Failed to save rendered image" }
                            } finally {
                                bitmap.recycle()
                            }
                        } finally {
                            page.close()
                        }
                        onProgress(index + 1, pages.size)
                    }

                    PdfImageExportResult(
                        exportedCount = pages.size,
                        folderPath = PICTURES_RELATIVE_DIR
                    )
                } finally {
                    renderer.close()
                }
            } finally {
                pfd.close()
            }
        }
    }

    private fun decodeOrientedBitmap(uri: Uri, maxEdge: Int): Bitmap? {
        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = PdfToolMath.calculateDecodeSampleSize(
            srcWidth = bounds.outWidth,
            srcHeight = bounds.outHeight,
            maxEdge = maxEdge
        )
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: return null

        val matrix = exifMatrix(orientation) ?: return raw
        val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (transformed !== raw) {
            raw.recycle()
        }
        return transformed
    }

    private fun exifMatrix(orientation: Int): Matrix? {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return null
        }
        return matrix
    }

    private fun copyPdfToDownloads(sourceFile: File, fileName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            copyPdfViaMediaStore(sourceFile, fileName)
        } else {
            copyPdfViaLegacyDir(sourceFile, fileName)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun copyPdfViaMediaStore(sourceFile: File, fileName: String) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, MIME_PDF)
            put(MediaStore.MediaColumns.RELATIVE_PATH, DOWNLOAD_RELATIVE_DIR)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Unable to create PDF destination")
        try {
            val out = resolver.openOutputStream(uri) ?: error("Unable to open PDF output stream")
            out.use { output ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(output, BUFFER_SIZE)
                }
            }
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                null,
                null
            )
        } catch (t: Throwable) {
            resolver.delete(uri, null, null)
            throw t
        }
    }

    @Suppress("DEPRECATION")
    private fun copyPdfViaLegacyDir(sourceFile: File, fileName: String) {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Koishi/PDF"
        )
        if (!dir.exists() && !dir.mkdirs()) {
            error("Unable to create PDF download directory")
        }
        val target = uniqueFile(dir, fileName)
        FileInputStream(sourceFile).use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output, BUFFER_SIZE)
            }
        }
    }

    private fun saveRenderedBitmap(
        bitmap: Bitmap,
        fileName: String,
        format: PdfImageFormat
    ): Boolean {
        val compressFormat = when (format) {
            PdfImageFormat.PNG -> Bitmap.CompressFormat.PNG
            PdfImageFormat.JPEG -> Bitmap.CompressFormat.JPEG
        }
        val quality = if (format == PdfImageFormat.PNG) 100 else 95

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, PICTURES_RELATIVE_DIR)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val itemUri = resolver.insert(collection, values) ?: return false
            try {
                val written = resolver.openOutputStream(itemUri)?.use { out ->
                    bitmap.compress(compressFormat, quality, out)
                } ?: false
                if (!written) {
                    resolver.delete(itemUri, null, null)
                    return false
                }
                resolver.update(
                    itemUri,
                    ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                    null,
                    null
                )
                true
            } catch (t: Throwable) {
                resolver.delete(itemUri, null, null)
                throw t
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Koishi/PDF"
            )
            if (!dir.exists() && !dir.mkdirs()) return false
            val target = uniqueFile(dir, fileName)
            val ok = FileOutputStream(target).use { out ->
                bitmap.compress(compressFormat, quality, out)
            }
            if (ok) {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(target.absolutePath),
                    arrayOf(format.mimeType),
                    null
                )
            }
            ok
        }
    }

    private fun queryUriMeta(uri: Uri): Pair<String?, Long> {
        var name: String? = null
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        if (name.isNullOrBlank()) {
            name = uri.lastPathSegment?.substringAfterLast('/')
        }
        return name to size.coerceAtLeast(0L)
    }

    private fun mapQualityToMaxEdge(qualityPercent: Int): Int {
        val clamped = qualityPercent.coerceIn(60, 100)
        return 1080 + ((clamped - 60) * (2160 - 1080)) / 40
    }

    private fun sanitizeImagePrefix(raw: String): String {
        val cleaned = buildString(raw.length) {
            for (ch in raw.trim()) {
                when {
                    ch.isISOControl() -> Unit
                    ch in "\\/:*?\"<>|" -> append('_')
                    ch.isWhitespace() -> append('_')
                    else -> append(ch)
                }
            }
        }.trim('_')
        return cleaned.ifBlank { "koishi_pdf" }
    }

    private fun uniqueFile(directory: File, displayName: String): File {
        val base = displayName.substringBeforeLast('.', displayName)
        val ext = displayName.substringAfterLast('.', "")
        var candidate = File(directory, displayName)
        var index = 1
        while (candidate.exists()) {
            val next = if (ext.isEmpty()) "$base ($index)" else "$base ($index).$ext"
            candidate = File(directory, next)
            index += 1
        }
        return candidate
    }

    companion object {
        const val MAX_THUMBNAIL_PREVIEW_PAGES = 20
        private const val THUMBNAIL_MAX_EDGE_PX = 220
        private const val BUFFER_SIZE = 32 * 1024
        private const val DOWNLOAD_RELATIVE_DIR = "Download/Koishi/PDF"
        private const val PICTURES_RELATIVE_DIR = "Pictures/Koishi/PDF"
        private const val MIME_PDF = "application/pdf"
    }
}
