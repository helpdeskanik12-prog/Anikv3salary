package com.anik.grade3.domain.calculator

import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.OtRoundingMode
import com.anik.grade3.domain.model.PunchEvaluationResult
import com.anik.grade3.domain.model.PunchEvaluationState
import com.anik.grade3.domain.model.PunchRuleSettings
import com.anik.grade3.domain.model.ShiftType
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Pure Kotlin Time / OT / Break / Late-Arrival / Tiffin / Night-bill engine.
 *
 * Precedence rules (Bug Fix Prompt + User Confirmation):
 * - Zero Android imports.
 * - Default weekly off = Saturday. Friday is a working day with 90m break (DAY shift ONLY).
 * - Night shifts ALWAYS have 60m break, including Friday night.
 * - Early punch (before scheduled start): real punchIn kept in log, calculation starts at scheduledStart.
 * - Late arrival: tracked in lateMinutes; if total monthly late >= 15 minutes, attendance bonus = 0.
 * - OT counted from regular end in completed 30-minute blocks (default), rounded DOWN.
 * - Shipment duty: all net worked minutes count as OT.
 * - Missing OUT: flagged MISSING_OUT; NEVER guesses an OUT time.
 * - Cross-midnight shift belongs to the IN date.
 * - Day shift: tiffin when counted OT >= 3h OR OUT >= 23:00; night bill when OUT >= 01:00 next day.
 * - Night shift: night bill when shift work hours completed; tiffin when counted OT >= 2h.
 */
object TimeOtEngine {

    private val MC = MathContext.DECIMAL128
    private val SIXTY = BigDecimal("60")

    fun detectShiftType(punchIn: LocalDateTime, rules: PunchRuleSettings = PunchRuleSettings()): ShiftType {
        val hour = punchIn.hour
        return if (hour >= rules.nightShiftStartHour || hour < rules.nightShiftEndHourExclusive) {
            ShiftType.NIGHT
        } else {
            ShiftType.DAY
        }
    }

    fun isDefaultWeeklyOff(date: LocalDate, rules: PunchRuleSettings = PunchRuleSettings()): Boolean =
        date.dayOfWeek == rules.defaultWeeklyOffDay

    /**
     * Attendance bonus is forfeited if the worker has any absent day OR
     * accumulates >= [cutoffMinutes] (default 15) late minutes across the month.
     */
    fun shouldForfeitAttendanceBonus(
        absentDays: Int,
        totalMonthlyLateMinutes: Long,
        cutoffMinutes: Int = 15
    ): Boolean = absentDays > 0 || totalMonthlyLateMinutes >= cutoffMinutes.toLong()

    fun roundDownMinutes(rawMinutes: Long, mode: OtRoundingMode): Long {
        if (rawMinutes <= 0L) return 0L
        val step = mode.minutes.toLong()
        if (step <= 0L) return rawMinutes
        return (rawMinutes / step) * step
    }

    fun minutesToHours(minutes: Long): BigDecimal {
        if (minutes <= 0L) return BigDecimal.ZERO
        return BigDecimal.valueOf(minutes).divide(SIXTY, MC)
    }

