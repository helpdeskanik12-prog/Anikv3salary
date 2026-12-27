package com.anik.grade3.feature.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.data.repository.AppPreferencesRepository
import com.anik.grade3.data.repository.SalaryRepository
import com.anik.grade3.domain.model.MonthlyAdjustments
import com.anik.grade3.domain.model.MonthlySummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.YearMonth
import javax.inject.Inject

data class SummaryUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val summary: MonthlySummary? = null,
    val savedMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SummaryViewModel @Inject constructor(
    private val preferences: AppPreferencesRepository,
    private val repository: SalaryRepository
) : ViewModel() {

    private val _savedMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SummaryUiState> = preferences.selectedYearMonthFlow
        .flatMapLatest { ym ->
            combine(
                repository.observeMonthSummary(ym.year, ym.monthValue),
                _savedMessage
            ) { summary, msg ->
                SummaryUiState(
                    selectedMonth = ym,
                    summary = summary,
                    savedMessage = msg
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SummaryUiState()
        )

    fun previousMonth() {
        _savedMessage.value = null
        val prev = uiState.value.selectedMonth.minusMonths(1)
        viewModelScope.launch { preferences.setSelectedYearMonth(prev.year, prev.monthValue) }
    }

    fun nextMonth() {
        _savedMessage.value = null
        val next = uiState.value.selectedMonth.plusMonths(1)
        viewModelScope.launch { preferences.setSelectedYearMonth(next.year, next.monthValue) }
    }

    fun saveAdjustments(
        arrears: BigDecimal,
        shortHoursDeduction: BigDecimal,
        pfLoan: BigDecimal,
        weeklyAdvance: BigDecimal,
        apanBazar: BigDecimal,
        compensatoryLeaveUsed: Int
    ) {
        val ym = uiState.value.selectedMonth
        viewModelScope.launch {
            repository.updateMonthAdjustments(
                year = ym.year,
                month = ym.monthValue,
                adjustments = MonthlyAdjustments(
                    arrears = arrears,
                    shortHoursDeduction = shortHoursDeduction,
                    pfLoan = pfLoan,
                    weeklyAdvance = weeklyAdvance,
                    apanBazar = apanBazar,
                    compensatoryLeaveUsed = compensatoryLeaveUsed.coerceAtLeast(0)
                )
            )
            _savedMessage.value = "সারাংশের ম্যানুয়াল হিসাব সংরক্ষণ হয়েছে।"
        }
    }

    fun clearMessage() {
        _savedMessage.value = null
    }
}
