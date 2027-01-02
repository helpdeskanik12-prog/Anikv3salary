package com.anik.grade3.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.anik.grade3.data.entity.DailyAttendanceEntity
import com.anik.grade3.data.entity.MonthSnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthSnapshotDao {
    @Query("SELECT * FROM month_snapshots ORDER BY year DESC, month DESC")
    fun observeAllSnapshots(): Flow<List<MonthSnapshotEntity>>

    @Query("SELECT * FROM month_snapshots ORDER BY year DESC, month DESC")
    suspend fun getAllSnapshots(): List<MonthSnapshotEntity>

    @Query("SELECT * FROM month_snapshots WHERE yearMonth = :yearMonth LIMIT 1")
    fun observeSnapshot(yearMonth: String): Flow<MonthSnapshotEntity?>

    @Query("SELECT * FROM month_snapshots WHERE yearMonth = :yearMonth LIMIT 1")
    suspend fun getSnapshot(yearMonth: String): MonthSnapshotEntity?

    @Upsert
    suspend fun upsertSnapshot(snapshot: MonthSnapshotEntity)

    @Upsert
    suspend fun upsertSnapshots(snapshots: List<MonthSnapshotEntity>)

    @Query("DELETE FROM month_snapshots WHERE yearMonth = :yearMonth")
    suspend fun deleteSnapshot(yearMonth: String)
}

@Dao
interface DailyAttendanceDao {
    @Query("SELECT * FROM daily_attendance WHERE yearMonth = :yearMonth ORDER BY dayOfMonth ASC")
    fun observeEntries(yearMonth: String): Flow<List<DailyAttendanceEntity>>

    @Query("SELECT * FROM daily_attendance ORDER BY yearMonth DESC, dayOfMonth ASC")
    fun observeAllEntries(): Flow<List<DailyAttendanceEntity>>

    @Query("SELECT * FROM daily_attendance ORDER BY yearMonth DESC, dayOfMonth ASC")
    suspend fun getAllEntries(): List<DailyAttendanceEntity>

    @Query("SELECT * FROM daily_attendance WHERE yearMonth = :yearMonth ORDER BY dayOfMonth ASC")
    suspend fun getEntries(yearMonth: String): List<DailyAttendanceEntity>

    @Query("SELECT * FROM daily_attendance WHERE yearMonth = :yearMonth AND dayOfMonth = :dayOfMonth LIMIT 1")
    suspend fun getEntry(yearMonth: String, dayOfMonth: Int): DailyAttendanceEntity?

    @Upsert
    suspend fun upsertEntry(entry: DailyAttendanceEntity)

    @Upsert
    suspend fun upsertEntries(entries: List<DailyAttendanceEntity>)

    @Query("DELETE FROM daily_attendance WHERE yearMonth = :yearMonth AND dayOfMonth = :dayOfMonth")
    suspend fun deleteEntry(yearMonth: String, dayOfMonth: Int)

    @Query("DELETE FROM daily_attendance WHERE yearMonth = :yearMonth")
    suspend fun deleteEntriesForMonth(yearMonth: String)
}
