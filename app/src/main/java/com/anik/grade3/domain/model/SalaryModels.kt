package com.anik.grade3.domain.model

import java.math.BigDecimal

/**
 * Exact Bengali attendance statuses matching salary.xlsx dropdown values.
 */
enum class AttendanceStatus(val labelBn: String) {
    WORKED("কাজ করেছি"),
    SICK_LEAVE("সিক লিভ"),
    CASUAL_LEAVE("ক্যাজুয়াল লিভ"),
    PAID_HOLIDAY("পেইড হলিডে"),
    COMPENSATORY_DUTY("বিকল্প ছুটি ডিউটি"),
    ABSENT("অনুপস্থিত"),
    WEEKLY_OFF("সাপ্তাহিক ছুটি"),
    SHIPMENT_DUTY("শিপমেন্ট ডিউটি"),
    UNSELECTED("");

    val isPaidDayRate: Boolean
        get() = this == WORKED ||
            this == SICK_LEAVE ||
            this == CASUAL_LEAVE ||
            this == PAID_HOLIDAY ||
            this == COMPENSATORY_DUTY

    companion object {
        fun fromLabelBn(label: String?): AttendanceStatus {
            if (label.isNullOrBlank()) return UNSELECTED
            val trimmed = label.trim()
            return entries.firstOrNull { it.labelBn == trimmed } ?: UNSELECTED
        }
    }
}

/**
 * Editable salary rate settings. Each month stores its own snapshot copy
 * so future changes never alter historical months or pay slips.
 */
data class SalarySettings(
    val basic: BigDecimal = BigDecimal("11040"),
    val houseRentPercent: BigDecimal = BigDecimal("50"),
    val medical: BigDecimal = BigDecimal("750"),
    val transport: BigDecimal = BigDecimal("450"),
    val food: BigDecimal = BigDecimal("1250"),
    val workingDays: Int = 26,
    val attendanceBonus: BigDecimal = BigDecimal("825"),
    val dailyDutyHours: BigDecimal = BigDecimal("8"),
    val otMultiplier: BigDecimal = BigDecimal("2"),
    val baseHours: BigDecimal = BigDecimal("208"),
    val nightBill: BigDecimal = BigDecimal("100"),
    val tiffinBill: BigDecimal = BigDecimal("27"),
    val pfPercent: BigDecimal = BigDecimal("8"),
    val pfEnabled: Boolean = true,
    val taxPercent: BigDecimal = BigDecimal("0")
)

/**
 * Manual per-month earnings and deduction overrides matching sheet 3.
 */
data class MonthlyAdjustments(
    val arrears: BigDecimal = BigDecimal.ZERO,
    val shortHoursDeduction: BigDecimal = BigDecimal.ZERO,
    val pfLoan: BigDecimal = BigDecimal.ZERO,
    val weeklyAdvance: BigDecimal = BigDecimal.ZERO,
    val apanBazar: BigDecimal = BigDecimal.ZERO,
    val compensatoryLeaveUsed: Int = 0
)

/**
 * Single calendar day input entry.
 */
data class DailyAttendanceInput(
    val dayOfMonth: Int,
    val status: AttendanceStatus = AttendanceStatus.UNSELECTED,
    val otHours: BigDecimal = BigDecimal.ZERO,
    val nightDuty: Boolean = false,
    val tiffin: Boolean = false
)

/**
 * Derived salary rates computed from a SalarySettings snapshot.
 */
data class DerivedRates(
    val houseRent: BigDecimal,
    val gross: BigDecimal,
    val dayRate: BigDecimal,
    val otRate: BigDecimal,
    val absentDeduction: BigDecimal,
    val perWageDay: BigDecimal,
    val pf: BigDecimal,
    val tax: BigDecimal
)

/**
 * Per-day calculated amounts and running total.
 */
data class DailyCalculation(
    val dayOfMonth: Int,
    val status: AttendanceStatus,
    val otHours: BigDecimal,
    val nightDuty: Boolean,
    val tiffin: Boolean,
    val dailyPay: BigDecimal,
    val otPay: BigDecimal,
    val nightPay: BigDecimal,
    val tiffinPay: BigDecimal,
    val dayTotal: BigDecimal,
    val runningTotal: BigDecimal
)

/**
 * Complete monthly calculation output used by Dashboard, Summary, and Pay Slip PDF.
 */
data class MonthlySummary(
    val year: Int,
    val month: Int,
    val calendarDays: Int,
    val rates: DerivedRates,
    val dailyCalculations: List<DailyCalculation>,
    val statusCounts: Map<AttendanceStatus, Int>,
    val workedDays: Int,
    val sickLeaveDays: Int,
    val casualLeaveDays: Int,
    val paidHolidayDays: Int,
    val weeklyOffDays: Int,
    val shipmentDutyDays: Int,
    val compensatoryDutyDays: Int,
    val absentDays: Int,
    val compensatoryLeaveEarned: Int,
    val compensatoryLeaveUsed: Int,
    val compensatoryLeaveBalance: Int,
    val nightDutyCount: Int,
    val tiffinCount: Int,
    val totalDailyPay: BigDecimal,
    val totalOtHours: BigDecimal,
    val totalOtPay: BigDecimal,
    val totalNightPay: BigDecimal,
    val totalTiffinPay: BigDecimal,
    val attendanceBonus: BigDecimal,
    val arrears: BigDecimal,
    val totalEarnings: BigDecimal,
    val shortHoursDeduction: BigDecimal,
    val pfLoan: BigDecimal,
    val pf: BigDecimal,
    val tax: BigDecimal,
    val totalDeductions: BigDecimal,
    val weeklyAdvance: BigDecimal,
    val apanBazar: BigDecimal,
    val netPay: BigDecimal,
    val payableWageDays: Int,
    val perWageDay: BigDecimal,
    val hasAttendanceEntries: Boolean = true
)
