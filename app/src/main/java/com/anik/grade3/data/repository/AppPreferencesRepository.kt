package com.anik.grade3.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.anik.grade3.domain.model.SalarySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

enum class AppThemeMode(val labelBn: String) {
    SYSTEM("ফোনের মতো"),
    LIGHT("লাইট"),
    DARK("ডার্ক")
}

@Singleton
class AppPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_YEAR = intPreferencesKey("selected_year")
        val SELECTED_MONTH = intPreferencesKey("selected_month")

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
            prefs[Keys.DEFAULT_TAX_PERCENT] = settings.taxPercent.toPlainString()
        }
    }

    suspend fun resetDefaultSettings() {
        saveDefaultSettings(SalarySettings())
    }

    private fun String?.toBdOr(fallback: BigDecimal): BigDecimal =
        this?.trim()?.toBigDecimalOrNull() ?: fallback
}
