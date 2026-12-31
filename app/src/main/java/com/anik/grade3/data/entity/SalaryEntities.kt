package com.anik.grade3.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.DailyAttendanceInput
import com.anik.grade3.domain.model.MonthlyAdjustments
import com.anik.grade3.domain.model.SalarySettings
import java.math.BigDecimal

/**
 * Each month owns its own immutable-by-default copy of salary settings and manual adjustments
 * so future rate changes never alter historical months or pay slips.
 * Monetary values are stored as exact decimal strings to preserve BigDecimal precision.
 */
@Entity(tableName = "month_snapshots")
data class MonthSnapshotEntity(
    @PrimaryKey
    val yearMonth: String,
    val year: Int,
    val month: Int,
    val basic: String,
    val houseRentPercent: String,
    val medical: String,
    val transport: String,
    val food: String,
    val workingDays: Int,
    val attendanceBonus: String,
    val dailyDutyHours: String,
    val otMultiplier: String,
    val baseHours: String,
    val nightBill: String,
    val tiffinBill: String,
    val pfPercent: String,
    val pfEnabled: Boolean = true,
    val taxPercent: String,
    val arrears: String = "0",
    val shortHoursDeduction: String = "0",
    val pfLoan: String = "0",
    val weeklyAdvance: String = "0",
    val apanBazar: String = "0",
    val compensatoryLeaveUsed: Int = 0,
    val companyName: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun toSalarySettings(): SalarySettings = SalarySettings(
        basic = basic.toBigDecimalOrZero(),
        houseRentPercent = houseRentPercent.toBigDecimalOrZero(),
        medical = medical.toBigDecimalOrZero(),
        transport = transport.toBigDecimalOrZero(),
        food = food.toBigDecimalOrZero(),
        workingDays = workingDays,
        attendanceBonus = attendanceBonus.toBigDecimalOrZero(),
        dailyDutyHours = dailyDutyHours.toBigDecimalOrZero(),
        otMultiplier = otMultiplier.toBigDecimalOrZero(),
        baseHours = baseHours.toBigDecimalOrZero(),
        nightBill = nightBill.toBigDecimalOrZero(),
        tiffinBill = tiffinBill.toBigDecimalOrZero(),
        pfPercent = pfPercent.toBigDecimalOrZero(),
        pfEnabled = pfEnabled,
        taxPercent = taxPercent.toBigDecimalOrZero()
    )

    fun toMonthlyAdjustments(): MonthlyAdjustments = MonthlyAdjustments(
        arrears = arrears.toBigDecimalOrZero(),
        shortHoursDeduction = shortHoursDeduction.toBigDecimalOrZero(),
        pfLoan = pfLoan.toBigDecimalOrZero(),
        weeklyAdvance = weeklyAdvance.toBigDecimalOrZero(),
        apanBazar = apanBazar.toBigDecimalOrZero(),
        compensatoryLeaveUsed = compensatoryLeaveUsed
    )

    companion object {
        fun key(year: Int, month: Int): String = "%04d-%02d".format(year, month)

        fun from(
            year: Int,
            month: Int,
            settings: SalarySettings,
            adjustments: MonthlyAdjustments = MonthlyAdjustments(),
            companyName: String = ""
        ): MonthSnapshotEntity = MonthSnapshotEntity(
            yearMonth = key(year, month),
            year = year,
            month = month,
            basic = settings.basic.toPlainString(),
            houseRentPercent = settings.houseRentPercent.toPlainString(),
            medical = settings.medical.toPlainString(),
            transport = settings.transport.toPlainString(),
            food = settings.food.toPlainString(),
            workingDays = settings.workingDays,
            attendanceBonus = settings.attendanceBonus.toPlainString(),
            dailyDutyHours = settings.dailyDutyHours.toPlainString(),
            otMultiplier = settings.otMultiplier.toPlainString(),
            baseHours = settings.baseHours.toPlainString(),
            nightBill = settings.nightBill.toPlainString(),
            tiffinBill = settings.tiffinBill.toPlainString(),
            pfPercent = settings.pfPercent.toPlainString(),
            pfEnabled = settings.pfEnabled,
            taxPercent = settings.taxPercent.toPlainString(),
            arrears = adjustments.arrears.toPlainString(),
            shortHoursDeduction = adjustments.shortHoursDeduction.toPlainString(),
            pfLoan = adjustments.pfLoan.toPlainString(),
            weeklyAdvance = adjustments.weeklyAdvance.toPlainString(),
            apanBazar = adjustments.apanBazar.toPlainString(),
            compensatoryLeaveUsed = adjustments.compensatoryLeaveUsed,
            companyName = companyName,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }
}

@Entity(
    tableName = "daily_attendance",
    primaryKeys = ["yearMonth", "dayOfMonth"],
    foreignKeys = [
        ForeignKey(
            entity = MonthSnapshotEntity::class,
            parentColumns = ["yearMonth"],
            childColumns = ["yearMonth"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("yearMonth")]
)
data class DailyAttendanceEntity(
    val yearMonth: String,
    val dayOfMonth: Int,
    val statusName: String,
    val otHours: String = "0",
    val nightDuty: Boolean = false,
    val tiffin: Boolean = false,
    val note: String = ""
) {
    fun toDomain(): DailyAttendanceInput {
        val status = runCatching { AttendanceStatus.valueOf(statusName) }
            .getOrDefault(AttendanceStatus.UNSELECTED)
        return DailyAttendanceInput(
            dayOfMonth = dayOfMonth,
            status = status,
            otHours = otHours.toBigDecimalOrZero(),
            nightDuty = nightDuty,
            tiffin = tiffin
        )
    }

    companion object {
        fun from(yearMonth: String, input: DailyAttendanceInput, note: String = ""): DailyAttendanceEntity =
            DailyAttendanceEntity(
                yearMonth = yearMonth,
                dayOfMonth = input.dayOfMonth,
                statusName = input.status.name,
                otHours = input.otHours.toPlainString(),
                nightDuty = input.nightDuty,
                tiffin = input.tiffin,
                note = note
            )
    }
}

internal fun String.toBigDecimalOrZero(): BigDecimal =
    this.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
