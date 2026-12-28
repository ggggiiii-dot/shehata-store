package com.mohamedshehata.store.feature.viewmodel

import com.mohamedshehata.store.core.data.repository.InvitationRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.Developer
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.data.repository.AppRepository
import com.mohamedshehata.store.core.data.repository.FollowRepository
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeveloperPageUiState(
    val developer: Developer? = null,
    val apps: List<StoreApp> = emptyList(),
    val isFollowing: Boolean = false,
    val isLoading: Boolean = false,
    val isFollowBusy: Boolean = false,
    val error: StoreError? = null,
    val message: String? = null
)

/** صفحة مطوّر: بياناته، تطبيقاته، المتابعة، المشاركة والإبلاغ. */
class DeveloperPageViewModel(
    private val profileRepository: ProfileRepository,
    private val appRepository: AppRepository,
    private val followRepository: FollowRepository,
    private val invitationRepository: InvitationRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DeveloperPageUiState())
    val state: StateFlow<DeveloperPageUiState> = _state.asStateFlow()

    private var loadedUsername: String? = null

    fun load(username: String, invite: String? = null) {
        if (loadedUsername == username) return
        loadedUsername = username
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = profileRepository.developerByUsername(username)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> {
                    val developer = result.data
                    if (developer == null) {
                        _state.update { it.copy(isLoading = false, error = StoreError.NotFound()) }
                    } else {
                        _state.update { it.copy(developer = developer) }
                        loadApps(developer.id)
                        if (invite == null) loadFollowState(developer.id)
                        else redeem(invite, developer.id)
                    }
                }
            }
        }
    }

    private fun redeem(code: String, developerId: String) {
        viewModelScope.launch {
            when (val result = invitationRepository.redeem(code)) {
                is AppResult.Success -> _state.update { it.copy(message = result.data) }
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            }
            loadFollowState(developerId)
        }
    }

    private fun loadApps(developerId: String) {
        viewModelScope.launch {
            when (val result = appRepository.publishedByDeveloper(developerId)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, apps = result.data, error = null)
                }
            }
        }
    }

    private fun loadFollowState(developerId: String) {
        viewModelScope.launch {
            when (val result = followRepository.isFollowing(developerId)) {
                is AppResult.Success -> _state.update { it.copy(isFollowing = result.data) }
                is AppResult.Failure -> Unit
            }
        }
    }

    fun toggleFollow() {
        val developer = _state.value.developer ?: return
        if (_state.value.isFollowBusy) return
        _state.update { it.copy(isFollowBusy = true) }
        viewModelScope.launch {
            val result = if (_state.value.isFollowing) {
                followRepository.unfollow(developer.id)
            } else {
                followRepository.follow(developer.id)
            }
            when (result) {
                is AppResult.Failure -> _state.update { it.copy(isFollowBusy = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(isFollowBusy = false, isFollowing = !it.isFollowing, error = null)
                }
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DeveloperPageViewModel(
                    profileRepository = AppContainerProvider.container.profileRepository,
                    appRepository = AppContainerProvider.container.appRepository,
                    followRepository = AppContainerProvider.container.followRepository,
                    invitationRepository = AppContainerProvider.container.invitationRepository
                )
            }
        }
    }
}
