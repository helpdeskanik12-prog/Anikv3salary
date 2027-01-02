package com.anik.grade3.data.repository

import com.anik.grade3.data.dao.DailyAttendanceDao
import com.anik.grade3.data.dao.PunchRecordDao
import com.anik.grade3.data.entity.MonthSnapshotEntity
import com.anik.grade3.data.entity.PunchRecordEntity
import com.anik.grade3.domain.calculator.SalaryCalculator
import com.anik.grade3.domain.calculator.TimeOtEngine
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.DailyAttendanceInput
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
        val money: PunchDayMoneyBreakdown
    ) : PunchActionResult()
    data class BlockedDoublePunch(val remainingSeconds: Long) : PunchActionResult()
}

/**
 * Connects fingerprint punch records directly to Attendance, Summary, and Pay Slip via SalaryRepository.
 * One IN/OUT punch automatically calculates hours, OT, OT money, night bill, tiffin, and day total.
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

    fun observeRecentPunches(limit: Int = 10): Flow<List<PunchRecordEntity>> =
        punchDao.observeRecentPunches(limit)

    /**
     * Observes IN punches older than [olderThanHours] (default 14h) that still have no OUT punch.
     * Never guesses an OUT time; used only to remind the user to correct manually.
     */
    fun observeMissingOutPunches(olderThanHours: Long = 14L): Flow<List<PunchRecordEntity>> {
        val cutoff = System.currentTimeMillis() - (olderThanHours * 60L * 60L * 1000L)
        return punchDao.observeMissingOutPunches(cutoff)
    }

    suspend fun recordAuthenticatedPunch(
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PunchActionResult {
        val rules = preferences.getPunchRules()
        val latest = punchDao.getLatestPunch()
        val lastTimestamp = latest?.punchOutEpochMs ?: latest?.punchInEpochMs
        if (TimeOtEngine.isAccidentalDoublePunch(lastTimestamp, nowEpochMs, rules.doublePunchCooldownSeconds)) {
            val elapsedSec = ((nowEpochMs - (lastTimestamp ?: nowEpochMs)) / 1000L).coerceAtLeast(0L)
            val remaining = (rules.doublePunchCooldownSeconds - elapsedSec).coerceAtLeast(1L)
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
                existingStatus == AttendanceStatus.PAID_HOLIDAY

            val eval = TimeOtEngine.evaluate(
                punchIn = nowDateTime,
                punchOut = null,
                rules = rules,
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

            // Immediately sync status to Attendance / Dashboard / Summary / PaySlip
            salaryRepository.saveDailyAttendance(
                year = date.year,
                month = date.monthValue,
                input = DailyAttendanceInput(
                    dayOfMonth = date.dayOfMonth,
                    status = eval.targetStatus,
                    otHours = BigDecimal.ZERO,
                    nightDuty = false,
                    tiffin = false
                ),
                note = "পাঞ্চ ইন"
            )

            PunchActionResult.PunchedIn(entity.copy(id = id))
        } else {
            val inDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(open.punchInEpochMs), zoneId)
            val statusOverride = runCatching { AttendanceStatus.valueOf(open.statusName) }.getOrNull()
            val eval = TimeOtEngine.evaluate(
                punchIn = inDateTime,
                punchOut = nowDateTime,
                rules = rules,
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

            val date = eval.attendanceDate
            salaryRepository.saveDailyAttendance(
                year = date.year,
                month = date.monthValue,
                input = DailyAttendanceInput(
                    dayOfMonth = date.dayOfMonth,
                    status = eval.targetStatus,
                    otHours = eval.otHours,
                    nightDuty = eval.qualifiesForNightBill,
                    tiffin = eval.qualifiesForTiffin
                ),
                note = if (updated.isManualCorrection) "সংশোধিত" else "অটো পাঞ্চ"
            )

            val money = computeDayMoney(date.year, date.monthValue, eval.targetStatus, eval.otHours, eval.qualifiesForNightBill, eval.qualifiesForTiffin)
            PunchActionResult.PunchedOut(updated, money)
        }
    }

    /**
     * Manually corrects a punch record (including Missing OUT), marks it "সংশোধিত",
     * re-evaluates using TimeOtEngine, and updates Attendance / Summary / PaySlip immediately.
     */
    suspend fun correctPunch(
        punchId: Long,
        newInEpochMs: Long,
        newOutEpochMs: Long?,
        statusOverride: AttendanceStatus,
        note: String = "",
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Result<PunchRecordEntity> = runCatching {
        val existing = punchDao.getPunchById(punchId) ?: error("পাঞ্চ রেকর্ড পাওয়া যায়নি")
        val rules = preferences.getPunchRules()
        val inDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(newInEpochMs), zoneId)
        val outDateTime = newOutEpochMs?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), zoneId) }

        if (outDateTime != null && outDateTime.isBefore(inDateTime)) {
            error("OUT সময় IN সময়ের আগে হতে পারে না")
        }

        val eval = TimeOtEngine.evaluate(
            punchIn = inDateTime,
            punchOut = outDateTime,
            rules = rules,
            statusOverride = statusOverride
        )
        val date = eval.attendanceDate
        val ymKey = MonthSnapshotEntity.key(date.year, date.monthValue)
        val updated = existing.copy(
            yearMonth = ymKey,
            dayOfMonth = date.dayOfMonth,
            punchInEpochMs = newInEpochMs,
            punchOutEpochMs = newOutEpochMs,
            shiftTypeName = eval.shiftType.name,
            statusName = eval.targetStatus.name,
            otHours = eval.otHours.toPlainString(),
            shortMinutes = eval.shortMinutes,
            qualifiesForTiffin = eval.qualifiesForTiffin,
            qualifiesForNightBill = eval.qualifiesForNightBill,
            isManualCorrection = true,
            correctionNote = note.trim().ifBlank { "সংশোধিত" }
        )
        punchDao.upsertPunch(updated)

        salaryRepository.saveDailyAttendance(
            year = date.year,
            month = date.monthValue,
            input = DailyAttendanceInput(
                dayOfMonth = date.dayOfMonth,
                status = eval.targetStatus,
                otHours = eval.otHours,
                nightDuty = eval.qualifiesForNightBill,
                tiffin = eval.qualifiesForTiffin
            ),
            note = "সংশোধিত${note.trim().takeIf { it.isNotEmpty() }?.let { ": $it" } ?: ""}"
        )

        updated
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
