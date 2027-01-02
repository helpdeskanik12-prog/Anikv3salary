package com.anik.grade3.domain.calculator

import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.DailyAttendanceInput
import com.anik.grade3.domain.model.MonthlyAdjustments
import com.anik.grade3.domain.model.SalarySettings
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class SalaryCalculatorTest {

    private fun assertMoney(expected: String, actual: BigDecimal, message: String = "") {
        assertEquals(
            message,
            BigDecimal(expected),
            SalaryCalculator.roundForDisplay(actual)
        )
    }

    @Test
    fun defaultDerivedRates_matchExcel() {
        val rates = SalaryCalculator.computeRates(SalarySettings())
        assertMoney("5520.00", rates.houseRent, "houseRent")
        assertMoney("19010.00", rates.gross, "gross")
        assertMoney("731.15", rates.dayRate, "dayRate")
        assertMoney("106.15", rates.otRate, "otRate")
        assertMoney("368.00", rates.absentDeduction, "absentDeduction")
        assertMoney("368.00", rates.perWageDay, "perWageDay")
        assertMoney("883.20", rates.pf, "pf")
        assertMoney("0.00", rates.tax, "tax")
    }

    @Test
    fun december2026_mandatoryExcelParityTest() {
        val entries = listOf(
            DailyAttendanceInput(1, AttendanceStatus.WORKED, otHours = BigDecimal("3")),
            DailyAttendanceInput(2, AttendanceStatus.WORKED, otHours = BigDecimal("4")),
            DailyAttendanceInput(3, AttendanceStatus.WORKED, otHours = BigDecimal("4")),
            DailyAttendanceInput(4, AttendanceStatus.WORKED, otHours = BigDecimal("2")),
            DailyAttendanceInput(5, AttendanceStatus.COMPENSATORY_DUTY),
            DailyAttendanceInput(6, AttendanceStatus.WORKED, otHours = BigDecimal("3"), nightDuty = true, tiffin = true),
            DailyAttendanceInput(7, AttendanceStatus.WORKED, otHours = BigDecimal("3"), nightDuty = true, tiffin = true),
            DailyAttendanceInput(11, AttendanceStatus.WEEKLY_OFF),
            DailyAttendanceInput(12, AttendanceStatus.WEEKLY_OFF),
            DailyAttendanceInput(16, AttendanceStatus.PAID_HOLIDAY),
            DailyAttendanceInput(18, AttendanceStatus.WEEKLY_OFF),
            DailyAttendanceInput(19, AttendanceStatus.WEEKLY_OFF),
            DailyAttendanceInput(25, AttendanceStatus.WEEKLY_OFF),
            DailyAttendanceInput(26, AttendanceStatus.WEEKLY_OFF)
        )

        val summary = SalaryCalculator.calculateMonth(
            year = 2026,
            month = 12,
            settings = SalarySettings(),
            entries = entries,
            adjustments = MonthlyAdjustments()
        )

        assertEquals(31, summary.calendarDays)
        assertEquals(31, summary.payableWageDays)
        assertEquals(6, summary.workedDays)
        assertEquals(1, summary.compensatoryDutyDays)
        assertEquals(1, summary.compensatoryLeaveEarned)
        assertEquals(1, summary.paidHolidayDays)
        assertEquals(6, summary.weeklyOffDays)
        assertEquals(0, summary.absentDays)
        assertEquals(2, summary.nightDutyCount)
        assertEquals(2, summary.tiffinCount)

        assertMoney("5849.23", summary.totalDailyPay, "totalDailyPay")
        assertEquals(0, BigDecimal("19").compareTo(summary.totalOtHours))
        assertMoney("2016.92", summary.totalOtPay, "totalOtPay")
        assertMoney("200.00", summary.totalNightPay, "totalNightPay")
        assertMoney("54.00", summary.totalTiffinPay, "totalTiffinPay")
        assertMoney("825.00", summary.attendanceBonus, "attendanceBonus")
        assertMoney("8945.15", summary.totalEarnings, "totalEarnings")
        assertMoney("883.20", summary.pf, "pf")
        assertMoney("883.20", summary.totalDeductions, "totalDeductions")
        assertMoney("8061.95", summary.netPay, "netPay")

        // Verify running total on day 31 equals sum of daily + OT + night + tiffin
        assertMoney("8120.15", summary.dailyCalculations.last().runningTotal, "runningTotal")
    }

    @Test
    fun absentDay_deductsAbsentRateAndZeroesBonus() {
        val entries = listOf(
            DailyAttendanceInput(1, AttendanceStatus.WORKED),
            DailyAttendanceInput(2, AttendanceStatus.ABSENT)
        )
        val summary = SalaryCalculator.calculateMonth(2026, 12, SalarySettings(), entries)

        assertEquals(1, summary.absentDays)
        assertMoney("0.00", summary.attendanceBonus, "bonus must be 0 when any day is absent")
        // 731.153846... - 368 = 363.153846...
        assertMoney("363.15", summary.totalDailyPay, "dailyPay after absent deduction")
        assertMoney("363.15", summary.totalEarnings, "earnings")
        // 363.153846... - 883.20 = -520.04615...
        assertMoney("-520.05", summary.netPay, "netPay")
    }

    @Test
    fun shipmentDuty_paysZeroDailyPayButPaysOtNightTiffin() {
        val entries = listOf(
            DailyAttendanceInput(
                dayOfMonth = 1,
                status = AttendanceStatus.SHIPMENT_DUTY,
                otHours = BigDecimal("5.5"),
                nightDuty = true,
                tiffin = true
            )
        )
        val summary = SalaryCalculator.calculateMonth(2026, 12, SalarySettings(), entries)

        assertEquals(1, summary.shipmentDutyDays)
        assertMoney("0.00", summary.totalDailyPay, "shipment duty dailyPay must be 0")
        // 5.5 * (11040 / 208 * 2) = 583.8461538...
        assertMoney("583.85", summary.totalOtPay, "otPay")
        assertMoney("100.00", summary.totalNightPay, "nightPay")
        assertMoney("27.00", summary.totalTiffinPay, "tiffinPay")
        assertMoney("710.85", summary.dailyCalculations.first().dayTotal, "dayTotal")
    }

    @Test
    fun februaryAndLeapYear_dayCountsAreExact() {
        val nonLeap = SalaryCalculator.calculateMonth(2026, 2)
        assertEquals(28, nonLeap.calendarDays)
        assertEquals(0, nonLeap.payableWageDays)
        assertEquals(false, nonLeap.hasAttendanceEntries)
        assertEquals(28, nonLeap.dailyCalculations.size)

        val leap = SalaryCalculator.calculateMonth(2024, 2)
        assertEquals(29, leap.calendarDays)
        assertEquals(0, leap.payableWageDays)
        assertEquals(false, leap.hasAttendanceEntries)
        assertEquals(29, leap.dailyCalculations.size)
    }

    @Test
    fun emptyMonth_hasZeroWorkAndAllZeroAmounts() {
        val summary = SalaryCalculator.calculateMonth(2026, 11)
        assertEquals(30, summary.calendarDays)
        assertEquals(0, summary.workedDays)
        assertEquals(0, summary.absentDays)
        assertEquals(false, summary.hasAttendanceEntries)
        assertEquals(0, summary.payableWageDays)
        assertMoney("0.00", summary.totalDailyPay)
        assertMoney("0.00", summary.totalOtPay)
        assertMoney("0.00", summary.attendanceBonus)
        assertMoney("0.00", summary.totalEarnings)
        assertMoney("0.00", summary.pf)
        assertMoney("0.00", summary.tax)
        assertMoney("0.00", summary.totalDeductions)
        assertMoney("0.00", summary.netPay)
    }

    @Test
    fun january2027_noAttendance_hasAllZeroAmounts() {
        val summary = SalaryCalculator.calculateMonth(
            year = 2027,
            month = 1,
            settings = SalarySettings(basic = BigDecimal("10648"), attendanceBonus = BigDecimal("825")),
            entries = emptyList(),
            adjustments = MonthlyAdjustments()
        )
        assertEquals(false, summary.hasAttendanceEntries)
        assertMoney("0.00", summary.attendanceBonus, "bonus must be 0 when no attendance")
        assertMoney("0.00", summary.pf, "pf must be 0 when no attendance")
        assertMoney("0.00", summary.totalEarnings, "earnings must be 0 when no attendance")
        assertMoney("0.00", summary.totalDeductions, "deductions must be 0 when no attendance")
        assertMoney("0.00", summary.netPay, "netPay must be 0 when no attendance")
    }

    @Test
    fun manualAdjustmentsAndCompensatoryLeaveTracking() {
        val entries = listOf(
            DailyAttendanceInput(1, AttendanceStatus.WORKED),
            DailyAttendanceInput(2, AttendanceStatus.COMPENSATORY_DUTY),
            DailyAttendanceInput(3, AttendanceStatus.COMPENSATORY_DUTY),
            DailyAttendanceInput(4, AttendanceStatus.SICK_LEAVE),
            DailyAttendanceInput(5, AttendanceStatus.CASUAL_LEAVE)
        )
        val adjustments = MonthlyAdjustments(
            arrears = BigDecimal("500"),
            shortHoursDeduction = BigDecimal("100"),
            pfLoan = BigDecimal("200"),
            weeklyAdvance = BigDecimal("1000"),
            apanBazar = BigDecimal("450"),
            compensatoryLeaveUsed = 1
        )
        val summary = SalaryCalculator.calculateMonth(2026, 12, SalarySettings(), entries, adjustments)

        assertEquals(2, summary.compensatoryLeaveEarned)
        assertEquals(1, summary.compensatoryLeaveUsed)
        assertEquals(1, summary.compensatoryLeaveBalance)
        // 5 paid days * 731.153846... = 3655.76923...
        assertMoney("3655.77", summary.totalDailyPay)
        // 3655.76923 + 825 + 500 = 4980.76923
        assertMoney("4980.77", summary.totalEarnings)
        // 100 + 200 + 883.20 + 0 = 1183.20
        assertMoney("1183.20", summary.totalDeductions)
        // 4980.76923 - 1183.20 - 1000 - 450 = 2347.56923
        assertMoney("2347.57", summary.netPay)
    }

    @Test
    fun customSettingsSnapshot_appliesTaxAndRates() {
        val custom = SalarySettings(
            basic = BigDecimal("12000"),
            taxPercent = BigDecimal("2.5"),
            pfPercent = BigDecimal("10")
        )
        val rates = SalaryCalculator.computeRates(custom)
        assertMoney("6000.00", rates.houseRent)
        assertMoney("20450.00", rates.gross)
        assertMoney("1200.00", rates.pf)
        assertMoney("300.00", rates.tax)
        assertMoney("400.00", rates.absentDeduction)
    }

    @Test
    fun attendanceStatus_exactBengaliLabelsRoundTrip() {
        assertEquals(AttendanceStatus.WORKED, AttendanceStatus.fromLabelBn("কাজ করেছি"))
        assertEquals(AttendanceStatus.SICK_LEAVE, AttendanceStatus.fromLabelBn("সিক লিভ"))
        assertEquals(AttendanceStatus.CASUAL_LEAVE, AttendanceStatus.fromLabelBn("ক্যাজুয়াল লিভ"))
        assertEquals(AttendanceStatus.PAID_HOLIDAY, AttendanceStatus.fromLabelBn("পেইড হলিডে"))
        assertEquals(AttendanceStatus.COMPENSATORY_DUTY, AttendanceStatus.fromLabelBn("বিকল্প ছুটি ডিউটি"))
        assertEquals(AttendanceStatus.ABSENT, AttendanceStatus.fromLabelBn("অনুপস্থিত"))
        assertEquals(AttendanceStatus.WEEKLY_OFF, AttendanceStatus.fromLabelBn("সাপ্তাহিক ছুটি"))
        assertEquals(AttendanceStatus.SHIPMENT_DUTY, AttendanceStatus.fromLabelBn("শিপমেন্ট ডিউটি"))
        assertEquals(AttendanceStatus.UNSELECTED, AttendanceStatus.fromLabelBn(""))
        assertEquals(AttendanceStatus.UNSELECTED, AttendanceStatus.fromLabelBn(null))
    }
}
