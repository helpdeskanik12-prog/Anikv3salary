package com.anik.grade3.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.anik.grade3.data.dao.DailyAttendanceDao
import com.anik.grade3.data.dao.IdentityProfileDao
import com.anik.grade3.data.dao.MonthSnapshotDao
import com.anik.grade3.data.dao.PunchRecordDao
import com.anik.grade3.data.entity.DailyAttendanceEntity
import com.anik.grade3.data.entity.IdentityProfileEntity
import com.anik.grade3.data.entity.MonthSnapshotEntity
import com.anik.grade3.data.entity.PunchRecordEntity

@Database(
    entities = [
        MonthSnapshotEntity::class,
        DailyAttendanceEntity::class,
        IdentityProfileEntity::class,
        PunchRecordEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class Grade3Database : RoomDatabase() {
    abstract fun monthSnapshotDao(): MonthSnapshotDao
    abstract fun dailyAttendanceDao(): DailyAttendanceDao
    abstract fun identityProfileDao(): IdentityProfileDao
    abstract fun punchRecordDao(): PunchRecordDao

    companion object {
        const val DATABASE_NAME = "grade3_salary.db"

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

        /**
         * Non-destructive migration v2 -> v3 adding pfEnabled flag (defaults to 1/true
         * so historical months retain their original PF deduction).
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `month_snapshots` ADD COLUMN `pfEnabled` INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        /**
         * Non-destructive migration v3 -> v4 adding local fingerprint punch_records table.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `punch_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `yearMonth` TEXT NOT NULL,
                        `dayOfMonth` INTEGER NOT NULL,
                        `punchInEpochMs` INTEGER NOT NULL,
                        `punchOutEpochMs` INTEGER,
                        `shiftTypeName` TEXT NOT NULL,
                        `statusName` TEXT NOT NULL,
                        `otHours` TEXT NOT NULL,
                        `shortMinutes` INTEGER NOT NULL,
                        `qualifiesForTiffin` INTEGER NOT NULL,
                        `qualifiesForNightBill` INTEGER NOT NULL,
                        `isManualCorrection` INTEGER NOT NULL,
                        `correctionNote` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_punch_records_yearMonth_dayOfMonth` ON `punch_records` (`yearMonth`, `dayOfMonth`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_punch_records_punchInEpochMs` ON `punch_records` (`punchInEpochMs`)"
                )
            }
        }

        /**
         * Non-destructive migration v4 -> v5:
         * - Adds optional `logoPath` to `identity_profile` (reusing `factory` as single source of truth for company name).
         * - Adds `companyName` snapshot column to `month_snapshots` and backfills it from existing `factory` data.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `identity_profile` ADD COLUMN `logoPath` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE `month_snapshots` ADD COLUMN `companyName` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    """
                    UPDATE `month_snapshots`
                    SET `companyName` = COALESCE((SELECT `factory` FROM `identity_profile` WHERE `id` = 1), '')
                    WHERE `companyName` = ''
                    """.trimIndent()
                )
            }
        }
    }
}
