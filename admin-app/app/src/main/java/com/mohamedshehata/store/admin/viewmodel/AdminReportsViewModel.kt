package com.mohamedshehata.store.admin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.ReportItem
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.data.repository.AppRepository
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.data.repository.ReportRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminReportsUiState(
    val reports: List<ReportItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: StoreError? = null
)

/**
 * الإبلاغات: مراجعة، تجاهل، أو حذف الصفحة.
 * «حذف الصفحة» = حظر حساب المطوّر وإخفاء تطبيقاته، لأنه لا يمكن حذف مستخدم Auth من التطبيق.
 */
class AdminReportsViewModel(
    private val reportRepository: ReportRepository,
    private val profileRepository: ProfileRepository,
    private val appRepository: AppRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AdminReportsUiState())
    val state: StateFlow<AdminReportsUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = reportRepository.list(ReportItem.STATUS_OPEN)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, reports = result.data, error = null)
                }
            }
        }
    }

    fun dismiss(reportId: String) {
        viewModelScope.launch {
            when (val result = reportRepository.setStatus(reportId, ReportItem.STATUS_DISMISSED)) {
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
                is AppResult.Success -> load()
            }
        }
    }

    fun deletePage(reportId: String, developerId: String) {
        viewModelScope.launch {
            when (val ban = profileRepository.setStatus(developerId, "banned")) {
                is AppResult.Failure -> _state.update { it.copy(error = ban.error) }
                is AppResult.Success -> {
                    hideAllApps(developerId)
                    appRepository.requestRebuild()
                    reportRepository.setStatus(reportId, ReportItem.STATUS_REVIEWED)
                    load()
                }
            }
        }
    }

    private suspend fun hideAllApps(developerId: String) {
        when (val apps = appRepository.byDeveloper(developerId)) {
            is AppResult.Success -> apps.data.forEach { app: StoreApp ->
                appRepository.setStatus(app.id, StoreApp.STATUS_HIDDEN)
            }
            is AppResult.Failure -> Unit
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AdminReportsViewModel(
                    reportRepository = AppContainerProvider.container.reportRepository,
                    profileRepository = AppContainerProvider.container.profileRepository,
                    appRepository = AppContainerProvider.container.appRepository
                )
            }
        }
    }
}
