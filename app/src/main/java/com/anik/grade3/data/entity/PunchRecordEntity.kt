package com.anik.grade3.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Personal fingerprint punch record stored strictly locally on device.
 * One row represents one shift session anchored to its IN date (yearMonth + dayOfMonth).
 * Never stores biometric data — only timestamps and calculated results.
 */
@Entity(
    tableName = "punch_records",
    indices = [
        Index(value = ["yearMonth", "dayOfMonth"]),
        Index(value = ["punchInEpochMs"])
    ]
)
data class PunchRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val yearMonth: String,
    val dayOfMonth: Int,
    val punchInEpochMs: Long,
    val punchOutEpochMs: Long? = null,
    val shiftTypeName: String,
    val statusName: String,
    val otHours: String = "0",
    val shortMinutes: Long = 0L,
    val qualifiesForTiffin: Boolean = false,
    val qualifiesForNightBill: Boolean = false,
    val isManualCorrection: Boolean = false,
    val correctionNote: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
