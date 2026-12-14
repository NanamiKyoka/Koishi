package com.nanami.koishi.feature.tools.image_compress

import com.nanami.koishi.feature.tools.image_compress.engine.CompressMode
import com.nanami.koishi.feature.tools.image_compress.engine.CompressOutputFormat
import com.nanami.koishi.feature.tools.image_compress.engine.DimensionLimitPreset
import com.nanami.koishi.feature.tools.image_compress.engine.TargetSizePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageCompressStateTest {

    private fun sampleItem(id: String = "1", origBytes: Long = 1_000_000L): CompressImageItem =
        CompressImageItem(
            id = id,
            uriString = "content://media/external/images/media/$id",
            displayName = "sample.jpg",
            width = 4000,
            height = 3000,
            originalBytes = origBytes,
            estimatedWidth = 4000,
            estimatedHeight = 3000,
            estimatedBytes = 500_000L
        )

    @Test
    fun defaults_haveExifStrippingEnabledAndEmptyCannotStart() {
        val state = ImageCompressUiState()
        assertTrue(state.stripExif)
        assertEquals(CompressOutputFormat.JPEG, state.outputFormat)
        assertEquals(CompressMode.QUALITY, state.compressMode)
        assertFalse(state.canStartCompress)
    }

    @Test
    fun customTargetSizeValidation_blocksStartWhenInvalid() {
        val invalid = ImageCompressUiState(
            items = listOf(sampleItem()),
            compressMode = CompressMode.TARGET_SIZE,
            targetSizePreset = TargetSizePreset.CUSTOM,
            customTargetKbInput = "5"
        )
        assertTrue(invalid.isTargetKbInvalid)
        assertNull(invalid.effectiveTargetKb)
        assertFalse(invalid.canStartCompress)

        val valid = invalid.copy(customTargetKbInput = "350")
        assertFalse(valid.isTargetKbInvalid)
        assertEquals(350, valid.effectiveTargetKb)
        assertTrue(valid.canStartCompress)
        assertEquals(350, valid.toConfig().targetSizeKb)
    }

    @Test
    fun customDimensionValidation_blocksStartWhenInvalid() {
        val invalid = ImageCompressUiState(
            items = listOf(sampleItem()),
            dimensionPreset = DimensionLimitPreset.CUSTOM,
            customMaxEdgeInput = ""
        )
        assertTrue(invalid.isMaxEdgeInvalid)
        assertNull(invalid.effectiveMaxLongEdge)
        assertFalse(invalid.canStartCompress)

        val valid = invalid.copy(customMaxEdgeInput = "1600")
        assertFalse(valid.isMaxEdgeInvalid)
        assertEquals(1600, valid.effectiveMaxLongEdge)
        assertTrue(valid.canStartCompress)
        assertEquals(1600, valid.toConfig().maxLongEdgePx)
    }

    @Test
    fun totalSavingsAndConfig_reflectActiveState() {
        val state = ImageCompressUiState(
            items = listOf(
                sampleItem("1", 1_000_000L).copy(
                    compressedBytes = 300_000L,
                    status = CompressItemStatus.DONE
                ),
                sampleItem("2", 1_000_000L).copy(
                    compressedBytes = 500_000L,
                    status = CompressItemStatus.DONE
                )
            ),
            outputFormat = CompressOutputFormat.WEBP,
            compressMode = CompressMode.QUALITY,
            qualityPercent = 75,
            dimensionPreset = DimensionLimitPreset.PX_1440,
            stripExif = false
        )

        assertTrue(state.hasAllActualResults)
        assertEquals(2_000_000L, state.totalOriginalBytes)
        assertEquals(800_000L, state.totalActiveBytes)
        assertEquals(60, state.totalSavingsPercent)

        val config = state.toConfig()
        assertEquals(CompressOutputFormat.WEBP, config.outputFormat)
        assertEquals(75, config.qualityPercent)
        assertNull(config.targetSizeKb)
        assertEquals(1440, config.maxLongEdgePx)
        assertFalse(config.stripExif)
    }
}
