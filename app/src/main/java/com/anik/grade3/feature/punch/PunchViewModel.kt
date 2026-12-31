package com.anik.grade3.feature.punch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.data.entity.PunchRecordEntity
import com.anik.grade3.data.repository.PunchActionResult
import com.anik.grade3.data.repository.PunchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PunchUiState(
    val openPunch: PunchRecordEntity? = null,
    val latestPunch: PunchRecordEntity? = null,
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

    val uiState: StateFlow<PunchUiState> = combine(
        punchRepository.observeOpenPunch(),
        punchRepository.observeLatestPunch(),
        _message,
        _pulseTick
    ) { open, latest, msgPair, tick ->
        PunchUiState(
            openPunch = open,
            latestPunch = latest,
            message = msgPair.first,
            isError = msgPair.second,
            successPulseTick = tick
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
                    _message.value = "ইন পাঞ্চ সফল হয়েছে।" to false
                    _pulseTick.value++
                }
                is PunchActionResult.PunchedOut -> {
                    _message.value = "আউট পাঞ্চ সফল হয়েছে। OT, বিল হিসাব ও দৈনিক হাজিরায় সিঙ্ক হয়েছে।" to false
                    _pulseTick.value++
                }
                is PunchActionResult.BlockedDoublePunch -> {
                    _message.value = "দুর্ঘটনামূলক ডাবল পাঞ্চ ঠেকানো হয়েছে। ${result.remainingSeconds} সেকেন্ড পর আবার চেষ্টা করুন।" to true
                }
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
