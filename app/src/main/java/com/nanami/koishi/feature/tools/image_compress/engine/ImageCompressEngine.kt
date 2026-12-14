package com.nanami.koishi.feature.tools.image_compress.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.compose.runtime.Immutable
import androidx.exifinterface.media.ExifInterface
import com.nanami.koishi.core.util.AlbumFolders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class CompressOutputFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val isLosslessOnly: Boolean,
    val supportsAlpha: Boolean
) {
    JPEG(
        label = "JPEG",
        extension = "jpg",
        mimeType = "image/jpeg",
        isLosslessOnly = false,
        supportsAlpha = false
    ),
    PNG(
        label = "PNG",
        extension = "png",
        mimeType = "image/png",
        isLosslessOnly = true,
        supportsAlpha = true
    ),
    WEBP(
        label = "WebP",
        extension = "webp",
        mimeType = "image/webp",
        isLosslessOnly = false,
        supportsAlpha = true
    )
}

enum class CompressMode {
    QUALITY,
    TARGET_SIZE
}

enum class TargetSizePreset(val targetKb: Int?) {
    KB_200(200),
    KB_500(500),
    MB_1(1024),
    MB_2(2048),
    CUSTOM(null)
}

enum class DimensionLimitPreset(val maxLongEdgePx: Int?) {
    ORIGINAL(null),
    PX_2048(2048),
    PX_1440(1440),
    PX_1080(1080),
    CUSTOM(null)
}

data class CompressConfig(
    val outputFormat: CompressOutputFormat,
    val compressMode: CompressMode,
    val qualityPercent: Int,
    val targetSizeKb: Int?,
    val maxLongEdgePx: Int?,
    val stripExif: Boolean
)

data class QualitySearchResult(
    val quality: Int,
    val sizeBytes: Long,
    val fitsTarget: Boolean
)

@Immutable
data class PickedCompressImageMeta(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long
)

@Immutable
data class CompressedImageOutcome(
    val itemId: String,
    val success: Boolean,
    val outputFileName: String? = null,
    val outputWidth: Int = 0,
    val outputHeight: Int = 0,
    val outputBytes: Long = 0L,
    val reachedTarget: Boolean = true
)

object ImageCompressMath {

    const val MIN_QUALITY_PERCENT = 10
    const val MAX_QUALITY_PERCENT = 100
    const val MIN_TARGET_SIZE_KB = 10
    const val MAX_TARGET_SIZE_KB = 51200
    const val MIN_DIMENSION_PX = 64
    const val MAX_DIMENSION_PX = 16384
    const val MAX_DOWNSCALE_ROUNDS = 8

    fun calculateTargetDimensions(
        srcWidth: Int,
        srcHeight: Int,
        maxLongEdge: Int?
    ): Pair<Int, Int> {
        val safeW = srcWidth.coerceAtLeast(1)
        val safeH = srcHeight.coerceAtLeast(1)
        if (maxLongEdge == null || maxLongEdge <= 0) return safeW to safeH

        val longEdge = max(safeW, safeH)
        if (longEdge <= maxLongEdge) return safeW to safeH

        val scale = maxLongEdge.toDouble() / longEdge.toDouble()
        val targetW = (safeW * scale).roundToInt().coerceAtLeast(1)
        val targetH = (safeH * scale).roundToInt().coerceAtLeast(1)
        return targetW to targetH
    }

