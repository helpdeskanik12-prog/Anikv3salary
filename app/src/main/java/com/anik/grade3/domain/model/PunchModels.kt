package com.anik.grade3.domain.model

import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class ShiftType(val labelBn: String) {
    DAY("ডে শিফট"),
    NIGHT("নাইট শিফট")
}

enum class OtRoundingMode(val minutes: Int, val labelBn: String) {
    NONE(0, "রাউন্ডিং নেই"),
    MIN_15(15, "১৫ মিনিট"),
    MIN_30(30, "৩০ মিনিট"),
    MIN_60(60, "৬০ মিনিট")
}

enum class PunchEvaluationState(val labelBn: String) {
    COMPLETE("সম্পূর্ণ"),
    MISSING_OUT("আউট পাঞ্চ বাকি")
}

/**
 * Editable shift preset (no fixed hard-coded schedule — factory times can change anytime).
 */
data class ShiftPreset(
    val id: String,
    val nameBn: String,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val breakMinutes: Int,
    val isNightShift: Boolean = false
) {
    companion object {
        fun defaultPresets(): List<ShiftPreset> = listOf(
            ShiftPreset(
                id = "day_0800",
                nameBn = "ডে শিফট (০৮:০০–১৭:০০)",
                startTime = LocalTime.of(8, 0),
                endTime = LocalTime.of(17, 0),
                breakMinutes = 60,
                isNightShift = false
            ),
            ShiftPreset(
                id = "friday_general_0800",
                nameBn = "শুক্রবার জেনারেল (০৮:০০–১৭:৩০)",
                startTime = LocalTime.of(8, 0),
                endTime = LocalTime.of(17, 30),
                breakMinutes = 90,
                isNightShift = false
            ),
            ShiftPreset(
                id = "night_2030",
                nameBn = "নাইট শিফট (২০:৩০–০৫:৩০)",
                startTime = LocalTime.of(20, 30),
                endTime = LocalTime.of(5, 30),
                breakMinutes = 60,
                isNightShift = true
            )
        )
    }
}

/**
 * Editable punch, shift break, OT & late-arrival bonus rules.
 * Bug Fix rules take precedence over v2:
 * - Default weekly off = Saturday.
 * - Friday DAY shift break = 90 min; other days = 60 min; ALL NIGHT shifts ALWAYS 60 min.
 * - OT rounding default = 30-minute completed blocks (rounded down).
 * - Late arrival: total monthly late >= 15 minutes forfeits attendance bonus.
 */
data class PunchRuleSettings(
    val shiftWorkHours: Int = 8,
    val breakMinutes: Int = 60,
    val nightBreakMinutes: Int = 60,
    val weekdayBreakMinutes: Map<DayOfWeek, Int> = mapOf(
        DayOfWeek.MONDAY to 60,
        DayOfWeek.TUESDAY to 60,
        DayOfWeek.WEDNESDAY to 60,
        DayOfWeek.THURSDAY to 60,
        DayOfWeek.FRIDAY to 90,
        DayOfWeek.SATURDAY to 60,
        DayOfWeek.SUNDAY to 60
    ),
    val defaultWeeklyOffDay: DayOfWeek = DayOfWeek.SATURDAY,
    val otRounding: OtRoundingMode = OtRoundingMode.MIN_30,
    val monthlyLateBonusCutoffMinutes: Int = 15,
    val dayTiffinMinOtHours: BigDecimal = BigDecimal("3"),
    val dayTiffinCutoffTime: LocalTime = LocalTime.of(23, 0),
    val dayNightBillCutoffTime: LocalTime = LocalTime.of(1, 0),
    val nightTiffinMinOtHours: BigDecimal = BigDecimal("2"),
    val nightShiftStartHour: Int = 16,
    val nightShiftEndHourExclusive: Int = 4,
    val offDayDefaultStatus: AttendanceStatus = AttendanceStatus.COMPENSATORY_DUTY,
    val doublePunchCooldownSeconds: Int = 60
) {
    fun breakMinutesFor(date: LocalDate, shiftType: ShiftType): Int {
        // Night shift ALWAYS keeps nightBreakMinutes (default 60m), including Friday night.
        if (shiftType == ShiftType.NIGHT) return nightBreakMinutes.coerceAtLeast(0)
        return (weekdayBreakMinutes[date.dayOfWeek] ?: breakMinutes).coerceAtLeast(0)
    }

    val regularSpanMinutes: Long
        get() = (shiftWorkHours.coerceAtLeast(1) * 60L) + breakMinutes.coerceAtLeast(0).toLong()
}

/**
 * Result of evaluating a single shift punch pair (real IN and optional real OUT).
 * Zero automatic hourly deduction is ever applied for short time or late arrival.
 */
data class PunchEvaluationResult(
    val attendanceDate: LocalDate,
    val shiftType: ShiftType,
    val punchIn: LocalDateTime,
    val effectiveStart: LocalDateTime,
    val punchOut: LocalDateTime?,
    val regularEnd: LocalDateTime,
    val appliedBreakMinutes: Int,
    val state: PunchEvaluationState,
    val isShipmentDuty: Boolean,
    val rawSpanMinutes: Long,
    val workedMinutes: Long,
    val rawOtMinutes: Long,
    val roundedOtMinutes: Long,
    val otHours: BigDecimal,
    val shortMinutes: Long,
    val lateMinutes: Long,
    val qualifiesForTiffin: Boolean,
    val qualifiesForNightBill: Boolean,
    val targetStatus: AttendanceStatus
)
