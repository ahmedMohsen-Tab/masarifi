package com.personalfinance.tracker.domain

import com.personalfinance.tracker.domain.util.MoneyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatterTest {

    @Test
    fun sanitizeAmountInput_allowsOnlySingleDotAndTwoDecimals() {
        assertEquals("125.50", MoneyFormatter.sanitizeAmountInput("125.50"))
        assertEquals("125.50", MoneyFormatter.sanitizeAmountInput("125..509"))
        assertEquals("12.55", MoneyFormatter.sanitizeAmountInput("12..5.509"))
        assertEquals("1234567890.12", MoneyFormatter.sanitizeAmountInput("1234567890999.1234"))
        assertEquals("42", MoneyFormatter.sanitizeAmountInput("-42abc"))
    }

    @Test
    fun parseToMinorUnits_handlesValidDecimalsExactly() {
        assertEquals(0L, MoneyFormatter.parseToMinorUnits("0"))
        assertEquals(0L, MoneyFormatter.parseToMinorUnits("0.00"))
        assertEquals(50L, MoneyFormatter.parseToMinorUnits(".5"))
        assertEquals(75L, MoneyFormatter.parseToMinorUnits(".75"))
        assertEquals(12500L, MoneyFormatter.parseToMinorUnits("125"))
        assertEquals(12550L, MoneyFormatter.parseToMinorUnits("125.5"))
        assertEquals(12550L, MoneyFormatter.parseToMinorUnits("125.50"))
        assertEquals(125099L, MoneyFormatter.parseToMinorUnits("1,250.99"))
        assertEquals(99999999999L, MoneyFormatter.parseToMinorUnits("999999999.99"))
    }

    @Test
    fun parseToMinorUnits_rejectsInvalidOrUnsupportedInputs() {
        assertNull(MoneyFormatter.parseToMinorUnits(""))
        assertNull(MoneyFormatter.parseToMinorUnits("   "))
        assertNull(MoneyFormatter.parseToMinorUnits("-10.00"))
        assertNull(MoneyFormatter.parseToMinorUnits("10.123"))
        assertNull(MoneyFormatter.parseToMinorUnits("10.5.2"))
        assertNull(MoneyFormatter.parseToMinorUnits("abc"))
        assertNull(MoneyFormatter.parseToMinorUnits("99999999999999999999"))
    }

    @Test
    fun format_displaysExactEgpWithSeparatorsAndSigns() {
        assertEquals("EGP 0.00", MoneyFormatter.format(0L))
        assertEquals("EGP 0.05", MoneyFormatter.format(5L))
        assertEquals("EGP 125.50", MoneyFormatter.format(12550L))
        assertEquals("EGP 1,250,000.75", MoneyFormatter.format(125000075L))
        assertEquals("-EGP 45.25", MoneyFormatter.format(-4525L))
        assertEquals("+EGP 500.00", MoneyFormatter.format(50000L, showPlusSign = true))
        assertEquals("EGP 0.00", MoneyFormatter.format(0L, showPlusSign = true))
        assertEquals("USD 1,250.50", MoneyFormatter.format(125050L, currencyCode = "USD"))
        assertEquals("-EUR 45.00", MoneyFormatter.format(-4500L, currencyCode = "EUR"))
        assertEquals("+SAR 99.95", MoneyFormatter.format(9995L, showPlusSign = true, currencyCode = "SAR"))
        assertEquals("EGP •••••", MoneyFormatter.format(125050L, masked = true))
        assertEquals("USD •••••", MoneyFormatter.format(-4500L, currencyCode = "USD", masked = true))
        assertEquals("•••••", MoneyFormatter.formatNumberOnly(125050L, masked = true))
    }

    @Test
    fun formatPlainDecimal_producesExactDecimalAndHandlesLongMinValue() {
        assertEquals("0.00", MoneyFormatter.formatPlainDecimal(0L))
        assertEquals("1250.50", MoneyFormatter.formatPlainDecimal(125050L))
        assertEquals("-45.05", MoneyFormatter.formatPlainDecimal(-4505L))
        assertEquals("-92233720368547758.08", MoneyFormatter.formatPlainDecimal(Long.MIN_VALUE))
        assertEquals("1,250.50", MoneyFormatter.formatNumberOnly(125050L))
    }

    @Test
    fun evaluateAmountExpression_computesExactMinorUnitsWithPrecedence() {
        assertEquals(9_000L, MoneyFormatter.evaluateAmountExpressionToMinorUnits("45+30+15"))
        assertEquals(10_500L, MoneyFormatter.evaluateAmountExpressionToMinorUnits("45+30*2"))
        assertEquals(10_000L, MoneyFormatter.evaluateAmountExpressionToMinorUnits("300/3"))
        assertEquals(3_333L, MoneyFormatter.evaluateAmountExpressionToMinorUnits("100/3"))
        assertEquals(24_100L, MoneyFormatter.evaluateAmountExpressionToMinorUnits("120.50*2"))
        assertEquals(7_450L, MoneyFormatter.evaluateAmountExpressionToMinorUnits("100-25.50"))
        assertNull(MoneyFormatter.evaluateAmountExpressionToMinorUnits("100/0"))
        assertNull(MoneyFormatter.evaluateAmountExpressionToMinorUnits("50-100"))
        assertNull(MoneyFormatter.evaluateAmountExpressionToMinorUnits("45+"))
        assertEquals("45+30*2", MoneyFormatter.sanitizeAmountOrExpressionInput("45+30×2"))
        assertEquals("45-10", MoneyFormatter.sanitizeAmountOrExpressionInput("45+-10"))
    }
}
