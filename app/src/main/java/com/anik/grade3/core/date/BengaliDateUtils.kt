package com.anik.grade3.core.date

object BengaliDateUtils {
    private val BENGALI_MONTHS = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private val BENGALI_DAYS_SHORT = listOf(
        "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি", "রবি"
    )

    fun monthName(month1To12: Int): String =
        BENGALI_MONTHS.getOrElse(month1To12 - 1) { "" }

    fun shortDayName(dayOfWeekIso1To7: Int): String =
        BENGALI_DAYS_SHORT.getOrElse(dayOfWeekIso1To7 - 1) { "" }

    fun toBengaliDigits(input: String): String = input
        .replace('0', '০')
        .replace('1', '১')
        .replace('2', '২')
        .replace('3', '৩')
        .replace('4', '৪')
        .replace('5', '৫')
        .replace('6', '৬')
        .replace('7', '৭')
        .replace('8', '৮')
        .replace('9', '৯')

    fun formatMonthYear(year: Int, month1To12: Int): String =
        "${monthName(month1To12)} ${toBengaliDigits(year.toString())}"
}
