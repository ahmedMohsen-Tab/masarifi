package com.personalfinance.tracker.domain.util

/**
 * Exact integer money helper using minor units (piasters for EGP: 1 EGP = 100 piasters).
 * Never uses Float or Double for parsing, storage, or formatting.
 */
object MoneyFormatter {
    const val CURRENCY_CODE = "EGP"
    const val MINOR_UNITS_PER_MAJOR = 100L
    private const val MAX_WHOLE_DIGITS = 10
    private const val MAX_DECIMAL_DIGITS = 2

    private val VALID_INPUT_REGEX = Regex("^(\\d+(\\.\\d{0,2})?|\\.\\d{1,2})$")

    /**
     * Cleans live keyboard input so the user can enter digits and at most one decimal point,
     * up to 10 whole digits and 2 fractional digits.
     */
    fun sanitizeAmountInput(rawInput: String): String {
        val sb = StringBuilder(rawInput.length)
        var seenDot = false
        var wholeDigits = 0
        var decimalDigits = 0

        for (ch in rawInput) {
            when {
                ch.isDigit() -> {
                    if (!seenDot && wholeDigits < MAX_WHOLE_DIGITS) {
                        sb.append(ch)
                        wholeDigits++
                    } else if (seenDot && decimalDigits < MAX_DECIMAL_DIGITS) {
                        sb.append(ch)
                        decimalDigits++
                    }
                }
                ch == '.' && !seenDot -> {
                    seenDot = true
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    /**
     * Parses a user-entered decimal string (e.g. "125.50", "1,250.5", "40") into exact minor units.
     * Returns null if the input is empty, negative, malformed, has more than 2 decimal places,
     * or overflows Long.
     */
    fun parseToMinorUnits(rawInput: String): Long? {
        val cleaned = rawInput.trim().replace(",", "")
        if (cleaned.isEmpty() || !VALID_INPUT_REGEX.matches(cleaned)) {
            return null
        }

        val parts = cleaned.split('.')
        val wholeStr = parts[0].ifEmpty { "0" }
        val fractionStr = parts.getOrElse(1) { "" }.padEnd(2, '0')

        return try {
            val whole = wholeStr.toLong()
            val fraction = fractionStr.toLong()
            val wholeMinor = Math.multiplyExact(whole, MINOR_UNITS_PER_MAJOR)
            Math.addExact(wholeMinor, fraction)
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Formats exact minor units into a display currency string, e.g. "EGP 1,250.50" or "-USD 45.00".
     * When [masked] is true, hides the digits as "$currencyCode •••••".
     */
    fun format(
        minorUnits: Long,
        showPlusSign: Boolean = false,
        currencyCode: String = CURRENCY_CODE,
        masked: Boolean = false
    ): String {
        if (masked) return "$currencyCode •••••"

        val isNegative = minorUnits < 0L
        val (absMajor, absMinor) = splitAbsoluteMajorMinor(minorUnits)

        val wholeFormatted = formatWithCommas(absMajor)
        val minorFormatted = absMinor.toString().padStart(2, '0')
        val prefix = when {
            isNegative -> "-$currencyCode "
            showPlusSign && minorUnits > 0L -> "+$currencyCode "
            else -> "$currencyCode "
        }
        return "$prefix$wholeFormatted.$minorFormatted"
    }

    /**
     * Formats exact minor units with comma separators but no currency prefix (e.g. "1,250.50").
     */
    fun formatNumberOnly(minorUnits: Long, masked: Boolean = false): String {
        if (masked) return "•••••"
        val isNegative = minorUnits < 0L
        val (absMajor, absMinor) = splitAbsoluteMajorMinor(minorUnits)
        val sign = if (isNegative) "-" else ""
        return "$sign${formatWithCommas(absMajor)}.${absMinor.toString().padStart(2, '0')}"
    }

    /**
     * Formats exact minor units into a plain decimal string (e.g. "1250.50" or "-45.00")
     * suitable for text inputs and CSV exports.
     */
    fun formatPlainDecimal(minorUnits: Long): String {
        val isNegative = minorUnits < 0L
        val (absMajor, absMinor) = splitAbsoluteMajorMinor(minorUnits)
        val sign = if (isNegative) "-" else ""
        return "$sign$absMajor.${absMinor.toString().padStart(2, '0')}"
    }

    private fun splitAbsoluteMajorMinor(minorUnits: Long): Pair<Long, Long> {
        return if (minorUnits == Long.MIN_VALUE) {
            Pair(Long.MAX_VALUE / MINOR_UNITS_PER_MAJOR, 8L)
        } else {
            val absVal = kotlin.math.abs(minorUnits)
            Pair(absVal / MINOR_UNITS_PER_MAJOR, absVal % MINOR_UNITS_PER_MAJOR)
        }
    }

    private fun formatWithCommas(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val sb = StringBuilder(digits.length + digits.length / 3)
        val firstGroupLen = digits.length % 3
        if (firstGroupLen > 0) {
            sb.append(digits, 0, firstGroupLen)
            if (digits.length > firstGroupLen) sb.append(',')
        }
        var index = firstGroupLen
        while (index < digits.length) {
            sb.append(digits, index, index + 3)
            index += 3
            if (index < digits.length) sb.append(',')
        }
        return sb.toString()
    }
}
