package com.mohamedshehata.store.admin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.repository.AuthRepository
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminLoginUiState(
    val idCode: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: StoreError? = null,
    val isAdmin: Boolean = false
)

/**
 * دخول الإدارة: معرّف وكلمة مرور فقط.
 * المعرّف يُحوَّل إلى بريد داخلي في الخادم، ولا تُحفظ أي قيمة في التطبيق.
 * أي فشل (معرّف غير موجود، كلمة مرور خاطئة، حساب ليس مشرفًا) يعطي الرسالة نفسها.
 */
class AdminLoginViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AdminLoginUiState())
    val state: StateFlow<AdminLoginUiState> = _state.asStateFlow()

    fun onIdCodeChange(value: String) = _state.update { it.copy(idCode = value, error = null) }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun login() {
        val current = _state.value
        // لوحة المفاتيح العربية قد تكتب ١٢٣ بدل 123
        val idCode = current.idCode.filter { it.isLetterOrDigit() }
            .map { if (it.isDigit()) it.digitToInt().toString() else it.toString() }
            .joinToString("")
        if (idCode.isBlank() || current.password.isBlank()) {
            _state.update { it.copy(error = genericError()) }
            return
        }
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val login = authRepository.login(internalEmail(idCode), current.password)) {
                is AppResult.Failure -> {
                    _state.update { it.copy(isLoading = false, error = genericError()) }
                }
                is AppResult.Success -> {
                    when (val profile = profileRepository.loadMyProfile()) {
                        is AppResult.Failure -> {
                            authRepository.logout()
                            _state.update { it.copy(isLoading = false, error = genericError()) }
                        }
                        is AppResult.Success -> {
                            if (profile.data.role != "admin") {
                                authRepository.logout()
                                _state.update { it.copy(isLoading = false, error = genericError()) }
                            } else {
                                _state.update { it.copy(isLoading = false, isAdmin = true) }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun genericError(): StoreError =
        StoreError.Validation(com.mohamedshehata.store.core.R.string.error_wrong_credentials)

    private fun internalEmail(idCode: String): String = "$idCode@$INTERNAL_DOMAIN"

    companion object {
        /** نطاق داخلي لا يُرسل إليه بريد ولا يظهر للمستخدم. */
        private const val INTERNAL_DOMAIN = "admin.local"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AdminLoginViewModel(
                    authRepository = AppContainerProvider.container.authRepository,
                    profileRepository = AppContainerProvider.container.profileRepository
                )
            }
        }
    }
}
