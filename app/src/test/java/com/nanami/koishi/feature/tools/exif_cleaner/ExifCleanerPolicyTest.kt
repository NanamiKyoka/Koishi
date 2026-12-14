package com.nanami.koishi.feature.tools.exif_cleaner

import androidx.exifinterface.media.ExifInterface
import com.nanami.koishi.feature.tools.exif_cleaner.engine.CleanExecutionStrategy
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifCleanMode
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifCleanerPolicy
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifParsedData
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ExifRiskLevel
import com.nanami.koishi.feature.tools.exif_cleaner.engine.ReencodeOutputFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExifCleanerPolicyTest {

    @Test
    fun formatGpsCoordinates_formatsAllHemispheresInDms() {
        val beijing = ExifCleanerPolicy.formatGpsCoordinates(39.9042, 116.4074)
        assertEquals("39°54'15.1\" N, 116°24'26.6\" E", beijing)

        val rio = ExifCleanerPolicy.formatGpsCoordinates(-22.9068, -43.1729)
        assertEquals("22°54'24.5\" S, 43°10'22.4\" W", rio)
    }

    @Test
    fun formatDmsComponent_carriesOverWhenSecondsRoundToSixty() {
        // 12° 59' 59.99" -> 13° 00' 00.0"
        val degreeCarry = ExifCleanerPolicy.formatDmsComponent(
            decimalDegrees = 12.0 + 59.0 / 60.0 + 59.99 / 3600.0,
            positiveHemisphere = "N",
            negativeHemisphere = "S"
        )
        assertEquals("13°00'00.0\" N", degreeCarry)
    }

    @Test
    fun parseExifGpsRational_parsesValidAndRejectsInvalidInputs() {
        val lat = ExifCleanerPolicy.parseExifGpsRational("39/1,54/1,1512/100", "N")
        assertNotNull(lat)
        assertEquals(39.9042, lat!!, 0.0001)

        val southLat = ExifCleanerPolicy.parseExifGpsRational("33/1,52/1,0/1", "S")
        assertNotNull(southLat)
        assertEquals(-33.866667, southLat!!, 0.0001)

        val westLon = ExifCleanerPolicy.parseExifGpsRational("122/1,25/1,12/1", "W")
        assertNotNull(westLon)
        assertEquals(-122.42, westLon!!, 0.0001)

        assertNull(ExifCleanerPolicy.parseExifGpsRational(null, "N"))
        assertNull(ExifCleanerPolicy.parseExifGpsRational("", "N"))
        assertNull(ExifCleanerPolicy.parseExifGpsRational("39/0,10/1,0/1", "N"))
    }

    @Test
    fun formatAltitude_handlesSeaLevelRef() {
        assertEquals("48.5 m", ExifCleanerPolicy.formatAltitude("97/2", "0"))
        assertEquals("-12.3 m", ExifCleanerPolicy.formatAltitude("123/10", "1"))
        assertNull(ExifCleanerPolicy.formatAltitude(null, "0"))
    }

    @Test
    fun sensitiveTagList_containsKeyMetadataAndExcludesOrientation() {
        val tags = ExifCleanerPolicy.SENSITIVE_EXIF_TAGS
        assertTrue(tags.contains(ExifInterface.TAG_GPS_LATITUDE))
        assertTrue(tags.contains(ExifInterface.TAG_GPS_LONGITUDE))
        assertTrue(tags.contains(ExifInterface.TAG_GPS_ALTITUDE))
        assertTrue(tags.contains(ExifInterface.TAG_DATETIME_ORIGINAL))
        assertTrue(tags.contains(ExifInterface.TAG_MAKE))
        assertTrue(tags.contains(ExifInterface.TAG_MODEL))
        assertTrue(tags.contains(ExifInterface.TAG_LENS_MODEL))
        assertTrue(tags.contains(ExifInterface.TAG_SOFTWARE))
        assertTrue(tags.contains(ExifInterface.TAG_F_NUMBER))
        assertTrue(tags.contains(ExifInterface.TAG_EXPOSURE_TIME))
        assertTrue(tags.contains(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY))
        assertTrue(tags.contains(ExifInterface.TAG_FOCAL_LENGTH))

        assertFalse(tags.contains(ExifInterface.TAG_ORIENTATION))
    }

    @Test
    fun filterPresentSensitiveTags_countsOnlyNonBlankSensitiveTags() {
        val attributes = mapOf(
            ExifInterface.TAG_GPS_LATITUDE to "39/1,54/1,15/1",
            ExifInterface.TAG_MAKE to "Google",
            ExifInterface.TAG_MODEL to "  ",
            ExifInterface.TAG_SOFTWARE to null,
            ExifInterface.TAG_ORIENTATION to "6"
        )

        val present = ExifCleanerPolicy.filterPresentSensitiveTags(attributes)
        assertEquals(
            listOf(ExifInterface.TAG_GPS_LATITUDE, ExifInterface.TAG_MAKE),
            present
        )
        assertEquals(2, ExifCleanerPolicy.countSensitiveTags { attributes[it] })
    }

    @Test
    fun resolveStrategy_selectsLosslessForJpegStandardAndReencodeOtherwise() {
        assertEquals(
            CleanExecutionStrategy.LOSSLESS_EXIF_STRIP,
            ExifCleanerPolicy.resolveStrategy(ExifCleanMode.STANDARD, "image/jpeg", "photo.jpg")
        )
        assertEquals(
            CleanExecutionStrategy.LOSSLESS_EXIF_STRIP,
            ExifCleanerPolicy.resolveStrategy(ExifCleanMode.STANDARD, null, "IMG_001.JPEG")
        )
        assertEquals(
            CleanExecutionStrategy.PIXEL_REENCODE,
            ExifCleanerPolicy.resolveStrategy(ExifCleanMode.STANDARD, "image/png", "shot.png")
        )
        assertEquals(
            CleanExecutionStrategy.PIXEL_REENCODE,
            ExifCleanerPolicy.resolveStrategy(ExifCleanMode.STANDARD, "image/webp", "pic.webp")
        )
        assertEquals(
            CleanExecutionStrategy.PIXEL_REENCODE,
            ExifCleanerPolicy.resolveStrategy(ExifCleanMode.STANDARD, "image/heic", "pic.heic")
        )
        assertEquals(
            CleanExecutionStrategy.PIXEL_REENCODE,
            ExifCleanerPolicy.resolveStrategy(ExifCleanMode.DEEP_REENCODE, "image/jpeg", "photo.jpg")
        )
    }

    @Test
    fun resolveReencodeFormat_preservesPngWebpAndAlpha() {
        assertEquals(
            ReencodeOutputFormat.PNG,
            ExifCleanerPolicy.resolveReencodeFormat("image/png", "a.png", hasAlpha = true)
        )
        assertEquals(
            ReencodeOutputFormat.WEBP,
            ExifCleanerPolicy.resolveReencodeFormat("image/webp", "a.webp", hasAlpha = false)
        )
        assertEquals(
            ReencodeOutputFormat.PNG,
            ExifCleanerPolicy.resolveReencodeFormat("image/heic", "a.heic", hasAlpha = true)
        )
        assertEquals(
            ReencodeOutputFormat.JPEG,
            ExifCleanerPolicy.resolveReencodeFormat("image/jpeg", "a.jpg", hasAlpha = false)
        )
    }

    @Test
    fun parsedDataRiskLevel_reflectsGpsAndSensitiveCount() {
        assertEquals(
            ExifRiskLevel.HIGH,
            ExifParsedData(hasGps = true, sensitiveFieldCount = 5).riskLevel
        )
        assertEquals(
            ExifRiskLevel.LOW,
            ExifParsedData(hasGps = false, sensitiveFieldCount = 3).riskLevel
        )
        assertEquals(
            ExifRiskLevel.NONE,
            ExifParsedData(hasGps = false, sensitiveFieldCount = 0).riskLevel
        )
    }

    @Test
    fun cameraAndDateFormatters_produceReadableValues() {
        assertEquals("f/1.8", ExifCleanerPolicy.formatAperture("18/10"))
        assertEquals("f/2", ExifCleanerPolicy.formatAperture("2/1"))
        assertEquals("1/125 s", ExifCleanerPolicy.formatExposureTime("0.008"))
        assertEquals("2 s", ExifCleanerPolicy.formatExposureTime("2/1"))
        assertEquals("6.8 mm (35mm: 24 mm)", ExifCleanerPolicy.formatFocalLength("68/10", "24"))
        assertEquals("24 mm", ExifCleanerPolicy.formatFocalLength("24/1", "24"))
        assertEquals(
            "2026-12-14 16:30:05 (+08:00)",
            ExifCleanerPolicy.formatExifDateTime("2026:12:14 16:30:05", "+08:00")
        )
        assertEquals("+0.7 EV", ExifCleanerPolicy.formatExposureBias("7/10"))
        assertEquals(
            "IMG_001_clean_20261214_163000.jpg",
            ExifCleanerPolicy.buildCleanOutputFileName("IMG_001.jpg", "jpg", 0, "20261214_163000")
        )
        assertEquals(
            "IMG_001_clean_20261214_163000_2.png",
            ExifCleanerPolicy.buildCleanOutputFileName("IMG_001.png", "png", 1, "20261214_163000")
        )
    }
}
