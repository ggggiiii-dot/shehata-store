package com.mohamedshehata.store.feature.viewmodel

import com.mohamedshehata.store.core.data.repository.BlockRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.AppVersion
import com.mohamedshehata.store.core.data.model.Review
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.data.repository.AppRepository
import com.mohamedshehata.store.core.data.repository.ReviewRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppStatsUiState(
    val app: StoreApp? = null,
    val reviews: List<Review> = emptyList(),
    /** سجل الإصدارات: ما نُشر، وما ينتظر المراجعة، وما رُفض وبأي سبب. */
    val versions: List<AppVersion> = emptyList(),
    val blockedIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val error: StoreError? = null
)

/** إحصائيات تطبيق واحد: التنزيلات، متوسط التقييم، والمراجعات. */
class AppStatsViewModel(
    private val appRepository: AppRepository,
    private val reviewRepository: ReviewRepository,
    private val blockRepository: BlockRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AppStatsUiState())
    val state: StateFlow<AppStatsUiState> = _state.asStateFlow()

    fun load(appId: String) {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = appRepository.details(appId)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> {
                    _state.update { it.copy(app = result.data, isLoading = false) }
                    loadReviews(appId)
                    loadVersions(appId)
                    loadBlocked()
                }
            }
        }
    }

    private fun loadBlocked() {
        viewModelScope.launch {
            val result = blockRepository.list()
            if (result is AppResult.Success) {
                _state.update { state -> state.copy(blockedIds = result.data.map { it.blockedUserId }.toSet()) }
            }
        }
    }

    fun block(userId: String, label: String) {
        viewModelScope.launch {
            when (val result = blockRepository.block(userId, label)) {
                is AppResult.Success -> _state.update { it.copy(blockedIds = it.blockedIds + userId) }
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            }
        }
    }

    private fun loadVersions(appId: String) {
        viewModelScope.launch {
            when (val result = appRepository.versionsFor(appId)) {
                is AppResult.Success -> _state.update { it.copy(versions = result.data) }
                is AppResult.Failure -> Unit
            }
        }
    }

    private fun loadReviews(appId: String) {
        viewModelScope.launch {
            when (val result = reviewRepository.listForApp(appId, limit = 100)) {
                is AppResult.Success -> _state.update { it.copy(reviews = result.data) }
                is AppResult.Failure -> Unit
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AppStatsViewModel(
                    appRepository = AppContainerProvider.container.appRepository,
                    reviewRepository = AppContainerProvider.container.reviewRepository,
                    blockRepository = AppContainerProvider.container.blockRepository
                )
            }
        }
    }
}