    fun evaluate(
        punchIn: LocalDateTime,
        punchOut: LocalDateTime?,
        rules: PunchRuleSettings = PunchRuleSettings(),
        isOffDayOrHoliday: Boolean = false,
        statusOverride: AttendanceStatus? = null,
        scheduledStartTime: LocalTime? = null,
        shiftTypeOverride: ShiftType? = null
    ): PunchEvaluationResult {
        val attendanceDate = punchIn.toLocalDate()
        val shiftType = shiftTypeOverride ?: detectShiftType(punchIn, rules)

        // Break belongs to the date the shift starts; NIGHT shift ALWAYS keeps nightBreakMinutes (60m).
        val appliedBreakMinutes = rules.breakMinutesFor(attendanceDate, shiftType)

        // Early punch: real time stays in punchIn, calculation begins at scheduledStart.
        val scheduledStart = scheduledStartTime?.let { attendanceDate.atTime(it) } ?: punchIn
        val effectiveStart = if (punchIn.isBefore(scheduledStart)) scheduledStart else punchIn
        val lateMinutes = if (punchIn.isAfter(scheduledStart)) {
            Duration.between(scheduledStart, punchIn).toMinutes().coerceAtLeast(0L)
        } else {
            0L
        }

        val regularSpanMinutes = (rules.shiftWorkHours.coerceAtLeast(1) * 60L) + appliedBreakMinutes.toLong()
        val regularEnd = scheduledStart.plusMinutes(regularSpanMinutes)

        val resolvedStatus = statusOverride ?: if (isOffDayOrHoliday) {
            rules.offDayDefaultStatus
        } else {
            AttendanceStatus.WORKED
        }
        val isShipment = resolvedStatus == AttendanceStatus.SHIPMENT_DUTY

        if (punchOut == null || punchOut.isBefore(punchIn)) {
            return PunchEvaluationResult(
                attendanceDate = attendanceDate,
                shiftType = shiftType,
                punchIn = punchIn,
                effectiveStart = effectiveStart,
                punchOut = null,
                regularEnd = regularEnd,
                appliedBreakMinutes = appliedBreakMinutes,
                state = PunchEvaluationState.MISSING_OUT,
                isShipmentDuty = isShipment,
                rawSpanMinutes = 0L,
                workedMinutes = 0L,
                rawOtMinutes = 0L,
                roundedOtMinutes = 0L,
                otHours = BigDecimal.ZERO,
                shortMinutes = 0L,
                lateMinutes = lateMinutes,
                qualifiesForTiffin = false,
                qualifiesForNightBill = false,
                targetStatus = resolvedStatus
            )
        }

        val rawSpanMinutes = Duration.between(effectiveStart, punchOut).toMinutes().coerceAtLeast(0L)
        val breakToSubtract = if (rawSpanMinutes > appliedBreakMinutes) appliedBreakMinutes.toLong() else 0L
        val workedMinutes = (rawSpanMinutes - breakToSubtract).coerceAtLeast(0L)

        val rawOtMinutes: Long
        val shortMinutes: Long
        if (isShipment) {
            rawOtMinutes = workedMinutes
            shortMinutes = 0L
        } else {
            rawOtMinutes = Duration.between(regularEnd, punchOut).toMinutes().coerceAtLeast(0L)
            shortMinutes = Duration.between(punchOut, regularEnd).toMinutes().coerceAtLeast(0L)
        }

        val roundedOtMinutes = roundDownMinutes(rawOtMinutes, rules.otRounding)
        val otHours = minutesToHours(roundedOtMinutes)
        val otHoursForComparison = otHours.setScale(4, RoundingMode.HALF_UP)

        val requiredWorkMinutes = rules.shiftWorkHours.coerceAtLeast(1) * 60L
        val completedFullShift = workedMinutes >= requiredWorkMinutes

        val dayTiffinCutoffDateTime = attendanceDate.atTime(rules.dayTiffinCutoffTime)
        val dayNightCutoffDateTime = attendanceDate.plusDays(1).atTime(rules.dayNightBillCutoffTime)

        val qualifiesForTiffin: Boolean
        val qualifiesForNightBill: Boolean

        if (shiftType == ShiftType.DAY) {
            val hitOtThreshold = otHoursForComparison >= rules.dayTiffinMinOtHours
            val hitLateEveningCutoff = !punchOut.isBefore(dayTiffinCutoffDateTime)
            qualifiesForTiffin = hitOtThreshold || hitLateEveningCutoff
            qualifiesForNightBill = !punchOut.isBefore(dayNightCutoffDateTime)
        } else {
            qualifiesForNightBill = completedFullShift
            qualifiesForTiffin = otHoursForComparison >= rules.nightTiffinMinOtHours
        }

        return PunchEvaluationResult(
            attendanceDate = attendanceDate,
            shiftType = shiftType,
            punchIn = punchIn,
            effectiveStart = effectiveStart,
            punchOut = punchOut,
            regularEnd = regularEnd,
            appliedBreakMinutes = appliedBreakMinutes,
            state = PunchEvaluationState.COMPLETE,
            isShipmentDuty = isShipment,
            rawSpanMinutes = rawSpanMinutes,
            workedMinutes = workedMinutes,
            rawOtMinutes = rawOtMinutes,
            roundedOtMinutes = roundedOtMinutes,
            otHours = otHours,
            shortMinutes = shortMinutes,
            lateMinutes = lateMinutes,
            qualifiesForTiffin = qualifiesForTiffin,
            qualifiesForNightBill = qualifiesForNightBill,
            targetStatus = resolvedStatus
        )
    }

    fun isAccidentalDoublePunch(
        lastPunchEpochMs: Long?,
        nowEpochMs: Long,
        cooldownSeconds: Int
    ): Boolean {
        if (lastPunchEpochMs == null || cooldownSeconds <= 0) return false
        val diff = nowEpochMs - lastPunchEpochMs
        return diff in 0L until (cooldownSeconds * 1000L)
    }

    fun formatDurationBn(totalMinutes: Long): String {
        val safe = totalMinutes.coerceAtLeast(0L)
        val h = safe / 60L
        val m = safe % 60L
        return if (m == 0L) "$h ঘণ্টা" else "$h ঘণ্টা $m মিনিট"
    }
}
