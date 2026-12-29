package com.anik.grade3.feature.payslip

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.data.entity.IdentityProfileEntity
import com.anik.grade3.data.repository.AppPreferencesRepository
import com.anik.grade3.data.repository.IdentityRepository
import com.anik.grade3.data.repository.SalaryRepository
import com.anik.grade3.domain.model.MonthlySummary
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.YearMonth
import javax.inject.Inject

data class PaySlipUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val summary: MonthlySummary? = null,
    val profile: IdentityProfileEntity = IdentityProfileEntity(),
    val pdfFile: File? = null,
    val previewBitmap: Bitmap? = null,
    val isGenerating: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PaySlipViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: AppPreferencesRepository,
    private val repository: SalaryRepository,
    private val identityRepository: IdentityRepository
) : ViewModel() {

    private val _pdfFile = MutableStateFlow<File?>(null)
    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    private val _isGenerating = MutableStateFlow(false)
    private val _message = MutableStateFlow<String?>(null)
    private val _isError = MutableStateFlow(false)

    val uiState: StateFlow<PaySlipUiState> = preferences.selectedYearMonthFlow
        .flatMapLatest { ym ->
            combine(
                repository.observeMonthSummary(ym.year, ym.monthValue),
                identityRepository.profileFlow,
                combine(_pdfFile, _previewBitmap) { f, b -> f to b },
                combine(_isGenerating, _message, _isError) { g, m, e -> Triple(g, m, e) }
            ) { summary, profile, (pdf, bmp), (loading, msg, err) ->
                PaySlipUiState(
                    selectedMonth = ym,
                    summary = summary,
                    profile = profile,
                    pdfFile = pdf,
                    previewBitmap = bmp,
                    isGenerating = loading,
                    message = msg,
                    isError = err
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PaySlipUiState()
        )

    fun previousMonth() {
        val prev = uiState.value.selectedMonth.minusMonths(1)
        _message.value = null
        viewModelScope.launch { preferences.setSelectedYearMonth(prev.year, prev.monthValue) }
    }

    fun nextMonth() {
        val next = uiState.value.selectedMonth.plusMonths(1)
        _message.value = null
        viewModelScope.launch { preferences.setSelectedYearMonth(next.year, next.monthValue) }
    }

    fun generatePreview(summary: MonthlySummary, profile: IdentityProfileEntity) {
        viewModelScope.launch {
            _isGenerating.value = true
            _isError.value = false
            runCatching {
                withContext(Dispatchers.IO) {
                    val photo = identityRepository.loadBitmap(profile.photoPath, maxSide = 400)
                    val header = PaySlipEmployeeHeader(
                        factoryName = profile.factory,
                        employeeName = profile.name,
                        employeeId = profile.employeeId,
                        designation = profile.designation,
                        department = profile.department,
                        section = profile.section,
                        grade = profile.grade.ifBlank { "গ্রেড ৩" },
                        joiningDate = profile.joiningDate,
                        photoBitmap = photo
                    )
                    val file = PaySlipPdfGenerator.generateToCacheFile(
                        context = context,
                        summary = summary,
                        employee = header
                    )
                    val bitmap = PaySlipPdfGenerator.renderPreviewBitmap(file, scale = 1.6f)
                    photo?.recycle()
                    file to bitmap
                }
            }.onSuccess { (file, bitmap) ->
                _pdfFile.value = file
                _previewBitmap.value = bitmap
            }.onFailure { e ->
                _isError.value = true
                _message.value = "PDF তৈরি করতে সমস্যা হয়েছে: ${e.message ?: "অজানা ত্রুটি"}"
            }
            _isGenerating.value = false
        }
    }

    fun showMessage(msg: String, isError: Boolean = false) {
        _message.value = msg
        _isError.value = isError
    }
}
