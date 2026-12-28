package com.mohamedshehata.store.admin.viewmodel

import com.mohamedshehata.store.core.data.repository.AppRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.DeveloperStats
import com.mohamedshehata.store.core.data.remote.ProfileRow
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

data class AdminDevelopersUiState(
    val developers: List<ProfileRow> = emptyList(),
    val query: String = "",
    val stats: Map<String, DeveloperStats> = emptyMap(),
    val isLoading: Boolean = false,
    val error: StoreError? = null
) {
    /** التصفية على الجهاز: القائمة صغيرة (مئات على الأكثر). */
    val filtered: List<ProfileRow>
        get() {
            val q = query.trim().lowercase()
            if (q.isBlank()) return developers
            return developers.filter { row ->
                row.pageName?.lowercase()?.contains(q) == true ||
                    row.fullNameAr.lowercase().contains(q) ||
                    row.fullNameEn.lowercase().contains(q) ||
                    row.username.lowercase().contains(q) ||
                    row.contactEmail?.lowercase()?.contains(q) == true
            }
        }
}

/** كل المطوّرين: حظر/تفعيل، وإحصائيات كل صفحة. */
class AdminDevelopersViewModel(
    private val profileRepository: ProfileRepository,
    private val statsRepository: StatsRepository,
    private val appRepository: AppRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AdminDevelopersUiState())
    val state: StateFlow<AdminDevelopersUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = profileRepository.allProfiles()) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> {
                    val rows = result.data.filter { it.role != "admin" }
                    _state.update { it.copy(isLoading = false, developers = rows, error = null) }
                    loadStats(rows)
                }
            }
        }
    }

    private fun loadStats(rows: List<ProfileRow>) {
        viewModelScope.launch {
            val collected = mutableMapOf<String, DeveloperStats>()
            rows.forEach { row ->
                when (val stats = statsRepository.developerStats(row.id)) {
                    is AppResult.Success -> collected[row.id] = stats.data
                    is AppResult.Failure -> Unit
                }
            }
            _state.update { it.copy(stats = collected) }
        }
    }

    fun onQueryChange(value: String) = _state.update { it.copy(query = value) }

    fun setBanned(developerId: String, banned: Boolean) {
        viewModelScope.launch {
            val status = if (banned) "banned" else "active"
            when (val result = profileRepository.setStatus(developerId, status)) {
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
                is AppResult.Success -> {
                    appRepository.requestRebuild()
                    load()
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AdminDevelopersViewModel(
                    profileRepository = AppContainerProvider.container.profileRepository,
                    statsRepository = AppContainerProvider.container.statsRepository,
                    appRepository = AppContainerProvider.container.appRepository
                )
            }
        }
    }
}
