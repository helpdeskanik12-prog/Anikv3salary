package com.anik.grade3.domain.calculator

import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.DailyAttendanceInput
import com.anik.grade3.domain.model.DailyCalculation
import com.anik.grade3.domain.model.DerivedRates
import com.anik.grade3.domain.model.MonthlyAdjustments
import com.anik.grade3.domain.model.MonthlySummary
import com.anik.grade3.domain.model.SalarySettings
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.YearMonth

/**
 * Pure Kotlin salary calculator matching salary.xlsx formulas exactly.
 *
 * Rules:
 * - Zero Android imports.
 * - Uses BigDecimal with DECIMAL128 precision internally; round only for display (2 decimals).
 */
object SalaryCalculator {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")
    private val THIRTY = BigDecimal("30")

    fun calendarDaysInMonth(year: Int, month1To12: Int): Int =
        YearMonth.of(year, month1To12).lengthOfMonth()

    fun computeRates(settings: SalarySettings): DerivedRates {
        val workingDaysBd = BigDecimal(settings.workingDays.coerceAtLeast(1))
        val baseHours = if (settings.baseHours.compareTo(BigDecimal.ZERO) > 0) {
            settings.baseHours
        } else {
            BigDecimal.ONE
        }

        val houseRent = settings.basic.multiply(settings.houseRentPercent, MC).divide(HUNDRED, MC)
        val gross = settings.basic
            .add(houseRent, MC)
            .add(settings.medical, MC)
            .add(settings.transport, MC)
            .add(settings.food, MC)

        val dayRate = gross.divide(workingDaysBd, MC)
        val otRate = settings.basic.divide(baseHours, MC).multiply(settings.otMultiplier, MC)
        val absentDeduction = settings.basic.divide(THIRTY, MC)
        val pf = if (settings.pfEnabled) {
            settings.basic.multiply(settings.pfPercent, MC).divide(HUNDRED, MC)
        } else {
            BigDecimal.ZERO
        }
        val tax = settings.basic.multiply(settings.taxPercent, MC).divide(HUNDRED, MC)

        return DerivedRates(
            houseRent = houseRent,
            gross = gross,
            dayRate = dayRate,
            otRate = otRate,
            absentDeduction = absentDeduction,
            perWageDay = absentDeduction,
            pf = pf,
            tax = tax
        )
    }

