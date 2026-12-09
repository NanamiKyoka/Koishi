package com.nanami.koishi.feature.tools.currency_converter

import com.nanami.koishi.core.data.repository.InMemoryToolRepository
import com.nanami.koishi.core.data.storage.FakeToolStorageDao
import com.nanami.koishi.core.model.ToolCategory
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyApi
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyConstants
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyConverterCalculator
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyConverterData
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyConverterRepository
import com.nanami.koishi.feature.tools.currency_converter.engine.defaultFallbackRates
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyConverterTest {

    @Test
    fun testToolCategoryAndRegistration() {
        val toolCategory = ToolCategory.CALCULATION
        assertNotNull(toolCategory)

        val repository = InMemoryToolRepository()
        val tool = repository.getToolById("currency_converter")
        assertNotNull(tool)
        assertEquals(ToolCategory.CALCULATION, tool?.category)
    }

    @Test
    fun testPreciousMetalsClassification() {
        assertTrue(CurrencyConstants.isMetal("XAU"))
        assertTrue(CurrencyConstants.isMetal("XAG"))
        assertTrue(CurrencyConstants.isMetal("XPT"))
        assertTrue(CurrencyConstants.isMetal("XPD"))
        assertFalse(CurrencyConstants.isMetal("USD"))
        assertFalse(CurrencyConstants.isMetal("CNY"))
    }

    @Test
    fun testDisplayNameLocalization() {
        val cnyZh = CurrencyConstants.getDisplayName("CNY", "Chinese Yuan", true)
        assertEquals("人民币", cnyZh)

        val cnyEn = CurrencyConstants.getDisplayName("CNY", "Chinese Yuan", false)
        assertEquals("Chinese Yuan", cnyEn)

        val goldZh = CurrencyConstants.getDisplayName("XAU", "Gold (Troy Ounce)", true)
        assertEquals("黄金 (金衡盎司)", goldZh)
    }

    @Test
    fun testMultiCurrencySimultaneousConversion() {
        val rates = mapOf(
            "USD" to 1.0,
            "CNY" to 7.0,
            "EUR" to 0.9,
            "JPY" to 150.0
        )

        val activeCode = "CNY"
        val activeAmount = 700.0
        val activeRate = rates[activeCode] ?: 1.0

        val usdAmount = activeAmount * (rates["USD"]!! / activeRate)
        assertEquals(100.0, usdAmount, 0.001)

        val eurAmount = activeAmount * (rates["EUR"]!! / activeRate)
        assertEquals(90.0, eurAmount, 0.001)

        val jpyAmount = activeAmount * (rates["JPY"]!! / activeRate)
        assertEquals(15000.0, jpyAmount, 0.001)

        val switchedActiveCode = "USD"
        val switchedAmount = 100.0
        val switchedActiveRate = rates[switchedActiveCode] ?: 1.0

        val convertedCny = switchedAmount * (rates["CNY"]!! / switchedActiveRate)
        assertEquals(700.0, convertedCny, 0.001)
    }

    @Test
    fun testFallbackRatesAndCurrencies() {
        val rates = defaultFallbackRates()
        assertTrue(rates.containsKey("USD"))
        assertTrue(rates.containsKey("CNY"))
        assertTrue(rates.containsKey("EUR"))
        assertTrue(rates.containsKey("XAU"))
        assertTrue(rates.containsKey("XAG"))

        val fallbackCurrencies = CurrencyApi.getFallbackCurrencies()
        assertTrue(fallbackCurrencies.any { it.code == "XAU" && it.isPreciousMetal })
        assertTrue(fallbackCurrencies.any { it.code == "USD" && !it.isPreciousMetal })
        fallbackCurrencies.forEach { currency ->
            assertTrue("Missing fallback rate for ${currency.code}", rates.containsKey(currency.code))
        }
    }

    @Test
    fun testDefaultConverterData() {
        val data = CurrencyConverterData()
        assertTrue(data.selectedCurrencies.contains("CNY"))
        assertTrue(data.selectedCurrencies.contains("USD"))
        assertTrue(data.selectedCurrencies.contains("XAU"))
        assertTrue(data.selectedCurrencies.size >= 2)
    }

    @Test
    fun testSanitizeNumberInput() {
        assertEquals("", CurrencyConverterCalculator.sanitizeNumberInput(""))
        assertEquals("", CurrencyConverterCalculator.sanitizeNumberInput("   abc  "))
        assertEquals("0.", CurrencyConverterCalculator.sanitizeNumberInput("."))
        assertEquals("0.5", CurrencyConverterCalculator.sanitizeNumberInput(".5"))
        assertEquals("0", CurrencyConverterCalculator.sanitizeNumberInput("0"))
        assertEquals("0", CurrencyConverterCalculator.sanitizeNumberInput("00"))
        assertEquals("5", CurrencyConverterCalculator.sanitizeNumberInput("05"))
        assertEquals("5", CurrencyConverterCalculator.sanitizeNumberInput("005"))
        assertEquals("0.", CurrencyConverterCalculator.sanitizeNumberInput("0."))
        assertEquals("0.", CurrencyConverterCalculator.sanitizeNumberInput("00."))
        assertEquals("0.5", CurrencyConverterCalculator.sanitizeNumberInput("00.5"))
        assertEquals("0.05", CurrencyConverterCalculator.sanitizeNumberInput("0.05"))
        assertEquals("100.50", CurrencyConverterCalculator.sanitizeNumberInput("100.50"))
        assertEquals("12.3456", CurrencyConverterCalculator.sanitizeNumberInput("12.34.56"))
        assertEquals("123456.78", CurrencyConverterCalculator.sanitizeNumberInput("123,456.78"))
        assertEquals("123456789012345", CurrencyConverterCalculator.sanitizeNumberInput("123456789012345678"))
    }

    @Test
    fun testMissingRatesDoNotFallbackToOne() {
        val rates = mapOf("USD" to 1.0, "CNY" to 7.0, "ZERO" to 0.0)
        assertEquals(
            CurrencyConverterCalculator.MISSING_RATE_DISPLAY,
            CurrencyConverterCalculator.convertAndFormatRow("100", "CNY", "XYZ", rates, isTargetMetal = false)
        )
        assertEquals(
            CurrencyConverterCalculator.MISSING_RATE_DISPLAY,
            CurrencyConverterCalculator.convertAndFormatRow("100", "XYZ", "USD", rates, isTargetMetal = false)
        )
        assertEquals(
            CurrencyConverterCalculator.MISSING_RATE_DISPLAY,
            CurrencyConverterCalculator.convertAndFormatRow("100", "CNY", "ZERO", rates, isTargetMetal = false)
        )
        assertEquals(
            "",
            CurrencyConverterCalculator.buildUnitRateText("CNY", "XYZ", rates, isTargetMetal = false, isZh = true)
        )
    }

    @Test
    fun testConvertInputForSwitchStripsTrailingZerosAndPreservesEmpty() {
        val rates = mapOf("USD" to 1.0, "CNY" to 7.0, "EUR" to 0.9)
        assertEquals("", CurrencyConverterCalculator.convertInputForSwitch("", "CNY", "USD", rates))
        assertEquals("100", CurrencyConverterCalculator.convertInputForSwitch("700", "CNY", "USD", rates))
        assertEquals("90", CurrencyConverterCalculator.convertInputForSwitch("100", "USD", "EUR", rates))
        assertEquals("0", CurrencyConverterCalculator.convertInputForSwitch("0", "CNY", "USD", rates))
        assertEquals("", CurrencyConverterCalculator.convertInputForSwitch("100", "CNY", "MISSING", rates))
    }

    @Test
    fun testTinyUnitRatesPreserveSignificantDigits() {
        val rates = mapOf(
            "USD" to 1.0,
            "KRW" to 1365.29,
            "VND" to 25400.0
        )
        val krwToUsd = CurrencyConverterCalculator.buildUnitRateText("KRW", "USD", rates, isTargetMetal = false, isZh = false)
        assertEquals("1 KRW ≈ 0.0007324 USD", krwToUsd)

        val vndToUsd = CurrencyConverterCalculator.buildUnitRateText("VND", "USD", rates, isTargetMetal = false, isZh = false)
        assertEquals("1 VND ≈ 0.00003937 USD", vndToUsd)
    }

    @Test
    fun testRemoveActiveCurrencyConvertsAmount() = runBlocking {
        val dao = FakeToolStorageDao()
        val repository = CurrencyConverterRepository(dao)
        repository.setData(
            CurrencyConverterData(
                selectedCurrencies = listOf("CNY", "USD", "EUR"),
                rates = mapOf("USD" to 1.0, "CNY" to 7.0, "EUR" to 0.9),
                activeCurrencyCode = "CNY",
                activeAmountText = "700"
            )
        )

        val updated = repository.removeCurrency("CNY")
        assertEquals(listOf("USD", "EUR"), updated.selectedCurrencies)
        assertEquals("USD", updated.activeCurrencyCode)
        assertEquals("100", updated.activeAmountText)
    }

    @Test
    fun testRemoveInactiveCurrencyPreservesActiveInput() = runBlocking {
        val dao = FakeToolStorageDao()
        val repository = CurrencyConverterRepository(dao)
        repository.setData(
            CurrencyConverterData(
                selectedCurrencies = listOf("CNY", "USD", "EUR"),
                rates = mapOf("USD" to 1.0, "CNY" to 7.0, "EUR" to 0.9),
                activeCurrencyCode = "CNY",
                activeAmountText = "100"
            )
        )

        val updated = repository.removeCurrency("EUR", currentActiveCode = "CNY", currentActiveAmountText = "250")
        assertEquals(listOf("CNY", "USD"), updated.selectedCurrencies)
        assertEquals("CNY", updated.activeCurrencyCode)
        assertEquals("250", updated.activeAmountText)
    }
}
