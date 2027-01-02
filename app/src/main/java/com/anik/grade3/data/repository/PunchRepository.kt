package com.anik.grade3.data.repository

import com.anik.grade3.data.dao.DailyAttendanceDao
import com.anik.grade3.data.dao.PunchRecordDao
import com.anik.grade3.data.entity.MonthSnapshotEntity
import com.anik.grade3.data.entity.PunchRecordEntity
import com.anik.grade3.domain.calculator.SalaryCalculator
import com.anik.grade3.domain.calculator.TimeOtEngine
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.DailyAttendanceInput
import com.anik.grade3.domain.model.PunchEvaluationResult
import com.anik.grade3.domain.model.PunchRuleSettings
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.MathContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

data class PunchDayMoneyBreakdown(
    val otPay: BigDecimal = BigDecimal.ZERO,
    val nightPay: BigDecimal = BigDecimal.ZERO,
    val tiffinPay: BigDecimal = BigDecimal.ZERO,
    val dayRatePay: BigDecimal = BigDecimal.ZERO,
    val dayTotal: BigDecimal = BigDecimal.ZERO
)

sealed class PunchActionResult {
    data class PunchedIn(val record: PunchRecordEntity) : PunchActionResult()
    data class PunchedOut(
        val record: PunchRecordEntity,
        val money: PunchDayMoneyBreakdown = PunchDayMoneyBreakdown()
    ) : PunchActionResult()
    data class BlockedDoublePunch(val remainingSeconds: Long) : PunchActionResult()
}

/**
 * Connects fingerprint punch records directly to Attendance, History, Summary, and Pay Slip.
 * Combines:
 * - Off-day detection on IN (weekly off / holiday -> user's default off-day status)
 * - Automatic OUT evaluation + daily attendance sync + day money breakdown
 * - Missing OUT reminder flow
 * - Manual correction marked "সংশোধিত" + delete support for History screen
 */
