package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.BlockedUser
import com.mohamedshehata.store.core.data.repository.BlockRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BlockedUsersUiState(
    val blocked: List<BlockedUser> = emptyList(),
    val userId: String = "",
    val label: String = "",
    val isLoading: Boolean = false,
    val error: StoreError? = null
)

/** حظر المستخدمين من صفحة المطوّر. */
class BlockedUsersViewModel(
    private val blockRepository: BlockRepository
) : ViewModel() {

    private val _state = MutableStateFlow(BlockedUsersUiState())
    val state: StateFlow<BlockedUsersUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = blockRepository.list()) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, blocked = result.data, error = null)
                }
            }
        }
    }

    fun onUserIdChange(value: String) = _state.update { it.copy(userId = value, error = null) }

    fun onLabelChange(value: String) = _state.update { it.copy(label = value, error = null) }

    fun block() {
        val current = _state.value
        if (current.userId.isBlank()) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.common_field_required)) }
            return
        }
        viewModelScope.launch {
            when (val result = blockRepository.block(current.userId.trim(), current.label)) {
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
                is AppResult.Success -> {
                    _state.update { it.copy(userId = "", label = "") }
                    load()
                }
            }
        }
    }

    fun unblock(userId: String) {
        viewModelScope.launch {
            when (val result = blockRepository.unblock(userId)) {
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
                is AppResult.Success -> load()
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { BlockedUsersViewModel(AppContainerProvider.container.blockRepository) }
        }
    }
}
