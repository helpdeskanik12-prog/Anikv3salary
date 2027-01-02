package com.anik.grade3.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.data.entity.IdentityProfileEntity
import com.anik.grade3.data.repository.AppPreferencesRepository
import com.anik.grade3.data.repository.IdentityRepository
import com.anik.grade3.data.repository.SalaryRepository
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.GradeWageRow
import com.anik.grade3.domain.model.MonthlySummary
import com.anik.grade3.domain.model.SalarySettings
import com.anik.grade3.domain.model.WageTableVersion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class DashboardUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val summary: MonthlySummary? = null,
    val todayStatus: AttendanceStatus = AttendanceStatus.UNSELECTED,
    val selectedGrade: Int = 3,
    val onboardingCompleted: Boolean = true,
    val wageTable: WageTableVersion = WageTableVersion.draft2026(),
    val defaultSettings: SalarySettings = SalarySettings(),
    val profile: IdentityProfileEntity = IdentityProfileEntity()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val preferences: AppPreferencesRepository,
    private val repository: SalaryRepository,
    private val identityRepository: IdentityRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = preferences.selectedYearMonthFlow
        .flatMapLatest { ym ->
            combine(
                repository.observeMonthSummary(ym.year, ym.monthValue),
                preferences.selectedGradeFlow,
                preferences.onboardingCompletedFlow,
                preferences.activeWageTableFlow,
                preferences.defaultSettingsFlow
            ) { summary, grade, onboardingDone, table, defaults ->
                val today = LocalDate.now()
                val todayStatus = if (YearMonth.from(today) == ym) {
                    summary.dailyCalculations
                        .firstOrNull { it.dayOfMonth == today.dayOfMonth }
                        ?.status ?: AttendanceStatus.UNSELECTED
                } else {
                    AttendanceStatus.UNSELECTED
                }
                DashboardUiState(
                    selectedMonth = ym,
                    summary = summary,
                    todayStatus = todayStatus,
                    selectedGrade = grade,
                    onboardingCompleted = onboardingDone,
                    wageTable = table,
                    defaultSettings = defaults
                )
            }.combine(identityRepository.profileFlow) { base, profile ->
                base.copy(profile = profile)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState()
        )

    fun previousMonth() {
        val current = uiState.value.selectedMonth.minusMonths(1)
        viewModelScope.launch { preferences.setSelectedYearMonth(current.year, current.monthValue) }
    }

    fun nextMonth() {
        val current = uiState.value.selectedMonth.plusMonths(1)
        viewModelScope.launch { preferences.setSelectedYearMonth(current.year, current.monthValue) }
    }

    fun dismissOnboarding() {
        viewModelScope.launch { preferences.setOnboardingCompleted(true) }
    }

    fun confirmGrade(row: GradeWageRow, customBasic: BigDecimal?) {
        viewModelScope.launch {
            val current = preferences.getDefaultSettings()
            val preservedBasic = customBasic ?: if (current.basic > row.basic) current.basic else row.basic
            val updated = row.toSalarySettings(current).copy(basic = preservedBasic)
            preferences.saveDefaultSettings(updated)
            preferences.setSelectedGrade(row.grade)
            preferences.setOnboardingCompleted(true)
            val profile = identityRepository.getProfile()
            identityRepository.saveProfile(profile.copy(grade = row.labelBn))
        }
    }
}
