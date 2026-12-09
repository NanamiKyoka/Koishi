package com.nanami.koishi.feature.tools.currency_converter.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object CurrencyConverterCalculator {

    private const val MAX_INPUT_LENGTH = 15
    private const val MAX_DYNAMIC_DECIMALS = 10
    private const val SMALL_VALUE_SIG_FIGS = 4
    const val MISSING_RATE_DISPLAY = "--"

    private val ONE_HUNDRED = BigDecimal("100")
    private val ZERO_POINT_ZERO_ONE = BigDecimal("0.01")

    fun sanitizeNumberInput(input: String): String {
        val filtered = buildString {
            var hasDot = false
            for (char in input) {
                if (char in '0'..'9') {
                    append(char)
                } else if (char == '.' && !hasDot) {
                    append(char)
                    hasDot = true
                }
            }
        }
        if (filtered.isEmpty()) return ""

        val normalized = if (filtered.startsWith('.')) {
            "0$filtered"
        } else {
            val dotIndex = filtered.indexOf('.')
            val intPart = if (dotIndex >= 0) filtered.substring(0, dotIndex) else filtered
            val fracPart = if (dotIndex >= 0) filtered.substring(dotIndex) else ""
            val trimmedInt = intPart.trimStart('0').ifEmpty { "0" }
            trimmedInt + fracPart
        }

        return if (normalized.length > MAX_INPUT_LENGTH) {
            normalized.take(MAX_INPUT_LENGTH)
        } else {
            normalized
        }
    }

    fun parseAmountOrZero(input: String): BigDecimal {
        val trimmed = input.trim().trimEnd('.')
        if (trimmed.isEmpty()) return BigDecimal.ZERO
        return try {
            BigDecimal(trimmed)
        } catch (_: NumberFormatException) {
            BigDecimal.ZERO
        }
    }

    fun validRateOrNull(rates: Map<String, Double>, code: String): BigDecimal? {
        val raw = rates[code] ?: rates.entries.firstOrNull { it.key.equals(code, ignoreCase = true) }?.value
        if (raw == null || !raw.isFinite() || raw <= 0.0) return null
        return BigDecimal.valueOf(raw)
    }

    fun convertAmount(
        amount: BigDecimal,
        fromRate: BigDecimal,
        toRate: BigDecimal
    ): BigDecimal? {
        if (fromRate <= BigDecimal.ZERO || toRate <= BigDecimal.ZERO) return null
        return amount.multiply(toRate).divide(fromRate, MathContext.DECIMAL128)
    }

    fun convertAndFormatRow(
        activeInput: String,
        activeCode: String,
        targetCode: String,
        rates: Map<String, Double>,
        isTargetMetal: Boolean
    ): String {
        val activeRate = validRateOrNull(rates, activeCode) ?: return MISSING_RATE_DISPLAY
        val targetRate = validRateOrNull(rates, targetCode) ?: return MISSING_RATE_DISPLAY
        val amount = parseAmountOrZero(activeInput)
        val converted = convertAmount(amount, activeRate, targetRate) ?: return MISSING_RATE_DISPLAY
        return formatAmount(converted, isTargetMetal)
    }

    fun convertInputForSwitch(
        currentInput: String,
        fromCode: String,
        toCode: String,
        rates: Map<String, Double>
    ): String {
        if (currentInput.isBlank()) return ""
        val fromRate = validRateOrNull(rates, fromCode) ?: return ""
        val toRate = validRateOrNull(rates, toCode) ?: return ""
        val amount = parseAmountOrZero(currentInput)
        val converted = convertAmount(amount, fromRate, toRate) ?: return ""
        return formatForEditableInput(converted, CurrencyConstants.isMetal(toCode))
    }

    fun formatForEditableInput(amount: BigDecimal, isMetal: Boolean): String {
        if (amount.compareTo(BigDecimal.ZERO) == 0) return "0"
        val maxDecimals = resolveMaxDecimals(amount.abs(), isMetal)
        val rounded = amount.setScale(maxDecimals, RoundingMode.HALF_UP)
        if (rounded.compareTo(BigDecimal.ZERO) == 0) return "0"
        val plain = rounded.stripTrailingZeros().toPlainString()
        if (plain.length <= MAX_INPUT_LENGTH) return plain
        val dotIndex = plain.indexOf('.')
        if (dotIndex < 0) return plain
        if (dotIndex >= MAX_INPUT_LENGTH - 1) return plain.substring(0, dotIndex)
        return plain.substring(0, MAX_INPUT_LENGTH).trimEnd('0').trimEnd('.')
    }

    fun formatAmount(amount: BigDecimal, isMetal: Boolean): String {
        if (amount.compareTo(BigDecimal.ZERO) == 0) return "0"
        val absAmount = amount.abs()
        val maxDecimals = resolveMaxDecimals(absAmount, isMetal)
        val rounded = amount.setScale(maxDecimals, RoundingMode.HALF_UP)
        if (rounded.compareTo(BigDecimal.ZERO) == 0) return "0"

        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val pattern = if (absAmount >= BigDecimal.ONE) "#,##0.00" else "0.0000"
        val df = DecimalFormat(pattern, symbols).apply {
            maximumFractionDigits = maxDecimals
            minimumFractionDigits = if (absAmount >= BigDecimal.ONE) 2 else 4
        }
        return df.format(rounded)
    }

    fun buildUnitRateText(
        activeCode: String,
        targetCode: String,
        rates: Map<String, Double>,
        isTargetMetal: Boolean,
        isZh: Boolean
    ): String {
        if (activeCode.equals(targetCode, ignoreCase = true)) return ""
        val activeRate = validRateOrNull(rates, activeCode) ?: return ""
        val targetRate = validRateOrNull(rates, targetCode) ?: return ""

        return if (isTargetMetal) {
            val pricePerOunce = activeRate.divide(targetRate, MathContext.DECIMAL128)
            val formatted = formatAmount(pricePerOunce, isMetal = false)
            val unitName = if (isZh) "盎司" else "oz t"
            "1 $unitName ≈ $formatted $activeCode"
        } else {
            val unitRatio = targetRate.divide(activeRate, MathContext.DECIMAL128)
            val formatted = formatAmount(unitRatio, isMetal = false)
            "1 $activeCode ≈ $formatted $targetCode"
        }
    }

    private fun resolveMaxDecimals(absAmount: BigDecimal, isMetal: Boolean): Int {
        if (absAmount.compareTo(BigDecimal.ZERO) == 0) return 0
        if (absAmount < ZERO_POINT_ZERO_ONE) {
            val normalized = absAmount.stripTrailingZeros()
            val firstNonZeroDecimalPos = (normalized.scale() - normalized.precision() + 1).coerceAtLeast(1)
            val baseMin = if (isMetal) 6 else 4
            return maxOf(baseMin, firstNonZeroDecimalPos + SMALL_VALUE_SIG_FIGS - 1)
                .coerceAtMost(MAX_DYNAMIC_DECIMALS)
        }
        return when {
            isMetal -> 6
            absAmount >= ONE_HUNDRED -> 2
            else -> 4
        }
    }
}