@Singleton
class PunchRepository @Inject constructor(
    private val punchDao: PunchRecordDao,
    private val attendanceDao: DailyAttendanceDao,
    private val salaryRepository: SalaryRepository,
    private val preferences: AppPreferencesRepository
) {
    fun observeOpenPunch(): Flow<PunchRecordEntity?> = punchDao.observeOpenPunch()

    fun observeLatestPunch(): Flow<PunchRecordEntity?> = punchDao.observeLatestPunch()

    fun observeRecentPunches(limit: Int = 20): Flow<List<PunchRecordEntity>> =
        punchDao.observeRecentPunches(limit)

    fun observeMonthPunches(yearMonth: String): Flow<List<PunchRecordEntity>> =
        punchDao.observeMonthPunches(yearMonth)

    fun observeMissingOutPunches(olderThanHours: Long = 14L): Flow<List<PunchRecordEntity>> {
        val cutoff = System.currentTimeMillis() - (olderThanHours * 60L * 60L * 1000L)
        return punchDao.observeMissingOutPunches(cutoff)
    }

    suspend fun recordAuthenticatedPunch(
        nowEpochMs: Long = System.currentTimeMillis(),
        rules: PunchRuleSettings? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PunchActionResult {
        val activeRules = rules ?: preferences.getPunchRuleSettings()
        val latest = punchDao.getLatestPunch()
        val lastTimestamp = latest?.punchOutEpochMs ?: latest?.punchInEpochMs
        if (TimeOtEngine.isAccidentalDoublePunch(lastTimestamp, nowEpochMs, activeRules.doublePunchCooldownSeconds)) {
            val elapsedSec = ((nowEpochMs - (lastTimestamp ?: nowEpochMs)) / 1000L).coerceAtLeast(0L)
            val remaining = (activeRules.doublePunchCooldownSeconds - elapsedSec).coerceAtLeast(1L)
            return PunchActionResult.BlockedDoublePunch(remaining)
        }

        val open = punchDao.getOpenPunch()
        val nowDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowEpochMs), zoneId)

        return if (open == null) {
            val date = nowDateTime.toLocalDate()
            val ymKey = MonthSnapshotEntity.key(date.year, date.monthValue)
            val existingEntry = attendanceDao.getEntry(ymKey, date.dayOfMonth)
            val existingStatus = existingEntry?.let {
                runCatching { AttendanceStatus.valueOf(it.statusName) }.getOrNull()
            }
            val isOffDayOrHoliday = existingStatus == AttendanceStatus.WEEKLY_OFF ||
                existingStatus == AttendanceStatus.PAID_HOLIDAY ||
                TimeOtEngine.isDefaultWeeklyOff(date, activeRules)

            val eval = TimeOtEngine.evaluate(
                punchIn = nowDateTime,
                punchOut = null,
                rules = activeRules,
                isOffDayOrHoliday = isOffDayOrHoliday
            )
            val entity = PunchRecordEntity(
                yearMonth = ymKey,
                dayOfMonth = date.dayOfMonth,
                punchInEpochMs = nowEpochMs,
                punchOutEpochMs = null,
                shiftTypeName = eval.shiftType.name,
                statusName = eval.targetStatus.name,
                otHours = "0",
                shortMinutes = 0L,
                qualifiesForTiffin = false,
                qualifiesForNightBill = false,
                createdAtEpochMs = nowEpochMs
            )
            val id = punchDao.upsertPunch(entity)
            syncToDailyAttendance(eval, note = "পাঞ্চ ইন")
            PunchActionResult.PunchedIn(entity.copy(id = id))
        } else {
            val inDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(open.punchInEpochMs), zoneId)
            val statusOverride = runCatching { AttendanceStatus.valueOf(open.statusName) }.getOrNull()
            val eval = TimeOtEngine.evaluate(
                punchIn = inDateTime,
                punchOut = nowDateTime,
                rules = activeRules,
                statusOverride = statusOverride
            )
            val updated = open.copy(
                punchOutEpochMs = nowEpochMs,
                shiftTypeName = eval.shiftType.name,
                statusName = eval.targetStatus.name,
                otHours = eval.otHours.toPlainString(),
                shortMinutes = eval.shortMinutes,
                qualifiesForTiffin = eval.qualifiesForTiffin,
                qualifiesForNightBill = eval.qualifiesForNightBill
            )
            punchDao.upsertPunch(updated)
            syncToDailyAttendance(eval, note = "পাঞ্চ লগ থেকে আপডেট")
            val money = computeDayMoney(
                year = eval.attendanceDate.year,
                month = eval.attendanceDate.monthValue,
                status = eval.targetStatus,
                otHours = eval.otHours,
                nightDuty = eval.qualifiesForNightBill,
                tiffin = eval.qualifiesForTiffin
            )
            PunchActionResult.PunchedOut(updated, money)
        }
    }

    suspend fun correctPunch(
        recordId: Long,
        newInEpochMs: Long,
        newOutEpochMs: Long?,
        statusOverride: AttendanceStatus?,
        correctionNote: String,
        rules: PunchRuleSettings? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Result<PunchRecordEntity> = runCatching {
        val existing = punchDao.getPunchById(recordId)
            ?: error("পাঞ্চ রেকর্ড পাওয়া যায়নি।")
        require(newOutEpochMs == null || newOutEpochMs >= newInEpochMs) {
            "পাঞ্চ আউট সময় পাঞ্চ ইন-এর আগে হতে পারে না।"
        }

        val activeRules = rules ?: preferences.getPunchRuleSettings()
        val inDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(newInEpochMs), zoneId)
        val outDateTime = newOutEpochMs?.let {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(it), zoneId)
        }
        val eval = TimeOtEngine.evaluate(
            punchIn = inDateTime,
            punchOut = outDateTime,
            rules = activeRules,
            statusOverride = statusOverride
        )

        val updated = existing.copy(
            yearMonth = MonthSnapshotEntity.key(eval.attendanceDate.year, eval.attendanceDate.monthValue),
            dayOfMonth = eval.attendanceDate.dayOfMonth,
            punchInEpochMs = newInEpochMs,
            punchOutEpochMs = newOutEpochMs,
            shiftTypeName = eval.shiftType.name,
            statusName = eval.targetStatus.name,
            otHours = eval.otHours.toPlainString(),
            shortMinutes = eval.shortMinutes,
            qualifiesForTiffin = eval.qualifiesForTiffin,
            qualifiesForNightBill = eval.qualifiesForNightBill,
            isManualCorrection = true,
            correctionNote = correctionNote.trim().ifBlank { "সংশোধিত" }
        )
        punchDao.upsertPunch(updated)
        if (newOutEpochMs != null) {
            val note = if (correctionNote.isNotBlank()) "সংশোধিত: ${correctionNote.trim()}" else "সংশোধিত"
            syncToDailyAttendance(eval, note = note)
        }
        updated
    }

    suspend fun deletePunch(recordId: Long) {
        punchDao.deletePunchById(recordId)
    }

    private suspend fun syncToDailyAttendance(eval: PunchEvaluationResult, note: String) {
        salaryRepository.saveDailyAttendance(
            year = eval.attendanceDate.year,
            month = eval.attendanceDate.monthValue,
            input = DailyAttendanceInput(
                dayOfMonth = eval.attendanceDate.dayOfMonth,
                status = eval.targetStatus,
                otHours = eval.otHours,
                nightDuty = eval.qualifiesForNightBill,
                tiffin = eval.qualifiesForTiffin
            ),
            note = note
        )
    }

    suspend fun computeDayMoney(
        year: Int,
        month: Int,
        status: AttendanceStatus,
        otHours: BigDecimal,
        nightDuty: Boolean,
        tiffin: Boolean
    ): PunchDayMoneyBreakdown {
        val snapshot = salaryRepository.ensureMonthSnapshot(year, month)
        val settings = snapshot.toSalarySettings()
        val rates = SalaryCalculator.computeRates(settings)
        val mc = MathContext.DECIMAL128

        val dayRatePay = if (status.isPaidDayRate) rates.dayRate else BigDecimal.ZERO
        val otPay = otHours.max(BigDecimal.ZERO).multiply(rates.otRate, mc)
        val nightPay = if (nightDuty) settings.nightBill else BigDecimal.ZERO
        val tiffinPay = if (tiffin) settings.tiffinBill else BigDecimal.ZERO
        val dayTotal = dayRatePay.add(otPay, mc).add(nightPay, mc).add(tiffinPay, mc)

        return PunchDayMoneyBreakdown(
            otPay = otPay,
            nightPay = nightPay,
            tiffinPay = tiffinPay,
            dayRatePay = dayRatePay,
            dayTotal = dayTotal
        )
    }
}
