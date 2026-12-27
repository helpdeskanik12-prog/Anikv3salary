package com.anik.grade3.core.money

import com.anik.grade3.core.date.BengaliDateUtils
import com.anik.grade3.domain.calculator.SalaryCalculator
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object BengaliMoneyUtils {
    private val displayFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))

    fun formatPlain(amount: BigDecimal): String =
        SalaryCalculator.roundForDisplay(amount).toPlainString()

    fun formatTaka(amount: BigDecimal, bengaliDigits: Boolean = true): String {
        val rounded = SalaryCalculator.roundForDisplay(amount)
        val formatted = displayFormat.format(rounded)
        val digits = if (bengaliDigits) BengaliDateUtils.toBengaliDigits(formatted) else formatted
        return "৳ $digits"
    }

    fun formatHours(hours: BigDecimal, bengaliDigits: Boolean = true): String {
        val stripped = hours.stripTrailingZeros().toPlainString()
        val text = if (stripped == "-0") "0" else stripped
        return if (bengaliDigits) BengaliDateUtils.toBengaliDigits(text) else text
    }
}
