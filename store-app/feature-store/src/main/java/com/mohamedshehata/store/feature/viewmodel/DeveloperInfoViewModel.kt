package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.Developer
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeveloperInfoUiState(
    val developer: Developer? = null,
    val isLoading: Boolean = false,
    val error: StoreError? = null
)

/** بيانات صاحب الصفحة العامة (كل شيء ما عدا كلمة المرور). */
class DeveloperInfoViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DeveloperInfoUiState())
    val state: StateFlow<DeveloperInfoUiState> = _state.asStateFlow()

    fun load(username: String) {
        if (_state.value.developer?.username == username && _state.value.error == null) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = profileRepository.developerByUsername(username)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> {
                    val developer = result.data
                    if (developer == null) {
                        _state.update { it.copy(isLoading = false, error = StoreError.NotFound()) }
                    } else {
                        _state.update { it.copy(isLoading = false, developer = developer) }
                    }
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { DeveloperInfoViewModel(AppContainerProvider.container.profileRepository) }
        }
    }
}