    fun calculateDecodeSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        maxLongEdge: Int?
    ): Int {
        if (maxLongEdge == null || maxLongEdge <= 0) return 1
        val safeW = srcWidth.coerceAtLeast(1)
        val safeH = srcHeight.coerceAtLeast(1)
        val targetLong = maxLongEdge.coerceAtLeast(1)

        var sampleSize = 1
        var halfLong = max(safeW, safeH) / 2
        while (halfLong >= targetLong) {
            sampleSize *= 2
            halfLong /= 2
        }
        return sampleSize
    }

    fun resolveExifOrientationDimensions(
        rawWidth: Int,
        rawHeight: Int,
        orientation: Int
    ): Pair<Int, Int> {
        val safeW = rawWidth.coerceAtLeast(0)
        val safeH = rawHeight.coerceAtLeast(0)
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90,
            ExifInterface.ORIENTATION_ROTATE_270,
            ExifInterface.ORIENTATION_TRANSPOSE,
            ExifInterface.ORIENTATION_TRANSVERSE -> safeH to safeW
            else -> safeW to safeH
        }
    }

    fun findBestQualityForTarget(
        targetBytes: Long,
        minQuality: Int = MIN_QUALITY_PERCENT,
        maxQuality: Int = MAX_QUALITY_PERCENT,
        measureSize: (Int) -> Long
    ): QualitySearchResult {
        val safeMin = minQuality.coerceIn(1, 100)
        val safeMax = maxQuality.coerceIn(safeMin, 100)
        val safeTarget = targetBytes.coerceAtLeast(1L)

        val maxSize = measureSize(safeMax)
        if (maxSize <= safeTarget) {
            return QualitySearchResult(
                quality = safeMax,
                sizeBytes = maxSize,
                fitsTarget = true
            )
        }

        val minSize = measureSize(safeMin)
        if (minSize > safeTarget) {
            return QualitySearchResult(
                quality = safeMin,
                sizeBytes = minSize,
                fitsTarget = false
            )
        }

        var low = safeMin
        var high = safeMax
        var bestQuality = safeMin
        var bestSize = minSize

        while (low <= high) {
            val mid = (low + high) ushr 1
            val size = measureSize(mid)
            if (size <= safeTarget) {
                bestQuality = mid
                bestSize = size
                low = mid + 1
            } else {
                high = mid - 1
            }
        }

        return QualitySearchResult(
            quality = bestQuality,
            sizeBytes = bestSize,
            fitsTarget = true
        )
    }

    fun calculateNextDownscaleDimensions(
        currentWidth: Int,
        currentHeight: Int,
        currentBytes: Long,
        targetBytes: Long,
        minEdge: Int = MIN_DIMENSION_PX
    ): Pair<Int, Int>? {
        val safeW = currentWidth.coerceAtLeast(1)
        val safeH = currentHeight.coerceAtLeast(1)
        val currentLong = max(safeW, safeH)
        if (currentLong <= minEdge) return null

        val safeCurrent = currentBytes.coerceAtLeast(1L)
        val safeTarget = targetBytes.coerceAtLeast(1L)
        val rawRatio = sqrt(safeTarget.toDouble() / safeCurrent.toDouble()) * 0.92
        val clampedRatio = rawRatio.coerceIn(0.45, 0.85)

        var nextW = (safeW * clampedRatio).roundToInt().coerceAtLeast(1)
        var nextH = (safeH * clampedRatio).roundToInt().coerceAtLeast(1)

        val nextLong = max(nextW, nextH)
        if (nextLong < minEdge) {
            val clampScale = minEdge.toDouble() / currentLong.toDouble()
            nextW = (safeW * clampScale).roundToInt().coerceAtLeast(1)
            nextH = (safeH * clampScale).roundToInt().coerceAtLeast(1)
        }

        if (nextW >= safeW && nextH >= safeH) {
            nextW = (safeW - 1).coerceAtLeast(1)
            nextH = (safeH - 1).coerceAtLeast(1)
        }

        return nextW to nextH
    }

    fun estimateCompressedBytes(
        originalBytes: Long,
        srcWidth: Int,
        srcHeight: Int,
        targetWidth: Int,
        targetHeight: Int,
        format: CompressOutputFormat,
        mode: CompressMode,
        qualityPercent: Int,
        targetSizeKb: Int?
    ): Long {
        if (originalBytes <= 0L) return 0L
        val srcPixels = srcWidth.coerceAtLeast(1).toDouble() * srcHeight.coerceAtLeast(1).toDouble()
        val dstPixels = targetWidth.coerceAtLeast(1).toDouble() * targetHeight.coerceAtLeast(1).toDouble()
        val pixelRatio = (dstPixels / srcPixels).coerceIn(0.01, 1.0)
        val qNorm = (qualityPercent.coerceIn(MIN_QUALITY_PERCENT, MAX_QUALITY_PERCENT) / 100.0)

        val qualityEstimated = when (format) {
            CompressOutputFormat.JPEG -> {
                val factor = 0.08 + 0.92 * qNorm.pow(1.65)
                (originalBytes * pixelRatio * factor).toLong()
            }

            CompressOutputFormat.WEBP -> {
                val factor = if (qualityPercent >= MAX_QUALITY_PERCENT) {
                    0.82
                } else {
                    (0.06 + 0.68 * qNorm.pow(1.6))
                }
                (originalBytes * pixelRatio * factor).toLong()
            }

            CompressOutputFormat.PNG -> {
                (originalBytes * pixelRatio * 1.15).toLong()
            }
        }.coerceAtLeast(1024L.coerceAtMost(originalBytes))

        if (mode == CompressMode.TARGET_SIZE && targetSizeKb != null && targetSizeKb > 0) {
            val targetBytes = targetSizeKb.toLong() * 1024L
            return minOf(qualityEstimated, targetBytes).coerceAtLeast(1024L.coerceAtMost(targetBytes))
        }

        return qualityEstimated
    }

    fun calculateSavingsPercent(originalBytes: Long, newBytes: Long): Int {
        if (originalBytes <= 0L || newBytes < 0L) return 0
        val diff = originalBytes - newBytes
        return ((diff.toDouble() / originalBytes.toDouble()) * 100.0).roundToInt()
    }

    fun buildOutputFileName(
        originalDisplayName: String,
        format: CompressOutputFormat,
        index: Int = 0,
        timestampSuffix: String? = null
    ): String {
        val rawBase = originalDisplayName.trim().substringBeforeLast('.', originalDisplayName.trim())
        val cleaned = buildString(rawBase.length) {
            for (ch in rawBase) {
                when {
                    ch.isISOControl() -> Unit
                    ch in "\\/:*?\"<>|" -> append('_')
                    else -> append(ch)
                }
            }
        }.trim().trim('_', '.')

        val base = cleaned.ifBlank { "image_${index + 1}" }
        val suffix = timestampSuffix?.trim()?.takeIf { it.isNotEmpty() }
        val stem = if (suffix != null) "${base}_${suffix}" else base
        return "$stem.${format.extension}"
    }

    fun parsePositiveIntInput(raw: String, min: Int, max: Int): Int? {
        val value = raw.trim().toIntOrNull() ?: return null
        return value.takeIf { it in min..max }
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

class ImageCompressEngine(private val context: Context) {

    suspend fun resolvePickedImages(uris: List<Uri>): List<PickedCompressImageMeta> =
        withContext(Dispatchers.IO) {
            uris.mapIndexed { index, uri ->
                val (displayName, sizeBytes) = queryUriMeta(uri)
                val (width, height) = readOrientedBounds(uri)
                PickedCompressImageMeta(
                    id = "${uri}_${System.nanoTime()}_$index",
                    uri = uri,
                    displayName = displayName ?: "image_${index + 1}",
                    width = width,
                    height = height,
                    sizeBytes = sizeBytes
                )
            }
        }

    suspend fun compressAndSave(
        item: PickedCompressImageMeta,
        index: Int,
        config: CompressConfig
    ): CompressedImageOutcome = withContext(Dispatchers.IO) {
        runCatching {
            val sourceExifTags = if (!config.stripExif) readPreservedExifTags(item.uri) else emptyMap()
            val oriented = decodeOrientedBitmap(item.uri, config.maxLongEdgePx)
                ?: error("Failed to decode image")

            var workingBitmap = resizeToLimitIfNeeded(oriented, config.maxLongEdgePx)
            if (workingBitmap !== oriented) {
                oriented.recycle()
            }

            if (!config.outputFormat.supportsAlpha && workingBitmap.hasAlpha()) {
                val flattened = flattenAlphaToWhite(workingBitmap)
                workingBitmap.recycle()
                workingBitmap = flattened
            }

            try {
                val encoded = when (config.compressMode) {
                    CompressMode.QUALITY -> {
                        val bytes = encodeBitmap(
                            bitmap = workingBitmap,
                            format = config.outputFormat,
                            quality = config.qualityPercent
                        )
                        EncodedResult(
                            bytes = bytes,
                            width = workingBitmap.width,
                            height = workingBitmap.height,
                            reachedTarget = true
                        )
                    }

                    CompressMode.TARGET_SIZE -> {
                        val targetKb = config.targetSizeKb ?: ImageCompressMath.MIN_TARGET_SIZE_KB
                        val targetBytes = targetKb.toLong() * 1024L
                        compressToTargetSize(
                            initialBitmap = workingBitmap,
                            format = config.outputFormat,
                            targetBytes = targetBytes
                        )
                    }
                }

                val finalBytes = if (!config.stripExif && sourceExifTags.isNotEmpty()) {
                    applyPreservedExifTags(encoded.bytes, config.outputFormat, sourceExifTags)
                } else {
                    encoded.bytes
                }

                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val fileName = ImageCompressMath.buildOutputFileName(
                    originalDisplayName = item.displayName,
                    format = config.outputFormat,
                    index = index,
                    timestampSuffix = stamp
                )

                val saved = saveEncodedImage(finalBytes, fileName, config.outputFormat)
                check(saved) { "Failed to save compressed image" }

                CompressedImageOutcome(
                    itemId = item.id,
                    success = true,
                    outputFileName = fileName,
                    outputWidth = encoded.width,
                    outputHeight = encoded.height,
                    outputBytes = finalBytes.size.toLong(),
                    reachedTarget = encoded.reachedTarget
                )
            } finally {
                if (!workingBitmap.isRecycled) {
                    workingBitmap.recycle()
                }
            }
        }.getOrElse {
            CompressedImageOutcome(
                itemId = item.id,
                success = false
            )
        }
    }

    private data class EncodedResult(
        val bytes: ByteArray,
        val width: Int,
        val height: Int,
        val reachedTarget: Boolean
    )

    private fun compressToTargetSize(
        initialBitmap: Bitmap,
        format: CompressOutputFormat,
        targetBytes: Long
    ): EncodedResult {
        var currentBitmap = initialBitmap
        var ownsCurrent = false
        var bestResult: EncodedResult? = null

        try {
            for (round in 0..ImageCompressMath.MAX_DOWNSCALE_ROUNDS) {
                val roundResult = if (format.isLosslessOnly) {
                    val bytes = encodeBitmap(currentBitmap, format, ImageCompressMath.MAX_QUALITY_PERCENT)
                    EncodedResult(
                        bytes = bytes,
                        width = currentBitmap.width,
                        height = currentBitmap.height,
                        reachedTarget = bytes.size.toLong() <= targetBytes
                    )
                } else {
                    val cache = HashMap<Int, ByteArray>()
                    val search = ImageCompressMath.findBestQualityForTarget(
                        targetBytes = targetBytes,
                        minQuality = ImageCompressMath.MIN_QUALITY_PERCENT,
                        maxQuality = ImageCompressMath.MAX_QUALITY_PERCENT
                    ) { q ->
                        val bytes = cache.getOrPut(q) { encodeBitmap(currentBitmap, format, q) }
                        bytes.size.toLong()
                    }
                    val chosenBytes = cache[search.quality]
                        ?: encodeBitmap(currentBitmap, format, search.quality)
                    EncodedResult(
                        bytes = chosenBytes,
                        width = currentBitmap.width,
                        height = currentBitmap.height,
                        reachedTarget = search.fitsTarget
                    )
                }

                if (bestResult == null || roundResult.bytes.size < bestResult.bytes.size) {
                    bestResult = roundResult
                }

                if (roundResult.reachedTarget) {
                    return roundResult
                }

                val nextDims = ImageCompressMath.calculateNextDownscaleDimensions(
                    currentWidth = currentBitmap.width,
                    currentHeight = currentBitmap.height,
                    currentBytes = roundResult.bytes.size.toLong(),
                    targetBytes = targetBytes
                ) ?: break

                val scaled = Bitmap.createScaledBitmap(
                    currentBitmap,
                    nextDims.first,
                    nextDims.second,
                    true
                )
                if (ownsCurrent && scaled !== currentBitmap) {
                    currentBitmap.recycle()
                }
                currentBitmap = scaled
                ownsCurrent = scaled !== initialBitmap
            }

            return bestResult ?: EncodedResult(
                bytes = encodeBitmap(initialBitmap, format, ImageCompressMath.MIN_QUALITY_PERCENT),
                width = initialBitmap.width,
                height = initialBitmap.height,
                reachedTarget = false
            )
        } finally {
            if (ownsCurrent && !currentBitmap.isRecycled) {
                currentBitmap.recycle()
            }
        }
    }

    private fun encodeBitmap(
        bitmap: Bitmap,
        format: CompressOutputFormat,
        quality: Int
    ): ByteArray {
        val safeQuality = quality.coerceIn(
            ImageCompressMath.MIN_QUALITY_PERCENT,
            ImageCompressMath.MAX_QUALITY_PERCENT
        )
        val compressFormat = resolveCompressFormat(format, safeQuality)
        val out = ByteArrayOutputStream()
        bitmap.compress(compressFormat, safeQuality, out)
        return out.toByteArray()
    }

    private fun resolveCompressFormat(
        format: CompressOutputFormat,
        quality: Int
    ): Bitmap.CompressFormat = when (format) {
        CompressOutputFormat.JPEG -> Bitmap.CompressFormat.JPEG
        CompressOutputFormat.PNG -> Bitmap.CompressFormat.PNG
        CompressOutputFormat.WEBP -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (quality >= ImageCompressMath.MAX_QUALITY_PERCENT) {
                    Bitmap.CompressFormat.WEBP_LOSSLESS
                } else {
                    Bitmap.CompressFormat.WEBP_LOSSY
                }
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }
    }

    private fun readOrientedBounds(uri: Uri): Pair<Int, Int> {
        val orientation = readExifOrientation(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
        }
        return ImageCompressMath.resolveExifOrientationDimensions(
            rawWidth = bounds.outWidth,
            rawHeight = bounds.outHeight,
            orientation = orientation
        )
    }

    private fun readExifOrientation(uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
    }

    private fun readPreservedExifTags(uri: Uri): Map<String, String> {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                buildMap {
                    for (tag in PRESERVED_EXIF_TAGS) {
                        val value = exif.getAttribute(tag)
                        if (!value.isNullOrEmpty()) {
                            put(tag, value)
                        }
                    }
                }
            }
        }.getOrNull().orEmpty()
    }

    private fun applyPreservedExifTags(
        encodedBytes: ByteArray,
        format: CompressOutputFormat,
        tags: Map<String, String>
    ): ByteArray {
        val tempFile = File.createTempFile("koishi_exif_", ".${format.extension}", context.cacheDir)
        return try {
            tempFile.writeBytes(encodedBytes)
            runCatching {
                val exif = ExifInterface(tempFile)
                for ((tag, value) in tags) {
                    exif.setAttribute(tag, value)
                }
                exif.setAttribute(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL.toString()
                )
                exif.saveAttributes()
            }
            tempFile.readBytes()
        } catch (_: Throwable) {
            encodedBytes
        } finally {
            tempFile.delete()
        }
    }

    private fun decodeOrientedBitmap(uri: Uri, maxLongEdge: Int?): Bitmap? {
        val orientation = readExifOrientation(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = ImageCompressMath.calculateDecodeSampleSize(
            srcWidth = bounds.outWidth,
            srcHeight = bounds.outHeight,
            maxLongEdge = maxLongEdge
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

    private fun resizeToLimitIfNeeded(bitmap: Bitmap, maxLongEdge: Int?): Bitmap {
        val (targetW, targetH) = ImageCompressMath.calculateTargetDimensions(
            srcWidth = bitmap.width,
            srcHeight = bitmap.height,
            maxLongEdge = maxLongEdge
        )
        if (targetW == bitmap.width && targetH == bitmap.height) return bitmap
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun flattenAlphaToWhite(bitmap: Bitmap): Bitmap {
        val opaque = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(opaque)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        return opaque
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

    private fun saveEncodedImage(
        bytes: ByteArray,
        fileName: String,
        format: CompressOutputFormat
    ): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/${AlbumFolders.IMAGE_COMPRESS}")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val itemUri = resolver.insert(collection, values) ?: return false
            try {
                val written = resolver.openOutputStream(itemUri)?.use { out ->
                    out.write(bytes)
                    true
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
                AlbumFolders.IMAGE_COMPRESS
            )
            if (!dir.exists() && !dir.mkdirs()) return false
            val target = uniqueFile(dir, fileName)
            FileOutputStream(target).use { out -> out.write(bytes) }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(target.absolutePath),
                arrayOf(format.mimeType),
                null
            )
            true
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
        if (size <= 0L) {
            runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) size = afd.length
                }
            }
        }
        if (name.isNullOrBlank()) {
            name = uri.lastPathSegment?.substringAfterLast('/')
        }
        return name to size.coerceAtLeast(0L)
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
        const val PICTURES_RELATIVE_DIR = "Pictures/${AlbumFolders.IMAGE_COMPRESS}"

        private val PRESERVED_EXIF_TAGS = listOf(
            ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_DATETIME_DIGITIZED,
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_F_NUMBER,
            ExifInterface.TAG_EXPOSURE_TIME,
            ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
            ExifInterface.TAG_FOCAL_LENGTH,
            ExifInterface.TAG_WHITE_BALANCE,
            ExifInterface.TAG_FLASH,
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_ALTITUDE_REF,
            ExifInterface.TAG_USER_COMMENT,
            ExifInterface.TAG_COPYRIGHT
        )
    }
}
