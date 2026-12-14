package com.nanami.koishi.feature.tools.exif_cleaner.engine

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
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.exifinterface.media.ExifInterface
import com.nanami.koishi.R
import com.nanami.koishi.core.util.AlbumFolders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class InspectedExifImage(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val parsedData: ExifParsedData
)

@Immutable
data class ExifCleanItemOutcome(
    val itemId: String,
    val success: Boolean,
    val beforeSensitiveCount: Int = 0,
    val afterSensitiveCount: Int = 0,
    val outputFileName: String? = null,
    val outputPathOrUri: String? = null,
    val outputBytes: Long = 0L,
    val usedStrategy: CleanExecutionStrategy = CleanExecutionStrategy.LOSSLESS_EXIF_STRIP
)

class ExifCleanerEngine(private val context: Context) {

    suspend fun inspectPickedImages(uris: List<Uri>): List<InspectedExifImage> =
        withContext(Dispatchers.IO) {
            uris.mapIndexed { index, uri ->
                val (displayName, sizeBytes) = queryUriMeta(uri)
                val mimeType = resolveMimeType(uri, displayName)
                val parsed = parseExifFromUri(uri)
                InspectedExifImage(
                    id = "${uri}_${System.nanoTime()}_$index",
                    uri = uri,
                    displayName = displayName ?: "image_${index + 1}",
                    mimeType = mimeType,
                    sizeBytes = sizeBytes,
                    parsedData = parsed
                )
            }
        }

    suspend fun cleanAndSave(
        item: InspectedExifImage,
        index: Int,
        mode: ExifCleanMode
    ): ExifCleanItemOutcome = withContext(Dispatchers.IO) {
        val beforeCount = item.parsedData.sensitiveFieldCount
        val initialStrategy = ExifCleanerPolicy.resolveStrategy(
            mode = mode,
            mimeType = item.mimeType,
            fileName = item.displayName
        )
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

        if (initialStrategy == CleanExecutionStrategy.LOSSLESS_EXIF_STRIP) {
            val losslessResult = tryLosslessExifStripAndSave(
                item = item,
                index = index,
                timestampSuffix = stamp,
                beforeCount = beforeCount
            )
            if (losslessResult != null) {
                return@withContext losslessResult
            }
        }

        pixelReencodeAndSave(
            item = item,
            index = index,
            timestampSuffix = stamp,
            beforeCount = beforeCount
        )
    }

