package com.anik.grade3.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.anik.grade3.data.dao.DailyAttendanceDao
import com.anik.grade3.data.dao.MonthSnapshotDao
import com.anik.grade3.data.entity.DailyAttendanceEntity
import com.anik.grade3.data.entity.MonthSnapshotEntity

@Database(
    entities = [
        MonthSnapshotEntity::class,
        DailyAttendanceEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class Grade3Database : RoomDatabase() {
    abstract fun monthSnapshotDao(): MonthSnapshotDao
    abstract fun dailyAttendanceDao(): DailyAttendanceDao

    companion object {
        const val DATABASE_NAME = "grade3_salary.db"
    }
}
