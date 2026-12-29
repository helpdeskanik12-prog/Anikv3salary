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
import java.time.LocalDateTime

/**
 * Pure Kotlin Time / OT / Tiffin / Night-bill engine.
 *
 * Confirmed rules:
 * - Zero Android imports.
 * - Shift belongs to the IN date (even across midnight or month boundary).
 * - Standard shift = shiftWorkHours (default 8h) + breakMinutes (default 60m). Regular end = IN + 9h.
 * - OT = max(0, OUT - regularEnd), rounded DOWN according to OtRoundingMode.
 * - Shipment duty: all net worked minutes count as OT.
 * - Early leave: reported via shortMinutes; NEVER deducted automatically.
 * - Missing OUT: flagged as MISSING_OUT; NEVER guesses an OUT time.
 * - Day shift:
 *   - Tiffin bill when OT >= dayTiffinMinOtHours (default 3h) OR OUT reaches dayTiffinCutoffTime (default 23:00).
 *   - Night bill when day shift extends to dayNightBillCutoffTime next day (default 01:00) or later.
 * - Night shift:
 *   - Night bill when the shift work hours (default 8h) are completed.
 *   - Tiffin bill when OT >= nightTiffinMinOtHours (default 2h).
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
        statusOverride: AttendanceStatus? = null
    ): PunchEvaluationResult {
        val attendanceDate = punchIn.toLocalDate()
        val shiftType = detectShiftType(punchIn, rules)
        val regularEnd = punchIn.plusMinutes(rules.regularSpanMinutes)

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
                punchOut = null,
                regularEnd = regularEnd,
                state = PunchEvaluationState.MISSING_OUT,
                isShipmentDuty = isShipment,
                rawSpanMinutes = 0L,
                workedMinutes = 0L,
                rawOtMinutes = 0L,
                roundedOtMinutes = 0L,
                otHours = BigDecimal.ZERO,
                shortMinutes = 0L,
                qualifiesForTiffin = false,
                qualifiesForNightBill = false,
                targetStatus = resolvedStatus
            )
        }

        val rawSpanMinutes = Duration.between(punchIn, punchOut).toMinutes().coerceAtLeast(0L)
        val breakToSubtract = if (rawSpanMinutes > rules.breakMinutes) rules.breakMinutes.toLong() else 0L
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
            punchOut = punchOut,
            regularEnd = regularEnd,
            state = PunchEvaluationState.COMPLETE,
            isShipmentDuty = isShipment,
            rawSpanMinutes = rawSpanMinutes,
            workedMinutes = workedMinutes,
            rawOtMinutes = rawOtMinutes,
            roundedOtMinutes = roundedOtMinutes,
            otHours = otHours,
            shortMinutes = shortMinutes,
            qualifiesForTiffin = qualifiesForTiffin,
            qualifiesForNightBill = qualifiesForNightBill,
            targetStatus = resolvedStatus
        )
    }

    /**
     * Checks if a second punch tap is within the accidental double-punch cooldown window.
     */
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
