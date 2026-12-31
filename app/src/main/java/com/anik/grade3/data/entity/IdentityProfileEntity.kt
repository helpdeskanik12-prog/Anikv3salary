package com.anik.grade3.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CustomIdentityField(
    val id: String,
    val label: String,
    val value: String
)

/**
 * Single-row employee identity profile stored in Room.
 * Image paths always point to app-private storage (filesDir/identity/).
 */
@Entity(tableName = "identity_profile")
data class IdentityProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val name: String = "",
    val employeeId: String = "",
    val designation: String = "",
    val department: String = "",
    val section: String = "",
    val line: String = "",
    val grade: String = "গ্রেড ৩",
    val factory: String = "",
    val joiningDate: String = "",
    val phone: String = "",
    val bloodGroup: String = "",
    val address: String = "",
    val photoPath: String = "",
    val idFrontPath: String = "",
    val idBackPath: String = "",
    val logoPath: String = "",
    val customFieldsJson: String = "[]"
) {
    fun customFields(): List<CustomIdentityField> =
        runCatching { Json.decodeFromString<List<CustomIdentityField>>(customFieldsJson) }
            .getOrDefault(emptyList())

    companion object {
        fun encodeCustomFields(fields: List<CustomIdentityField>): String =
            Json.encodeToString(fields)
    }
}
