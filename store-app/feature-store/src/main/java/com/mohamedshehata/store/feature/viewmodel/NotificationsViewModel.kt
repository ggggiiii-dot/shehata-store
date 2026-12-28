package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.StoreNotification
import com.mohamedshehata.store.core.data.repository.NotificationRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val items: List<StoreNotification> = emptyList(),
    val isLoading: Boolean = false,
    val error: StoreError? = null
)

/** إشعارات التحديثات للصفحات التي يتابعها المستخدم. */
class NotificationsViewModel(
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _state = MutableStateFlow(NotificationsUiState())
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = notificationRepository.newNotifications()) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, items = result.data, error = null)
                }
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            notificationRepository.markAllSeen()
            _state.update { it.copy(items = emptyList()) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { NotificationsViewModel(AppContainerProvider.container.notificationRepository) }
        }
    }
}
