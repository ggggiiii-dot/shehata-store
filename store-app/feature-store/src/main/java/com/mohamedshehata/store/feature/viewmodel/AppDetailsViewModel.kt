package com.mohamedshehata.store.feature.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.data.model.Developer
import com.mohamedshehata.store.core.data.model.Review
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.data.repository.AppRepository
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.data.repository.ReviewRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.install.ApkInstaller
import com.mohamedshehata.store.core.install.DownloadState
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class AppDetailsUiState(
    val app: StoreApp? = null,
    val developer: Developer? = null,
    val reviews: List<Review> = emptyList(),
    val isLoading: Boolean = false,
    val error: StoreError? = null,
    val downloadState: DownloadState = DownloadState(DownloadState.Status.IDLE),
    val downloadId: Long? = null,
    val isInstalled: Boolean = false,
    val canInstall: Boolean = true,
    val message: String? = null
)

/**
 * صفحة التطبيق: البيانات، التنزيل عبر DownloadManager، والتقييمات.
 * نسبة التنزيل من DownloadManager نفسها. التثبيت يفتح شاشة النظام،
 * ونسبة التثبيت نفسها لا يكشفها أندرويد، فنعرض حالة واضحة بدل رقم وهمي.
 */
class AppDetailsViewModel(
    private val appRepository: AppRepository,
    private val reviewRepository: ReviewRepository,
    private val profileRepository: ProfileRepository,
    private val installer: ApkInstaller
) : ViewModel() {

    private val _state = MutableStateFlow(AppDetailsUiState())
    val state: StateFlow<AppDetailsUiState> = _state.asStateFlow()

    private var loadedAppId: String? = null

    fun load(appId: String) {
        if (loadedAppId == appId) return
        loadedAppId = appId
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = appRepository.publicDetails(appId)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> {
                    _state.update { it.copy(app = result.data, isLoading = false) }
                    loadReviews(appId)
                    loadDeveloper(result.data.developerId)
                    refreshInstalledState()
                }
            }
        }
    }

    /** نقرأ صاحب الصفحة لنعرض زرًا باسم صفحته في أعلى الشاشة. */
    private fun loadDeveloper(developerId: String) {
        viewModelScope.launch {
            when (val result = profileRepository.developerById(developerId)) {
                is AppResult.Success -> _state.update { it.copy(developer = result.data) }
                is AppResult.Failure -> Unit
            }
        }
    }

    private fun loadReviews(appId: String) {
        viewModelScope.launch {
            when (val result = reviewRepository.listForApp(appId)) {
                is AppResult.Success -> _state.update { it.copy(reviews = result.data) }
                is AppResult.Failure -> Unit
            }
        }
    }

    /** هل التطبيق مثبّت على الجهاز، وهل النسخة المثبتة أقدم من المنشورة؟ */
    fun refreshInstalledState() {
        val app = _state.value.app ?: return
        val installed = isInstalled(app.packageName)
        _state.update { it.copy(isInstalled = installed) }
    }

    private fun isInstalled(packageName: String): Boolean =
        ApkInstallerHolder.installedVersionCode(packageName) != null

    /** بعد الرجوع من الإعدادات أو من نافذة التثبيت. */
    fun onResume() {
        val app = _state.value.app
        val installed = app?.let { ApkInstallerHolder.installedVersionCode(it.packageName) }
        _state.update {
            val download = if (it.downloadState.status != DownloadState.Status.INSTALLING) it.downloadState
            else if (app != null && installed != null && installed >= app.versionCode) {
                DownloadState(DownloadState.Status.IDLE)
            } else it.downloadState.copy(status = DownloadState.Status.SUCCESSFUL)
            it.copy(
                canInstall = installer.canInstallPackages(),
                isInstalled = installed != null,
                downloadState = download
            )
        }
    }

    fun startDownload() {
        val app = _state.value.app ?: return
        if (_state.value.downloadState.status == DownloadState.Status.RUNNING) return
        val url = app.apkUrl
        if (url.isNullOrBlank()) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_download_failed)) }
            return
        }
        val fileName = "${app.packageName}-${app.versionCode}.apk"
        when (val result = installer.enqueue(app.id, url, fileName, app.displayName)) {
            is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            is AppResult.Success -> {
                val downloadId = result.data
                _state.update {
                    it.copy(
                        downloadId = downloadId,
                        error = null,
                        downloadState = DownloadState(DownloadState.Status.RUNNING)
                    )
                }
                viewModelScope.launch {
                    installer.observe(downloadId, fileName).collect { downloadState ->
                        _state.update { it.copy(downloadState = downloadState) }
                        if (downloadState.status == DownloadState.Status.SUCCESSFUL) {
                            // نُسجّل التنزيل مرة واحدة عند النجاح.
                            appRepository.recordDownload(app.id)
                        }
                    }
                }
            }
        }
    }

    fun installDownloaded() {
        val path = _state.value.downloadState.localPath ?: return
        val expected = _state.value.app?.apkSha256.orEmpty()
        viewModelScope.launch {
            val valid = expected.isBlank() || withContext(Dispatchers.IO) { sha256(File(path)) }.equals(expected, true)
            if (!valid) {
                File(path).delete()
                _state.update {
                    it.copy(
                        error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_invalid_apk),
                        downloadState = DownloadState(DownloadState.Status.IDLE)
                    )
                }
            } else launchInstall(path)
        }
    }

    private fun sha256(file: File): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    private fun launchInstall(path: String) {
        when (val result = installer.install(path)) {
            is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            is AppResult.Success -> _state.update {
                it.copy(error = null, message = null, downloadState = it.downloadState.copy(status = DownloadState.Status.INSTALLING))
            }
        }
    }

    fun openInstallPermissionSettings(context: Context) = installer.openInstallPermissionSettings()

    fun canInstallPackages(): Boolean = installer.canInstallPackages()

    fun clearMessage() = _state.update { it.copy(message = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AppDetailsViewModel(
                    appRepository = AppContainerProvider.container.appRepository,
                    reviewRepository = AppContainerProvider.container.reviewRepository,
                    profileRepository = AppContainerProvider.container.profileRepository,
                    installer = AppContainerProvider.container.apkInstaller
                )
            }
        }
    }
}

/** جسر صغير لقراءة الإصدار المثبّت من الحاوية (تفادي تمرير Context إلى النموذج). */
object ApkInstallerHolder {
    fun installedVersionCode(packageName: String): Long? =
        AppContainerProvider.container.apkInspector.installedVersionCode(packageName)
}
