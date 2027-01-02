package com.anik.grade3.domain.model

import com.anik.grade3.domain.calculator.SalaryCalculator
import java.math.BigDecimal
import java.math.MathContext

enum class WageTableStatus(val labelBn: String) {
    DRAFT("খসড়া"),
    FINAL("চূড়ান্ত")
}

data class GradeWageRow(
    val grade: Int,
    val labelBn: String,
    val basic: BigDecimal,
    val houseRentPercent: BigDecimal = BigDecimal("50"),
    val medical: BigDecimal = BigDecimal("1000"),
    val transport: BigDecimal = BigDecimal("730"),
    val food: BigDecimal = BigDecimal("1500")
) {
    private val mc = MathContext.DECIMAL128

    val houseRent: BigDecimal
        get() = basic.multiply(houseRentPercent, mc).divide(BigDecimal("100"), mc)

    val gross: BigDecimal
        get() = basic.add(houseRent, mc).add(medical, mc).add(transport, mc).add(food, mc)

    val otRatePerHour: BigDecimal
        get() = basic.divide(BigDecimal("208"), mc).multiply(BigDecimal("2"), mc)

    fun toSalarySettings(existing: SalarySettings = SalarySettings()): SalarySettings =
        existing.copy(
            basic = basic,
            houseRentPercent = houseRentPercent,
            medical = medical,
            transport = transport,
            food = food,
            baseHours = BigDecimal("208"),
            otMultiplier = BigDecimal("2")
        )
}

data class WageTableVersion(
    val id: String,
    val name: String,
    val effectiveDate: String,
    val status: WageTableStatus,
    val sourceNote: String,
    val grades: List<GradeWageRow>
) {
    val isDraft: Boolean get() = status == WageTableStatus.DRAFT

    fun findGrade(grade: Int): GradeWageRow? = grades.firstOrNull { it.grade == grade }

    companion object {
        val MINIMUM_RAISE_FLOOR = BigDecimal("2000")
        val ANNUAL_INCREMENT_PERCENT = BigDecimal("5")

        /**
         * Official FINAL Bangladesh Gazette (এস.আর.ও. নং ৪৫৬-আইন/২০২৬),
         * published 29 December 2026, effective 1 December 2026.
         * তফসিল 'ক' (শ্রমিক) — Monthly Minimum Wages for RMG Workers.
         * Educated/Probationer (শিক্ষানবিশ শ্রমিক, 3 months): Basic 6850, HR 3425, Medical 1000, Transport 730, Food 1500 = 13505.
         */
        fun finalGazette2026(): WageTableVersion = WageTableVersion(
            id = "gazette_2026_12_final",
            name = "চূড়ান্ত গেজেট ২০২৬ (তফসিল 'ক')",
            effectiveDate = "2026-12-01",
            status = WageTableStatus.FINAL,
            sourceNote = "বাংলাদেশ গেজেট (অতিরিক্ত), প্রকাশ: ২৯ ডিসেম্বর ২০২৬, এস.আর.ও. নং ৪৫৬-আইন/২০২৬, কার্যকর: ১ ডিসেম্বর ২০২৬। বার্ষিক ইনক্রিমেন্ট মূল মজুরির ৫%। শিক্ষানবিশ শ্রমিক (৩ মাস): ১৩,৫০৫ টাকা (মূল ৬,৮৫০)।",
            grades = listOf(
                GradeWageRow(
                    grade = 1,
                    labelBn = "গ্রেড ১",
                    basic = BigDecimal("12180"),
                    houseRentPercent = BigDecimal("50"),
                    medical = BigDecimal("1000"),
                    transport = BigDecimal("730"),
                    food = BigDecimal("1500")
                ),
                GradeWageRow(
                    grade = 2,
                    labelBn = "গ্রেড ২",
                    basic = BigDecimal("11180"),
                    houseRentPercent = BigDecimal("50"),
                    medical = BigDecimal("1000"),
                    transport = BigDecimal("730"),
                    food = BigDecimal("1500")
                ),
                GradeWageRow(
                    grade = 3,
                    labelBn = "গ্রেড ৩",
                    basic = BigDecimal("10648"),
                    houseRentPercent = BigDecimal("50"),
                    medical = BigDecimal("1000"),
                    transport = BigDecimal("730"),
                    food = BigDecimal("1500")
                ),
                GradeWageRow(
                    grade = 4,
                    labelBn = "গ্রেড ৪",
                    basic = BigDecimal("9180"),
                    houseRentPercent = BigDecimal("50"),
                    medical = BigDecimal("1000"),
                    transport = BigDecimal("730"),
                    food = BigDecimal("1500")
                )
            )
        )

        /**
         * Official FINAL Bangladesh Gazette (এস.আর.ও. নং ৪৫৬-আইন/২০২৬),
         * তফসিল 'খ' (কর্মচারী) — Monthly Minimum Wages for RMG Staff.
         */
        fun finalGazette2026Staff(): WageTableVersion = WageTableVersion(
            id = "gazette_2026_12_staff_final",
            name = "চূড়ান্ত গেজেট ২০২৬ (তফসিল 'খ' - কর্মচারী)",
            effectiveDate = "2026-12-01",
            status = WageTableStatus.FINAL,
            sourceNote = "বাংলাদেশ গেজেট (অতিরিক্ত), প্রকাশ: ২৯ ডিসেম্বর ২০২৬, এস.আর.ও. নং ৪৫৬-আইন/২০২৬। শিক্ষানবিশ কর্মচারী (৬ মাস): ১৩,৬১০ টাকা (মূল ৬,৯২০)।",
            grades = listOf(
                GradeWageRow(1, "গ্রেড ১", BigDecimal("15380")),
                GradeWageRow(2, "গ্রেড ২", BigDecimal("12520")),
                GradeWageRow(3, "গ্রেড ৩", BigDecimal("11850")),
                GradeWageRow(4, "গ্রেড ৪", BigDecimal("9480"))
            )
        )

        /**
         * Backwards-compatible alias pointing to the official FINAL 2026 gazette.
         */
        fun draft2026(): WageTableVersion = finalGazette2026()

        /**
         * Estimates minimum new gross under clause 4 (2000 BDT raise guarantee):
         * newGross = max(gradeGross, previousGross + 2000).
         * Does NOT invent a basic split; user must enter real basic from pay slip.
         */
        fun estimateMinimumRaiseGross(gradeGross: BigDecimal, previousGross: BigDecimal): BigDecimal {
            val raised = previousGross.max(BigDecimal.ZERO).add(MINIMUM_RAISE_FLOOR)
            return if (gradeGross >= raised) gradeGross else raised
        }

        fun formatRate2(amount: BigDecimal): String =
            SalaryCalculator.roundForDisplay(amount).toPlainString()
    }
}
