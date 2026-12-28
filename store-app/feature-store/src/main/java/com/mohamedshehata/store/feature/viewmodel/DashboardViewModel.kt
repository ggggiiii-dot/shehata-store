package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.DeveloperStats
import com.mohamedshehata.store.core.data.repository.AuthRepository
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.data.repository.StatsRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val pageName: String = "",
    val username: String = "",
    val stats: DeveloperStats = DeveloperStats(),
    val isLoading: Boolean = false,
    val error: StoreError? = null,
    val isLoggedOut: Boolean = false
)

/** لوحة المطوّر: اسم الصفحة، الإحصائيات، ومداخل كل الأدوات. */
class DashboardViewModel(
    private val profileRepository: ProfileRepository,
    private val statsRepository: StatsRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val profile = profileRepository.loadMyProfile()) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = profile.error) }
                is AppResult.Success -> {
                    _state.update {
                        it.copy(
                            pageName = profile.data.pageName ?: profile.data.fullNameAr,
                            username = profile.data.username,
                            isLoading = false
                        )
                    }
                    loadStats()
                }
            }
        }
    }

    private fun loadStats() {
        viewModelScope.launch {
            when (val stats = statsRepository.myStats()) {
                is AppResult.Success -> _state.update { it.copy(stats = stats.data) }
                is AppResult.Failure -> Unit
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _state.update { it.copy(isLoggedOut = true) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DashboardViewModel(
                    profileRepository = AppContainerProvider.container.profileRepository,
                    statsRepository = AppContainerProvider.container.statsRepository,
                    authRepository = AppContainerProvider.container.authRepository
                )
            }
        }
    }
}
