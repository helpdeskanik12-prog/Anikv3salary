package com.anik.grade3.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.GradeWageRow
import com.anik.grade3.domain.model.OtRoundingMode
import com.anik.grade3.domain.model.PunchRuleSettings
import com.anik.grade3.domain.model.SalarySettings
import com.anik.grade3.domain.model.WageTableStatus
import com.anik.grade3.domain.model.WageTableVersion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.time.LocalTime
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

enum class AppThemeMode(val labelBn: String) {
    SYSTEM("ফোনের মতো"),
    LIGHT("লাইট"),
    DARK("ডার্ক")
}

@Serializable
private data class SerializedGradeRow(
    val grade: Int,
    val labelBn: String,
    val basic: String,
    val houseRentPercent: String,
    val medical: String,
    val transport: String,
    val food: String
)

@Serializable
private data class SerializedWageTable(
    val id: String,
    val name: String,
    val effectiveDate: String,
    val status: String,
    val sourceNote: String,
    val grades: List<SerializedGradeRow>
)

@Serializable
private data class SerializedPunchRuleSettings(
    val shiftWorkHours: Int = 8,
    val breakMinutes: Int = 60,
    val otRounding: String = OtRoundingMode.MIN_30.name,
    val dayTiffinMinOtHours: String = "3",
    val dayTiffinCutoffHour: Int = 23,
    val dayTiffinCutoffMinute: Int = 0,
    val dayNightBillCutoffHour: Int = 1,
    val dayNightBillCutoffMinute: Int = 0,
    val nightTiffinMinOtHours: String = "2",
    val nightShiftStartHour: Int = 16,
    val nightShiftEndHourExclusive: Int = 4,
    val offDayDefaultStatus: String = AttendanceStatus.COMPENSATORY_DUTY.name,
    val doublePunchCooldownSeconds: Int = 60
)

