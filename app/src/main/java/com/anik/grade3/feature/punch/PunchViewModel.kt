package com.anik.grade3.feature.punch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.data.entity.PunchRecordEntity
import com.anik.grade3.data.repository.PunchActionResult
import com.anik.grade3.data.repository.PunchDayMoneyBreakdown
import com.anik.grade3.data.repository.PunchRepository
import com.anik.grade3.domain.model.AttendanceStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PunchUiState(
    val openPunch: PunchRecordEntity? = null,
    val latestPunch: PunchRecordEntity? = null,
    val missingOutPunches: List<PunchRecordEntity> = emptyList(),
    val lastDayMoney: PunchDayMoneyBreakdown? = null,
    val message: String? = null,
    val isError: Boolean = false,
    val successPulseTick: Int = 0
) {
    val isWaitingForOut: Boolean get() = openPunch != null
}

@HiltViewModel
class PunchViewModel @Inject constructor(
    private val punchRepository: PunchRepository
) : ViewModel() {

    private val _message = MutableStateFlow<Pair<String?, Boolean>>(null to false)
    private val _pulseTick = MutableStateFlow(0)
    private val _lastDayMoney = MutableStateFlow<PunchDayMoneyBreakdown?>(null)

    val uiState: StateFlow<PunchUiState> = combine(
        punchRepository.observeOpenPunch(),
        punchRepository.observeLatestPunch(),
        punchRepository.observeMissingOutPunches(olderThanHours = 14L),
        _lastDayMoney,
        combine(_message, _pulseTick) { m, t -> m to t }
    ) { open, latest, missing, money, msgTick ->
        PunchUiState(
            openPunch = open,
            latestPunch = latest,
            missingOutPunches = missing,
            lastDayMoney = money,
            message = msgTick.first.first,
            isError = msgTick.first.second,
            successPulseTick = msgTick.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PunchUiState()
    )

    fun onAuthenticationSucceeded() {
        viewModelScope.launch {
            when (val result = punchRepository.recordAuthenticatedPunch()) {
                is PunchActionResult.PunchedIn -> {
                    _lastDayMoney.value = null
                    _message.value = "ইন পাঞ্চ সফল হয়েছে ও হাজিরা আপডেট হয়েছে।" to false
                    _pulseTick.value++
                }
                is PunchActionResult.PunchedOut -> {
                    _lastDayMoney.value = result.money
                    _message.value = "আউট পাঞ্চ সফল! আজকের মোট: ${BengaliMoneyUtils.formatTaka(result.money.dayTotal)} (হাজিরা ও পে স্লিপ সিঙ্ক হয়েছে)।" to false
                    _pulseTick.value++
                }
                is PunchActionResult.BlockedDoublePunch -> {
                    _message.value = "দুর্ঘটনামূলক ডাবল পাঞ্চ ঠেকানো হয়েছে। ${result.remainingSeconds} সেকেন্ড পর আবার চেষ্টা করুন।" to true
                }
            }
        }
    }

    fun correctPunch(
        punchId: Long,
        newInEpochMs: Long,
        newOutEpochMs: Long?,
        status: AttendanceStatus,
        note: String
    ) {
        viewModelScope.launch {
            punchRepository.correctPunch(
                recordId = punchId,
                newInEpochMs = newInEpochMs,
                newOutEpochMs = newOutEpochMs,
                statusOverride = status,
                correctionNote = note
            ).onSuccess {
                _message.value = "পাঞ্চ রেকর্ড সংশোধন হয়েছে (সংশোধিত) ও হিসাব আপডেট হয়েছে।" to false
                _pulseTick.value++
            }.onFailure { err ->
                _message.value = (err.message ?: "সংশোধন ব্যর্থ হয়েছে।") to true
            }
        }
    }

    fun onAuthenticationError(error: String) {
        _message.value = error to true
    }

    fun clearMessage() {
        _message.value = null to false
    }
}
