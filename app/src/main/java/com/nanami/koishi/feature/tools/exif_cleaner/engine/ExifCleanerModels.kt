package com.nanami.koishi.feature.tools.exif_cleaner.engine

import androidx.compose.runtime.Immutable
import androidx.exifinterface.media.ExifInterface
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

enum class ExifCleanMode {
    STANDARD,
    DEEP_REENCODE
}

enum class CleanExecutionStrategy {
    LOSSLESS_EXIF_STRIP,
    PIXEL_REENCODE
}

enum class ReencodeOutputFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val supportsAlpha: Boolean
) {
    JPEG(
        label = "JPEG",
        extension = "jpg",
        mimeType = "image/jpeg",
        supportsAlpha = false
    ),
    PNG(
        label = "PNG",
        extension = "png",
        mimeType = "image/png",
        supportsAlpha = true
    ),
    WEBP(
        label = "WebP",
        extension = "webp",
        mimeType = "image/webp",
        supportsAlpha = true
    )
}

enum class ExifRiskLevel {
    NONE,
    LOW,
    HIGH
}

enum class ExifFieldGroup {
    SENSITIVE,
    DEVICE,
    CAMERA
}

enum class ExifFieldLabel {
    GPS_COORDINATES,
    GPS_ALTITUDE,
    GPS_TIMESTAMP,
    DATETIME_ORIGINAL,
    DATETIME_DIGITIZED,
    DATETIME_MODIFIED,
    MAKE,
    MODEL,
    LENS_MODEL,
    SOFTWARE,
    SERIAL_OR_ID,
    AUTHOR_COPYRIGHT,
    APERTURE,
    SHUTTER_SPEED,
    ISO,
    FOCAL_LENGTH,
    FLASH,
    WHITE_BALANCE,
    EXPOSURE_BIAS,
    RESOLUTION,
    ORIENTATION
}

@Immutable
data class ExifFieldItem(
    val tag: String,
    val label: ExifFieldLabel,
    val value: String,
    val group: ExifFieldGroup,
    val isMonospace: Boolean = true
)

@Immutable
data class ExifParsedData(
    val width: Int = 0,
    val height: Int = 0,
    val orientation: Int = ExifInterface.ORIENTATION_UNDEFINED,
    val hasGps: Boolean = false,
    val hasDateTime: Boolean = false,
    val hasDeviceInfo: Boolean = false,
    val sensitiveFieldCount: Int = 0,
    val fields: List<ExifFieldItem> = emptyList(),
    val gpsSummary: String? = null,
    val dateTimeSummary: String? = null,
    val deviceSummary: String? = null
) {
    val riskLevel: ExifRiskLevel
        get() = when {
            hasGps -> ExifRiskLevel.HIGH
            sensitiveFieldCount > 0 -> ExifRiskLevel.LOW
            else -> ExifRiskLevel.NONE
        }

    fun fieldsFor(group: ExifFieldGroup): List<ExifFieldItem> =
        fields.filter { it.group == group }
}

@Immutable
data class ExifCleanResultInfo(
    val beforeSensitiveCount: Int,
    val afterSensitiveCount: Int,
    val outputFileName: String,
    val outputPathOrUri: String,
    val outputBytes: Long,
    val usedStrategy: CleanExecutionStrategy
)

object ExifCleanerPolicy {