@Singleton
class AppPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_YEAR = intPreferencesKey("selected_year")
        val SELECTED_MONTH = intPreferencesKey("selected_month")
        val SELECTED_GRADE = intPreferencesKey("selected_grade")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val WAGE_TABLE_JSON = stringPreferencesKey("active_wage_table_json")
        val PUNCH_RULES_JSON = stringPreferencesKey("punch_rules_json")

        val DEFAULT_BASIC = stringPreferencesKey("default_basic")
        val DEFAULT_HOUSE_RENT_PCT = stringPreferencesKey("default_house_rent_pct")
        val DEFAULT_MEDICAL = stringPreferencesKey("default_medical")
        val DEFAULT_TRANSPORT = stringPreferencesKey("default_transport")
        val DEFAULT_FOOD = stringPreferencesKey("default_food")
        val DEFAULT_WORKING_DAYS = intPreferencesKey("default_working_days")
        val DEFAULT_ATTENDANCE_BONUS = stringPreferencesKey("default_attendance_bonus")
        val DEFAULT_DAILY_DUTY_HOURS = stringPreferencesKey("default_daily_duty_hours")
        val DEFAULT_OT_MULTIPLIER = stringPreferencesKey("default_ot_multiplier")
        val DEFAULT_BASE_HOURS = stringPreferencesKey("default_base_hours")
        val DEFAULT_NIGHT_BILL = stringPreferencesKey("default_night_bill")
        val DEFAULT_TIFFIN_BILL = stringPreferencesKey("default_tiffin_bill")
        val DEFAULT_PF_PERCENT = stringPreferencesKey("default_pf_percent")
        val DEFAULT_PF_ENABLED = booleanPreferencesKey("default_pf_enabled")
        val DEFAULT_TAX_PERCENT = stringPreferencesKey("default_tax_percent")
    }

    val themeModeFlow: Flow<AppThemeMode> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        runCatching { AppThemeMode.valueOf(raw ?: "") }.getOrDefault(AppThemeMode.SYSTEM)
    }

    val selectedYearMonthFlow: Flow<YearMonth> = dataStore.data.map { prefs ->
        val now = YearMonth.now()
        val year = prefs[Keys.SELECTED_YEAR] ?: now.year
        val month = (prefs[Keys.SELECTED_MONTH] ?: now.monthValue).coerceIn(1, 12)
        YearMonth.of(year.coerceIn(2000, 2100), month)
    }

    val selectedGradeFlow: Flow<Int> = dataStore.data.map { prefs ->
        (prefs[Keys.SELECTED_GRADE] ?: 3).coerceIn(1, 4)
    }

    val onboardingCompletedFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_DONE] ?: false
    }

    val activeWageTableFlow: Flow<WageTableVersion> = dataStore.data.map { prefs ->
        val json = prefs[Keys.WAGE_TABLE_JSON]
        if (json.isNullOrBlank()) {
            WageTableVersion.draft2026()
        } else {
            runCatching {
                val dto = Json.decodeFromString<SerializedWageTable>(json)
                WageTableVersion(
                    id = dto.id,
                    name = dto.name,
                    effectiveDate = dto.effectiveDate,
                    status = runCatching { WageTableStatus.valueOf(dto.status) }
                        .getOrDefault(WageTableStatus.DRAFT),
                    sourceNote = dto.sourceNote,
                    grades = dto.grades.map { g ->
                        GradeWageRow(
                            grade = g.grade,
                            labelBn = g.labelBn,
                            basic = g.basic.toBdOr(BigDecimal.ZERO),
                            houseRentPercent = g.houseRentPercent.toBdOr(BigDecimal("50")),
                            medical = g.medical.toBdOr(BigDecimal("1000")),
                            transport = g.transport.toBdOr(BigDecimal("730")),
                            food = g.food.toBdOr(BigDecimal("1500"))
                        )
                    }
                )
            }.getOrDefault(WageTableVersion.draft2026())
        }
    }

    val defaultSettingsFlow: Flow<SalarySettings> = dataStore.data.map { prefs ->
        val defaults = SalarySettings()
        SalarySettings(
            basic = prefs[Keys.DEFAULT_BASIC].toBdOr(defaults.basic),
            houseRentPercent = prefs[Keys.DEFAULT_HOUSE_RENT_PCT].toBdOr(defaults.houseRentPercent),
            medical = prefs[Keys.DEFAULT_MEDICAL].toBdOr(defaults.medical),
            transport = prefs[Keys.DEFAULT_TRANSPORT].toBdOr(defaults.transport),
            food = prefs[Keys.DEFAULT_FOOD].toBdOr(defaults.food),
            workingDays = prefs[Keys.DEFAULT_WORKING_DAYS] ?: defaults.workingDays,
            attendanceBonus = prefs[Keys.DEFAULT_ATTENDANCE_BONUS].toBdOr(defaults.attendanceBonus),
            dailyDutyHours = prefs[Keys.DEFAULT_DAILY_DUTY_HOURS].toBdOr(defaults.dailyDutyHours),
            otMultiplier = prefs[Keys.DEFAULT_OT_MULTIPLIER].toBdOr(defaults.otMultiplier),
            baseHours = prefs[Keys.DEFAULT_BASE_HOURS].toBdOr(defaults.baseHours),
            nightBill = prefs[Keys.DEFAULT_NIGHT_BILL].toBdOr(defaults.nightBill),
            tiffinBill = prefs[Keys.DEFAULT_TIFFIN_BILL].toBdOr(defaults.tiffinBill),
            pfPercent = prefs[Keys.DEFAULT_PF_PERCENT].toBdOr(defaults.pfPercent),
            pfEnabled = prefs[Keys.DEFAULT_PF_ENABLED] ?: defaults.pfEnabled,
            taxPercent = prefs[Keys.DEFAULT_TAX_PERCENT].toBdOr(defaults.taxPercent)
        )
    }

    suspend fun getDefaultSettings(): SalarySettings = defaultSettingsFlow.first()

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSelectedYearMonth(year: Int, month: Int) {
        dataStore.edit {
            it[Keys.SELECTED_YEAR] = year
            it[Keys.SELECTED_MONTH] = month.coerceIn(1, 12)
        }
    }

    suspend fun setSelectedGrade(grade: Int) {
        dataStore.edit { it[Keys.SELECTED_GRADE] = grade.coerceIn(1, 4) }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun saveWageTable(table: WageTableVersion) {
        val dto = SerializedWageTable(
            id = table.id,
            name = table.name,
            effectiveDate = table.effectiveDate,
            status = table.status.name,
            sourceNote = table.sourceNote,
            grades = table.grades.map { g ->
                SerializedGradeRow(
                    grade = g.grade,
                    labelBn = g.labelBn,
                    basic = g.basic.toPlainString(),
                    houseRentPercent = g.houseRentPercent.toPlainString(),
                    medical = g.medical.toPlainString(),
                    transport = g.transport.toPlainString(),
                    food = g.food.toPlainString()
                )
            }
        )
        dataStore.edit { it[Keys.WAGE_TABLE_JSON] = Json.encodeToString(dto) }
    }

    suspend fun resetWageTableToDraft2026() {
        saveWageTable(WageTableVersion.draft2026())
    }

    suspend fun saveDefaultSettings(settings: SalarySettings) {
        dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_BASIC] = settings.basic.toPlainString()
            prefs[Keys.DEFAULT_HOUSE_RENT_PCT] = settings.houseRentPercent.toPlainString()
            prefs[Keys.DEFAULT_MEDICAL] = settings.medical.toPlainString()
            prefs[Keys.DEFAULT_TRANSPORT] = settings.transport.toPlainString()
            prefs[Keys.DEFAULT_FOOD] = settings.food.toPlainString()
            prefs[Keys.DEFAULT_WORKING_DAYS] = settings.workingDays.coerceAtLeast(1)
            prefs[Keys.DEFAULT_ATTENDANCE_BONUS] = settings.attendanceBonus.toPlainString()
            prefs[Keys.DEFAULT_DAILY_DUTY_HOURS] = settings.dailyDutyHours.toPlainString()
            prefs[Keys.DEFAULT_OT_MULTIPLIER] = settings.otMultiplier.toPlainString()
            prefs[Keys.DEFAULT_BASE_HOURS] = settings.baseHours.toPlainString()
            prefs[Keys.DEFAULT_NIGHT_BILL] = settings.nightBill.toPlainString()
            prefs[Keys.DEFAULT_TIFFIN_BILL] = settings.tiffinBill.toPlainString()
            prefs[Keys.DEFAULT_PF_PERCENT] = settings.pfPercent.toPlainString()
            prefs[Keys.DEFAULT_PF_ENABLED] = settings.pfEnabled
            prefs[Keys.DEFAULT_TAX_PERCENT] = settings.taxPercent.toPlainString()
        }
    }

    val punchRuleSettingsFlow: Flow<PunchRuleSettings> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.PUNCH_RULES_JSON]
        if (raw.isNullOrBlank()) {
            PunchRuleSettings()
        } else {
            runCatching {
                val dto = Json.decodeFromString<SerializedPunchRuleSettings>(raw)
                PunchRuleSettings(
                    shiftWorkHours = dto.shiftWorkHours.coerceIn(1, 24),
                    breakMinutes = dto.breakMinutes.coerceIn(0, 240),
                    otRounding = runCatching { OtRoundingMode.valueOf(dto.otRounding) }
                        .getOrDefault(OtRoundingMode.NONE),
                    dayTiffinMinOtHours = dto.dayTiffinMinOtHours.toBdOr(BigDecimal("3")),
                    dayTiffinCutoffTime = LocalTime.of(
                        dto.dayTiffinCutoffHour.coerceIn(0, 23),
                        dto.dayTiffinCutoffMinute.coerceIn(0, 59)
                    ),
                    dayNightBillCutoffTime = LocalTime.of(
                        dto.dayNightBillCutoffHour.coerceIn(0, 23),
                        dto.dayNightBillCutoffMinute.coerceIn(0, 59)
                    ),
                    nightTiffinMinOtHours = dto.nightTiffinMinOtHours.toBdOr(BigDecimal("2")),
                    nightShiftStartHour = dto.nightShiftStartHour.coerceIn(0, 23),
                    nightShiftEndHourExclusive = dto.nightShiftEndHourExclusive.coerceIn(0, 23),
                    offDayDefaultStatus = runCatching { AttendanceStatus.valueOf(dto.offDayDefaultStatus) }
                        .getOrDefault(AttendanceStatus.COMPENSATORY_DUTY),
                    doublePunchCooldownSeconds = dto.doublePunchCooldownSeconds.coerceIn(0, 300)
                )
            }.getOrDefault(PunchRuleSettings())
        }
    }

    suspend fun getPunchRuleSettings(): PunchRuleSettings = punchRuleSettingsFlow.first()

    suspend fun savePunchRuleSettings(rules: PunchRuleSettings) {
        val dto = SerializedPunchRuleSettings(
            shiftWorkHours = rules.shiftWorkHours.coerceIn(1, 24),
            breakMinutes = rules.breakMinutes.coerceIn(0, 240),
            otRounding = rules.otRounding.name,
            dayTiffinMinOtHours = rules.dayTiffinMinOtHours.toPlainString(),
            dayTiffinCutoffHour = rules.dayTiffinCutoffTime.hour,
            dayTiffinCutoffMinute = rules.dayTiffinCutoffTime.minute,
            dayNightBillCutoffHour = rules.dayNightBillCutoffTime.hour,
            dayNightBillCutoffMinute = rules.dayNightBillCutoffTime.minute,
            nightTiffinMinOtHours = rules.nightTiffinMinOtHours.toPlainString(),
            nightShiftStartHour = rules.nightShiftStartHour.coerceIn(0, 23),
            nightShiftEndHourExclusive = rules.nightShiftEndHourExclusive.coerceIn(0, 23),
            offDayDefaultStatus = rules.offDayDefaultStatus.name,
            doublePunchCooldownSeconds = rules.doublePunchCooldownSeconds.coerceIn(0, 300)
        )
        dataStore.edit { it[Keys.PUNCH_RULES_JSON] = Json.encodeToString(dto) }
    }

    suspend fun resetPunchRuleSettings() {
        savePunchRuleSettings(PunchRuleSettings())
    }

    suspend fun resetDefaultSettings() {
        saveDefaultSettings(SalarySettings())
    }

    private fun String?.toBdOr(fallback: BigDecimal): BigDecimal =
        this?.trim()?.toBigDecimalOrNull() ?: fallback
}
