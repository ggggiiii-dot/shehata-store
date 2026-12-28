package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.remote.ProfileUpdate
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.domain.Validation
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class EditProfileUiState(
    val fullNameAr: String = "",
    val fullNameEn: String = "",
    val username: String = "",
    val pageName: String = "",
    val phone: String = "",
    val address: String = "",
    val whatsapp: String = "",
    val telegram: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val website: String = "",
    val avatarUrl: String = "",
    val showPersonalData: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: StoreError? = null,
    val isSaved: Boolean = false
)

/** تعديل بيانات المطوّر: الأسماء، اسم المستخدم، اسم الصفحة، التواصل، والصورة الرمزية. */
class EditProfileViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(EditProfileUiState())
    val state: StateFlow<EditProfileUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = profileRepository.loadMyProfile()) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> {
                    val row = result.data
                    _state.update {
                        it.copy(
                            fullNameAr = row.fullNameAr,
                            fullNameEn = row.fullNameEn,
                            username = row.username,
                            pageName = row.pageName.orEmpty(),
                            phone = row.phone.orEmpty(),
                            address = row.address.orEmpty(),
                            whatsapp = row.whatsapp.orEmpty(),
                            telegram = row.telegram.orEmpty(),
                            contactPhone = row.contactPhone.orEmpty(),
                            contactEmail = row.contactEmail.orEmpty(),
                            website = row.website.orEmpty(),
                            avatarUrl = row.avatarUrl.orEmpty(),
                            showPersonalData = row.showPersonalData,
                            isLoading = false
                        )
                    }
                }
            }
        }
    }

    fun update(transform: (EditProfileUiState) -> EditProfileUiState) =
        _state.update { transform(it).copy(error = null, isSaved = false) }

    fun save() {
        val current = _state.value
        if (!Validation.isValidUsername(current.username)) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.feature.R.string.register_username_helper)) }
            return
        }
        if (!Validation.isValidPageName(current.pageName)) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.feature.R.string.page_name_helper)) }
            return
        }
        if (!Validation.isValidEmail(current.contactEmail)) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_email_invalid)) }
            return
        }
        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val update = ProfileUpdate(
                fullNameAr = current.fullNameAr.trim(),
                fullNameEn = current.fullNameEn.trim(),
                username = Validation.normalizeUsername(current.username),
                pageName = current.pageName.trim(),
                pageSlug = Validation.normalizeUsername(current.username),
                phone = current.phone.trim(),
                address = current.address.trim(),
                whatsapp = current.whatsapp.trim(),
                telegram = current.telegram.trim(),
                contactPhone = current.contactPhone.trim(),
                contactEmail = current.contactEmail.trim(),
                website = current.website.trim(),
                showPersonalData = current.showPersonalData
            )
            when (val result = profileRepository.updateProfile(update)) {
                is AppResult.Failure -> _state.update { it.copy(isSaving = false, error = result.error) }
                is AppResult.Success -> _state.update { it.copy(isSaving = false, isSaved = true) }
            }
        }
    }

    /** رفع صورة رمزية جديدة من ملف محلي. */
    fun uploadAvatar(file: File) {
        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            when (val result = profileRepository.uploadAvatar(file)) {
                is AppResult.Failure -> _state.update { it.copy(isSaving = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(isSaving = false, avatarUrl = result.data, isSaved = true)
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { EditProfileViewModel(AppContainerProvider.container.profileRepository) }
        }
    }
}
