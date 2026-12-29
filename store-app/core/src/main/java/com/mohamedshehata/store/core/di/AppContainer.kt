package com.mohamedshehata.store.core.di

import android.content.Context
import com.mohamedshehata.store.core.BuildConfig
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.remote.ApkUploader
import com.mohamedshehata.store.core.data.remote.ChunkedApkUploader
import com.mohamedshehata.store.core.data.remote.StorageUploader
import com.mohamedshehata.store.core.data.repository.AppRepository
import com.mohamedshehata.store.core.data.repository.AuthRepository
import com.mohamedshehata.store.core.data.repository.BlockRepository
import com.mohamedshehata.store.core.data.repository.FollowRepository
import com.mohamedshehata.store.core.data.repository.InstallRepository
import com.mohamedshehata.store.core.data.repository.InvitationRepository
import com.mohamedshehata.store.core.data.repository.NotificationRepository
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.data.repository.ReportRepository
import com.mohamedshehata.store.core.data.repository.ReviewRepository
import com.mohamedshehata.store.core.data.repository.StatsRepository
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.install.ApkInspector
import com.mohamedshehata.store.core.install.ApkInstaller
import com.mohamedshehata.store.core.notifications.NotificationHelper
import com.mohamedshehata.store.core.notifications.UpdateCheckScheduler

/**
 * حاوية التبعيات: نسخة واحدة من كل مستودع وخدمة، تُبنى عند بدء التطبيق.
 * اخترنا حقنًا يدويًا بسيطًا بدل Hilt: عدد الملفات أقل، والمراجعة أسهل،
 * وكل تبعية ظاهرة في مكان واحد.
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    val sessionManager: SessionManager = SessionManager(appContext)

    private val apiClient: ApiClient = ApiClient(
        sessionProvider = { sessionManager.cached() },
        enableLogging = BuildConfig.DEBUG,
        refresher = com.mohamedshehata.store.core.data.remote.SessionRefresher(sessionManager)
    )

    private val storageUploader: StorageUploader = StorageUploader(
        httpClient = apiClient.httpClient,
        sessionProvider = { sessionManager.cached() }
    )

    val authRepository = AuthRepository(apiClient, sessionManager)
    val profileRepository = ProfileRepository(apiClient, authRepository, storageUploader, sessionManager)
    val apkUploader = ApkUploader(apiClient.httpClient) { sessionManager.cached() }
    val chunkedUploader = ChunkedApkUploader(apiClient.httpClient) { sessionManager.cached() }
    val appRepository = AppRepository(apiClient, authRepository, storageUploader, apkUploader, chunkedUploader, sessionManager)
    val reviewRepository = ReviewRepository(apiClient, authRepository, sessionManager)
    val followRepository = FollowRepository(apiClient, authRepository, sessionManager)
    val reportRepository = ReportRepository(apiClient, authRepository, sessionManager)
    val blockRepository = BlockRepository(apiClient, sessionManager)
    val invitationRepository = InvitationRepository(apiClient, authRepository, sessionManager)
    val notificationRepository = NotificationRepository(apiClient, followRepository, sessionManager)
    val statsRepository = StatsRepository(apiClient, sessionManager)
    val installRepository = InstallRepository(apiClient, sessionManager, appVersionName())

    val apkInstaller = ApkInstaller(appContext)
    val apkInspector = ApkInspector(appContext)
    val notificationHelper = NotificationHelper(appContext)

    /** اسم إصدار التطبيق من الحزمة المثبّتة (متاح لكل تطبيق يستخدم هذه الوحدة). */
    private fun appVersionName(): String = try {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName ?: ""
    } catch (_: Exception) {
        ""
    }

    /** يُستدعى مرة في Application.onCreate. */
    suspend fun bootstrap() {
        sessionManager.restore()
        notificationHelper.ensureChannel()
        UpdateCheckScheduler.schedule(appContext)
        installRepository.register()
    }
}
