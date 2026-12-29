package com.anik.grade3.feature.identity

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anik.grade3.data.entity.CustomIdentityField
import com.anik.grade3.data.entity.IdentityProfileEntity
import com.anik.grade3.data.repository.IdentityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class IdentityImageSlot(val fileKey: String) {
    PROFILE_PHOTO("profile_photo"),
    ID_FRONT("id_front"),
    ID_BACK("id_back")
}

data class IdentityUiState(
    val profile: IdentityProfileEntity = IdentityProfileEntity(),
    val customFields: List<CustomIdentityField> = emptyList(),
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
            runCatching {
                repository.savePrivateImage(uri, slot.fileKey)
            }.onSuccess { path ->
                _uiState.update { state ->
                    val updated = when (slot) {
                        IdentityImageSlot.PROFILE_PHOTO -> state.profile.copy(photoPath = path)
                        IdentityImageSlot.ID_FRONT -> state.profile.copy(idFrontPath = path)
                        IdentityImageSlot.ID_BACK -> state.profile.copy(idBackPath = path)
                    }
                    state.copy(profile = updated, message = "ছবি সংরক্ষণ করা হয়েছে।", isError = false)
                }
                persistCurrent()
            }.onFailure { e ->
                _uiState.update {
                    it.copy(message = "ছবি সেভ করা যায়নি: ${e.message}", isError = true)
                }
            }
        }
    }

    fun removeImage(slot: IdentityImageSlot) {
        viewModelScope.launch {
            val current = _uiState.value.profile
            val path = when (slot) {
                IdentityImageSlot.PROFILE_PHOTO -> current.photoPath
                IdentityImageSlot.ID_FRONT -> current.idFrontPath
                IdentityImageSlot.ID_BACK -> current.idBackPath
            }
            repository.deletePrivateImage(path)
            _uiState.update { state ->
                val updated = when (slot) {
                    IdentityImageSlot.PROFILE_PHOTO -> state.profile.copy(photoPath = "")
                    IdentityImageSlot.ID_FRONT -> state.profile.copy(idFrontPath = "")
                    IdentityImageSlot.ID_BACK -> state.profile.copy(idBackPath = "")
                }
                state.copy(profile = updated, message = "ছবি মুছে ফেলা হয়েছে।", isError = false)
            }
            persistCurrent()
        }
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
