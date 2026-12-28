package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.data.repository.AppRepository
import com.mohamedshehata.store.core.data.repository.UploadProgress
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

data class UploadAppUiState(
    val draft: AppDraft = AppDraft(),
    val apkFile: File? = null,
    val iconFile: File? = null,
    val screenshots: List<File> = emptyList(),
    val permissionsText: String = "",
    val tagsText: String = "",
    val isUploading: Boolean = false,
    val progress: UploadProgress? = null,
    val error: StoreError? = null,
    val isDone: Boolean = false
)

/**
 * رفع تطبيق جديد: نقرأ اسم الحزمة والإصدار من ملف APK نفسه،
 * ثم نرفع الملف والصور ونكتب البيانات.
 */
class UploadAppViewModel(
    private val appRepository: AppRepository,
    private val apkInspector: ApkInspector
) : ViewModel() {

    private val _state = MutableStateFlow(UploadAppUiState())
    val state: StateFlow<UploadAppUiState> = _state.asStateFlow()

    /** يقرأ ملف APK ويتحقق أنه حزمة صالحة. */
    fun selectApk(file: File) {
        val info = apkInspector.inspect(file)
        if (info == null) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_invalid_apk)) }
            return
        }
        _state.update {
            it.copy(
                apkFile = file,
                draft = it.draft.copy(
                    packageName = info.packageName,
                    versionCode = info.versionCode,
                    versionName = info.versionName,
                    apkSizeBytes = info.sizeBytes,
                    storeNameAr = it.draft.storeNameAr.ifBlank { info.label }
                ),
                error = null
            )
        }
    }

    fun selectIcon(file: File) = _state.update { it.copy(iconFile = file) }

    fun addScreenshot(file: File) = _state.update {
        it.copy(screenshots = it.screenshots + file)
    }

    fun update(transform: (UploadAppUiState) -> UploadAppUiState) =
        _state.update { transform(it).copy(error = null) }

    /** يحوّل نص الأذونات والوسوم (سطر لكل عنصر) إلى قوائم. */
    private fun parsed(): Pair<List<String>, List<String>> {
        val permissions = _state.value.permissionsText
            .split("\n").map { it.trim() }.filter { it.isNotBlank() }
        val tags = _state.value.tagsText
            .split("\n").map { it.trim() }.filter { it.isNotBlank() }
        return permissions to tags
    }

    fun submit() {
        if (_state.value.isUploading) return
        val current = _state.value
        val apk = current.apkFile
        if (apk == null || !current.draft.isComplete) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.feature.R.string.upload_incomplete)) }
            return
        }
        val (permissions, tags) = parsed()
        val draft = current.draft.copy(permissions = permissions, tags = tags)

        _state.update { it.copy(isUploading = true, error = null, progress = null) }
        viewModelScope.launch {
            val result = appRepository.createApp(
                draft = draft,
                apk = apk,
                icon = current.iconFile,
                screenshots = current.screenshots,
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
                UploadAppViewModel(
                    appRepository = AppContainerProvider.container.appRepository,
                    apkInspector = AppContainerProvider.container.apkInspector
                )
            }
        }
    }
}
