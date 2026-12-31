package com.anik.grade3.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.data.entity.PunchRecordEntity
import com.anik.grade3.data.repository.PunchRepository
import com.anik.grade3.data.repository.SalaryRepository
import com.anik.grade3.domain.model.AttendanceStatus
import com.anik.grade3.domain.model.MonthlySummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryUiState(
    val monthSummaries: List<MonthlySummary> = emptyList(),
    val recentPunches: List<PunchRecordEntity> = emptyList(),
    val message: String? = null,
    val isError: Boolean = false
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    salaryRepository: SalaryRepository,
    private val punchRepository: PunchRepository
) : ViewModel() {

    private val _message = MutableStateFlow<Pair<String?, Boolean>>(null to false)

    val uiState: StateFlow<HistoryUiState> = combine(
        salaryRepository.observeAllMonthSummaries(),
        punchRepository.observeRecentPunches(50),
        _message
    ) { summaries, punches, msg ->
        HistoryUiState(
            monthSummaries = summaries,
            recentPunches = punches,
            message = msg.first,
            isError = msg.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun correctPunch(
        recordId: Long,
        newInEpochMs: Long,
        newOutEpochMs: Long?,
        statusOverride: AttendanceStatus?,
        correctionNote: String
    ) {
        viewModelScope.launch {
            punchRepository.correctPunch(
                recordId = recordId,
                newInEpochMs = newInEpochMs,
                newOutEpochMs = newOutEpochMs,
                statusOverride = statusOverride,
                correctionNote = correctionNote
            ).onSuccess {
                _message.value = "পাঞ্চ রেকর্ড সংশোধন ও দৈনিক হাজিরায় সিঙ্ক করা হয়েছে।" to false
            }.onFailure { err ->
                _message.value = (err.message ?: "সংশোধন ব্যর্থ হয়েছে।") to true
            }
        }
    }

    fun deletePunch(recordId: Long) {
        viewModelScope.launch {
            punchRepository.deletePunch(recordId)
            _message.value = "পাঞ্চ রেকর্ড মুছে ফেলা হয়েছে।" to false
        }
    }

    fun clearMessage() {
        _message.value = null to false
    }
}
