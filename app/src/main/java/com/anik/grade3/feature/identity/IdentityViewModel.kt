package com.anik.grade3.feature.identity

import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.core.image.ImageResizePreset
import com.anik.grade3.data.entity.CustomIdentityField
import com.anik.grade3.data.entity.IdentityProfileEntity
import com.anik.grade3.data.repository.IdentityRepository
import com.anik.grade3.data.repository.ProcessedImageResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

enum class IdentityImageSlot(
    val fileKey: String,
    val preset: ImageResizePreset,
    val isIdCard: Boolean
) {
    PROFILE_PHOTO("profile_photo", ImageResizePreset.PROFILE_PHOTO, false),
    ID_FRONT("id_front", ImageResizePreset.ID_CARD, true),
    ID_BACK("id_back", ImageResizePreset.ID_CARD, true),
    COMPANY_LOGO("company_logo", ImageResizePreset.COMPANY_LOGO, false)
}

data class PendingOcrReview(
    val slot: IdentityImageSlot,
    val parsed: ParsedIdCard,
    val previewBitmap: Bitmap?
)

data class IdentityUiState(
    val profile: IdentityProfileEntity = IdentityProfileEntity(),
    val customFields: List<CustomIdentityField> = emptyList(),
    val isProcessingImage: Boolean = false,
    val processingLabel: String = "",
    val pendingOcrReview: PendingOcrReview? = null,
    val message: String? = null,
    val isError: Boolean = false
)

