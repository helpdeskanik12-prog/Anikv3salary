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
import java.time.LocalDate
import java.time.LocalDateTime

class TimeOtEngineTest {

    private fun dt(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): LocalDateTime =
        LocalDateTime.of(year, month, day, hour, minute)

    private fun assertHours(expected: String, actual: BigDecimal, msg: String = "") {
        assertEquals(msg, BigDecimal(expected), SalaryCalculator.roundForDisplay(actual))
    }

    @Test
    fun dayShift_08to17_zeroOtNoBills() {
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 8, 0), dt(2026, 12, 10, 17, 0))
        assertEquals(ShiftType.DAY, r.shiftType)
        assertEquals(PunchEvaluationState.COMPLETE, r.state)
        assertHours("0.00", r.otHours)
        assertEquals(0L, r.shortMinutes)
        assertFalse(r.qualifiesForTiffin)
        assertFalse(r.qualifiesForNightBill)
    }

    @Test
    fun dayShift_08to20_threeHoursOtGetsTiffinOnly() {
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 8, 0), dt(2026, 12, 10, 20, 0))
        assertHours("3.00", r.otHours)
        assertTrue(r.qualifiesForTiffin)
        assertFalse(r.qualifiesForNightBill)
    }

    @Test
    fun dayShift_09to2030_twoPointFiveOtNoTiffin() {
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 9, 0), dt(2026, 12, 10, 20, 30))
        assertHours("2.50", r.otHours)
        assertFalse(r.qualifiesForTiffin)
        assertFalse(r.qualifiesForNightBill)
    }

    @Test
    fun dayShift_09to23_getsTiffinNoNightBill() {
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 9, 0), dt(2026, 12, 10, 23, 0))
        assertHours("5.00", r.otHours)
        assertTrue(r.qualifiesForTiffin)
        assertFalse(r.qualifiesForNightBill)
    }

    @Test
    fun dayShift_09to01NextDay_getsTiffinAndNightBill() {
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 9, 0), dt(2026, 12, 11, 1, 0))
        assertEquals(LocalDate.of(2026, 12, 10), r.attendanceDate)
        assertHours("7.00", r.otHours)
        assertTrue(r.qualifiesForTiffin)
        assertTrue(r.qualifiesForNightBill)
    }

    @Test
    fun dayShift_08to02NextDay_nineHoursOtTiffinAndNightBill() {
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 8, 0), dt(2026, 12, 11, 2, 0))
        assertEquals(LocalDate.of(2026, 12, 10), r.attendanceDate)
        assertHours("9.00", r.otHours)
        assertTrue(r.qualifiesForTiffin)
        assertTrue(r.qualifiesForNightBill)
    }

    @Test
    fun dayTiffinThreshold_2point9NoTiffin_3point0Tiffin() {
        // 08:00 regular end 17:00. 2.9h = 174 min -> 19:54
        val below = TimeOtEngine.evaluate(dt(2026, 12, 10, 8, 0), dt(2026, 12, 10, 19, 54))
        assertHours("2.90", below.otHours)
        assertFalse("day OT 2.9 must not qualify for tiffin", below.qualifiesForTiffin)

        val exact = TimeOtEngine.evaluate(dt(2026, 12, 10, 8, 0), dt(2026, 12, 10, 20, 0))
        assertHours("3.00", exact.otHours)
        assertTrue("day OT 3.0 must qualify for tiffin", exact.qualifiesForTiffin)
    }

    @Test
    fun nightShift_ot0_nightBillOnly() {
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 21, 0), dt(2026, 12, 11, 6, 0))
        assertEquals(ShiftType.NIGHT, r.shiftType)
        assertEquals(LocalDate.of(2026, 12, 10), r.attendanceDate)
        assertHours("0.00", r.otHours)
        assertTrue(r.qualifiesForNightBill)
        assertFalse(r.qualifiesForTiffin)
    }

    @Test
    fun nightShift_ot1point9_nightBillOnly() {
        // 1.9h = 114 min after 06:00 -> 07:54
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 21, 0), dt(2026, 12, 11, 7, 54))
        assertHours("1.90", r.otHours)
        assertTrue(r.qualifiesForNightBill)
        assertFalse("night OT 1.9 must not qualify for tiffin", r.qualifiesForTiffin)
    }

    @Test
    fun nightShift_ot2_nightBillAndTiffin() {
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 21, 0), dt(2026, 12, 11, 8, 0))
        assertHours("2.00", r.otHours)
        assertTrue(r.qualifiesForNightBill)
        assertTrue("night OT 2.0 must qualify for tiffin", r.qualifiesForTiffin)
    }

    @Test
    fun roundingDown_15_30_60Minutes() {
        val inTime = dt(2026, 12, 10, 8, 0)
        val outTime = dt(2026, 12, 10, 18, 50) // 110 min raw OT
        assertEquals(110L, TimeOtEngine.evaluate(inTime, outTime, PunchRuleSettings(otRounding = OtRoundingMode.NONE)).roundedOtMinutes)
        assertEquals(105L, TimeOtEngine.evaluate(inTime, outTime, PunchRuleSettings(otRounding = OtRoundingMode.MIN_15)).roundedOtMinutes)
        assertEquals(90L, TimeOtEngine.evaluate(inTime, outTime, PunchRuleSettings(otRounding = OtRoundingMode.MIN_30)).roundedOtMinutes)
        assertEquals(60L, TimeOtEngine.evaluate(inTime, outTime, PunchRuleSettings(otRounding = OtRoundingMode.MIN_60)).roundedOtMinutes)
    }

    @Test
    fun earlyLeave_showsShortMinutesWithoutGuessingOrNegativeOt() {
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 8, 0), dt(2026, 12, 10, 16, 15))
        assertEquals(45L, r.shortMinutes)
        assertHours("0.00", r.otHours)
        assertFalse(r.qualifiesForTiffin)
        assertFalse(r.qualifiesForNightBill)
    }

    @Test
    fun missingOut_neverGuesses() {
        val r = TimeOtEngine.evaluate(dt(2026, 12, 10, 9, 0), null)
        assertEquals(PunchEvaluationState.MISSING_OUT, r.state)
        assertNull(r.punchOut)
        assertHours("0.00", r.otHours)
        assertFalse(r.qualifiesForTiffin)
        assertFalse(r.qualifiesForNightBill)
    }

    @Test
    fun shipmentDuty_allWorkedHoursCountAsOt() {
        val r = TimeOtEngine.evaluate(
            punchIn = dt(2026, 12, 11, 8, 0),
            punchOut = dt(2026, 12, 11, 17, 0),
            isOffDayOrHoliday = true,
            statusOverride = AttendanceStatus.SHIPMENT_DUTY
        )
        assertTrue(r.isShipmentDuty)
        assertEquals(AttendanceStatus.SHIPMENT_DUTY, r.targetStatus)
        assertHours("8.00", r.otHours)
        assertEquals(0L, r.shortMinutes)
    }

    @Test
    fun monthBoundary_nightShiftBelongsToInDate() {
        val r = TimeOtEngine.evaluate(dt(2026, 1, 31, 21, 0), dt(2026, 2, 1, 6, 0))
        assertEquals(LocalDate.of(2026, 1, 31), r.attendanceDate)
        assertEquals(ShiftType.NIGHT, r.shiftType)
        assertTrue(r.qualifiesForNightBill)
    }

    @Test
    fun doublePunchCooldown_blocksAccidentalSecondTap() {
        assertTrue(TimeOtEngine.isAccidentalDoublePunch(100_000L, 120_000L, 60))
        assertFalse(TimeOtEngine.isAccidentalDoublePunch(100_000L, 160_000L, 60))
        assertFalse(TimeOtEngine.isAccidentalDoublePunch(null, 120_000L, 60))
    }
}
