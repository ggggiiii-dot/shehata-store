package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.data.repository.AppRepository
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MyAppsUiState(
    val apps: List<StoreApp> = emptyList(),
    val isLoading: Boolean = false,
    val error: StoreError? = null,
    val deletedAppId: String? = null
)

/** تطبيقات المطوّر بكل حالاتها، مع الحذف. */
class MyAppsViewModel(
    private val appRepository: AppRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(MyAppsUiState())
    val state: StateFlow<MyAppsUiState> = _state.asStateFlow()

    fun load() {
        val developerId = sessionManager.cached()?.userId ?: return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = appRepository.myApps(developerId)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, apps = result.data, error = null)
                }
            }
        }
    }

    fun delete(appId: String) {
        viewModelScope.launch {
            when (val result = appRepository.deleteApp(appId)) {
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
                is AppResult.Success -> {
                    _state.update { it.copy(deletedAppId = appId) }
                    load()
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MyAppsViewModel(
                    appRepository = AppContainerProvider.container.appRepository,
                    sessionManager = AppContainerProvider.container.sessionManager
                )
            }
        }
    }
}
