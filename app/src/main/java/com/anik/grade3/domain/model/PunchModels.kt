package com.anik.grade3.domain.model

import java.math.BigDecimal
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
 * Editable punch & OT calculation rules (saved in DataStore, applied automatically on punch).
 */
data class PunchRuleSettings(
    val shiftWorkHours: Int = 8,
    val breakMinutes: Int = 60,
    val otRounding: OtRoundingMode = OtRoundingMode.NONE,
    val dayTiffinMinOtHours: BigDecimal = BigDecimal("3"),
    val dayTiffinCutoffTime: LocalTime = LocalTime.of(23, 0),
    val dayNightBillCutoffTime: LocalTime = LocalTime.of(1, 0),
    val nightTiffinMinOtHours: BigDecimal = BigDecimal("2"),
    val nightShiftStartHour: Int = 16,
    val nightShiftEndHourExclusive: Int = 4,
    val offDayDefaultStatus: AttendanceStatus = AttendanceStatus.COMPENSATORY_DUTY,
    val doublePunchCooldownSeconds: Int = 60
) {
    val regularSpanMinutes: Long
        get() = (shiftWorkHours.coerceAtLeast(1) * 60L) + breakMinutes.coerceAtLeast(0).toLong()
}

/**
 * Result of evaluating a single shift punch pair (IN and optional OUT).
 * Zero automatic deduction is ever applied for short time.
 */
data class PunchEvaluationResult(
    val attendanceDate: LocalDate,
    val shiftType: ShiftType,
    val punchIn: LocalDateTime,
    val punchOut: LocalDateTime?,
    val regularEnd: LocalDateTime,
    val state: PunchEvaluationState,
    val isShipmentDuty: Boolean,
    val rawSpanMinutes: Long,
    val workedMinutes: Long,
    val rawOtMinutes: Long,
    val roundedOtMinutes: Long,
    val otHours: BigDecimal,
    val shortMinutes: Long,
    val qualifiesForTiffin: Boolean,
    val qualifiesForNightBill: Boolean,
    val targetStatus: AttendanceStatus
)
