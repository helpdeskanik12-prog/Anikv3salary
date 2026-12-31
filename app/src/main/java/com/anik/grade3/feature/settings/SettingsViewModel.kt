package com.anik.grade3.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.data.repository.AppPreferencesRepository
import com.anik.grade3.data.repository.AppThemeMode
import com.anik.grade3.data.repository.IdentityRepository
import com.anik.grade3.domain.calculator.SalaryCalculator
import com.anik.grade3.domain.model.DerivedRates
import com.anik.grade3.domain.model.GradeWageRow
import com.anik.grade3.domain.model.PunchRuleSettings
import com.anik.grade3.domain.model.SalarySettings
import com.anik.grade3.domain.model.WageTableStatus
import com.anik.grade3.domain.model.WageTableVersion
import com.anik.grade3.data.repository.LocalBackupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class SettingsFormState(
    val basic: String = "11040",
    val houseRentPercent: String = "50",
    val medical: String = "750",
    val transport: String = "450",
    val food: String = "1250",
    val workingDays: String = "26",
    val attendanceBonus: String = "825",
    val dailyDutyHours: String = "8",
    val otMultiplier: String = "2",
    val baseHours: String = "208",
    val nightBill: String = "100",
    val tiffinBill: String = "27",
    val pfPercent: String = "8",
    val pfEnabled: Boolean = true,
    val taxPercent: String = "0",
    val message: String? = null,
    val isError: Boolean = false
) {
    fun toSalarySettingsOrNull(): SalarySettings? {
        val basicBd = basic.toPositiveOrZero() ?: return null
        val housePct = houseRentPercent.toPositiveOrZero() ?: return null
        val medicalBd = medical.toPositiveOrZero() ?: return null
        val transportBd = transport.toPositiveOrZero() ?: return null
        val foodBd = food.toPositiveOrZero() ?: return null
        val workDays = workingDays.trim().toIntOrNull()?.takeIf { it in 1..31 } ?: return null
        val bonusBd = attendanceBonus.toPositiveOrZero() ?: return null
        val dutyHrs = dailyDutyHours.toPositiveOrZero() ?: return null
        val otMult = otMultiplier.toPositiveOrZero() ?: return null
        val baseHrs = baseHours.toPositiveOrZero()?.takeIf { it > BigDecimal.ZERO } ?: return null
        val nightBd = nightBill.toPositiveOrZero() ?: return null
        val tiffinBd = tiffinBill.toPositiveOrZero() ?: return null
        val pfPct = pfPercent.toPositiveOrZero() ?: return null
        val taxPct = taxPercent.toPositiveOrZero() ?: return null

        return SalarySettings(
            basic = basicBd,
            houseRentPercent = housePct,
            medical = medicalBd,
            transport = transportBd,
            food = foodBd,
            workingDays = workDays,
            attendanceBonus = bonusBd,
            dailyDutyHours = dutyHrs,
            otMultiplier = otMult,
            baseHours = baseHrs,
            nightBill = nightBd,
            tiffinBill = tiffinBd,
            pfPercent = pfPct,
            pfEnabled = pfEnabled,
            taxPercent = taxPct
        )
    }

    fun previewRates(): DerivedRates? =
        toSalarySettingsOrNull()?.let { SalaryCalculator.computeRates(it) }

    private fun String.toPositiveOrZero(): BigDecimal? =
        trim().toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO }

    companion object {
        fun from(settings: SalarySettings): SettingsFormState = SettingsFormState(
            basic = settings.basic.stripTrailingZeros().toPlainString(),
            houseRentPercent = settings.houseRentPercent.stripTrailingZeros().toPlainString(),
            medical = settings.medical.stripTrailingZeros().toPlainString(),
            transport = settings.transport.stripTrailingZeros().toPlainString(),
            food = settings.food.stripTrailingZeros().toPlainString(),
            workingDays = settings.workingDays.toString(),
            attendanceBonus = settings.attendanceBonus.stripTrailingZeros().toPlainString(),
            dailyDutyHours = settings.dailyDutyHours.stripTrailingZeros().toPlainString(),
            otMultiplier = settings.otMultiplier.stripTrailingZeros().toPlainString(),
            baseHours = settings.baseHours.stripTrailingZeros().toPlainString(),
            nightBill = settings.nightBill.stripTrailingZeros().toPlainString(),
            tiffinBill = settings.tiffinBill.stripTrailingZeros().toPlainString(),
            pfPercent = settings.pfPercent.stripTrailingZeros().toPlainString(),
            pfEnabled = settings.pfEnabled,
            taxPercent = settings.taxPercent.stripTrailingZeros().toPlainString()
        )
    }
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: AppPreferencesRepository,
    private val identityRepository: IdentityRepository,
    private val backupRepository: LocalBackupRepository
) : ViewModel() {

    val themeMode: StateFlow<AppThemeMode> = preferences.themeModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppThemeMode.SYSTEM
        )

    val activeWageTable: StateFlow<WageTableVersion> = preferences.activeWageTableFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WageTableVersion.draft2026()
        )

    val selectedGrade: StateFlow<Int> = preferences.selectedGradeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 3
        )

    val punchRules: StateFlow<PunchRuleSettings> = preferences.punchRuleSettingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PunchRuleSettings()
        )

    private val _form = MutableStateFlow(SettingsFormState())
    val form: StateFlow<SettingsFormState> = _form.asStateFlow()

    init {
        viewModelScope.launch {
            val initial = preferences.defaultSettingsFlow.first()
            _form.value = SettingsFormState.from(initial)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun updateField(transform: SettingsFormState.() -> SettingsFormState) {
        _form.update { it.transform().copy(message = null, isError = false) }
    }

    fun applyGradeSelection(row: GradeWageRow, customBasic: BigDecimal?) {
        viewModelScope.launch {
            val current = preferences.getDefaultSettings()
            val preservedBasic = customBasic ?: if (current.basic > row.basic) current.basic else row.basic
            val updated = row.toSalarySettings(current).copy(basic = preservedBasic)
            preferences.saveDefaultSettings(updated)
            preferences.setSelectedGrade(row.grade)
            preferences.setOnboardingCompleted(true)
            val profile = identityRepository.getProfile()
            identityRepository.saveProfile(profile.copy(grade = row.labelBn))
            _form.update {
                SettingsFormState.from(updated).copy(
                    message = "${row.labelBn} সেট করা হয়েছে। পুরোনো মাসের হিসাব বদলাবে না।",
                    isError = false
                )
            }
        }
    }

    fun updateWageTableMeta(name: String, effectiveDate: String, status: WageTableStatus) {
        val current = activeWageTable.value
        viewModelScope.launch {
            preferences.saveWageTable(
                current.copy(
                    name = name.ifBlank { current.name },
                    effectiveDate = effectiveDate.ifBlank { current.effectiveDate },
                    status = status
                )
            )
            _form.update { it.copy(message = "মজুরি তালিকার তথ্য আপডেট হয়েছে।", isError = false) }
        }
    }

    fun saveFullWageTable(table: WageTableVersion) {
        viewModelScope.launch {
            preferences.saveWageTable(table)
            _form.update {
                it.copy(
                    message = "মজুরি তালিকা \"${table.name}\" সংরক্ষিত হয়েছে (${table.status.labelBn})।",
                    isError = false
                )
            }
        }
    }

    fun resetWageTable() {
        viewModelScope.launch {
            preferences.resetWageTableToDraft2026()
            _form.update { it.copy(message = "খসড়া সুপারিশ ২০২৬ তালিকায় রিসেট করা হয়েছে।", isError = false) }
        }
    }

    suspend fun exportBackupJson(): String = backupRepository.exportJson()

    fun notifyBackupExported(success: Boolean, error: String? = null) {
        _form.update {
            if (success) {
                it.copy(message = "অফলাইন ব্যাকআপ ফাইল সংরক্ষিত হয়েছে।", isError = false)
            } else {
                it.copy(message = "ব্যাকআপ সংরক্ষণ ব্যর্থ হয়েছে${error?.let { e -> ": $e" } ?: ""}", isError = true)
            }
        }
    }

    fun savePunchRules(rules: PunchRuleSettings) {
        viewModelScope.launch {
            preferences.savePunchRuleSettings(rules)
            _form.update {
                it.copy(
                    message = "পাঞ্চ ও OT নিয়মাবলি সংরক্ষিত হয়েছে। পরবর্তী পাঞ্চে প্রযোজ্য হবে।",
                    isError = false
                )
            }
        }
    }

    fun resetPunchRules() {
        viewModelScope.launch {
            preferences.resetPunchRuleSettings()
            _form.update {
                it.copy(
                    message = "পাঞ্চ ও OT নিয়মাবলি ডিফল্টে রিসেট হয়েছে।",
                    isError = false
                )
            }
        }
    }

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            backupRepository.restoreJson(rawJson)
                .onSuccess { result ->
                    val refreshed = preferences.getDefaultSettings()
                    _form.value = SettingsFormState.from(refreshed).copy(
                        message = "ব্যাকআপ সফলভাবে ফিরিয়ে আনা হয়েছে (${result.monthsRestored} মাস, ${result.attendanceRowsRestored} দিনের হাজিরা, ${result.punchRowsRestored} পাঞ্চ)।",
                        isError = false
                    )
                }
                .onFailure { err ->
                    _form.update {
                        it.copy(
                            message = "ব্যাকআপ পড়তে ব্যর্থ হয়েছে: ${err.message ?: "অবৈধ ফাইল"}",
                            isError = true
                        )
                    }
                }
        }
    }

    fun saveSettings() {
        val parsed = _form.value.toSalarySettingsOrNull()
        if (parsed == null) {
            _form.update {
                it.copy(
                    message = "সঠিক সংখ্যা দিন (কর্মদিবস ১–৩১, ভিত্তি ঘণ্টা ০-এর বেশি হতে হবে)",
                    isError = true
                )
            }
            return
        }
        viewModelScope.launch {
            preferences.saveDefaultSettings(parsed)
            _form.update {
                it.copy(
                    message = "সেটিংস সংরক্ষণ হয়েছে। শুধু নতুন মাসে এই হার প্রযোজ্য হবে—পুরোনো মাসের হিসাব বদলাবে না।",
                    isError = false
                )
            }
        }
    }

    fun resetDefaults() {
        viewModelScope.launch {
            preferences.resetDefaultSettings()
            _form.update {
                SettingsFormState.from(SalarySettings()).copy(
                    message = "এক্সেলের ডিফল্ট হারে রিসেট করা হয়েছে।",
                    isError = false
                )
            }
        }
    }
}
