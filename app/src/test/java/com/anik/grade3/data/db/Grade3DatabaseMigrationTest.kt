package com.anik.grade3.data.db

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy
import java.sql.Connection
import java.sql.DriverManager

/**
 * Executes the real Room Migration objects (MIGRATION_1_2 and MIGRATION_2_3)
 * against a real in-memory SQLite database via sqlite-jdbc to guarantee
 * existing month snapshots, attendance rows, and identity profile data are never lost.
 */
class Grade3DatabaseMigrationTest {

    private fun jdbcSupportDb(conn: Connection): SupportSQLiteDatabase =
        Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            when (method.name) {
                "execSQL" -> {
                    val sql = args[0] as String
                    conn.createStatement().use { it.execute(sql) }
                    null
                }
                else -> throw UnsupportedOperationException("Unexpected call: ${method.name}")
            }
        } as SupportSQLiteDatabase

    private fun createV1SchemaAndSeed(conn: Connection) {
        conn.createStatement().use { st ->
            st.execute(
                """
                CREATE TABLE `month_snapshots` (
                    `yearMonth` TEXT NOT NULL,
                    `year` INTEGER NOT NULL,
                    `month` INTEGER NOT NULL,
                    `basic` TEXT NOT NULL,
                    `houseRentPercent` TEXT NOT NULL,
                    `medical` TEXT NOT NULL,
                    `transport` TEXT NOT NULL,
                    `food` TEXT NOT NULL,
                    `workingDays` INTEGER NOT NULL,
                    `attendanceBonus` TEXT NOT NULL,
                    `dailyDutyHours` TEXT NOT NULL,
                    `otMultiplier` TEXT NOT NULL,
                    `baseHours` TEXT NOT NULL,
                    `nightBill` TEXT NOT NULL,
                    `tiffinBill` TEXT NOT NULL,
                    `pfPercent` TEXT NOT NULL,
                    `taxPercent` TEXT NOT NULL,
                    `arrears` TEXT NOT NULL,
                    `shortHoursDeduction` TEXT NOT NULL,
                    `pfLoan` TEXT NOT NULL,
                    `weeklyAdvance` TEXT NOT NULL,
                    `apanBazar` TEXT NOT NULL,
                    `compensatoryLeaveUsed` INTEGER NOT NULL,
                    `updatedAtEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`yearMonth`)
                )
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE `daily_attendance` (
                    `yearMonth` TEXT NOT NULL,
                    `dayOfMonth` INTEGER NOT NULL,
                    `statusName` TEXT NOT NULL,
                    `otHours` TEXT NOT NULL,
                    `nightDuty` INTEGER NOT NULL,
                    `tiffin` INTEGER NOT NULL,
                    `note` TEXT NOT NULL,
                    PRIMARY KEY(`yearMonth`, `dayOfMonth`)
                )
                """.trimIndent()
            )
            st.execute(
                """
                INSERT INTO `month_snapshots` VALUES (
                    '2026-11', 2026, 11, '11040', '50', '750', '450', '1250',
                    26, '825', '8', '2', '208', '100', '27', '8', '0',
                    '0', '0', '0', '0', '0', 0, 1700000000000
                )
                """.trimIndent()
            )
            st.execute(
                """
                INSERT INTO `daily_attendance` VALUES (
                    '2026-11', 1, 'WORKED', '3', 0, 1, 'test note'
                )
                """.trimIndent()
            )
        }
    }

    @Test
    fun migrate1To2_createsIdentityProfileAndPreservesExistingData() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            createV1SchemaAndSeed(conn)

            Grade3Database.MIGRATION_1_2.migrate(jdbcSupportDb(conn))

            conn.createStatement().use { st ->
                val tables = st.executeQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='identity_profile'"
                )
                assertTrue("identity_profile table must exist after 1->2", tables.next())

                st.execute(
                    """
                    INSERT INTO `identity_profile` (
                        `id`,`name`,`employeeId`,`designation`,`department`,`section`,`line`,
                        `grade`,`factory`,`joiningDate`,`phone`,`bloodGroup`,`address`,
                        `photoPath`,`idFrontPath`,`idBackPath`,`customFieldsJson`
                    ) VALUES (
                        1,'Anik','E-101','Operator','Sewing','A','1',
                        'গ্রেড ৩','Demo','2024-01-01','01700','O+','Dhaka',
                        '','','','[]'
                    )
                    """.trimIndent()
                )

                val snap = st.executeQuery("SELECT basic, workingDays FROM month_snapshots WHERE yearMonth='2026-11'")
                assertTrue(snap.next())
                assertEquals("11040", snap.getString("basic"))
                assertEquals(26, snap.getInt("workingDays"))

                val att = st.executeQuery("SELECT statusName, otHours, tiffin FROM daily_attendance WHERE yearMonth='2026-11' AND dayOfMonth=1")
                assertTrue(att.next())
                assertEquals("WORKED", att.getString("statusName"))
                assertEquals("3", att.getString("otHours"))
                assertEquals(1, att.getInt("tiffin"))
            }
        }
    }

    @Test
    fun migrate2To3_addsPfEnabledDefaultTrueAndPreservesAllTables() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            createV1SchemaAndSeed(conn)
            val db = jdbcSupportDb(conn)
            Grade3Database.MIGRATION_1_2.migrate(db)

            conn.createStatement().use { st ->
                st.execute(
                    """
                    INSERT INTO `identity_profile` (
                        `id`,`name`,`employeeId`,`designation`,`department`,`section`,`line`,
                        `grade`,`factory`,`joiningDate`,`phone`,`bloodGroup`,`address`,
                        `photoPath`,`idFrontPath`,`idBackPath`,`customFieldsJson`
                    ) VALUES (
                        1,'Anik','E-101','Operator','Sewing','A','1',
                        'গ্রেড ৩','Demo','2024-01-01','01700','O+','Dhaka',
                        '','','','[]'
                    )
                    """.trimIndent()
                )
            }

            Grade3Database.MIGRATION_2_3.migrate(db)

            conn.createStatement().use { st ->
                val snap = st.executeQuery("SELECT basic, pfPercent, pfEnabled FROM month_snapshots WHERE yearMonth='2026-11'")
                assertTrue(snap.next())
                assertEquals("11040", snap.getString("basic"))
                assertEquals("8", snap.getString("pfPercent"))
                assertEquals("Historical month must default pfEnabled to 1", 1, snap.getInt("pfEnabled"))

                val profile = st.executeQuery("SELECT name, employeeId FROM identity_profile WHERE id=1")
                assertTrue(profile.next())
                assertEquals("Anik", profile.getString("name"))
                assertEquals("E-101", profile.getString("employeeId"))
            }
        }
    }

    @Test
    fun migrate3To4_createsPunchRecordsAndPreservesAllTables() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            createV1SchemaAndSeed(conn)
            val db = jdbcSupportDb(conn)
            Grade3Database.MIGRATION_1_2.migrate(db)
            Grade3Database.MIGRATION_2_3.migrate(db)
            Grade3Database.MIGRATION_3_4.migrate(db)

            conn.createStatement().use { st ->
                val tables = st.executeQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='punch_records'"
                )
                assertTrue("punch_records table must exist after 3->4", tables.next())

                st.execute(
                    """
                    INSERT INTO `punch_records` (
                        `yearMonth`,`dayOfMonth`,`punchInEpochMs`,`punchOutEpochMs`,
                        `shiftTypeName`,`statusName`,`otHours`,`shortMinutes`,
                        `qualifiesForTiffin`,`qualifiesForNightBill`,
                        `isManualCorrection`,`correctionNote`,`createdAtEpochMs`
                    ) VALUES (
                        '2026-12', 10, 1796871600000, 1796914800000,
                        'DAY', 'WORKED', '3', 0, 1, 0, 0, '', 1796914800000
                    )
                    """.trimIndent()
                )

                val punch = st.executeQuery("SELECT shiftTypeName, otHours, qualifiesForTiffin FROM punch_records WHERE yearMonth='2026-12'")
                assertTrue(punch.next())
                assertEquals("DAY", punch.getString("shiftTypeName"))
                assertEquals("3", punch.getString("otHours"))
                assertEquals(1, punch.getInt("qualifiesForTiffin"))

                val snap = st.executeQuery("SELECT basic, pfEnabled FROM month_snapshots WHERE yearMonth='2026-11'")
                assertTrue(snap.next())
                assertEquals("11040", snap.getString("basic"))
                assertEquals(1, snap.getInt("pfEnabled"))
            }
        }
    }

    @Test
    fun migrate4To5_addsLogoPathAndBackfillsCompanyNameFromFactory() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            createV1SchemaAndSeed(conn)
            val db = jdbcSupportDb(conn)
            Grade3Database.MIGRATION_1_2.migrate(db)
            Grade3Database.MIGRATION_2_3.migrate(db)
            Grade3Database.MIGRATION_3_4.migrate(db)

            conn.createStatement().use { st ->
                st.execute(
                    """
                    INSERT INTO `identity_profile` (
                        `id`,`name`,`employeeId`,`designation`,`department`,`section`,`line`,
                        `grade`,`factory`,`joiningDate`,`phone`,`bloodGroup`,`address`,
                        `photoPath`,`idFrontPath`,`idBackPath`,`customFieldsJson`
                    ) VALUES (
                        1,'Anik','E-101','Operator','Sewing','A','1',
                        'গ্রেড ৩','Apex Apparels Ltd','2024-01-01','01700000000','O+','Dhaka',
                        '','','','[]'
                    )
                    """.trimIndent()
                )
            }

            Grade3Database.MIGRATION_4_5.migrate(db)

            conn.createStatement().use { st ->
                val profile = st.executeQuery("SELECT factory, logoPath FROM identity_profile WHERE id=1")
                assertTrue(profile.next())
                assertEquals("Apex Apparels Ltd", profile.getString("factory"))
                assertEquals("", profile.getString("logoPath"))

                val snap = st.executeQuery("SELECT companyName, basic FROM month_snapshots WHERE yearMonth='2026-11'")
                assertTrue(snap.next())
                assertEquals("Apex Apparels Ltd", snap.getString("companyName"))
                assertEquals("11040", snap.getString("basic"))
            }
        }
    }
}
