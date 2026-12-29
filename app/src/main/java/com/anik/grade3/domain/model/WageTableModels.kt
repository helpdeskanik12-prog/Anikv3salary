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

        /**
         * Draft Minimum Wage Board 2026 recommendations (not final gazette).
         * Figures come from news reports of "খসড়া সুপারিশ ২০২৬" published 12 December 2026.
         */
        fun draft2026(): WageTableVersion = WageTableVersion(
            id = "draft_2026_12",
            name = "খসড়া সুপারিশ ২০২৬",
            effectiveDate = "2026-12-01",
            status = WageTableStatus.DRAFT,
            sourceNote = "নিম্নতম মজুরি বোর্ডের খসড়া সুপারিশ ২০২৬ (প্রকাশ: ১২ ডিসেম্বর ২০২৬, প্রস্তাবিত কার্যকর: ১ ডিসেম্বর ২০২৬)। এটি চূড়ান্ত গেজেট নয়।",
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
         * Estimates minimum new gross under the draft 2000 BDT raise guarantee:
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