    fun calculateMonth(
        year: Int,
        month: Int,
        settings: SalarySettings = SalarySettings(),
        entries: List<DailyAttendanceInput> = emptyList(),
        adjustments: MonthlyAdjustments = MonthlyAdjustments()
    ): MonthlySummary {
        val daysInMonth = calendarDaysInMonth(year, month)
        val rates = computeRates(settings)
        val byDay = entries
            .filter { it.dayOfMonth in 1..daysInMonth }
            .associateBy { it.dayOfMonth }

        val dailyCalcs = ArrayList<DailyCalculation>(daysInMonth)
        val counts = mutableMapOf<AttendanceStatus, Int>()
        AttendanceStatus.entries.forEach { counts[it] = 0 }

        var runningTotal = BigDecimal.ZERO
        var totalDailyPay = BigDecimal.ZERO
        var totalOtHours = BigDecimal.ZERO
        var totalOtPay = BigDecimal.ZERO
        var totalNightPay = BigDecimal.ZERO
        var totalTiffinPay = BigDecimal.ZERO
        var nightCount = 0
        var tiffinCount = 0

        for (day in 1..daysInMonth) {
            val input = byDay[day] ?: DailyAttendanceInput(dayOfMonth = day)
            val status = input.status
            counts[status] = (counts[status] ?: 0) + 1

            val dailyPay = when {
                status.isPaidDayRate -> rates.dayRate
                status == AttendanceStatus.ABSENT -> rates.absentDeduction.negate()
                else -> BigDecimal.ZERO
            }

            val otHours = input.otHours.max(BigDecimal.ZERO)
            val otPay = otHours.multiply(rates.otRate, MC)
            val nightPay = if (input.nightDuty) {
                nightCount++
                settings.nightBill
            } else {
                BigDecimal.ZERO
            }
            val tiffinPay = if (input.tiffin) {
                tiffinCount++
                settings.tiffinBill
            } else {
                BigDecimal.ZERO
            }

            val dayTotal = dailyPay
                .add(otPay, MC)
                .add(nightPay, MC)
                .add(tiffinPay, MC)

            runningTotal = runningTotal.add(dayTotal, MC)
            totalDailyPay = totalDailyPay.add(dailyPay, MC)
            totalOtHours = totalOtHours.add(otHours, MC)
            totalOtPay = totalOtPay.add(otPay, MC)
            totalNightPay = totalNightPay.add(nightPay, MC)
            totalTiffinPay = totalTiffinPay.add(tiffinPay, MC)

            dailyCalcs.add(
                DailyCalculation(
                    dayOfMonth = day,
                    status = status,
                    otHours = otHours,
                    nightDuty = input.nightDuty,
                    tiffin = input.tiffin,
                    dailyPay = dailyPay,
                    otPay = otPay,
                    nightPay = nightPay,
                    tiffinPay = tiffinPay,
                    dayTotal = dayTotal,
                    runningTotal = runningTotal
                )
            )
        }

        val hasAttendanceEntries = byDay.values.any { input ->
            input.status != AttendanceStatus.UNSELECTED ||
                input.otHours.signum() > 0 ||
                input.nightDuty ||
                input.tiffin
        }

        val absentDays = counts[AttendanceStatus.ABSENT] ?: 0
        val compensatoryDutyDays = counts[AttendanceStatus.COMPENSATORY_DUTY] ?: 0

        val attendanceBonus = if (!hasAttendanceEntries || absentDays > 0) {
            BigDecimal.ZERO
        } else {
            settings.attendanceBonus
        }

        val appliedArrears = if (hasAttendanceEntries) adjustments.arrears else BigDecimal.ZERO
        val appliedShortDeduction = if (hasAttendanceEntries) adjustments.shortHoursDeduction else BigDecimal.ZERO
        val appliedPfLoan = if (hasAttendanceEntries) adjustments.pfLoan else BigDecimal.ZERO
        val appliedPf = if (hasAttendanceEntries) rates.pf else BigDecimal.ZERO
        val appliedTax = if (hasAttendanceEntries) rates.tax else BigDecimal.ZERO
        val appliedWeeklyAdvance = if (hasAttendanceEntries) adjustments.weeklyAdvance else BigDecimal.ZERO
        val appliedApanBazar = if (hasAttendanceEntries) adjustments.apanBazar else BigDecimal.ZERO

        val totalEarnings = if (!hasAttendanceEntries) {
            BigDecimal.ZERO
        } else {
            totalDailyPay
                .add(attendanceBonus, MC)
                .add(appliedArrears, MC)
                .add(totalOtPay, MC)
                .add(totalNightPay, MC)
                .add(totalTiffinPay, MC)
        }

        val totalDeductions = if (!hasAttendanceEntries) {
            BigDecimal.ZERO
        } else {
            appliedShortDeduction
                .add(appliedPfLoan, MC)
                .add(appliedPf, MC)
                .add(appliedTax, MC)
        }

        val netPay = if (!hasAttendanceEntries) {
            BigDecimal.ZERO
        } else {
            totalEarnings
                .subtract(totalDeductions, MC)
                .subtract(appliedWeeklyAdvance, MC)
                .subtract(appliedApanBazar, MC)
        }

        val compEarned = compensatoryDutyDays
        val compUsed = if (hasAttendanceEntries) adjustments.compensatoryLeaveUsed.coerceAtLeast(0) else 0

        return MonthlySummary(
            year = year,
            month = month,
            calendarDays = daysInMonth,
            rates = rates,
            dailyCalculations = dailyCalcs,
            statusCounts = counts,
            workedDays = counts[AttendanceStatus.WORKED] ?: 0,
            sickLeaveDays = counts[AttendanceStatus.SICK_LEAVE] ?: 0,
            casualLeaveDays = counts[AttendanceStatus.CASUAL_LEAVE] ?: 0,
            paidHolidayDays = counts[AttendanceStatus.PAID_HOLIDAY] ?: 0,
            weeklyOffDays = counts[AttendanceStatus.WEEKLY_OFF] ?: 0,
            shipmentDutyDays = counts[AttendanceStatus.SHIPMENT_DUTY] ?: 0,
            compensatoryDutyDays = compensatoryDutyDays,
            absentDays = absentDays,
            compensatoryLeaveEarned = compEarned,
            compensatoryLeaveUsed = compUsed,
            compensatoryLeaveBalance = compEarned - compUsed,
            nightDutyCount = nightCount,
            tiffinCount = tiffinCount,
            totalDailyPay = totalDailyPay,
            totalOtHours = totalOtHours,
            totalOtPay = totalOtPay,
            totalNightPay = totalNightPay,
            totalTiffinPay = totalTiffinPay,
            attendanceBonus = attendanceBonus,
            arrears = appliedArrears,
            totalEarnings = totalEarnings,
            shortHoursDeduction = appliedShortDeduction,
            pfLoan = appliedPfLoan,
            pf = appliedPf,
            tax = appliedTax,
            totalDeductions = totalDeductions,
            weeklyAdvance = appliedWeeklyAdvance,
            apanBazar = appliedApanBazar,
            netPay = netPay,
            payableWageDays = if (hasAttendanceEntries) daysInMonth else 0,
            perWageDay = rates.perWageDay,
            hasAttendanceEntries = hasAttendanceEntries
        )
    }

    /**
     * Round a BigDecimal strictly for display (2 decimal places, HALF_UP).
     */
    fun roundForDisplay(amount: BigDecimal): BigDecimal =
        amount.setScale(2, RoundingMode.HALF_UP)
}