    /**
     * 可清理的敏感与元数据 EXIF 标签清单（不包含图像显示所需的 Orientation 与基础宽高）。
     */
    val SENSITIVE_EXIF_TAGS: List<String> = listOf(
        // 位置与时间（高敏感）
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_SPEED,
        ExifInterface.TAG_GPS_SPEED_REF,
        ExifInterface.TAG_GPS_TRACK,
        ExifInterface.TAG_GPS_TRACK_REF,
        ExifInterface.TAG_GPS_IMG_DIRECTION,
        ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
        ExifInterface.TAG_GPS_PROCESSING_METHOD,
        ExifInterface.TAG_GPS_AREA_INFORMATION,
        ExifInterface.TAG_GPS_SATELLITES,
        ExifInterface.TAG_GPS_STATUS,
        ExifInterface.TAG_GPS_MEASURE_MODE,
        ExifInterface.TAG_GPS_DOP,
        ExifInterface.TAG_GPS_MAP_DATUM,
        ExifInterface.TAG_GPS_DEST_LATITUDE,
        ExifInterface.TAG_GPS_DEST_LATITUDE_REF,
        ExifInterface.TAG_GPS_DEST_LONGITUDE,
        ExifInterface.TAG_GPS_DEST_LONGITUDE_REF,
        ExifInterface.TAG_GPS_DEST_BEARING,
        ExifInterface.TAG_GPS_DEST_BEARING_REF,
        ExifInterface.TAG_GPS_DEST_DISTANCE,
        ExifInterface.TAG_GPS_DEST_DISTANCE_REF,
        ExifInterface.TAG_GPS_DIFFERENTIAL,
        ExifInterface.TAG_GPS_H_POSITIONING_ERROR,
        ExifInterface.TAG_GPS_VERSION_ID,
        ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_OFFSET_TIME,
        ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
        ExifInterface.TAG_OFFSET_TIME_DIGITIZED,
        ExifInterface.TAG_SUBSEC_TIME,
        ExifInterface.TAG_SUBSEC_TIME_ORIGINAL,
        ExifInterface.TAG_SUBSEC_TIME_DIGITIZED,

        // 设备与作者信息
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_LENS_MAKE,
        ExifInterface.TAG_LENS_MODEL,
        ExifInterface.TAG_LENS_SPECIFICATION,
        ExifInterface.TAG_LENS_SERIAL_NUMBER,
        ExifInterface.TAG_BODY_SERIAL_NUMBER,
        ExifInterface.TAG_CAMERA_OWNER_NAME,
        ExifInterface.TAG_IMAGE_UNIQUE_ID,
        ExifInterface.TAG_SOFTWARE,
        ExifInterface.TAG_ARTIST,
        ExifInterface.TAG_COPYRIGHT,
        ExifInterface.TAG_IMAGE_DESCRIPTION,
        ExifInterface.TAG_USER_COMMENT,
        ExifInterface.TAG_MAKER_NOTE,

        // 拍摄参数与扩展像素维度
        ExifInterface.TAG_F_NUMBER,
        ExifInterface.TAG_APERTURE_VALUE,
        ExifInterface.TAG_EXPOSURE_TIME,
        ExifInterface.TAG_SHUTTER_SPEED_VALUE,
        ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
        ExifInterface.TAG_ISO_SPEED,
        ExifInterface.TAG_FOCAL_LENGTH,
        ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
        ExifInterface.TAG_FLASH,
        ExifInterface.TAG_WHITE_BALANCE,
        ExifInterface.TAG_EXPOSURE_BIAS_VALUE,
        ExifInterface.TAG_EXPOSURE_PROGRAM,
        ExifInterface.TAG_EXPOSURE_MODE,
        ExifInterface.TAG_METERING_MODE,
        ExifInterface.TAG_LIGHT_SOURCE,
        ExifInterface.TAG_SCENE_CAPTURE_TYPE,
        ExifInterface.TAG_DIGITAL_ZOOM_RATIO,
        ExifInterface.TAG_COLOR_SPACE,
        ExifInterface.TAG_PIXEL_X_DIMENSION,
        ExifInterface.TAG_PIXEL_Y_DIMENSION
    )

    private val JPEG_MIME_TYPES = setOf("image/jpeg", "image/jpg", "image/pjpeg")
    private val JPEG_EXTENSIONS = setOf("jpg", "jpeg", "jpe")

