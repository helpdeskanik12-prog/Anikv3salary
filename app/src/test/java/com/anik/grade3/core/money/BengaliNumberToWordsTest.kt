package com.anik.grade3.core.money

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class BengaliNumberToWordsTest {

    @Test
    fun zeroAmount_returnsZeroTaka() {
        assertEquals("শূন্য টাকা মাত্র", BengaliNumberToWords.toTakaWords(BigDecimal.ZERO))
    }

    @Test
    fun december2026NetPay_convertsAccurately() {
        assertEquals(
            "আট হাজার একষট্টি টাকা পঁচানব্বই পয়সা মাত্র",
            BengaliNumberToWords.toTakaWords(BigDecimal("8061.95"))
        )
    }

    @Test
    fun exactWholeAmount_omitsPoisha() {
        assertEquals(
            "উনিশ হাজার দশ টাকা মাত্র",
            BengaliNumberToWords.toTakaWords(BigDecimal("19010.00"))
        )
    }

    @Test
    fun negativeAmount_prefixesNegativeWord() {
        assertEquals(
            "ঋণাত্মক আটান্ন টাকা বিশ পয়সা মাত্র",
            BengaliNumberToWords.toTakaWords(BigDecimal("-58.20"))
        )
    }

    @Test
    fun lakhAmount_convertsProperly() {
        assertEquals(
            "এক লক্ষ পঁচিশ হাজার তিন শত টাকা পঞ্চাশ পয়সা মাত্র",
            BengaliNumberToWords.toTakaWords(BigDecimal("125300.50"))
        )
    }
}
