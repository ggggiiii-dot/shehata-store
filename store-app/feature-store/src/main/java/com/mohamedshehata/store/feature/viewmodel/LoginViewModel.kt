package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.data.repository.AuthRepository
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

/** حالة شاشة الدخول. */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: StoreError? = null,
    val isLoggedIn: Boolean = false
)

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null) }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun login() {
        val current = _state.value
        if (!Validation.isValidEmail(current.email)) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_email_invalid)) }
            return
        }
        if (current.password.isBlank()) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.common_field_required)) }
            return
        }
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val loginResult = authRepository.login(current.email, current.password)) {
                is AppResult.Failure -> _state.update {
                    it.copy(isLoading = false, error = loginResult.error)
                }
                is AppResult.Success -> {
                    // نقرأ الملف الشخصي للتأكد من وجوده ومن حالة الحساب.
                    when (val profile = profileRepository.loadMyProfile()) {
                        is AppResult.Failure -> _state.update {
                            it.copy(isLoading = false, error = profile.error)
                        }
                        is AppResult.Success -> {
                            if (profile.data.status == "banned") {
                                authRepository.logout()
                                _state.update {
                                    it.copy(
                                        isLoading = false,
                                        error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_account_banned)
                                    )
                                }
                            } else {
                                _state.update { it.copy(isLoading = false, isLoggedIn = true) }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                LoginViewModel(
                    authRepository = AppContainerProvider.container.authRepository,
                    profileRepository = AppContainerProvider.container.profileRepository
                )
            }
        }
    }
}
