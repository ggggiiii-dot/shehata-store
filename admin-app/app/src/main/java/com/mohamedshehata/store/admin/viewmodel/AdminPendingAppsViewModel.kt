package com.mohamedshehata.store.admin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.AppVersion
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.data.repository.AppRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminPendingAppsUiState(
    val apps: List<StoreApp> = emptyList(),
    /** تحديثات معلّقة: تطبيق منشور ينتظر الموافقة على نسخة جديدة. */
    val versions: List<AppVersion> = emptyList(),
    /** أسماء التطبيقات لعرضها مع كل إصدار. */
    val appNames: Map<String, String> = emptyMap(),
    val isLoading: Boolean = false,
    val error: StoreError? = null,
    val message: String? = null,
    val busyAppId: String? = null
)

/**
 * مراجعة طلبات النشر: موافقة (تغيّر الحالة ثم تشغّل خط GitHub Actions)،
 * أو رفض بسبب مكتوب، أو إخفاء أو حذف.
 */
class AdminPendingAppsViewModel(
    private val appRepository: AppRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AdminPendingAppsUiState())
    val state: StateFlow<AdminPendingAppsUiState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = appRepository.byStatus(StoreApp.STATUS_PENDING)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, apps = result.data, error = null)
                }
            }
            loadVersions()
        }
    }

    /** قراءة الإصدارات المعلّقة وأسماء تطبيقاتها. */
    private fun loadVersions() {
        viewModelScope.launch {
            val versions = when (val result = appRepository.pendingVersions()) {
                is AppResult.Success -> result.data
                is AppResult.Failure -> {
                    _state.update { it.copy(error = result.error) }
                    return@launch
                }
            }
            val names = when (val apps = appRepository.allApps(limit = 500)) {
                is AppResult.Success -> apps.data.associate { app -> app.id to app.displayName }
                is AppResult.Failure -> emptyMap()
            }
            _state.update { it.copy(versions = versions, appNames = names) }
        }
    }

    /** موافقة على نسخة جديدة: تُنسخ إلى صف التطبيق ثم يُطلب النشر من GitHub. */
    fun approveVersion(version: AppVersion) {
        _state.update { it.copy(busyAppId = version.appId, error = null) }
        viewModelScope.launch {
            when (val approved = appRepository.approveVersion(version.id)) {
                is AppResult.Failure -> _state.update { it.copy(busyAppId = null, error = approved.error) }
                is AppResult.Success -> {
                    when (val publish = appRepository.requestPublish(version.appId)) {
                        is AppResult.Failure -> {
                            appRepository.unapproveVersion(version.id)
                            _state.update { it.copy(busyAppId = null, error = publish.error) }
                        }
                        is AppResult.Success -> {
                            _state.update { it.copy(busyAppId = null, message = publish.data) }
                            load()
                        }
                    }
                }
            }
        }
    }

    fun rejectVersion(versionId: String, reason: String) {
        viewModelScope.launch {
            when (val result = appRepository.rejectVersion(versionId, reason)) {
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
                is AppResult.Success -> load()
            }
        }
    }

    fun approve(appId: String) {
        _state.update { it.copy(busyAppId = appId, error = null) }
        viewModelScope.launch {
            when (val updated = appRepository.setStatus(appId, StoreApp.STATUS_APPROVED)) {
                is AppResult.Failure -> _state.update { it.copy(busyAppId = null, error = updated.error) }
                is AppResult.Success -> {
                    // الحالة صارت منشورة؛ نطلب من GitHub بناء الفهرس وتوقيعه.
                    when (val publish = appRepository.requestPublish(appId)) {
                        is AppResult.Failure -> {
                            // نعيده للانتظار حتى تمكن إعادة المحاولة
                            appRepository.setStatus(appId, StoreApp.STATUS_PENDING)
                            _state.update { it.copy(busyAppId = null, error = publish.error) }
                        }
                        is AppResult.Success -> {
                            _state.update { it.copy(busyAppId = null, message = publish.data) }
                            load()
                        }
                    }
                }
            }
        }
    }

    fun reject(appId: String, reason: String) {
        _state.update { it.copy(busyAppId = appId, error = null) }
        viewModelScope.launch {
            when (val result = appRepository.setStatus(appId, StoreApp.STATUS_REJECTED, reason)) {
                is AppResult.Failure -> _state.update { it.copy(busyAppId = null, error = result.error) }
                is AppResult.Success -> {
                    _state.update { it.copy(busyAppId = null, message = null) }
                    load()
                }
            }
        }
    }

    fun hide(appId: String) {
        viewModelScope.launch {
            when (val result = appRepository.setStatus(appId, StoreApp.STATUS_HIDDEN)) {
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
                is AppResult.Success -> {
                    appRepository.requestRebuild()
                    load()
                }
            }
        }
    }

    fun delete(appId: String) {
        viewModelScope.launch {
            when (val result = appRepository.deleteApp(appId)) {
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
            initializer { AdminPendingAppsViewModel(AppContainerProvider.container.appRepository) }
        }
    }
}
