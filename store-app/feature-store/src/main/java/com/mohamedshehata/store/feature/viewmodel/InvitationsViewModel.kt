package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.Invitation
import com.mohamedshehata.store.core.data.repository.InvitationRepository
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InvitationsUiState(
    val invitations: List<Invitation> = emptyList(),
    val username: String = "",
    val isLoading: Boolean = false,
    val error: StoreError? = null
)

/** دعوات الصفحة: إنشاء رابط دعوة، وعرض الدعوات السابقة. */
class InvitationsViewModel(
    private val invitationRepository: InvitationRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(InvitationsUiState())
    val state: StateFlow<InvitationsUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val profile = profileRepository.loadMyProfile()) {
                is AppResult.Success -> _state.update { it.copy(username = profile.data.username) }
                is AppResult.Failure -> Unit
            }
            when (val result = invitationRepository.list()) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, invitations = result.data, error = null)
                }
            }
        }
    }

    fun create() {
        viewModelScope.launch {
            when (val result = invitationRepository.create()) {
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
                is AppResult.Success -> load()
            }
        }
    }

    /** رابط الدعوة الكامل كما يُشارَك. */
    fun linkFor(invitation: Invitation): String =
        invitationRepository.inviteLink(_state.value.username, invitation.code)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                InvitationsViewModel(
                    invitationRepository = AppContainerProvider.container.invitationRepository,
                    profileRepository = AppContainerProvider.container.profileRepository
                )
            }
        }
    }
}
