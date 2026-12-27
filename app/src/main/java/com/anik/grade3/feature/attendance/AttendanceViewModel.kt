package com.anik.grade3.feature.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.data.repository.AppPreferencesRepository
import com.anik.grade3.data.repository.SalaryRepository
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.DailyAttendanceInput
import com.anik.grade3.domain.model.DailyCalculation
import com.anik.grade3.domain.model.MonthlySummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.YearMonth
import javax.inject.Inject

data class AttendanceUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val summary: MonthlySummary? = null,
    val isCalendarView: Boolean = false,
    val isBulkMode: Boolean = false,
    val selectedDays: Set<Int> = emptySet(),
    val editingDay: DailyCalculation? = null,
    val lastDeleted: Pair<YearMonth, DailyAttendanceInput>? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AttendanceViewModel @Inject constructor(
    private val preferences: AppPreferencesRepository,
    private val repository: SalaryRepository
) : ViewModel() {

    private val _isCalendarView = MutableStateFlow(false)
    private val _isBulkMode = MutableStateFlow(false)
    private val _selectedDays = MutableStateFlow<Set<Int>>(emptySet())
    private val _editingDayNumber = MutableStateFlow<Int?>(null)
    private val _lastDeleted = MutableStateFlow<Pair<YearMonth, DailyAttendanceInput>?>(null)

    val uiState: StateFlow<AttendanceUiState> = preferences.selectedYearMonthFlow
        .flatMapLatest { ym ->
            repository.observeMonthSummary(ym.year, ym.monthValue).let { summaryFlow ->
                combine(
                    summaryFlow,
                    _isCalendarView,
                    _isBulkMode,
                    _selectedDays,
                    combine(_editingDayNumber, _lastDeleted) { e, d -> e to d }
                ) { summary, calendarView, bulkMode, selected, (editDay, deleted) ->
                    val editingCalc = editDay?.let { day ->
                        summary.dailyCalculations.firstOrNull { it.dayOfMonth == day }
                    }
                    AttendanceUiState(
                        selectedMonth = ym,
                        summary = summary,
                        isCalendarView = calendarView,
                        isBulkMode = bulkMode,
                        selectedDays = selected,
                        editingDay = editingCalc,
                        lastDeleted = deleted
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AttendanceUiState()
        )

    fun previousMonth() {
        val prev = uiState.value.selectedMonth.minusMonths(1)
        _selectedDays.value = emptySet()
        viewModelScope.launch { preferences.setSelectedYearMonth(prev.year, prev.monthValue) }
    }

    fun nextMonth() {
        val next = uiState.value.selectedMonth.plusMonths(1)
        _selectedDays.value = emptySet()
        viewModelScope.launch { preferences.setSelectedYearMonth(next.year, next.monthValue) }
    }

    fun setCalendarView(calendar: Boolean) {
        _isCalendarView.value = calendar
    }

    fun toggleBulkMode() {
        _isBulkMode.update { !it }
        _selectedDays.value = emptySet()
    }

    fun toggleDaySelection(day: Int) {
        _selectedDays.update { set -> if (day in set) set - day else set + day }
    }

    fun openDayEditor(day: Int) {
        _editingDayNumber.value = day
    }

    fun closeDayEditor() {
        _editingDayNumber.value = null
    }

    fun saveDay(
        day: Int,
        status: AttendanceStatus,
        otHours: BigDecimal,
        nightDuty: Boolean,
        tiffin: Boolean
    ) {
        val ym = uiState.value.selectedMonth
        viewModelScope.launch {
            repository.saveDailyAttendance(
                year = ym.year,
                month = ym.monthValue,
                input = DailyAttendanceInput(
                    dayOfMonth = day,
                    status = status,
                    otHours = otHours,
                    nightDuty = nightDuty,
                    tiffin = tiffin
                )
            )
            _editingDayNumber.value = null
        }
    }

    fun clearDay(calc: DailyCalculation) {
        val ym = uiState.value.selectedMonth
        val previous = DailyAttendanceInput(
            dayOfMonth = calc.dayOfMonth,
            status = calc.status,
            otHours = calc.otHours,
            nightDuty = calc.nightDuty,
            tiffin = calc.tiffin
        )
        viewModelScope.launch {
            repository.clearDailyAttendance(ym.year, ym.monthValue, calc.dayOfMonth)
            _lastDeleted.value = ym to previous
            _editingDayNumber.value = null
        }
    }

    fun undoDelete() {
        val pair = _lastDeleted.value ?: return
        viewModelScope.launch {
            repository.saveDailyAttendance(pair.first.year, pair.first.monthValue, pair.second)
            _lastDeleted.value = null
        }
    }

    fun consumeUndo() {
        _lastDeleted.value = null
    }

    fun applyBulkStatus(status: AttendanceStatus) {
        val ym = uiState.value.selectedMonth
        val days = _selectedDays.value
        val existingByDay = uiState.value.summary?.dailyCalculations?.associateBy { it.dayOfMonth }.orEmpty()
        if (days.isEmpty()) return
        val inputs = days.sorted().map { day ->
            val current = existingByDay[day]
            DailyAttendanceInput(
                dayOfMonth = day,
                status = status,
                otHours = current?.otHours ?: BigDecimal.ZERO,
                nightDuty = current?.nightDuty ?: false,
                tiffin = current?.tiffin ?: false
            )
        }
        viewModelScope.launch {
            repository.saveBulkAttendance(ym.year, ym.monthValue, inputs)
            _selectedDays.value = emptySet()
            _isBulkMode.value = false
        }
    }
}