    fun resolveStrategy(
        mode: ExifCleanMode,
        mimeType: String?,
        fileName: String?
    ): CleanExecutionStrategy {
        if (mode == ExifCleanMode.DEEP_REENCODE) {
            return CleanExecutionStrategy.PIXEL_REENCODE
        }
        return if (isJpegFormat(mimeType, fileName)) {
            CleanExecutionStrategy.LOSSLESS_EXIF_STRIP
        } else {
            CleanExecutionStrategy.PIXEL_REENCODE
        }
    }

    fun isJpegFormat(mimeType: String?, fileName: String?): Boolean {
        val normalizedMime = mimeType?.trim()?.lowercase(Locale.US)
        if (normalizedMime != null && normalizedMime in JPEG_MIME_TYPES) {
            return true
        }
        val ext = fileName?.substringAfterLast('.', "")?.trim()?.lowercase(Locale.US)
        return ext != null && ext in JPEG_EXTENSIONS
    }

    fun resolveReencodeFormat(
        mimeType: String?,
        fileName: String?,
        hasAlpha: Boolean
    ): ReencodeOutputFormat {
        val normalizedMime = mimeType?.trim()?.lowercase(Locale.US)
        val ext = fileName?.substringAfterLast('.', "")?.trim()?.lowercase(Locale.US)
        return when {
            normalizedMime == "image/png" || ext == "png" -> ReencodeOutputFormat.PNG
            normalizedMime == "image/webp" || ext == "webp" -> ReencodeOutputFormat.WEBP
            hasAlpha -> ReencodeOutputFormat.PNG
            else -> ReencodeOutputFormat.JPEG
        }
    }

    fun filterPresentSensitiveTags(attributes: Map<String, String?>): List<String> =
        SENSITIVE_EXIF_TAGS.filter { tag -> !attributes[tag].isNullOrBlank() }

    fun countSensitiveTags(attributeProvider: (String) -> String?): Int =
        SENSITIVE_EXIF_TAGS.count { tag -> !attributeProvider(tag).isNullOrBlank() }

    fun parseExifGpsRational(rationalString: String?, ref: String?): Double? {
        if (rationalString.isNullOrBlank()) return null
        val parts = rationalString.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.size > 3) return null

        val degrees = parseRational(parts.getOrNull(0)) ?: return null
        val minutes = if (parts.size >= 2) parseRational(parts[1]) ?: return null else 0.0
        val seconds = if (parts.size >= 3) parseRational(parts[2]) ?: return null else 0.0

        val magnitude = abs(degrees) + minutes / 60.0 + seconds / 3600.0
        if (!magnitude.isFinite()) return null

