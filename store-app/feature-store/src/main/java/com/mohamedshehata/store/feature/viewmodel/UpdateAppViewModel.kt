package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.data.repository.AppRepository
import com.mohamedshehata.store.core.data.repository.UploadProgress
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.domain.AppDraft
import com.mohamedshehata.store.core.install.ApkInspector
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class UpdateAppUiState(
    val apps: List<StoreApp> = emptyList(),
    val selectedApp: StoreApp? = null,
    val draft: AppDraft = AppDraft(),
    val apkFile: File? = null,
    val iconFile: File? = null,
    val isLoading: Boolean = false,
    val isUploading: Boolean = false,
    val progress: UploadProgress? = null,
    val error: StoreError? = null,
    val isDone: Boolean = false
)

/**
 * إصدار تحديث: اختيار تطبيق منشور، ثم ملف APK.
 * شرط أساسي: نفس اسم الحزمة، ورقم إصدار أكبر من المنشور.
 */
class UpdateAppViewModel(
    private val appRepository: AppRepository,
    private val apkInspector: ApkInspector,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(UpdateAppUiState())
    val state: StateFlow<UpdateAppUiState> = _state.asStateFlow()

    fun load() {
        val developerId = sessionManager.cached()?.userId ?: return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = appRepository.myApps(developerId)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(
                        isLoading = false,
                        apps = result.data.filter { app -> app.status == StoreApp.STATUS_APPROVED },
                        error = null
                    )
                }
            }
        }
    }

    fun selectApp(app: StoreApp) = _state.update {
        it.copy(
            selectedApp = app,
            apkFile = null,
            iconFile = null,
            error = null,
            draft = AppDraft(
                storeNameAr = app.storeNameAr,
                storeNameEn = app.storeNameEn,
                shortDescription = app.shortDescription,
                longDescription = app.longDescription,
                category = app.category,
                ageMin = app.ageMin,
                ageMax = app.ageMax,
                permissions = app.permissions,
                tags = app.tags,
                privacyPolicyUrl = app.privacyPolicyUrl.orEmpty(),
                websiteUrl = app.websiteUrl.orEmpty(),
                packageName = app.packageName
            )
        )
    }

    /** قراءة الملف والتحقق من اسم الحزمة قبل أي رفع. */
    fun selectApk(file: File) {
        val current = _state.value.selectedApp ?: return
        val info = apkInspector.inspect(file)
        if (info == null) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_invalid_apk)) }
            return
        }
        if (!info.packageName.equals(current.packageName, ignoreCase = true)) {
            _state.update {
                it.copy(error = StoreError.Validation(com.mohamedshehata.store.feature.R.string.update_package_mismatch))
            }
            return
        }
        if (info.versionCode <= current.versionCode) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_version_must_increase)) }
            return
        }
        _state.update {
            it.copy(
                apkFile = file,
                error = null,
                draft = it.draft.copy(
                    packageName = info.packageName,
                    versionCode = info.versionCode,
                    versionName = info.versionName,
                    apkSizeBytes = info.sizeBytes
                )
            )
        }
    }

    fun selectIcon(file: File) = _state.update { it.copy(iconFile = file) }

    fun onChangelogChange(value: String) =
        _state.update { it.copy(draft = it.draft.copy(changelog = value)) }

    fun submit() {
        if (_state.value.isUploading) return
        val current = _state.value
        val app = current.selectedApp
        val apk = current.apkFile
        if (app == null || apk == null) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.feature.R.string.upload_incomplete)) }
            return
        }
        _state.update { it.copy(isUploading = true, error = null) }
        viewModelScope.launch {
            val result = appRepository.issueUpdate(
                current = app,
                draft = current.draft,
                apk = apk,
                icon = current.iconFile,
                onProgress = { progress -> _state.update { it.copy(progress = progress) } }
            )
            when (result) {
                is AppResult.Failure -> _state.update { it.copy(isUploading = false, error = result.error) }
                is AppResult.Success -> _state.update { it.copy(isUploading = false, isDone = true) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                UpdateAppViewModel(
                    appRepository = AppContainerProvider.container.appRepository,
                    apkInspector = AppContainerProvider.container.apkInspector,
                    sessionManager = AppContainerProvider.container.sessionManager
                )
            }
        }
    }
}
