package com.mohamedshehata.store.feature.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.data.repository.AuthRepository
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.domain.PasswordStrength
import com.mohamedshehata.store.core.domain.RegistrationDraft
import com.mohamedshehata.store.core.domain.Validation
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** حقول التسجيل التي قد تحمل خطأ، ليعرف المستخدم أي حقل يحتاج تصحيحًا. */
enum class RegField {
    NAME_AR, NAME_EN, USERNAME, PASSWORD, PHONE, ADDRESS, GENDER, AGE,
    LANGUAGE, APP_TYPES, CONTACT_EMAIL, WEBSITE, PAGE_NAME
}

data class RegistrationUiState(
    val draft: RegistrationDraft = RegistrationDraft(),
    @StringRes val fieldErrors: Map<RegField, Int> = emptyMap(),
    val isLoading: Boolean = false,
    val error: StoreError? = null,
    val isCreated: Boolean = false,
    val passwordScore: Int = 0
) {
    val canGoNext: Boolean get() = fieldErrors.isEmpty()
}

/**
 * حالة التسجيل كاملة في نموذج واحد، وتُستخدم في أربع شاشات متتالية:
 * البيانات، اسم الصفحة، سؤال الـ AI، بيان الخصوصية. بهذا لا تضيع البيانات بين الخطوات.
 */
class RegistrationViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(RegistrationUiState())
    val state: StateFlow<RegistrationUiState> = _state.asStateFlow()

    /** تعديل واحد على المسودة (يُستخدم لكل الحقول). */
    fun update(transform: (RegistrationDraft) -> RegistrationDraft) {
        _state.update { current ->
            val draft = transform(current.draft)
            current.copy(
                draft = draft,
                fieldErrors = current.fieldErrors - fieldsOf(draft),
                error = null,
                passwordScore = PasswordStrength.score(draft.password)
            )
        }
    }

    /** التحقق من الخطوة الأولى: كل الحقول الإجبارية. */
    fun validateStepOne(): Boolean {
        val draft = _state.value.draft
        val errors = mutableMapOf<RegField, Int>()

        if (!Validation.isValidName(draft.fullNameAr)) errors[RegField.NAME_AR] = com.mohamedshehata.store.core.R.string.common_field_required
        if (!Validation.isValidName(draft.fullNameEn)) errors[RegField.NAME_EN] = com.mohamedshehata.store.core.R.string.common_field_required
        if (!Validation.isValidUsername(draft.username)) errors[RegField.USERNAME] = com.mohamedshehata.store.feature.R.string.register_username_helper
        if (!PasswordStrength.isStrong(draft.password)) errors[RegField.PASSWORD] = com.mohamedshehata.store.core.R.string.error_password_weak
        if (!Validation.isValidPhone(draft.phone)) errors[RegField.PHONE] = com.mohamedshehata.store.core.R.string.common_field_required
        if (draft.address.trim().length < 3) errors[RegField.ADDRESS] = com.mohamedshehata.store.core.R.string.common_field_required
        if (draft.gender !in setOf(RegistrationDraft.GENDER_MALE, RegistrationDraft.GENDER_FEMALE)) {
            errors[RegField.GENDER] = com.mohamedshehata.store.core.R.string.common_field_required
        }
        if (!Validation.isValidAge(draft.age)) errors[RegField.AGE] = com.mohamedshehata.store.core.R.string.common_field_required
        if (draft.programmingLanguage.isBlank()) errors[RegField.LANGUAGE] = com.mohamedshehata.store.core.R.string.common_field_required
        if (draft.appTypes.isEmpty()) errors[RegField.APP_TYPES] = com.mohamedshehata.store.feature.R.string.register_app_types_helper
        if (!Validation.isValidEmail(draft.contactEmail)) errors[RegField.CONTACT_EMAIL] = com.mohamedshehata.store.core.R.string.error_email_invalid
        if (!Validation.isValidUrlOrEmpty(draft.website)) errors[RegField.WEBSITE] = com.mohamedshehata.store.core.R.string.common_field_required

        _state.update { it.copy(fieldErrors = errors) }
        return errors.isEmpty()
    }

    fun validatePageName(): Boolean {
        val draft = _state.value.draft
        val name = draft.resolvedPageName
        val errors = if (Validation.isValidPageName(name)) emptyMap()
        else mapOf(RegField.PAGE_NAME to com.mohamedshehata.store.feature.R.string.page_name_helper)
        _state.update { it.copy(fieldErrors = errors) }
        return errors.isEmpty()
    }

    /** إنشاء الحساب: Auth أولًا، ثم الملف الشخصي، بعد الموافقة على الشروط والخصوصية. */
    fun submit() {
        val draft = _state.value.draft
        if (!draft.termsAccepted || !draft.privacyAccepted) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.feature.R.string.register_consent_required)) }
            return
        }
        _state.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            // التحقق من توفر اسم المستخدم قبل إنشاء أي حساب.
            when (val available = profileRepository.isUsernameAvailable(draft.username)) {
                is AppResult.Failure -> {
                    _state.update { it.copy(isLoading = false, error = available.error) }
                    return@launch
                }
                is AppResult.Success -> {
                    if (!available.data) {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_username_taken),
                                fieldErrors = it.fieldErrors + (RegField.USERNAME to com.mohamedshehata.store.core.R.string.error_username_taken)
                            )
                        }
                        return@launch
                    }
                }
            }

            var account = authRepository.signUp(draft.contactEmail, draft.password)
            // محاولة سابقة أنشأت الحساب ولم تحفظ الملف
            if (account is AppResult.Failure) {
                val login = authRepository.login(draft.contactEmail, draft.password)
                if (login is AppResult.Success) account = login
            }
            when (val signUp = account) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = signUp.error) }
                is AppResult.Success -> {
                    when (val profile = profileRepository.registerProfile(draft)) {
                        is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = profile.error) }
                        is AppResult.Success -> _state.update { it.copy(isLoading = false, isCreated = true) }
                    }
                }
            }
        }
    }

    /** الحقول التي تُنظَّف أخطاؤها عند تعديل أي حقل (نبسّطها: ننظّف كل الأخطاء). */
    private fun fieldsOf(draft: RegistrationDraft): Set<RegField> = RegField.entries.toSet()

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                RegistrationViewModel(
                    authRepository = AppContainerProvider.container.authRepository,
                    profileRepository = AppContainerProvider.container.profileRepository
                )
            }
        }
    }
}
