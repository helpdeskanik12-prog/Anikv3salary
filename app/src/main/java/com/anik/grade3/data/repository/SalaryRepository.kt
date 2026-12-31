package com.anik.grade3.data.repository

import com.anik.grade3.data.dao.DailyAttendanceDao
import com.anik.grade3.data.dao.IdentityProfileDao
import com.anik.grade3.data.dao.MonthSnapshotDao
import com.anik.grade3.data.entity.DailyAttendanceEntity
import com.anik.grade3.data.entity.MonthSnapshotEntity
import com.anik.grade3.domain.calculator.SalaryCalculator
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.DailyAttendanceInput
import com.anik.grade3.domain.model.MonthlyAdjustments
import com.anik.grade3.domain.model.MonthlySummary
import com.anik.grade3.domain.model.SalarySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SalaryRepository @Inject constructor(
    private val snapshotDao: MonthSnapshotDao,
    private val attendanceDao: DailyAttendanceDao,
    private val identityProfileDao: IdentityProfileDao,
    private val preferences: AppPreferencesRepository
) {
    /**
     * Observes a month's complete calculation derived solely from SalaryCalculator.
     * If the month has no snapshot yet, it previews using current default settings
     * until data is saved (at which point a snapshot is locked to that month).
     */
    fun observeMonthSummary(year: Int, month: Int): Flow<MonthlySummary> {
        val key = MonthSnapshotEntity.key(year, month)
        return combine(
            snapshotDao.observeSnapshot(key),
            attendanceDao.observeEntries(key),
            preferences.defaultSettingsFlow
        ) { snapshot, entries, defaults ->
            val settings = snapshot?.toSalarySettings() ?: defaults
            val adjustments = snapshot?.toMonthlyAdjustments() ?: MonthlyAdjustments()
            val domainEntries = entries.map { it.toDomain() }
            SalaryCalculator.calculateMonth(
                year = year,
                month = month,
                settings = settings,
                entries = domainEntries,
                adjustments = adjustments
            )
        }
    }

    fun observeMonthSnapshot(year: Int, month: Int): Flow<MonthSnapshotEntity?> =
        snapshotDao.observeSnapshot(MonthSnapshotEntity.key(year, month))

    fun observeAllMonthSummaries(): Flow<List<MonthlySummary>> =
        combine(
            snapshotDao.observeAllSnapshots(),
            attendanceDao.observeAllEntries()
        ) { snapshots, allEntries ->
            val entriesByMonth = allEntries.groupBy { it.yearMonth }
            snapshots.map { snapshot ->
                val domainEntries = entriesByMonth[snapshot.yearMonth]
                    .orEmpty()
                    .map { it.toDomain() }
                SalaryCalculator.calculateMonth(
                    year = snapshot.year,
                    month = snapshot.month,
                    settings = snapshot.toSalarySettings(),
                    entries = domainEntries,
                    adjustments = snapshot.toMonthlyAdjustments()
                )
            }
        }

    suspend fun ensureMonthSnapshot(year: Int, month: Int): MonthSnapshotEntity {
        val key = MonthSnapshotEntity.key(year, month)
        val existing = snapshotDao.getSnapshot(key)
        if (existing != null) return existing
        val defaults = preferences.getDefaultSettings()
        val companyName = identityProfileDao.getProfile()?.factory.orEmpty()
        val created = MonthSnapshotEntity.from(year, month, defaults, companyName = companyName)
        snapshotDao.upsertSnapshot(created)
        return created
    }

    suspend fun updateMonthSettings(year: Int, month: Int, settings: SalarySettings) {
        val current = ensureMonthSnapshot(year, month)
        val updated = MonthSnapshotEntity.from(
            year = year,
            month = month,
            settings = settings,
            adjustments = current.toMonthlyAdjustments(),
            companyName = current.companyName
        )
        snapshotDao.upsertSnapshot(updated)
    }

    suspend fun updateMonthAdjustments(year: Int, month: Int, adjustments: MonthlyAdjustments) {
        val current = ensureMonthSnapshot(year, month)
        val updated = MonthSnapshotEntity.from(
            year = year,
            month = month,
            settings = current.toSalarySettings(),
            adjustments = adjustments,
            companyName = current.companyName
        )
        snapshotDao.upsertSnapshot(updated)
    }

    suspend fun saveDailyAttendance(
        year: Int,
        month: Int,
        input: DailyAttendanceInput,
        note: String = ""
    ) {
        val snapshot = ensureMonthSnapshot(year, month)
        if (input.status == AttendanceStatus.UNSELECTED &&
            input.otHours.signum() == 0 &&
            !input.nightDuty &&
            !input.tiffin &&
            note.isBlank()
        ) {
            attendanceDao.deleteEntry(snapshot.yearMonth, input.dayOfMonth)
        } else {
            attendanceDao.upsertEntry(DailyAttendanceEntity.from(snapshot.yearMonth, input, note))
        }
    }

    suspend fun saveBulkAttendance(year: Int, month: Int, inputs: List<DailyAttendanceInput>) {
        if (inputs.isEmpty()) return
        val snapshot = ensureMonthSnapshot(year, month)
        val entities = inputs.map { DailyAttendanceEntity.from(snapshot.yearMonth, it) }
        attendanceDao.upsertEntries(entities)
    }

    suspend fun clearDailyAttendance(year: Int, month: Int, dayOfMonth: Int) {
        val key = MonthSnapshotEntity.key(year, month)
        attendanceDao.deleteEntry(key, dayOfMonth)
    }

    suspend fun deleteMonth(year: Int, month: Int) {
        snapshotDao.deleteSnapshot(MonthSnapshotEntity.key(year, month))
    }
}
