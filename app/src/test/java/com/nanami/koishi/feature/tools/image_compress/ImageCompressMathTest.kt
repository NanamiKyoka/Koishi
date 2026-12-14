package com.nanami.koishi.feature.tools.image_compress

import androidx.exifinterface.media.ExifInterface
import com.nanami.koishi.feature.tools.image_compress.engine.CompressMode
import com.nanami.koishi.feature.tools.image_compress.engine.CompressOutputFormat
import com.nanami.koishi.feature.tools.image_compress.engine.ImageCompressMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageCompressMathTest {

    @Test
    fun calculateTargetDimensions_keepsOriginalWhenUnboundedOrSmaller() {
        assertEquals(1200 to 800, ImageCompressMath.calculateTargetDimensions(1200, 800, null))
        assertEquals(1200 to 800, ImageCompressMath.calculateTargetDimensions(1200, 800, 0))
        assertEquals(1200 to 800, ImageCompressMath.calculateTargetDimensions(1200, 800, 1440))
    }

    @Test
    fun calculateTargetDimensions_scalesLandscapeAndPortraitProportionally() {
        assertEquals(1080 to 810, ImageCompressMath.calculateTargetDimensions(4000, 3000, 1080))
        assertEquals(720 to 1440, ImageCompressMath.calculateTargetDimensions(1500, 3000, 1440))
        assertEquals(2048 to 2048, ImageCompressMath.calculateTargetDimensions(4096, 4096, 2048))
    }

    @Test
    fun calculateDecodeSampleSize_preservesEnoughResolutionForExactResize() {
        assertEquals(1, ImageCompressMath.calculateDecodeSampleSize(4000, 3000, null))
        assertEquals(1, ImageCompressMath.calculateDecodeSampleSize(1920, 1080, 1080))
        assertEquals(2, ImageCompressMath.calculateDecodeSampleSize(4000, 3000, 1080))
        assertEquals(4, ImageCompressMath.calculateDecodeSampleSize(8000, 6000, 1080))
    }

    @Test
    fun resolveExifOrientationDimensions_swapsFor90And270Rotations() {
        assertEquals(
            4000 to 3000,
            ImageCompressMath.resolveExifOrientationDimensions(4000, 3000, ExifInterface.ORIENTATION_NORMAL)
        )
        assertEquals(
            4000 to 3000,
            ImageCompressMath.resolveExifOrientationDimensions(4000, 3000, ExifInterface.ORIENTATION_ROTATE_180)
        )
        assertEquals(
            3000 to 4000,
            ImageCompressMath.resolveExifOrientationDimensions(4000, 3000, ExifInterface.ORIENTATION_ROTATE_90)
        )
        assertEquals(
            3000 to 4000,
            ImageCompressMath.resolveExifOrientationDimensions(4000, 3000, ExifInterface.ORIENTATION_ROTATE_270)
        )
        assertEquals(
            3000 to 4000,
            ImageCompressMath.resolveExifOrientationDimensions(4000, 3000, ExifInterface.ORIENTATION_TRANSPOSE)
        )
    }

    @Test
    fun findBestQualityForTarget_convergesToHighestFittingQuality() {
        var probes = 0
        val result = ImageCompressMath.findBestQualityForTarget(
            targetBytes = 500_000L,
            minQuality = 10,
            maxQuality = 100
        ) { q ->
            probes += 1
            q.toLong() * 8_000L
        }

        assertTrue(result.fitsTarget)
        assertEquals(62, result.quality)
        assertEquals(496_000L, result.sizeBytes)
        assertTrue("Binary search should use few probes, used $probes", probes <= 10)
    }

    @Test
    fun findBestQualityForTarget_handlesBoundaryCases() {
        val alreadyFits = ImageCompressMath.findBestQualityForTarget(
            targetBytes = 1_000_000L,
            minQuality = 10,
            maxQuality = 100
        ) { q -> q.toLong() * 5_000L }
        assertTrue(alreadyFits.fitsTarget)
        assertEquals(100, alreadyFits.quality)

        val neverFits = ImageCompressMath.findBestQualityForTarget(
            targetBytes = 50_000L,
            minQuality = 10,
            maxQuality = 100
        ) { q -> 80_000L + q.toLong() * 2_000L }
        assertFalse(neverFits.fitsTarget)
        assertEquals(10, neverFits.quality)
        assertEquals(100_000L, neverFits.sizeBytes)

        val exactMatch = ImageCompressMath.findBestQualityForTarget(
            targetBytes = 350_000L,
            minQuality = 10,
            maxQuality = 100
        ) { q -> q.toLong() * 10_000L }
        assertTrue(exactMatch.fitsTarget)
        assertEquals(35, exactMatch.quality)
        assertEquals(350_000L, exactMatch.sizeBytes)
    }

    @Test
    fun calculateNextDownscaleDimensions_shrinksAndStopsAtMinEdge() {
        val next = ImageCompressMath.calculateNextDownscaleDimensions(
            currentWidth = 2000,
            currentHeight = 1000,
            currentBytes = 1_000_000L,
            targetBytes = 250_000L,
            minEdge = 64
        )
        assertNotNull(next)
        assertTrue(next!!.first < 2000)
        assertTrue(next.second < 1000)
        assertEquals(next.first, next.second * 2)

        assertNull(
            ImageCompressMath.calculateNextDownscaleDimensions(
                currentWidth = 64,
                currentHeight = 48,
                currentBytes = 50_000L,
                targetBytes = 10_000L,
                minEdge = 64
            )
        )
    }

    @Test
    fun buildOutputFileName_handlesExtensionsIllegalCharsAndFallbacks() {
        assertEquals(
            "vacation_20260101.jpg",
            ImageCompressMath.buildOutputFileName("vacation.png", CompressOutputFormat.JPEG, 0, "20260101")
        )
        assertEquals(
            "photo.webp",
            ImageCompressMath.buildOutputFileName("photo.JPEG", CompressOutputFormat.WEBP)
        )
        assertEquals(
            "a_b_c.png",
            ImageCompressMath.buildOutputFileName("a:b/c?.jpg", CompressOutputFormat.PNG)
        )
        assertEquals(
            "image_3.jpg",
            ImageCompressMath.buildOutputFileName("...", CompressOutputFormat.JPEG, index = 2)
        )
    }

    @Test
    fun calculateSavingsPercent_andFormatFileSize_workCorrectly() {
        assertEquals(70, ImageCompressMath.calculateSavingsPercent(1000L, 300L))
        assertEquals(0, ImageCompressMath.calculateSavingsPercent(1000L, 1000L))
        assertEquals(-20, ImageCompressMath.calculateSavingsPercent(1000L, 1200L))
        assertEquals(0, ImageCompressMath.calculateSavingsPercent(0L, 500L))

        assertEquals("512 B", ImageCompressMath.formatFileSize(512L))
        assertEquals("200.0 KB", ImageCompressMath.formatFileSize(200L * 1024L))
        assertEquals("1.50 MB", ImageCompressMath.formatFileSize(1536L * 1024L))
    }

    @Test
    fun estimateCompressedBytes_respectsTargetSizeUpperBoundAndDimensionScaling() {
        val original = 2_000_000L
        val fullSizeEst = ImageCompressMath.estimateCompressedBytes(
            originalBytes = original,
            srcWidth = 4000,
            srcHeight = 3000,
            targetWidth = 4000,
            targetHeight = 3000,
            format = CompressOutputFormat.JPEG,
            mode = CompressMode.QUALITY,
            qualityPercent = 80,
            targetSizeKb = null
        )
        val scaledEst = ImageCompressMath.estimateCompressedBytes(
            originalBytes = original,
            srcWidth = 4000,
            srcHeight = 3000,
            targetWidth = 1080,
            targetHeight = 810,
            format = CompressOutputFormat.JPEG,
            mode = CompressMode.QUALITY,
            qualityPercent = 80,
            targetSizeKb = null
        )
        assertTrue(scaledEst < fullSizeEst)

        val targetModeEst = ImageCompressMath.estimateCompressedBytes(
            originalBytes = original,
            srcWidth = 4000,
            srcHeight = 3000,
            targetWidth = 4000,
            targetHeight = 3000,
            format = CompressOutputFormat.JPEG,
            mode = CompressMode.TARGET_SIZE,
            qualityPercent = 80,
            targetSizeKb = 200
        )
        assertTrue(targetModeEst <= 200L * 1024L)
    }

    @Test
    fun parsePositiveIntInput_validatesBounds() {
        assertEquals(500, ImageCompressMath.parsePositiveIntInput("500", 10, 51200))
        assertNull(ImageCompressMath.parsePositiveIntInput("", 10, 51200))
        assertNull(ImageCompressMath.parsePositiveIntInput("5", 10, 51200))
        assertNull(ImageCompressMath.parsePositiveIntInput("99999", 10, 51200))
        assertNull(ImageCompressMath.parsePositiveIntInput("abc", 10, 51200))
    }
}
