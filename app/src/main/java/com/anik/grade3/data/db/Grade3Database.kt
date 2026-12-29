package com.anik.grade3.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.anik.grade3.data.dao.DailyAttendanceDao
import com.anik.grade3.data.dao.IdentityProfileDao
import com.anik.grade3.data.dao.MonthSnapshotDao
import com.anik.grade3.data.entity.DailyAttendanceEntity
import com.anik.grade3.data.entity.IdentityProfileEntity
import com.anik.grade3.data.entity.MonthSnapshotEntity

@Database(
    entities = [
        MonthSnapshotEntity::class,
        DailyAttendanceEntity::class,
        IdentityProfileEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class Grade3Database : RoomDatabase() {
    abstract fun monthSnapshotDao(): MonthSnapshotDao
    abstract fun dailyAttendanceDao(): DailyAttendanceDao
    abstract fun identityProfileDao(): IdentityProfileDao

    companion object {
        const val DATABASE_NAME = "grade3_salary.db"

        /**
         * Non-destructive migration from v1 to v2 adding identity_profile table
         * while preserving all existing attendance and month snapshot data.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `identity_profile` (
                        `id` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `employeeId` TEXT NOT NULL,
                        `designation` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `section` TEXT NOT NULL,
                        `line` TEXT NOT NULL,
                        `grade` TEXT NOT NULL,
                        `factory` TEXT NOT NULL,
                        `joiningDate` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `bloodGroup` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `photoPath` TEXT NOT NULL,
                        `idFrontPath` TEXT NOT NULL,
                        `idBackPath` TEXT NOT NULL,
                        `customFieldsJson` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