    private fun tryLosslessExifStripAndSave(
        item: InspectedExifImage,
        index: Int,
        timestampSuffix: String,
        beforeCount: Int
    ): ExifCleanItemOutcome? {
        val tempFile = File.createTempFile("koishi_exif_clean_", ".jpg", context.cacheDir)
        return try {
            val copied = context.contentResolver.openInputStream(item.uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
                true
            } ?: false
            if (!copied || tempFile.length() <= 0L) return null

            val exif = ExifInterface(tempFile)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_UNDEFINED
            )

            for (tag in ExifCleanerPolicy.SENSITIVE_EXIF_TAGS) {
                exif.setAttribute(tag, null)
            }
            if (orientation != ExifInterface.ORIENTATION_UNDEFINED &&
                orientation != ExifInterface.ORIENTATION_NORMAL
            ) {
                exif.setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            }
            exif.saveAttributes()

            val verifiedExif = ExifInterface(tempFile)
            val remainingCount = ExifCleanerPolicy.countSensitiveTags { tag ->
                verifiedExif.getAttribute(tag)
            }
            if (remainingCount > 0) {
                return null
            }

            val cleanedBytes = tempFile.readBytes()
            val fileName = ExifCleanerPolicy.buildCleanOutputFileName(
                originalDisplayName = item.displayName,
                extension = "jpg",
                index = index,
                timestampSuffix = timestampSuffix
            )
            val savedPathOrUri = saveOutputBytes(
                bytes = cleanedBytes,
                fileName = fileName,
                mimeType = "image/jpeg"
            ) ?: return null

            ExifCleanItemOutcome(
                itemId = item.id,
                success = true,
                beforeSensitiveCount = beforeCount,
                afterSensitiveCount = remainingCount,
                outputFileName = fileName,
                outputPathOrUri = savedPathOrUri,
                outputBytes = cleanedBytes.size.toLong(),
                usedStrategy = CleanExecutionStrategy.LOSSLESS_EXIF_STRIP
            )
        } catch (_: Throwable) {
            null
        } finally {
            tempFile.delete()
        }
    }

    private fun pixelReencodeAndSave(
        item: InspectedExifImage,
        index: Int,
        timestampSuffix: String,
        beforeCount: Int
    ): ExifCleanItemOutcome {
        return runCatching {
            val orientation = item.parsedData.orientation
            val orientedBitmap = decodeOrientedBitmap(item.uri, orientation)
                ?: error("Failed to decode image")

            var workingBitmap = orientedBitmap
            val targetFormat = ExifCleanerPolicy.resolveReencodeFormat(
                mimeType = item.mimeType,
                fileName = item.displayName,
                hasAlpha = workingBitmap.hasAlpha()
            )
            if (!targetFormat.supportsAlpha && workingBitmap.hasAlpha()) {
                val flattened = flattenAlphaToWhite(workingBitmap)
                workingBitmap.recycle()
                workingBitmap = flattened
            }

            try {
                val encodedBytes = encodeBitmap(workingBitmap, targetFormat)
                val afterCount = runCatching {
                    ByteArrayInputStream(encodedBytes).use { stream ->
                        val exif = ExifInterface(stream)
                        ExifCleanerPolicy.countSensitiveTags { tag -> exif.getAttribute(tag) }
                    }
                }.getOrDefault(0)

                val fileName = ExifCleanerPolicy.buildCleanOutputFileName(
                    originalDisplayName = item.displayName,
                    extension = targetFormat.extension,
                    index = index,
                    timestampSuffix = timestampSuffix
                )
                val savedPathOrUri = saveOutputBytes(
                    bytes = encodedBytes,
                    fileName = fileName,
                    mimeType = targetFormat.mimeType
                ) ?: error("Failed to save cleaned image")

                ExifCleanItemOutcome(
                    itemId = item.id,
                    success = true,
                    beforeSensitiveCount = beforeCount,
                    afterSensitiveCount = afterCount,
                    outputFileName = fileName,
                    outputPathOrUri = savedPathOrUri,
                    outputBytes = encodedBytes.size.toLong(),
                    usedStrategy = CleanExecutionStrategy.PIXEL_REENCODE
                )
            } finally {
                if (!workingBitmap.isRecycled) {
                    workingBitmap.recycle()
                }
            }
        }.getOrElse {
            ExifCleanItemOutcome(
                itemId = item.id,
                success = false,
                beforeSensitiveCount = beforeCount,
                afterSensitiveCount = beforeCount,
                usedStrategy = CleanExecutionStrategy.PIXEL_REENCODE
            )
        }
    }

    private fun parseExifFromUri(uri: Uri): ExifParsedData {
        val rawBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, rawBounds)
            }
        }

        val exif = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream)
            }
        }.getOrNull() ?: return ExifParsedData(
            width = rawBounds.outWidth.coerceAtLeast(0),
            height = rawBounds.outHeight.coerceAtLeast(0)
        )

        val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_UNDEFINED
        )
        val (width, height) = resolveOrientedBounds(
            rawWidth = rawBounds.outWidth,
            rawHeight = rawBounds.outHeight,
            orientation = orientation
        )

        val sensitiveCount = ExifCleanerPolicy.countSensitiveTags { tag -> exif.getAttribute(tag) }

        val fields = mutableListOf<ExifFieldItem>()

        // 1. 高敏感（位置与时间）
        val latLong = runCatching { exif.latLong }.getOrNull()
        val latitude = latLong?.getOrNull(0)
            ?: ExifCleanerPolicy.parseExifGpsRational(
                exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE),
                exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF)
            )
        val longitude = latLong?.getOrNull(1)
            ?: ExifCleanerPolicy.parseExifGpsRational(
                exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE),
                exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF)
            )

        var gpsSummary: String? = null
        var hasGps = false
        if (latitude != null && longitude != null) {
            hasGps = true
            val coordText = ExifCleanerPolicy.formatGpsCoordinates(latitude, longitude)
            gpsSummary = coordText
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_GPS_LATITUDE,
                label = ExifFieldLabel.GPS_COORDINATES,
                value = coordText,
                group = ExifFieldGroup.SENSITIVE
            )
        }

        val altitude = ExifCleanerPolicy.formatAltitude(
            rawAltitude = exif.getAttribute(ExifInterface.TAG_GPS_ALTITUDE),
            ref = exif.getAttribute(ExifInterface.TAG_GPS_ALTITUDE_REF)
        )
        if (altitude != null) {
            hasGps = true
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_GPS_ALTITUDE,
                label = ExifFieldLabel.GPS_ALTITUDE,
                value = altitude,
                group = ExifFieldGroup.SENSITIVE
            )
        }

        val gpsDate = exif.getAttribute(ExifInterface.TAG_GPS_DATESTAMP)?.trim()
        val gpsTime = exif.getAttribute(ExifInterface.TAG_GPS_TIMESTAMP)?.trim()
        val gpsTimestampValue = listOfNotNull(
            gpsDate?.takeIf { it.isNotEmpty() }?.replace(':', '-'),
            gpsTime?.takeIf { it.isNotEmpty() }
        ).joinToString(" ").takeIf { it.isNotEmpty() }
        if (gpsTimestampValue != null) {
            hasGps = true
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_GPS_TIMESTAMP,
                label = ExifFieldLabel.GPS_TIMESTAMP,
                value = "$gpsTimestampValue UTC",
                group = ExifFieldGroup.SENSITIVE
            )
        }

        val dateOriginal = ExifCleanerPolicy.formatExifDateTime(
            exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
            exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL)
        )
        if (dateOriginal != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_DATETIME_ORIGINAL,
                label = ExifFieldLabel.DATETIME_ORIGINAL,
                value = dateOriginal,
                group = ExifFieldGroup.SENSITIVE
            )
        }

        val dateDigitized = ExifCleanerPolicy.formatExifDateTime(
            exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED),
            exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_DIGITIZED)
        )
        if (dateDigitized != null && dateDigitized != dateOriginal) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_DATETIME_DIGITIZED,
                label = ExifFieldLabel.DATETIME_DIGITIZED,
                value = dateDigitized,
                group = ExifFieldGroup.SENSITIVE
            )
        }

        val dateModified = ExifCleanerPolicy.formatExifDateTime(
            exif.getAttribute(ExifInterface.TAG_DATETIME),
            exif.getAttribute(ExifInterface.TAG_OFFSET_TIME)
        )
        if (dateModified != null && dateModified != dateOriginal) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_DATETIME,
                label = ExifFieldLabel.DATETIME_MODIFIED,
                value = dateModified,
                group = ExifFieldGroup.SENSITIVE
            )
        }

        val dateTimeSummary = dateOriginal ?: dateDigitized ?: dateModified
        val hasDateTime = dateTimeSummary != null

        // 2. 设备信息
        val make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim()?.takeIf { it.isNotEmpty() }
        if (make != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_MAKE,
                label = ExifFieldLabel.MAKE,
                value = make,
                group = ExifFieldGroup.DEVICE,
                isMonospace = false
            )
        }

        val model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim()?.takeIf { it.isNotEmpty() }
        if (model != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_MODEL,
                label = ExifFieldLabel.MODEL,
                value = model,
                group = ExifFieldGroup.DEVICE
            )
        }

        val lensMake = exif.getAttribute(ExifInterface.TAG_LENS_MAKE)?.trim()?.takeIf { it.isNotEmpty() }
        val lensModel = exif.getAttribute(ExifInterface.TAG_LENS_MODEL)?.trim()?.takeIf { it.isNotEmpty() }
        val combinedLens = when {
            lensModel != null && lensMake != null &&
                !lensModel.contains(lensMake, ignoreCase = true) -> "$lensMake $lensModel"
            else -> lensModel ?: lensMake
        }
        if (combinedLens != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_LENS_MODEL,
                label = ExifFieldLabel.LENS_MODEL,
                value = combinedLens,
                group = ExifFieldGroup.DEVICE,
                isMonospace = false
            )
        }

        val software = exif.getAttribute(ExifInterface.TAG_SOFTWARE)?.trim()?.takeIf { it.isNotEmpty() }
        if (software != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_SOFTWARE,
                label = ExifFieldLabel.SOFTWARE,
                value = software,
                group = ExifFieldGroup.DEVICE,
                isMonospace = false
            )
        }

        val serialOrId = exif.getAttribute(ExifInterface.TAG_BODY_SERIAL_NUMBER)?.trim()?.takeIf { it.isNotEmpty() }
            ?: exif.getAttribute(ExifInterface.TAG_IMAGE_UNIQUE_ID)?.trim()?.takeIf { it.isNotEmpty() }
        if (serialOrId != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_BODY_SERIAL_NUMBER,
                label = ExifFieldLabel.SERIAL_OR_ID,
                value = serialOrId,
                group = ExifFieldGroup.DEVICE
            )
        }

        val authorOrCopyright = listOfNotNull(
            exif.getAttribute(ExifInterface.TAG_ARTIST)?.trim()?.takeIf { it.isNotEmpty() },
            exif.getAttribute(ExifInterface.TAG_COPYRIGHT)?.trim()?.takeIf { it.isNotEmpty() },
            exif.getAttribute(ExifInterface.TAG_USER_COMMENT)?.trim()?.takeIf { it.isNotEmpty() }
        ).distinct().joinToString(" · ").takeIf { it.isNotEmpty() }
        if (authorOrCopyright != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_USER_COMMENT,
                label = ExifFieldLabel.AUTHOR_COPYRIGHT,
                value = authorOrCopyright,
                group = ExifFieldGroup.DEVICE,
                isMonospace = false
            )
        }

        val deviceSummary = when {
            make != null && model != null && model.contains(make, ignoreCase = true) -> model
            make != null && model != null -> "$make $model"
            else -> model ?: make
        }
        val hasDeviceInfo = fields.any { it.group == ExifFieldGroup.DEVICE }

        // 3. 拍摄参数
        val aperture = ExifCleanerPolicy.formatAperture(
            exif.getAttribute(ExifInterface.TAG_F_NUMBER)
                ?: exif.getAttribute(ExifInterface.TAG_APERTURE_VALUE)
        )
        if (aperture != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_F_NUMBER,
                label = ExifFieldLabel.APERTURE,
                value = aperture,
                group = ExifFieldGroup.CAMERA
            )
        }

        val exposure = ExifCleanerPolicy.formatExposureTime(
            exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)
        )
        if (exposure != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_EXPOSURE_TIME,
                label = ExifFieldLabel.SHUTTER_SPEED,
                value = exposure,
                group = ExifFieldGroup.CAMERA
            )
        }

        val iso = (exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
            ?: exif.getAttribute(ExifInterface.TAG_ISO_SPEED))
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (iso != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
                label = ExifFieldLabel.ISO,
                value = "ISO $iso",
                group = ExifFieldGroup.CAMERA
            )
        }

        val focalLength = ExifCleanerPolicy.formatFocalLength(
            exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH),
            exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM)
        )
        if (focalLength != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_FOCAL_LENGTH,
                label = ExifFieldLabel.FOCAL_LENGTH,
                value = focalLength,
                group = ExifFieldGroup.CAMERA
            )
        }

        val flashRaw = exif.getAttributeInt(ExifInterface.TAG_FLASH, -1)
        if (flashRaw >= 0) {
            val flashFired = (flashRaw and 0x1) == 1
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_FLASH,
                label = ExifFieldLabel.FLASH,
                value = context.getString(
                    if (flashFired) R.string.exif_cleaner_flash_fired
                    else R.string.exif_cleaner_flash_not_fired
                ),
                group = ExifFieldGroup.CAMERA,
                isMonospace = false
            )
        }

        val whiteBalanceRaw = exif.getAttributeInt(ExifInterface.TAG_WHITE_BALANCE, -1)
        if (whiteBalanceRaw >= 0) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_WHITE_BALANCE,
                label = ExifFieldLabel.WHITE_BALANCE,
                value = context.getString(
                    if (whiteBalanceRaw == ExifInterface.WHITE_BALANCE_MANUAL.toInt()) {
                        R.string.exif_cleaner_wb_manual
                    } else {
                        R.string.exif_cleaner_wb_auto
                    }
                ),
                group = ExifFieldGroup.CAMERA,
                isMonospace = false
            )
        }

        val exposureBias = ExifCleanerPolicy.formatExposureBias(
            exif.getAttribute(ExifInterface.TAG_EXPOSURE_BIAS_VALUE)
        )
        if (exposureBias != null) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_EXPOSURE_BIAS_VALUE,
                label = ExifFieldLabel.EXPOSURE_BIAS,
                value = exposureBias,
                group = ExifFieldGroup.CAMERA
            )
        }

        val hasAnyExif = sensitiveCount > 0 || orientation != ExifInterface.ORIENTATION_UNDEFINED
        if (hasAnyExif && width > 0 && height > 0) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_PIXEL_X_DIMENSION,
                label = ExifFieldLabel.RESOLUTION,
                value = "$width × $height px",
                group = ExifFieldGroup.CAMERA
            )
        }

        if (orientation != ExifInterface.ORIENTATION_UNDEFINED) {
            fields += ExifFieldItem(
                tag = ExifInterface.TAG_ORIENTATION,
                label = ExifFieldLabel.ORIENTATION,
                value = context.getString(orientationStringRes(orientation), orientation),
                group = ExifFieldGroup.CAMERA,
                isMonospace = false
            )
        }

        return ExifParsedData(
            width = width,
            height = height,
            orientation = orientation,
            hasGps = hasGps,
            hasDateTime = hasDateTime,
            hasDeviceInfo = hasDeviceInfo,
            sensitiveFieldCount = sensitiveCount,
            fields = fields,
            gpsSummary = gpsSummary,
            dateTimeSummary = dateTimeSummary,
            deviceSummary = deviceSummary
        )
    }

    @StringRes
    private fun orientationStringRes(orientation: Int): Int = when (orientation) {
        ExifInterface.ORIENTATION_NORMAL -> R.string.exif_cleaner_orientation_normal
        ExifInterface.ORIENTATION_ROTATE_90 -> R.string.exif_cleaner_orientation_rotate_90
        ExifInterface.ORIENTATION_ROTATE_180 -> R.string.exif_cleaner_orientation_rotate_180
        ExifInterface.ORIENTATION_ROTATE_270 -> R.string.exif_cleaner_orientation_rotate_270
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> R.string.exif_cleaner_orientation_flip_h
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> R.string.exif_cleaner_orientation_flip_v
        ExifInterface.ORIENTATION_TRANSPOSE -> R.string.exif_cleaner_orientation_transpose
        ExifInterface.ORIENTATION_TRANSVERSE -> R.string.exif_cleaner_orientation_transverse
        else -> R.string.exif_cleaner_orientation_unknown
    }

    private fun resolveOrientedBounds(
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

    private fun decodeOrientedBitmap(uri: Uri, orientation: Int): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } catch (_: OutOfMemoryError) {
            options.inSampleSize = 2
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } ?: return null

        val matrix = exifMatrix(orientation) ?: return raw
        val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (transformed !== raw) {
            raw.recycle()
        }
        return transformed
    }

    private fun encodeBitmap(bitmap: Bitmap, format: ReencodeOutputFormat): ByteArray {
        val out = ByteArrayOutputStream()
        val compressFormat = when (format) {
            ReencodeOutputFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ReencodeOutputFormat.PNG -> Bitmap.CompressFormat.PNG
            ReencodeOutputFormat.WEBP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }
        }
        val quality = if (format == ReencodeOutputFormat.PNG) 100 else REENCODE_QUALITY
        bitmap.compress(compressFormat, quality, out)
        return out.toByteArray()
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

    private fun saveOutputBytes(
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): String? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/${AlbumFolders.EXIF_CLEANER}"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val itemUri = resolver.insert(collection, values) ?: return null
            try {
                val written = resolver.openOutputStream(itemUri)?.use { out ->
                    out.write(bytes)
                    true
                } ?: false
                if (!written) {
                    resolver.delete(itemUri, null, null)
                    return null
                }
                resolver.update(
                    itemUri,
                    ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                    null,
                    null
                )
                "$PICTURES_RELATIVE_DIR/$fileName ($itemUri)"
            } catch (t: Throwable) {
                resolver.delete(itemUri, null, null)
                throw t
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                AlbumFolders.EXIF_CLEANER
            )
            if (!dir.exists() && !dir.mkdirs()) return null
            val target = uniqueFile(dir, fileName)
            FileOutputStream(target).use { out -> out.write(bytes) }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(target.absolutePath),
                arrayOf(mimeType),
                null
            )
            target.absolutePath
        }
    }

    private fun resolveMimeType(uri: Uri, displayName: String?): String? {
        val resolverMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        if (!resolverMime.isNullOrBlank()) return resolverMime
        return when (displayName?.substringAfterLast('.', "")?.lowercase(Locale.US)) {
            "jpg", "jpeg", "jpe" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "heic" -> "image/heic"
            "heif" -> "image/heif"
            else -> null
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
        const val PICTURES_RELATIVE_DIR = "Pictures/${AlbumFolders.EXIF_CLEANER}"
        private const val REENCODE_QUALITY = 95
    }
}
