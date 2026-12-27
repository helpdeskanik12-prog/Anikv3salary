package com.anik.grade3.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.data.repository.AppPreferencesRepository
import com.anik.grade3.data.repository.SalaryRepository
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.MonthlySummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class DashboardUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val summary: MonthlySummary? = null,
    val todayStatus: AttendanceStatus = AttendanceStatus.UNSELECTED
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val preferences: AppPreferencesRepository,
    private val repository: SalaryRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = preferences.selectedYearMonthFlow
        .flatMapLatest { ym ->
            repository.observeMonthSummary(ym.year, ym.monthValue)
                .combine(kotlinx.coroutines.flow.flowOf(ym)) { summary, month ->
                    val today = LocalDate.now()
                    val todayStatus = if (YearMonth.from(today) == month) {
                        summary.dailyCalculations
                            .firstOrNull { it.dayOfMonth == today.dayOfMonth }
                            ?.status ?: AttendanceStatus.UNSELECTED
                    } else {
                        AttendanceStatus.UNSELECTED
                    }
                    DashboardUiState(
                        selectedMonth = month,
                        summary = summary,
                        todayStatus = todayStatus
                    )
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
}
