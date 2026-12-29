package com.anik.grade3.data.repository

import com.anik.grade3.data.dao.PunchRecordDao
import com.anik.grade3.data.entity.MonthSnapshotEntity
import com.anik.grade3.data.entity.PunchRecordEntity
import com.anik.grade3.domain.calculator.TimeOtEngine
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.PunchRuleSettings
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

sealed class PunchActionResult {
    data class PunchedIn(val record: PunchRecordEntity) : PunchActionResult()
    data class PunchedOut(val record: PunchRecordEntity) : PunchActionResult()
    data class BlockedDoublePunch(val remainingSeconds: Long) : PunchActionResult()
}

@Singleton
class PunchRepository @Inject constructor(
    private val punchDao: PunchRecordDao
) {
    fun observeOpenPunch(): Flow<PunchRecordEntity?> = punchDao.observeOpenPunch()

    fun observeLatestPunch(): Flow<PunchRecordEntity?> = punchDao.observeLatestPunch()

    fun observeRecentPunches(limit: Int = 10): Flow<List<PunchRecordEntity>> =
        punchDao.observeRecentPunches(limit)

    suspend fun recordAuthenticatedPunch(
        nowEpochMs: Long = System.currentTimeMillis(),
        rules: PunchRuleSettings = PunchRuleSettings(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PunchActionResult {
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
            val eval = TimeOtEngine.evaluate(
                punchIn = nowDateTime,
                punchOut = null,
                rules = rules
            )
            val entity = PunchRecordEntity(
                yearMonth = MonthSnapshotEntity.key(eval.attendanceDate.year, eval.attendanceDate.monthValue),
                dayOfMonth = eval.attendanceDate.dayOfMonth,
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
            PunchActionResult.PunchedOut(updated)
        }
    }
}
