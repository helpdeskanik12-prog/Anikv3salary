package com.anik.grade3.domain.calculator

import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.OtRoundingMode
import com.anik.grade3.domain.model.PunchEvaluationState
import com.anik.grade3.domain.model.PunchRuleSettings
import com.anik.grade3.domain.model.ShiftType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class TimeOtEngineTest {

    private fun dt(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): LocalDateTime =
        LocalDateTime.of(year, month, day, hour, minute)

    private fun assertHours(expected: String, actual: BigDecimal, msg: String = "") {
        assertEquals(msg, BigDecimal(expected), SalaryCalculator.roundForDisplay(actual))
    }

    // 2026-12-10 is Thursday, 2026-12-11 is Friday, 2026-12-12 is Saturday.

    @Test
    fun weeklyOff_defaultIsSaturday_fridayIsWorkingDay() {
        assertTrue(TimeOtEngine.isDefaultWeeklyOff(LocalDate.of(2026, 12, 12))) // Saturday
        assertFalse(TimeOtEngine.isDefaultWeeklyOff(LocalDate.of(2026, 12, 11))) // Friday
        assertEquals(DayOfWeek.SATURDAY, PunchRuleSettings().defaultWeeklyOffDay)
    }

    @Test
    fun normalDay_0800_earlyPunch0745_30minOtBlocks() {
        val start = LocalTime.of(8, 0)
        val inEarly = dt(2026, 12, 10, 7, 45) // Thursday

        val r1729 = TimeOtEngine.evaluate(inEarly, dt(2026, 12, 10, 17, 29), scheduledStartTime = start)
        assertEquals(dt(2026, 12, 10, 7, 45), r1729.punchIn)
        assertEquals(dt(2026, 12, 10, 8, 0), r1729.effectiveStart)
        assertEquals(dt(2026, 12, 10, 17, 0), r1729.regularEnd)
        assertEquals(0L, r1729.lateMinutes)
        assertHours("0.00", r1729.otHours, "17:29 -> OT 0")

        assertHours("0.50", TimeOtEngine.evaluate(inEarly, dt(2026, 12, 10, 17, 30), scheduledStartTime = start).otHours, "17:30 -> 0.5")
        assertHours("0.50", TimeOtEngine.evaluate(inEarly, dt(2026, 12, 10, 17, 59), scheduledStartTime = start).otHours, "17:59 -> 0.5")
        assertHours("1.00", TimeOtEngine.evaluate(inEarly, dt(2026, 12, 10, 18, 0), scheduledStartTime = start).otHours, "18:00 -> 1.0")
        assertHours("1.00", TimeOtEngine.evaluate(inEarly, dt(2026, 12, 10, 18, 20), scheduledStartTime = start).otHours, "18:20 -> 1.0")
    }

    @Test
    fun fridayDayShift_90MinuteBreak_end1730() {
        val start = LocalTime.of(8, 0)
        val fridayIn = dt(2026, 12, 11, 8, 0) // Friday

        val r1759 = TimeOtEngine.evaluate(fridayIn, dt(2026, 12, 11, 17, 59), scheduledStartTime = start)
        assertEquals(90, r1759.appliedBreakMinutes)
        assertEquals(dt(2026, 12, 11, 17, 30), r1759.regularEnd)
        assertHours("0.00", r1759.otHours, "Friday 17:59 -> OT 0")

        val r1800 = TimeOtEngine.evaluate(fridayIn, dt(2026, 12, 11, 18, 0), scheduledStartTime = start)
        assertHours("0.50", r1800.otHours, "Friday 18:00 -> OT 0.5")
    }

    @Test
    fun fridayNightShift_always60MinuteBreak_2030to0530() {
        val start = LocalTime.of(20, 30)
        val fridayNightIn = dt(2026, 12, 11, 20, 30) // Friday night

        val r0559 = TimeOtEngine.evaluate(fridayNightIn, dt(2026, 12, 12, 5, 59), scheduledStartTime = start)
        assertEquals(ShiftType.NIGHT, r0559.shiftType)
        assertEquals(60, r0559.appliedBreakMinutes)
        assertEquals(dt(2026, 12, 12, 5, 30), r0559.regularEnd)
        assertHours("0.00", r0559.otHours, "Friday night 05:59 -> OT 0")

        val r0600 = TimeOtEngine.evaluate(fridayNightIn, dt(2026, 12, 12, 6, 0), scheduledStartTime = start)
        assertHours("0.50", r0600.otHours, "Friday night 06:00 -> OT 0.5")
        assertTrue(r0600.qualifiesForNightBill)
    }

    @Test
    fun nightShift_2030_earlyPunch2015_30minOtBlocks() {
        val start = LocalTime.of(20, 30)
        val inEarly = dt(2026, 12, 10, 20, 15)

        val r0559 = TimeOtEngine.evaluate(inEarly, dt(2026, 12, 11, 5, 59), scheduledStartTime = start)
        assertEquals(dt(2026, 12, 10, 20, 30), r0559.effectiveStart)
        assertEquals(dt(2026, 12, 11, 5, 30), r0559.regularEnd)
        assertHours("0.00", r0559.otHours, "05:59 -> 0")
        assertTrue(r0559.qualifiesForNightBill)

        assertHours("0.50", TimeOtEngine.evaluate(inEarly, dt(2026, 12, 11, 6, 0), scheduledStartTime = start).otHours, "06:00 -> 0.5")
        assertHours("0.50", TimeOtEngine.evaluate(inEarly, dt(2026, 12, 11, 6, 29), scheduledStartTime = start).otHours, "06:29 -> 0.5")
        assertHours("1.00", TimeOtEngine.evaluate(inEarly, dt(2026, 12, 11, 6, 30), scheduledStartTime = start).otHours, "06:30 -> 1.0")
    }

    @Test
    fun customShift_2100_end0600_out0630_otHalfHour() {
        val start = LocalTime.of(21, 0)
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 21, 0), dt(2026, 12, 11, 6, 30), scheduledStartTime = start)
        assertEquals(dt(2026, 12, 11, 6, 0), r.regularEnd)
        assertHours("0.50", r.otHours, "21:00 shift OUT 06:30 -> OT 0.5")
        assertTrue(r.qualifiesForNightBill)
    }

    @Test
    fun lateArrival_15MinutesMonthlyForfeitsAttendanceBonus() {
        val r = TimeOtEngine.evaluate(
            punchIn = dt(2026, 12, 10, 8, 12),
            punchOut = dt(2026, 12, 10, 17, 0),
            scheduledStartTime = LocalTime.of(8, 0)
        )
        assertEquals(12L, r.lateMinutes)
        assertFalse("14 min total late keeps bonus", TimeOtEngine.shouldForfeitAttendanceBonus(absentDays = 0, totalMonthlyLateMinutes = 14))
        assertTrue("15 min total late forfeits bonus", TimeOtEngine.shouldForfeitAttendanceBonus(absentDays = 0, totalMonthlyLateMinutes = 15))
        assertTrue("absent day forfeits bonus", TimeOtEngine.shouldForfeitAttendanceBonus(absentDays = 1, totalMonthlyLateMinutes = 0))
    }

    @Test
    fun dayAndNight_tiffinAndNightBillRules() {
        // Day shift 08:00–20:00 (OT 3.0) -> tiffin yes, night bill no
        val day3 = TimeOtEngine.evaluate(dt(2026, 12, 10, 8, 0), dt(2026, 12, 10, 20, 0), scheduledStartTime = LocalTime.of(8, 0))
        assertHours("3.00", day3.otHours)
        assertTrue(day3.qualifiesForTiffin)
        assertFalse(day3.qualifiesForNightBill)

        // Day shift 09:00–01:00 next day -> tiffin + night bill
        val day01 = TimeOtEngine.evaluate(dt(2026, 12, 10, 9, 0), dt(2026, 12, 11, 1, 0), scheduledStartTime = LocalTime.of(9, 0))
        assertTrue(day01.qualifiesForTiffin)
        assertTrue(day01.qualifiesForNightBill)

        // Night shift 21:00–07:59 (OT 1.5 rounded down) -> night bill only
        val n1 = TimeOtEngine.evaluate(dt(2026, 12, 10, 21, 0), dt(2026, 12, 11, 7, 59), scheduledStartTime = LocalTime.of(21, 0))
        assertTrue(n1.qualifiesForNightBill)
        assertFalse(n1.qualifiesForTiffin)

        // Night shift 21:00–08:00 (OT 2.0) -> night bill + tiffin
        val n2 = TimeOtEngine.evaluate(dt(2026, 12, 10, 21, 0), dt(2026, 12, 11, 8, 0), scheduledStartTime = LocalTime.of(21, 0))
        assertTrue(n2.qualifiesForNightBill)
        assertTrue(n2.qualifiesForTiffin)
    }

    @Test
    fun roundingDown_none_15_30_60Minutes() {
        val inTime = dt(2026, 12, 10, 8, 0)
        val outTime = dt(2026, 12, 10, 18, 50) // 110 min raw OT
        assertEquals(110L, TimeOtEngine.evaluate(inTime, outTime, PunchRuleSettings(otRounding = OtRoundingMode.NONE)).roundedOtMinutes)
        assertEquals(105L, TimeOtEngine.evaluate(inTime, outTime, PunchRuleSettings(otRounding = OtRoundingMode.MIN_15)).roundedOtMinutes)
        assertEquals(90L, TimeOtEngine.evaluate(inTime, outTime, PunchRuleSettings(otRounding = OtRoundingMode.MIN_30)).roundedOtMinutes)
        assertEquals(60L, TimeOtEngine.evaluate(inTime, outTime, PunchRuleSettings(otRounding = OtRoundingMode.MIN_60)).roundedOtMinutes)
    }

    @Test
    fun earlyLeave_missingOut_shipment_monthBoundary_doublePunch() {
        val early = TimeOtEngine.evaluate(dt(2026, 12, 10, 8, 0), dt(2026, 12, 10, 16, 15))
        assertEquals(45L, early.shortMinutes)
        assertHours("0.00", early.otHours)

        val missing = TimeOtEngine.evaluate(dt(2026, 12, 10, 9, 0), null)
        assertEquals(PunchEvaluationState.MISSING_OUT, missing.state)
        assertNull(missing.punchOut)

        val shipment = TimeOtEngine.evaluate(
            punchIn = dt(2026, 12, 12, 8, 0), // Saturday
            punchOut = dt(2026, 12, 12, 17, 0),
            isOffDayOrHoliday = true,
            statusOverride = AttendanceStatus.SHIPMENT_DUTY
        )
        assertTrue(shipment.isShipmentDuty)
        assertHours("8.00", shipment.otHours)

        val boundary = TimeOtEngine.evaluate(dt(2026, 1, 31, 21, 0), dt(2026, 2, 1, 6, 0))
        assertEquals(LocalDate.of(2026, 1, 31), boundary.attendanceDate)

        assertTrue(TimeOtEngine.isAccidentalDoublePunch(100_000L, 120_000L, 60))
        assertFalse(TimeOtEngine.isAccidentalDoublePunch(100_000L, 160_000L, 60))
    }
}
