package com.anik.grade3.domain.model

import com.anik.grade3.domain.calculator.SalaryCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.math.BigDecimal

class WageTableTest {

    private fun assertMoney(expected: String, actual: BigDecimal, msg: String = "") {
        assertEquals(msg, BigDecimal(expected), SalaryCalculator.roundForDisplay(actual))
    }

    @Test
    fun finalGazette2026_allFourWorkerGradesMatchOfficialGazette() {
        val gazette = WageTableVersion.finalGazette2026()
        assertFalse("Final gazette must not be marked DRAFT", gazette.isDraft)
        assertEquals(WageTableStatus.FINAL, gazette.status)
        assertEquals("2026-12-01", gazette.effectiveDate)
        assertEquals(4, gazette.grades.size)

        val g1 = gazette.findGrade(1)!!
        assertMoney("12180.00", g1.basic, "g1 basic")
        assertMoney("6090.00", g1.houseRent, "g1 house")
        assertMoney("21500.00", g1.gross, "g1 gross")
        assertMoney("117.12", g1.otRatePerHour, "g1 ot")

        val g2 = gazette.findGrade(2)!!
        assertMoney("11180.00", g2.basic, "g2 basic")
        assertMoney("5590.00", g2.houseRent, "g2 house")
        assertMoney("20000.00", g2.gross, "g2 gross")
        assertMoney("107.50", g2.otRatePerHour, "g2 ot")

        val g3 = gazette.findGrade(3)!!
        assertMoney("10648.00", g3.basic, "g3 basic")
        assertMoney("5324.00", g3.houseRent, "g3 house")
        assertMoney("19202.00", g3.gross, "g3 gross")
        assertMoney("102.38", g3.otRatePerHour, "g3 ot")

        val g4 = gazette.findGrade(4)!!
        assertMoney("9180.00", g4.basic, "g4 basic")
        assertMoney("4590.00", g4.houseRent, "g4 house")
        assertMoney("17000.00", g4.gross, "g4 gross")
        assertMoney("88.27", g4.otRatePerHour, "g4 ot")
    }

    @Test
    fun finalGazette2026Staff_allFourStaffGradesMatchScheduleKha() {
        val staff = WageTableVersion.finalGazette2026Staff()
        assertFalse(staff.isDraft)
        assertMoney("26300.00", staff.findGrade(1)!!.gross, "staff g1 gross")
        assertMoney("22010.00", staff.findGrade(2)!!.gross, "staff g2 gross")
        assertMoney("21005.00", staff.findGrade(3)!!.gross, "staff g3 gross")
        assertMoney("17450.00", staff.findGrade(4)!!.gross, "staff g4 gross")
    }

    @Test
    fun minimumRaiseEstimate_usesMaxOfGradeGrossAndPreviousPlus2000() {
        assertMoney(
            "19202.00",
            WageTableVersion.estimateMinimumRaiseGross(BigDecimal("19202"), BigDecimal("15000"))
        )
        assertMoney(
            "21010.00",
            WageTableVersion.estimateMinimumRaiseGross(BigDecimal("19202"), BigDecimal("19010"))
        )
    }

    @Test
    fun pfDisabled_setsPfToZeroInCalculator() {
        val rates = SalaryCalculator.computeRates(SalarySettings(pfEnabled = false))
        assertMoney("0.00", rates.pf, "pf must be 0 when disabled")
    }
}
