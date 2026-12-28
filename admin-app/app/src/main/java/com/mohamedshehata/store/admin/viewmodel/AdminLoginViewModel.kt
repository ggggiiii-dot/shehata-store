package com.mohamedshehata.store.admin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.admin.R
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

data class AdminLoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: StoreError? = null,
    val isAdmin: Boolean = false
)

/** دخول الإدارة: لا يكفي الحساب الصحيح، لا بد أن يكون دوره admin. */
class AdminLoginViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AdminLoginUiState())
    val state: StateFlow<AdminLoginUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null) }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun login() {
        val current = _state.value
        if (!Validation.isValidEmail(current.email) || current.password.isBlank()) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_email_invalid)) }
            return
        }
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val login = authRepository.login(current.email, current.password)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = login.error) }
                is AppResult.Success -> {
                    when (val profile = profileRepository.loadMyProfile()) {
                        is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = profile.error) }
                        is AppResult.Success -> {
                            if (profile.data.role != "admin") {
                                authRepository.logout()
                                _state.update {
                                    it.copy(
                                        isLoading = false,
                                        error = StoreError.Validation(R.string.admin_login_not_admin)
                                    )
                                }
                            } else {
                                _state.update { it.copy(isLoading = false, isAdmin = true) }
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
                AdminLoginViewModel(
                    authRepository = AppContainerProvider.container.authRepository,
                    profileRepository = AppContainerProvider.container.profileRepository
                )
            }
        }
    }
}
