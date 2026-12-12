package com.nanami.koishi.feature.tools.pdf_tool.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfToolMathTest {

    @Test
    fun parsePageRangesDeduplicatesSortsAndSupportsChineseCommas() {
        val result = PdfToolMath.parsePageRanges("1-3, 5，2", totalPages = 8)
        assertTrue(result is PageRangeParseResult.Valid)
        assertEquals(listOf(1, 2, 3, 5), (result as PageRangeParseResult.Valid).pages)
    }

    @Test
    fun parsePageRangesHandlesSinglePagesAndBoundaryPages() {
        val result = PdfToolMath.parsePageRanges("1, 8", totalPages = 8)
        assertEquals(PageRangeParseResult.Valid(listOf(1, 8)), result)
    }

    @Test
    fun parsePageRangesRejectsEmptyInvalidFormatAndOutOfBounds() {
        assertEquals(
            PageRangeParseResult.Invalid(PageRangeError.EMPTY),
            PdfToolMath.parsePageRanges("   ", totalPages = 5)
        )
        assertEquals(
            PageRangeParseResult.Invalid(PageRangeError.INVALID_FORMAT),
            PdfToolMath.parsePageRanges("4-2", totalPages = 5)
        )
        assertEquals(
            PageRangeParseResult.Invalid(PageRangeError.INVALID_FORMAT),
            PdfToolMath.parsePageRanges("1, abc", totalPages = 5)
        )
        assertEquals(
            PageRangeParseResult.Invalid(PageRangeError.INVALID_FORMAT),
            PdfToolMath.parsePageRanges("1,,3", totalPages = 5)
        )
        assertEquals(
            PageRangeParseResult.Invalid(PageRangeError.OUT_OF_BOUNDS),
            PdfToolMath.parsePageRanges("0-2", totalPages = 5)
        )
        assertEquals(
            PageRangeParseResult.Invalid(PageRangeError.OUT_OF_BOUNDS),
            PdfToolMath.parsePageRanges("3-7", totalPages = 5)
        )
    }

    @Test
    fun calculatePageLayoutFitsA4PortraitWithAndWithoutMargin() {
        val wideNoMargin = PdfToolMath.calculatePageLayout(
            imageWidth = 1000,
            imageHeight = 500,
            pageSize = PdfPageSize.A4_PORTRAIT,
            margin = PdfPageMargin.NONE
        )
        assertEquals(PdfToolMath.A4_WIDTH_PT, wideNoMargin.pageWidth)
        assertEquals(PdfToolMath.A4_HEIGHT_PT, wideNoMargin.pageHeight)
        assertEquals(0f, wideNoMargin.drawLeft, 0.01f)
        assertEquals(595f, wideNoMargin.drawWidth, 0.01f)
        assertEquals(297.5f, wideNoMargin.drawHeight, 0.01f)
        assertEquals((842f - 297.5f) / 2f, wideNoMargin.drawTop, 0.01f)

        val tallWithMargin = PdfToolMath.calculatePageLayout(
            imageWidth = 600,
            imageHeight = 1200,
            pageSize = PdfPageSize.A4_PORTRAIT,
            margin = PdfPageMargin.MEDIUM
        )
        val availH = PdfToolMath.A4_HEIGHT_PT - 72f
        assertEquals(availH, tallWithMargin.drawHeight, 0.01f)
        assertEquals(availH / 2f, tallWithMargin.drawWidth, 0.01f)
        assertEquals(36f, tallWithMargin.drawTop, 0.01f)
    }

    @Test
    fun calculatePageLayoutAdaptivePreservesRatioAndCapsMaxEdge() {
        val smallAdaptive = PdfToolMath.calculatePageLayout(
            imageWidth = 800,
            imageHeight = 600,
            pageSize = PdfPageSize.ADAPTIVE,
            margin = PdfPageMargin.MEDIUM
        )
        assertEquals(872, smallAdaptive.pageWidth)
        assertEquals(672, smallAdaptive.pageHeight)
        assertEquals(36f, smallAdaptive.drawLeft, 0.01f)
        assertEquals(800f, smallAdaptive.drawWidth, 0.01f)
        assertEquals(600f, smallAdaptive.drawHeight, 0.01f)

        val largeAdaptive = PdfToolMath.calculatePageLayout(
            imageWidth = 3200,
            imageHeight = 1600,
            pageSize = PdfPageSize.ADAPTIVE,
            margin = PdfPageMargin.NONE
        )
        assertEquals(PdfToolMath.MAX_ADAPTIVE_PAGE_EDGE, largeAdaptive.pageWidth)
        assertEquals(800, largeAdaptive.pageHeight)
    }

    @Test
    fun calculateDecodeSampleSizeAndRenderBitmapSizeClampSafely() {
        assertEquals(1, PdfToolMath.calculateDecodeSampleSize(1200, 900, 1600))
        assertEquals(4, PdfToolMath.calculateDecodeSampleSize(4000, 3000, 1600))

        val normal = PdfToolMath.calculateRenderBitmapSize(595, 842, 2f)
        assertEquals(1190 to 1684, normal)

        val clamped = PdfToolMath.calculateRenderBitmapSize(2000, 3000, 3f, maxEdgePx = 4096)
        assertEquals(2731 to 4096, clamped)
    }

    @Test
    fun sanitizePdfOutputNameAppendsPdfExtensionAndCleansIllegalChars() {
        assertEquals("report_1.pdf", PdfToolMath.sanitizePdfOutputName("report/1"))
        assertEquals("invoice.pdf", PdfToolMath.sanitizePdfOutputName("invoice.PDF"))
        assertEquals("koishi_pdf.pdf", PdfToolMath.sanitizePdfOutputName("///"))
    }
}
