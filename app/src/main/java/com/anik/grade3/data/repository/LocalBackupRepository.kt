package com.anik.grade3.data.repository

import androidx.room.withTransaction
import com.anik.grade3.data.db.Grade3Database
import com.anik.grade3.data.entity.DailyAttendanceEntity
import com.anik.grade3.data.entity.IdentityProfileEntity
import com.anik.grade3.data.entity.MonthSnapshotEntity
import com.anik.grade3.domain.model.GradeWageRow
import com.anik.grade3.domain.model.SalarySettings
import com.anik.grade3.domain.model.WageTableStatus
import com.anik.grade3.domain.model.WageTableVersion
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupSnapshotDto(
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
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class BackupAttendanceDto(
    val yearMonth: String,
    val dayOfMonth: Int,
    val statusName: String,
    val otHours: String = "0",
    val nightDuty: Boolean = false,
    val tiffin: Boolean = false,
    val note: String = ""
)

@Serializable
data class BackupIdentityDto(
    val name: String = "",
    val employeeId: String = "",
    val designation: String = "",
    val department: String = "",
    val section: String = "",
    val line: String = "",
    val grade: String = "গ্রেড ৩",
    val factory: String = "",
    val joiningDate: String = "",
    val phone: String = "",
    val bloodGroup: String = "",
    val address: String = "",
    val customFieldsJson: String = "[]"
)

@Serializable
data class BackupWageGradeDto(
    val grade: Int,
    val labelBn: String,
    val basic: String,
    val houseRentPercent: String,
    val medical: String,
    val transport: String,
    val food: String
)

@Serializable
data class BackupWageTableDto(
    val id: String,
    val name: String,
    val effectiveDate: String,
    val status: String,
    val sourceNote: String,
    val grades: List<BackupWageGradeDto>
)

@Serializable
data class BackupSalarySettingsDto(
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
    val taxPercent: String
)

@Serializable
data class AppBackupPayload(
    val formatVersion: Int = 1,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val selectedGrade: Int = 3,
    val defaultSettings: BackupSalarySettingsDto,
    val wageTable: BackupWageTableDto,
    val snapshots: List<BackupSnapshotDto>,
    val attendances: List<BackupAttendanceDto>,
    val identity: BackupIdentityDto? = null
)

data class BackupRestoreResult(
    val monthsRestored: Int,
    val attendanceRowsRestored: Int
)

/**
 * Offline JSON backup/restore repository using SAF streams (no INTERNET or storage permissions).
 * Preserves existing local photo paths when restoring identity text fields.
 */
@Singleton
class LocalBackupRepository @Inject constructor(
    private val database: Grade3Database,
    private val preferences: AppPreferencesRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportJson(): String {
        val snapshots = database.monthSnapshotDao().getAllSnapshots()
        val attendances = database.dailyAttendanceDao().getAllEntries()
        val identity = database.identityProfileDao().getProfile()
        val settings = preferences.getDefaultSettings()
        val wageTable = preferences.activeWageTableFlow.first()
        val selectedGrade = preferences.selectedGradeFlow.first()

        val payload = AppBackupPayload(
            formatVersion = 1,
            exportedAtEpochMs = System.currentTimeMillis(),
            selectedGrade = selectedGrade,
            defaultSettings = settings.toDto(),
            wageTable = wageTable.toDto(),
            snapshots = snapshots.map { it.toDto() },
            attendances = attendances.map { it.toDto() },
            identity = identity?.toDto()
        )
        return json.encodeToString(payload)
    }

    suspend fun restoreJson(rawJson: String): Result<BackupRestoreResult> = runCatching {
        val payload = json.decodeFromString<AppBackupPayload>(rawJson)
        require(payload.formatVersion >= 1) { "অসমর্থিত ব্যাকআপ ফরম্যাট" }

        database.withTransaction {
            val snapshotEntities = payload.snapshots.map { it.toEntity() }
            if (snapshotEntities.isNotEmpty()) {
                database.monthSnapshotDao().upsertSnapshots(snapshotEntities)
            }

            val attendanceEntities = payload.attendances.map { it.toEntity() }
            if (attendanceEntities.isNotEmpty()) {
                database.dailyAttendanceDao().upsertEntries(attendanceEntities)
            }

            payload.identity?.let { dto ->
                val existing = database.identityProfileDao().getProfile()
                database.identityProfileDao().upsertProfile(
                    IdentityProfileEntity(
                        id = 1,
                        name = dto.name,
                        employeeId = dto.employeeId,
                        designation = dto.designation,
                        department = dto.department,
                        section = dto.section,
                        line = dto.line,
                        grade = dto.grade,
                        factory = dto.factory,
                        joiningDate = dto.joiningDate,
                        phone = dto.phone,
                        bloodGroup = dto.bloodGroup,
                        address = dto.address,
                        photoPath = existing?.photoPath ?: "",
                        idFrontPath = existing?.idFrontPath ?: "",
                        idBackPath = existing?.idBackPath ?: "",
                        customFieldsJson = dto.customFieldsJson
                    )
                )
            }
        }

        preferences.saveDefaultSettings(payload.defaultSettings.toDomain())
        preferences.saveWageTable(payload.wageTable.toDomain())
        preferences.setSelectedGrade(payload.selectedGrade)

        BackupRestoreResult(
            monthsRestored = payload.snapshots.size,
            attendanceRowsRestored = payload.attendances.size
        )
    }

    private fun SalarySettings.toDto() = BackupSalarySettingsDto(
        basic = basic.toPlainString(),
        houseRentPercent = houseRentPercent.toPlainString(),
        medical = medical.toPlainString(),
        transport = transport.toPlainString(),
        food = food.toPlainString(),
        workingDays = workingDays,
        attendanceBonus = attendanceBonus.toPlainString(),
        dailyDutyHours = dailyDutyHours.toPlainString(),
        otMultiplier = otMultiplier.toPlainString(),
        baseHours = baseHours.toPlainString(),
        nightBill = nightBill.toPlainString(),
        tiffinBill = tiffinBill.toPlainString(),
        pfPercent = pfPercent.toPlainString(),
        pfEnabled = pfEnabled,
        taxPercent = taxPercent.toPlainString()
    )

    private fun BackupSalarySettingsDto.toDomain() = SalarySettings(
        basic = basic.toBd(BigDecimal("11040")),
        houseRentPercent = houseRentPercent.toBd(BigDecimal("50")),
        medical = medical.toBd(BigDecimal("750")),
        transport = transport.toBd(BigDecimal("450")),
        food = food.toBd(BigDecimal("1250")),
        workingDays = workingDays.coerceIn(1, 31),
        attendanceBonus = attendanceBonus.toBd(BigDecimal("825")),
        dailyDutyHours = dailyDutyHours.toBd(BigDecimal("8")),
        otMultiplier = otMultiplier.toBd(BigDecimal("2")),
        baseHours = baseHours.toBd(BigDecimal("208")).takeIf { it > BigDecimal.ZERO } ?: BigDecimal("208"),
        nightBill = nightBill.toBd(BigDecimal("100")),
        tiffinBill = tiffinBill.toBd(BigDecimal("27")),
        pfPercent = pfPercent.toBd(BigDecimal("8")),
        pfEnabled = pfEnabled,
        taxPercent = taxPercent.toBd(BigDecimal.ZERO)
    )

    private fun WageTableVersion.toDto() = BackupWageTableDto(
        id = id,
        name = name,
        effectiveDate = effectiveDate,
        status = status.name,
        sourceNote = sourceNote,
        grades = grades.map { g ->
            BackupWageGradeDto(
                grade = g.grade,
                labelBn = g.labelBn,
                basic = g.basic.toPlainString(),
                houseRentPercent = g.houseRentPercent.toPlainString(),
                medical = g.medical.toPlainString(),
                transport = g.transport.toPlainString(),
                food = g.food.toPlainString()
            )
        }
    )

    private fun BackupWageTableDto.toDomain() = WageTableVersion(
        id = id,
        name = name,
        effectiveDate = effectiveDate,
        status = runCatching { WageTableStatus.valueOf(status) }.getOrDefault(WageTableStatus.DRAFT),
        sourceNote = sourceNote,
        grades = grades.map { g ->
            GradeWageRow(
                grade = g.grade,
                labelBn = g.labelBn,
                basic = g.basic.toBd(BigDecimal.ZERO),
                houseRentPercent = g.houseRentPercent.toBd(BigDecimal("50")),
                medical = g.medical.toBd(BigDecimal("1000")),
                transport = g.transport.toBd(BigDecimal("730")),
                food = g.food.toBd(BigDecimal("1500"))
            )
        }
    )

    private fun MonthSnapshotEntity.toDto() = BackupSnapshotDto(
        yearMonth = yearMonth,
        year = year,
        month = month,
        basic = basic,
        houseRentPercent = houseRentPercent,
        medical = medical,
        transport = transport,
        food = food,
        workingDays = workingDays,
        attendanceBonus = attendanceBonus,
        dailyDutyHours = dailyDutyHours,
        otMultiplier = otMultiplier,
        baseHours = baseHours,
        nightBill = nightBill,
        tiffinBill = tiffinBill,
        pfPercent = pfPercent,
        pfEnabled = pfEnabled,
        taxPercent = taxPercent,
        arrears = arrears,
        shortHoursDeduction = shortHoursDeduction,
        pfLoan = pfLoan,
        weeklyAdvance = weeklyAdvance,
        apanBazar = apanBazar,
        compensatoryLeaveUsed = compensatoryLeaveUsed,
        updatedAtEpochMs = updatedAtEpochMs
    )

    private fun BackupSnapshotDto.toEntity() = MonthSnapshotEntity(
        yearMonth = yearMonth,
        year = year,
        month = month,
        basic = basic,
        houseRentPercent = houseRentPercent,
        medical = medical,
        transport = transport,
        food = food,
        workingDays = workingDays,
        attendanceBonus = attendanceBonus,
        dailyDutyHours = dailyDutyHours,
        otMultiplier = otMultiplier,
        baseHours = baseHours,
        nightBill = nightBill,
        tiffinBill = tiffinBill,
        pfPercent = pfPercent,
        pfEnabled = pfEnabled,
        taxPercent = taxPercent,
        arrears = arrears,
        shortHoursDeduction = shortHoursDeduction,
        pfLoan = pfLoan,
        weeklyAdvance = weeklyAdvance,
        apanBazar = apanBazar,
        compensatoryLeaveUsed = compensatoryLeaveUsed,
        updatedAtEpochMs = if (updatedAtEpochMs > 0L) updatedAtEpochMs else System.currentTimeMillis()
    )

    private fun DailyAttendanceEntity.toDto() = BackupAttendanceDto(
        yearMonth = yearMonth,
        dayOfMonth = dayOfMonth,
        statusName = statusName,
        otHours = otHours,
        nightDuty = nightDuty,
        tiffin = tiffin,
        note = note
    )

    private fun BackupAttendanceDto.toEntity() = DailyAttendanceEntity(
        yearMonth = yearMonth,
        dayOfMonth = dayOfMonth,
        statusName = statusName,
        otHours = otHours,
        nightDuty = nightDuty,
        tiffin = tiffin,
        note = note
    )

    private fun IdentityProfileEntity.toDto() = BackupIdentityDto(
        name = name,
        employeeId = employeeId,
        designation = designation,
        department = department,
        section = section,
        line = line,
        grade = grade,
        factory = factory,
        joiningDate = joiningDate,
        phone = phone,
        bloodGroup = bloodGroup,
        address = address,
        customFieldsJson = customFieldsJson
    )

    private fun String.toBd(fallback: BigDecimal): BigDecimal =
        trim().toBigDecimalOrNull() ?: fallback
}