        val normalizedRef = ref?.trim()?.uppercase(Locale.US)
        val sign = when (normalizedRef) {
            "S", "W" -> -1.0
            "N", "E", null, "" -> if (degrees < 0) -1.0 else 1.0
            else -> 1.0
        }
        return sign * magnitude
    }

    fun formatGpsCoordinates(latitude: Double, longitude: Double): String {
        val latText = formatDmsComponent(latitude, "N", "S")
        val lonText = formatDmsComponent(longitude, "E", "W")
        return "$latText, $lonText"
    }

    fun formatDmsComponent(
        decimalDegrees: Double,
        positiveHemisphere: String,
        negativeHemisphere: String
    ): String {
        val hemisphere = if (decimalDegrees < 0.0) negativeHemisphere else positiveHemisphere
        val absValue = abs(decimalDegrees)
        var degrees = floor(absValue).toInt()
        val minutesFloat = (absValue - degrees) * 60.0
        var minutes = floor(minutesFloat).toInt()
        var secondsTenths = ((minutesFloat - minutes) * 60.0 * 10.0).roundToInt()

        if (secondsTenths >= 600) {
            secondsTenths -= 600
            minutes += 1
        }
        if (minutes >= 60) {
            minutes -= 60
            degrees += 1
        }

        val wholeSeconds = secondsTenths / 10
        val fracSecond = secondsTenths % 10
        return String.format(
            Locale.US,
            "%d°%02d'%02d.%d\" %s",
            degrees,
            minutes,
            wholeSeconds,
            fracSecond,
            hemisphere
        )
    }

    fun formatAltitude(rawAltitude: String?, ref: String?): String? {
        val parsed = parseRational(rawAltitude) ?: return null
        val isBelowSeaLevel = ref?.trim() == "1"
        val signed = if (isBelowSeaLevel && parsed > 0) -parsed else parsed
        return String.format(Locale.US, "%.1f m", signed)
    }

    fun formatExifDateTime(rawDateTime: String?, offset: String? = null): String? {
        val trimmed = rawDateTime?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val parts = trimmed.split(' ', limit = 2)
        val dateNormalized = parts[0].replace(':', '-')
        val base = if (parts.size == 2) "$dateNormalized ${parts[1]}" else dateNormalized
        val cleanOffset = offset?.trim()?.takeIf { it.isNotEmpty() }
        return if (cleanOffset != null) "$base ($cleanOffset)" else base
    }

    fun formatAperture(rawFNumber: String?): String? {
        val fNumber = parseRational(rawFNumber)?.takeIf { it > 0.0 } ?: return null
        return if (abs(fNumber - fNumber.roundToInt()) < 0.05) {
            String.format(Locale.US, "f/%.0f", fNumber)
        } else {
            String.format(Locale.US, "f/%.1f", fNumber)
        }
    }

    fun formatExposureTime(rawExposure: String?): String? {
        val seconds = parseRational(rawExposure)?.takeIf { it > 0.0 } ?: return null
        return when {
            seconds >= 1.0 -> {
                if (abs(seconds - seconds.roundToInt()) < 0.05) {
                    "${seconds.roundToInt()} s"
                } else {
                    String.format(Locale.US, "%.1f s", seconds)
                }
            }
            else -> {
                val denominator = (1.0 / seconds).roundToInt().coerceAtLeast(1)
                "1/$denominator s"
            }
        }
    }

    fun formatFocalLength(rawFocal: String?, raw35mm: String? = null): String? {
        val focal = parseRational(rawFocal)?.takeIf { it > 0.0 } ?: return null
        val base = if (abs(focal - focal.roundToInt()) < 0.05) {
            "${focal.roundToInt()} mm"
        } else {
            String.format(Locale.US, "%.1f mm", focal)
        }
        val eq35 = raw35mm?.trim()?.toIntOrNull()?.takeIf { it > 0 }
        return if (eq35 != null && eq35 != focal.roundToInt()) {
            "$base (35mm: ${eq35} mm)"
        } else {
            base
        }
    }

    fun formatExposureBias(rawBias: String?): String? {
        val bias = parseRational(rawBias) ?: return null
        return String.format(Locale.US, "%+.1f EV", bias)
    }

    fun parseRational(raw: String?): Double? {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val slashIndex = text.indexOf('/')
        return if (slashIndex >= 0) {
            val num = text.substring(0, slashIndex).trim().toDoubleOrNull() ?: return null
            val den = text.substring(slashIndex + 1).trim().toDoubleOrNull() ?: return null
            if (den == 0.0) null else (num / den).takeIf { it.isFinite() }
        } else {
            text.toDoubleOrNull()?.takeIf { it.isFinite() }
        }
    }

    fun formatFileSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
        }
    }

    fun buildCleanOutputFileName(
        originalDisplayName: String,
        extension: String,
        index: Int,
        timestampSuffix: String
    ): String {
        val rawBase = originalDisplayName.substringBeforeLast('.', originalDisplayName)
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_')
            .ifBlank { "image" }
        val suffix = if (index > 0) "_${index + 1}" else ""
        return "${rawBase}_clean_${timestampSuffix}${suffix}.$extension"
    }
}
