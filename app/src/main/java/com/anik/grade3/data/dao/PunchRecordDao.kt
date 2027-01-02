package com.anik.grade3.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.anik.grade3.data.entity.PunchRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PunchRecordDao {
    @Query("SELECT * FROM punch_records WHERE punchOutEpochMs IS NULL ORDER BY punchInEpochMs DESC LIMIT 1")
    fun observeOpenPunch(): Flow<PunchRecordEntity?>

    @Query("SELECT * FROM punch_records WHERE punchOutEpochMs IS NULL ORDER BY punchInEpochMs DESC LIMIT 1")
    suspend fun getOpenPunch(): PunchRecordEntity?

    @Query("SELECT * FROM punch_records ORDER BY punchInEpochMs DESC LIMIT 1")
    fun observeLatestPunch(): Flow<PunchRecordEntity?>

    @Query("SELECT * FROM punch_records ORDER BY punchInEpochMs DESC LIMIT 1")
    suspend fun getLatestPunch(): PunchRecordEntity?

    @Query("SELECT * FROM punch_records WHERE yearMonth = :yearMonth ORDER BY dayOfMonth ASC, punchInEpochMs ASC")
    fun observeMonthPunches(yearMonth: String): Flow<List<PunchRecordEntity>>

    @Query("SELECT * FROM punch_records WHERE id = :id LIMIT 1")
    suspend fun getPunchById(id: Long): PunchRecordEntity?

    @Query("SELECT * FROM punch_records WHERE punchOutEpochMs IS NULL AND punchInEpochMs < :beforeEpochMs ORDER BY punchInEpochMs DESC")
    fun observeMissingOutPunches(beforeEpochMs: Long): Flow<List<PunchRecordEntity>>

    @Query("SELECT * FROM punch_records ORDER BY punchInEpochMs DESC")
    suspend fun getAllPunches(): List<PunchRecordEntity>

    @Query("SELECT * FROM punch_records ORDER BY punchInEpochMs DESC LIMIT :limit")
    fun observeRecentPunches(limit: Int = 20): Flow<List<PunchRecordEntity>>

    @Upsert
    suspend fun upsertPunch(record: PunchRecordEntity): Long

    @Upsert
    suspend fun upsertPunches(records: List<PunchRecordEntity>)

    @Query("DELETE FROM punch_records WHERE id = :id")
    suspend fun deletePunchById(id: Long)
}
