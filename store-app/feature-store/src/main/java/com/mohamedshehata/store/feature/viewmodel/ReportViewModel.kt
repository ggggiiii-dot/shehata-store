package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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

data class ReportUiState(
    val developerId: String = "",
    val reason: String = "",
    val details: String = "",
    val isSaving: Boolean = false,
    val error: StoreError? = null,
    val isSent: Boolean = false
)

/** إبلاغ عن صفحة مطوّر. */
class ReportViewModel(
    private val reportRepository: ReportRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ReportUiState())
    val state: StateFlow<ReportUiState> = _state.asStateFlow()

    /** نقرأ معرّف المطوّر من اسم المستخدم في الرابط. */
    fun resolve(username: String) {
        viewModelScope.launch {
            when (val result = profileRepository.developerByUsername(username)) {
                is AppResult.Success -> _state.update { it.copy(developerId = result.data?.id.orEmpty()) }
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            }
        }
    }

    fun onReasonChange(value: String) = _state.update { it.copy(reason = value, error = null) }

    fun onDetailsChange(value: String) = _state.update { it.copy(details = value, error = null) }

    fun submit() {
        val current = _state.value
        if (current.developerId.isBlank()) {
            _state.update { it.copy(error = StoreError.NotFound()) }
            return
        }
        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            when (val result = reportRepository.submit(current.developerId, current.reason, current.details)) {
                is AppResult.Failure -> _state.update { it.copy(isSaving = false, error = result.error) }
                is AppResult.Success -> _state.update { it.copy(isSaving = false, isSent = true) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ReportViewModel(
                    reportRepository = AppContainerProvider.container.reportRepository,
                    profileRepository = AppContainerProvider.container.profileRepository
                )
            }
        }
    }
}
