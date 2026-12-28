package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.repository.AuthRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.domain.PasswordStrength
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChangePasswordUiState(
    val newPassword: String = "",
    val confirmPassword: String = "",
    val score: Int = 0,
    val isSaving: Boolean = false,
    val error: StoreError? = null,
    val isDone: Boolean = false
)

class ChangePasswordViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ChangePasswordUiState())
    val state: StateFlow<ChangePasswordUiState> = _state.asStateFlow()

    fun onNewPasswordChange(value: String) = _state.update {
        it.copy(newPassword = value, score = PasswordStrength.score(value), error = null)
    }

    fun onConfirmPasswordChange(value: String) = _state.update {
        it.copy(confirmPassword = value, error = null)
    }

    fun submit() {
        val current = _state.value
        if (!PasswordStrength.isStrong(current.newPassword)) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_password_weak)) }
            return
        }
        if (current.newPassword != current.confirmPassword) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.feature.R.string.change_password_mismatch)) }
            return
        }
        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            when (val result = authRepository.changePassword(current.newPassword)) {
                is AppResult.Failure -> _state.update { it.copy(isSaving = false, error = result.error) }
                is AppResult.Success -> _state.update { it.copy(isSaving = false, isDone = true) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ChangePasswordViewModel(AppContainerProvider.container.authRepository) }
        }
    }
}
