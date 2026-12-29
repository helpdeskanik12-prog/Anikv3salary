package com.anik.grade3.core.money

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Converts a monetary amount into natural Bengali words (e.g., "আট হাজার একষট্টি টাকা পঁচানব্বই পয়সা মাত্র").
 * Pure Kotlin, zero Android imports.
 */
object BengaliNumberToWords {

    private val UNITS = arrayOf(
        "", "এক", "দুই", "তিন", "চার", "পাঁচ", "ছয়", "সাত", "আট", "নয়",
        "দশ", "এগারো", "বারো", "তেরো", "চৌদ্দ", "পনেরো", "ষোলো", "সতেরো", "আঠারো", "উনিশ",
        "বিশ", "একুশ", "বাইশ", "তেইশ", "চব্বিশ", "পঁচিশ", "ছাব্বিশ", "সাতাশ", "আটাশ", "উনত্রিশ",
        "ত্রিশ", "একত্রিশ", "বত্রিশ", "তেত্রিশ", "চৌত্রিশ", "পঁয়ত্রিশ", "ছত্রিশ", "সাঁইত্রিশ", "আটত্রিশ", "উনচল্লিশ",
        "চল্লিশ", "একচল্লিশ", "বিয়াল্লিশ", "তেতাল্লিশ", "চুয়াল্লিশ", "পঁয়তাল্লিশ", "ছেচল্লিশ", "সাতচল্লিশ", "আটচল্লিশ", "উনপঞ্চাশ",
        "পঞ্চাশ", "একান্ন", "বায়ান্ন", "তিপ্পান্ন", "চুয়ান্ন", "পঞ্চান্ন", "ছাপ্পান্ন", "সাতান্ন", "আটান্ন", "উনষাট",
        "ষাট", "একষট্টি", "বাষট্টি", "তেষট্টি", "চৌষট্টি", "পঁয়ষট্টি", "ছেষট্টি", "সাতষট্টি", "আটষট্টি", "উনসত্তর",
        "সত্তর", "একাত্তর", "বাহাত্তর", "তিয়াত্তর", "চুয়াত্তর", "পঁচাত্তর", "ছিয়াত্তর", "সাতাত্তর", "আটাত্তর", "উনাশি",
        "আশি", "একাশি", "বিরাশি", "তিরাশি", "চুরাশি", "পঁচাশি", "ছিয়াশি", "সাতাশি", "আটাশি", "উননব্বই",
        "নব্বই", "একানব্বই", "বিরানব্বই", "তিরানব্বই", "চুরানব্বই", "পঁচানব্বই", "ছিয়ানব্বই", "সাতানব্বই", "আটানব্বই", "নিরানব্বই"
    )

    fun toTakaWords(amount: BigDecimal): String {
        val rounded = amount.setScale(2, RoundingMode.HALF_UP)
        val isNegative = rounded < BigDecimal.ZERO
        val abs = rounded.abs()
        val taka = abs.toLong()
        val poisha = abs.subtract(BigDecimal.valueOf(taka))
            .multiply(BigDecimal("100"))
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()

        val parts = mutableListOf<String>()
        if (isNegative) parts.add("ঋণাত্মক")

        if (taka == 0L && poisha == 0) {
            return "শূন্য টাকা মাত্র"
        }

        if (taka > 0L) {
            parts.add(convertInteger(taka))
            parts.add("টাকা")
        }
        if (poisha > 0) {
            parts.add(UNITS[poisha.coerceIn(0, 99)])
            parts.add("পয়সা")
        }
        parts.add("মাত্র")
        return parts.joinToString(" ")
    }

    private fun convertInteger(number: Long): String {
        if (number == 0L) return "শূন্য"
        var n = number
        val chunks = mutableListOf<String>()

        val crore = n / 10_000_000L
        if (crore > 0) {
            chunks.add("${convertInteger(crore)} কোটি")
            n %= 10_000_000L
        }

        val lakh = (n / 100_000L).toInt()
        if (lakh > 0) {
            chunks.add("${UNITS[lakh]} লক্ষ")
            n %= 100_000L
        }

        val thousand = (n / 1_000L).toInt()
        if (thousand > 0) {
            chunks.add("${UNITS[thousand]} হাজার")
            n %= 1_000L
        }

        val hundred = (n / 100L).toInt()
        if (hundred > 0) {
            chunks.add("${UNITS[hundred]} শত")
            n %= 100L
        }

        val remainder = n.toInt()
        if (remainder > 0) {
            chunks.add(UNITS[remainder])
        }

        return chunks.joinToString(" ")
    }
}
