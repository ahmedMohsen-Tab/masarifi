package com.personalfinance.tracker.domain.util

import java.math.BigInteger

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
     * Cleans live keyboard input for amount + simple inline math expressions (e.g. "45+30*2").
     */
    fun sanitizeAmountOrExpressionInput(rawInput: String): String {
        val sb = StringBuilder(rawInput.length)
        var lastWasOp = true
        var seenDotInCurrentNumber = false
        var wholeDigits = 0
        var decimalDigits = 0

        for (rawCh in rawInput) {
            val ch = when (rawCh) {
                '×', 'x', 'X' -> '*'
                '÷' -> '/'
                '−' -> '-'
                else -> rawCh
            }
            when {
                ch.isDigit() -> {
                    if (!seenDotInCurrentNumber && wholeDigits < MAX_WHOLE_DIGITS) {
                        sb.append(ch)
                        wholeDigits++
                        lastWasOp = false
                    } else if (seenDotInCurrentNumber && decimalDigits < MAX_DECIMAL_DIGITS) {
                        sb.append(ch)
                        decimalDigits++
                        lastWasOp = false
                    }
                }
                ch == '.' && !seenDotInCurrentNumber -> {
                    seenDotInCurrentNumber = true
                    sb.append(ch)
                    lastWasOp = false
                }
                ch == '+' || ch == '-' || ch == '*' || ch == '/' -> {
                    if (!lastWasOp && sb.length < 48) {
                        sb.append(ch)
                        lastWasOp = true
                        seenDotInCurrentNumber = false
                        wholeDigits = 0
                        decimalDigits = 0
                    } else if (sb.isNotEmpty() && lastWasOp) {
                        // Replace trailing operator when user changes their mind
                        sb.setCharAt(sb.length - 1, ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    /**
     * Returns true when the input contains a math operator (+, -, *, /).
     */
    fun hasMathOperator(input: String): Boolean {
        return input.any { it == '+' || it == '-' || it == '*' || it == '/' }
    }

    /**
     * Evaluates either a plain amount ("125.50") or an arithmetic expression ("45+30*2", "300/3")
     * using exact BigInteger minor-unit math (zero Float/Double). Returns null if malformed,
     * divide-by-zero, <= 0, or overflows Long.
     */
    fun evaluateAmountExpressionToMinorUnits(rawInput: String): Long? {
        val trimmed = rawInput.trim().replace(",", "").replace(" ", "")
        if (trimmed.isEmpty()) return null
        if (!hasMathOperator(trimmed)) return parseToMinorUnits(trimmed)

        val numbers = mutableListOf<BigInteger>()
        val ops = mutableListOf<Char>()
        val token = StringBuilder()

        for (ch in trimmed) {
            if (ch == '+' || ch == '-' || ch == '*' || ch == '/') {
                if (token.isEmpty()) return null
                val parsed = parseToMinorUnits(token.toString()) ?: return null
                numbers.add(BigInteger.valueOf(parsed))
                ops.add(ch)
                token.setLength(0)
            } else {
                token.append(ch)
            }
        }
        if (token.isEmpty()) return null
        val lastNum = parseToMinorUnits(token.toString()) ?: return null
        numbers.add(BigInteger.valueOf(lastNum))

        if (numbers.size != ops.size + 1) return null

        val scale = BigInteger.valueOf(MINOR_UNITS_PER_MAJOR)
        val halfScale = BigInteger.valueOf(MINOR_UNITS_PER_MAJOR / 2L)

        // First pass: * and /
        val reducedNums = mutableListOf(numbers[0])
        val reducedOps = mutableListOf<Char>()
        for (i in ops.indices) {
            val op = ops[i]
            val rhs = numbers[i + 1]
            when (op) {
                '*' -> {
                    val lhs = reducedNums.removeAt(reducedNums.lastIndex)
                    val prod = lhs.multiply(rhs).add(halfScale).divide(scale)
                    reducedNums.add(prod)
                }
                '/' -> {
                    if (rhs == BigInteger.ZERO) return null
                    val lhs = reducedNums.removeAt(reducedNums.lastIndex)
                    val halfRhs = rhs.divide(BigInteger.valueOf(2L))
                    val quot = lhs.multiply(scale).add(halfRhs).divide(rhs)
                    reducedNums.add(quot)
                }
                else -> {
                    reducedOps.add(op)
                    reducedNums.add(rhs)
                }
            }
        }

        // Second pass: + and -
        var acc = reducedNums[0]
        for (i in reducedOps.indices) {
            val rhs = reducedNums[i + 1]
            acc = if (reducedOps[i] == '+') acc.add(rhs) else acc.subtract(rhs)
        }

        if (acc <= BigInteger.ZERO) return null
        if (acc > BigInteger.valueOf(Long.MAX_VALUE)) return null
        return acc.toLong()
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
