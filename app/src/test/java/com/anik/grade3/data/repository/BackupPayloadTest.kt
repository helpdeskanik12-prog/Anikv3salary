package com.anik.grade3.data.repository

import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.OtRoundingMode
import com.anik.grade3.domain.model.ShiftType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPayloadTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun v2PayloadRoundTripsPunchRecordsAndRules() {
        val original = AppBackupPayload(
            formatVersion = 2,
            exportedAtEpochMs = 1_700_000_000_000L,
            selectedGrade = 3,
            defaultSettings = BackupSalarySettingsDto(
                basic = "11040",
                houseRentPercent = "50",
                medical = "750",
                transport = "450",
                food = "1250",
                workingDays = 26,
                attendanceBonus = "825",
                dailyDutyHours = "8",
                otMultiplier = "2",
                baseHours = "208",
                nightBill = "100",
                tiffinBill = "27",
                pfPercent = "8",
                pfEnabled = true,
                taxPercent = "0"
            ),
            wageTable = BackupWageTableDto(
                id = "draft-2026",
                name = "খসড়া ২০২৬",
                effectiveDate = "2026-01-01",
                status = "DRAFT",
                sourceNote = "test",
                grades = emptyList()
            ),
            snapshots = emptyList(),
            attendances = emptyList(),
            punchRecords = listOf(
                BackupPunchDto(
                    id = 42L,
                    yearMonth = "2026-12",
                    dayOfMonth = 29,
                    punchInEpochMs = 1_700_000_000_000L,
                    punchOutEpochMs = 1_700_046_800_000L,
                    shiftTypeName = ShiftType.DAY.name,
                    statusName = AttendanceStatus.WORKED.name,
                    otHours = "4",
                    shortMinutes = 0L,
                    qualifiesForTiffin = true,
                    qualifiesForNightBill = false,
                    isManualCorrection = true,
                    correctionNote = "ভুলে আউট পাঞ্চ দিইনি",
                    createdAtEpochMs = 1_700_000_000_000L
                )
            ),
            punchRules = BackupPunchRuleDto(
                shiftWorkHours = 8,
                breakMinutes = 60,
                otRounding = OtRoundingMode.MIN_30.name,
                dayTiffinMinOtHours = "3",
                dayTiffinCutoffHour = 23,
                dayTiffinCutoffMinute = 0,
                dayNightBillCutoffHour = 1,
                dayNightBillCutoffMinute = 0,
                nightTiffinMinOtHours = "2",
                nightShiftStartHour = 16,
                nightShiftEndHourExclusive = 4,
                offDayDefaultStatus = AttendanceStatus.COMPENSATORY_DUTY.name,
                doublePunchCooldownSeconds = 45
            )
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<AppBackupPayload>(encoded)

        assertEquals(2, decoded.formatVersion)
        assertEquals(1, decoded.punchRecords.size)
        assertEquals(42L, decoded.punchRecords[0].id)
        assertTrue(decoded.punchRecords[0].isManualCorrection)
        assertEquals("ভুলে আউট পাঞ্চ দিইনি", decoded.punchRecords[0].correctionNote)
        assertNotNull(decoded.punchRules)
        assertEquals(OtRoundingMode.MIN_30.name, decoded.punchRules?.otRounding)
        assertEquals(45, decoded.punchRules?.doublePunchCooldownSeconds)
    }

    @Test
    fun v1PayloadWithoutPunchFieldsStillDecodes() {
        val v1Json = """
            {
              "formatVersion": 1,
              "exportedAtEpochMs": 1700000000000,
              "selectedGrade": 3,
              "defaultSettings": {
                "basic": "11040",
                "houseRentPercent": "50",
                "medical": "750",
                "transport": "450",
                "food": "1250",
                "workingDays": 26,
                "attendanceBonus": "825",
                "dailyDutyHours": "8",
                "otMultiplier": "2",
                "baseHours": "208",
                "nightBill": "100",
                "tiffinBill": "27",
                "pfPercent": "8",
                "pfEnabled": true,
                "taxPercent": "0"
              },
              "wageTable": {
                "id": "draft-2026",
                "name": "খসড়া ২০২৬",
                "effectiveDate": "2026-01-01",
                "status": "DRAFT",
                "sourceNote": "test",
                "grades": []
              },
              "snapshots": [],
              "attendances": []
            }
        """.trimIndent()

        val decoded = json.decodeFromString<AppBackupPayload>(v1Json)
        assertEquals(1, decoded.formatVersion)
        assertTrue(decoded.punchRecords.isEmpty())
        assertNull(decoded.punchRules)
    }
}