@HiltViewModel
class IdentityViewModel @Inject constructor(
    private val repository: IdentityRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(IdentityUiState())
    val uiState: StateFlow<IdentityUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.getProfile()
            _uiState.value = IdentityUiState(
                profile = saved,
                customFields = saved.customFields()
            )
        }
    }

    fun updateProfile(transform: IdentityProfileEntity.() -> IdentityProfileEntity) {
        _uiState.update {
            it.copy(
                profile = it.profile.transform(),
                message = null,
                isError = false
            )
        }
    }

    fun addCustomField(label: String, value: String) {
        val cleanLabel = label.trim()
        if (cleanLabel.isEmpty()) return
        val newField = CustomIdentityField(
            id = UUID.randomUUID().toString(),
            label = cleanLabel,
            value = value.trim()
        )
        _uiState.update {
            it.copy(
                customFields = it.customFields + newField,
                message = null,
                isError = false
            )
        }
    }

    fun updateCustomFieldValue(id: String, newValue: String) {
        _uiState.update { state ->
            state.copy(
                customFields = state.customFields.map {
                    if (it.id == id) it.copy(value = newValue) else it
                },
                message = null,
                isError = false
            )
        }
    }

    fun removeCustomField(id: String) {
        _uiState.update { state ->
            state.copy(
                customFields = state.customFields.filterNot { it.id == id },
                message = null,
                isError = false
            )
        }
    }

    fun pickImage(slot: IdentityImageSlot, uri: Uri) {
        viewModelScope.launch {
            setProcessing(
                true,
                if (slot.isIdCard) "ছবি প্রসেস ও আইডি কার্ড পড়া হচ্ছে..." else "ছবি প্রসেস করা হচ্ছে..."
            )
            val oldPath = currentPathFor(slot)
            runCatching {
                repository.savePrivateImageFromUri(
                    sourceUri = uri,
                    fileKey = slot.fileKey,
                    preset = slot.preset,
                    oldPath = oldPath,
                    runOcr = slot.isIdCard
                )
            }.onSuccess { result ->
                onImageProcessed(slot, result)
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isProcessingImage = false,
                        processingLabel = "",
                        message = "ছবি সেভ করা যায়নি: ${e.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun onCameraCaptured(slot: IdentityImageSlot, file: File, cropRect: RectF?) {
        viewModelScope.launch {
            setProcessing(
                true,
                if (slot.isIdCard) "ছবি ক্রপ, OCR ও সংরক্ষণ হচ্ছে..." else "ছবি প্রসেস ও সংরক্ষণ হচ্ছে..."
            )
            val oldPath = currentPathFor(slot)
            runCatching {
                repository.savePrivateImageFromFile(
                    sourceFile = file,
                    fileKey = slot.fileKey,
                    preset = slot.preset,
                    oldPath = oldPath,
                    cropRect = cropRect,
                    runOcr = slot.isIdCard
                )
            }.onSuccess { result ->
                onImageProcessed(slot, result)
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isProcessingImage = false,
                        processingLabel = "",
                        message = "ছবি সেভ করা যায়নি: ${e.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun rotateImage(slot: IdentityImageSlot) {
        val path = currentPathFor(slot)
        if (path.isBlank()) return
        viewModelScope.launch {
            setProcessing(true, "ছবি ঘোরানো হচ্ছে...")
            runCatching {
                repository.rotatePrivateImage(path, slot.fileKey, slot.preset)
            }.onSuccess { newPath ->
                updatePathFor(slot, newPath)
                persistCurrent()
                _uiState.update {
                    it.copy(
                        isProcessingImage = false,
                        processingLabel = "",
                        message = "ছবি ঘোরানো ও সংরক্ষণ করা হয়েছে।",
                        isError = false
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isProcessingImage = false,
                        processingLabel = "",
                        message = "ঘোরাতে সমস্যা: ${e.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun cropImage(slot: IdentityImageSlot, cropRect: RectF) {
        val path = currentPathFor(slot)
        if (path.isBlank()) return
        viewModelScope.launch {
            setProcessing(true, "ছবি ক্রপ করা হচ্ছে...")
            runCatching {
                repository.cropPrivateImage(path, slot.fileKey, cropRect, slot.preset)
            }.onSuccess { newPath ->
                updatePathFor(slot, newPath)
                persistCurrent()
                _uiState.update {
                    it.copy(
                        isProcessingImage = false,
                        processingLabel = "",
                        message = "ছবি ক্রপ ও সংরক্ষণ করা হয়েছে।",
                        isError = false
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isProcessingImage = false,
                        processingLabel = "",
                        message = "ক্রপ করতে সমস্যা: ${e.message}",
                        isError = true
                    )
                }
            }
        }
    }

    fun removeImage(slot: IdentityImageSlot) {
        viewModelScope.launch {
            val path = currentPathFor(slot)
            repository.deletePrivateImage(path)
            updatePathFor(slot, "")
            persistCurrent()
            _uiState.update {
                it.copy(message = "ছবি মুছে ফেলা হয়েছে।", isError = false)
            }
        }
    }

    fun confirmOcrFields(fields: ConfirmedIdScanFields) {
        _uiState.update { state ->
            val p = state.profile
            val updated = p.copy(
                factory = fields.companyName ?: p.factory,
                name = fields.name ?: p.name,
                employeeId = fields.employeeId ?: p.employeeId,
                designation = fields.designation ?: p.designation,
                department = fields.department ?: p.department,
                section = fields.section ?: p.section,
                line = fields.line ?: p.line,
                bloodGroup = fields.bloodGroup ?: p.bloodGroup,
                joiningDate = fields.joiningDate ?: p.joiningDate,
                phone = fields.phone ?: p.phone,
                address = fields.address ?: p.address
            )
            state.copy(
                profile = updated,
                pendingOcrReview = null,
                message = "আইডি কার্ডের যাচাইকৃত তথ্য বসানো হয়েছে। সব তথ্য সংরক্ষণ করা হয়েছে।",
                isError = false
            )
        }
        viewModelScope.launch { persistCurrent() }
    }

    fun dismissOcrReview() {
        _uiState.update { it.copy(pendingOcrReview = null) }
    }

    fun saveAll() {
        viewModelScope.launch {
            persistCurrent()
            _uiState.update {
                it.copy(
                    message = "পরিচয়পত্রের তথ্য সংরক্ষিত হয়েছে এবং পে স্লিপে স্বয়ংক্রিয়ভাবে যুক্ত হবে।",
                    isError = false
                )
            }
        }
    }

    private suspend fun onImageProcessed(slot: IdentityImageSlot, result: ProcessedImageResult) {
        updatePathFor(slot, result.savedPath)
        persistCurrent()
        val kb = (result.fileSizeBytes / 1024L).coerceAtLeast(1L)
        _uiState.update { state ->
            state.copy(
                isProcessingImage = false,
                processingLabel = "",
                pendingOcrReview = if (slot.isIdCard && result.ocrResult != null) {
                    PendingOcrReview(slot, result.ocrResult, result.ocrPreviewBitmap)
                } else state.pendingOcrReview,
                message = "ছবি সংরক্ষণ করা হয়েছে (${kb} KB)।",
                isError = false
            )
        }
    }

    private fun setProcessing(busy: Boolean, label: String) {
        _uiState.update {
            it.copy(isProcessingImage = busy, processingLabel = label, message = null, isError = false)
        }
    }

    private fun currentPathFor(slot: IdentityImageSlot): String {
        val p = _uiState.value.profile
        return when (slot) {
            IdentityImageSlot.PROFILE_PHOTO -> p.photoPath
            IdentityImageSlot.ID_FRONT -> p.idFrontPath
            IdentityImageSlot.ID_BACK -> p.idBackPath
            IdentityImageSlot.COMPANY_LOGO -> p.logoPath
        }
    }

    private fun updatePathFor(slot: IdentityImageSlot, path: String) {
        _uiState.update { state ->
            val p = state.profile
            val updated = when (slot) {
                IdentityImageSlot.PROFILE_PHOTO -> p.copy(photoPath = path)
                IdentityImageSlot.ID_FRONT -> p.copy(idFrontPath = path)
                IdentityImageSlot.ID_BACK -> p.copy(idBackPath = path)
                IdentityImageSlot.COMPANY_LOGO -> p.copy(logoPath = path)
            }
            state.copy(profile = updated)
        }
    }

    private suspend fun persistCurrent() {
        val state = _uiState.value
        val toSave = state.profile.copy(
            id = 1,
            customFieldsJson = IdentityProfileEntity.encodeCustomFields(state.customFields)
        )
        repository.saveProfile(toSave)
    }

    fun loadBitmap(path: String, maxSide: Int = 800) = repository.loadBitmap(path, maxSide)
}
