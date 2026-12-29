package com.mohamedshehata.store.core.data.repository

import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.data.model.StoreApp
import com.mohamedshehata.store.core.data.remote.ApiClient
import com.mohamedshehata.store.core.data.remote.AppInsert
import com.mohamedshehata.store.core.data.remote.AppScreenshotInsert
import com.mohamedshehata.store.core.data.remote.ApkUploader
import com.mohamedshehata.store.core.data.remote.ChunkedApkUploader
import com.mohamedshehata.store.core.data.remote.UploadedApk
import com.mohamedshehata.store.core.data.remote.AppUpdate
import com.mohamedshehata.store.core.data.remote.DownloadInsert
import com.mohamedshehata.store.core.data.remote.StorageUploader
import com.mohamedshehata.store.core.data.session.SessionManager
import com.mohamedshehata.store.core.domain.AppDraft
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * كل عمليات التطبيقات: القراءة العامة، تطبيقات المطوّر، الرفع والتحديث، وإدارة الأدمن.
 * الرفع يمر بثلاث خطوات: رفع APK إلى مخزن مؤقت، رفع الصور، ثم كتابة الصف في قاعدة البيانات.
 */
class AppRepository(
    private val api: ApiClient,
    private val auth: AuthRepository,
    private val storage: StorageUploader,
    private val apkUploader: ApkUploader,
    private val chunkedUploader: ChunkedApkUploader,
    private val sessionManager: SessionManager
) {

    // ===================== قراءة =====================

    /** تطبيقات مطوّر معيّن كما يراها زائر (المنشورة فقط). */
    suspend fun publishedByDeveloper(
        developerId: String,
        limit: Int = 50,
        offset: Int = 0
    ): AppResult<List<StoreApp>> = safeApiCall {
        api.appsApi.listPublic(
            developerIdFilter = "eq.$developerId",
            limit = limit,
            offset = offset
        )
    }

    /** بحث في التطبيقات المنشورة بالاسم. */
    suspend fun searchPublished(
        query: String,
        limit: Int = 50,
        offset: Int = 0
    ): AppResult<List<StoreApp>> = safeApiCall {
        val filter = query.trim().takeIf { it.isNotBlank() }?.let { q ->
            val pattern = "*${q.replace("*", "")}*"
            "(store_name_ar.ilike.$pattern,store_name_en.ilike.$pattern)"
        }
        api.appsApi.listPublic(searchFilter = filter, limit = limit, offset = offset)
    }

    /** تفاصيل تطبيق منشور، مع لقطات الشاشة. */
    suspend fun publicDetails(appId: String): AppResult<StoreApp> {
        val result = safeApiCall { api.appsApi.publicAppById("eq.$appId") }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val app = result.data.firstOrNull()
                    ?: return AppResult.Failure(StoreError.NotFound())
                AppResult.Success(app.copy(screenshots = loadScreenshots(appId)))
            }
        }
    }

    /** تفاصيل تطبيق بصلاحية المطوّر أو الأدمن (أي حالة). */
    suspend fun details(appId: String): AppResult<StoreApp> {
        val result = safeApiCall { api.appsApi.appById("eq.$appId") }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val app = result.data.firstOrNull()
                    ?: return AppResult.Failure(StoreError.Validation(R.string.error_app_not_found))
                AppResult.Success(app.copy(screenshots = loadScreenshots(appId)))
            }
        }
    }

    suspend fun myApps(developerId: String): AppResult<List<StoreApp>> = safeApiCall {
        api.appsApi.listApps(developerIdFilter = "eq.$developerId")
    }

    /** كل تطبيقات مطوّر معيّن أيًا كانت حالتها (للأدمن). */
    suspend fun byDeveloper(developerId: String, limit: Int = 200): AppResult<List<StoreApp>> =
        safeApiCall { api.appsApi.listApps(developerIdFilter = "eq.$developerId", limit = limit) }

    /** قائمة الأدمن حسب الحالة: pending / approved / rejected / hidden. */
    suspend fun byStatus(status: String, limit: Int = 100): AppResult<List<StoreApp>> = safeApiCall {
        api.appsApi.listApps(statusFilter = "eq.$status", limit = limit)
    }

    /** كل التطبيقات (للإدارة)، أي حالة. */
    suspend fun allApps(limit: Int = 200): AppResult<List<StoreApp>> = safeApiCall {
        api.appsApi.listApps(limit = limit)
    }

    private suspend fun loadScreenshots(appId: String) =
        (safeApiCall { api.appsApi.screenshots("eq.$appId") } as? AppResult.Success)?.data.orEmpty()


    // ===================== رفع الـAPK =====================

    /**
     * الرفع الأساسي بالقطع: لا يمر الملف على دالة لها مهلة، ولا يوجد أي توكن GitHub في التطبيق.
     * لو فشل الرفع بالقطع وكان الملف صغيرًا (حتى 45 ميجا) نجرّب المسار القديم كاحتياط صريح.
     */
    private suspend fun uploadApkFile(
        draft: AppDraft,
        apk: File,
        onProgress: (UploadProgress) -> Unit
    ): AppResult<UploadedApk> {
        val chunked = chunkedUploader.upload(
            packageName = draft.packageName,
            versionCode = draft.versionCode.toInt(),
            versionName = draft.versionName,
            file = apk,
            onProgress = { index, total ->
                onProgress(UploadProgress(UploadStage.UPLOADING_APK, (index * 100) / total))
            }
        )
        if (chunked is AppResult.Success) return chunked
        if (apk.length() <= AppConfig.MAX_APK_BYTES) {
            return apkUploader.upload(
                packageName = draft.packageName,
                versionCode = draft.versionCode.toInt(),
                versionName = draft.versionName,
                file = apk,
                onProgress = { onProgress(UploadProgress(UploadStage.UPLOADING_APK, it)) }
            )
        }
        return chunked
    }

    // ===================== رفع جديد =====================

    suspend fun createApp(
        draft: AppDraft,
        apk: File,
        icon: File?,
        screenshots: List<File>,
        onProgress: (UploadProgress) -> Unit = {}
    ): AppResult<StoreApp> {
        val developerId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())

        if (draft.apkSizeBytes > AppConfig.MAX_APK_MB * 1024L * 1024L) {
            return AppResult.Failure(StoreError.Validation(R.string.error_apk_too_large))
        }

        onProgress(UploadProgress(UploadStage.HASHING, 0))
        val sha = sha256(apk)

        // الـAPK يذهب إلى GitHub Releases عبر دالة upload-apk؛ سوبابيز نصوص فقط.
        val apkUpload = uploadApkFile(draft, apk, onProgress)
        if (apkUpload is AppResult.Failure) return apkUpload
        val uploaded = (apkUpload as AppResult.Success).data
        val apkPath = uploaded.url

        val iconUrl = uploadIcon(developerId, icon, onProgress) ?: ""
        onProgress(UploadProgress(UploadStage.SAVING, 95))

        val insert = AppInsert(
            developerId = developerId,
            packageName = draft.packageName,
            storeNameAr = draft.storeNameAr.trim(),
            storeNameEn = draft.storeNameEn.trim(),
            shortDescription = draft.shortDescription.trim(),
            longDescription = draft.longDescription.trim(),
            category = draft.category,
            ageMin = draft.ageMin ?: 0,
            ageMax = draft.ageMax ?: 120,
            permissions = draft.permissions,
            tags = draft.tags,
            iconUrl = iconUrl,
            privacyPolicyUrl = draft.privacyPolicyUrl.trim(),
            websiteUrl = draft.websiteUrl.trim(),
            versionCode = draft.versionCode,
            versionName = draft.versionName,
            apkPath = apkPath,
            apkSha256 = uploaded.sha256.ifBlank { sha },
            apkSizeBytes = uploaded.sizeBytes,
            changelog = draft.changelog.trim()
        )
        val result = safeApiCall { api.appsApi.create(insert) }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val app = result.data.firstOrNull()
                    ?: return AppResult.Failure(StoreError.Unknown())
                uploadScreenshots(app.id, developerId, screenshots, onProgress)
                onProgress(UploadProgress(UploadStage.DONE, 100))
                AppResult.Success(app)
            }
        }
    }

    // ===================== إصدار تحديث =====================

    /**
     * إرسال تحديث لتطبيق منشور.
     * لا نلمس صف التطبيق المنشور: يُسجَّل الإصدار الجديد في app_versions بحالة pending،
     * فيظل التطبيق ظاهرًا في المتجر بنسخته الحالية حتى يوافق الأدمن (مigration 0007).
     * شرط أساسي: نفس اسم الحزمة، ورقم إصدار أكبر من المنشور.
     */
    suspend fun issueUpdate(
        current: StoreApp,
        draft: AppDraft,
        apk: File,
        icon: File?,
        onProgress: (UploadProgress) -> Unit = {}
    ): AppResult<Unit> {
        val developerId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())

        if (!draft.packageName.equals(current.packageName, ignoreCase = true)) {
            return AppResult.Failure(StoreError.Validation(R.string.error_package_mismatch))
        }
        if (draft.versionCode <= current.versionCode) {
            return AppResult.Failure(StoreError.Validation(R.string.error_version_must_increase))
        }

        if (draft.apkSizeBytes > AppConfig.MAX_APK_MB * 1024L * 1024L) {
            return AppResult.Failure(StoreError.Validation(R.string.error_apk_too_large))
        }

        onProgress(UploadProgress(UploadStage.HASHING, 0))
        val sha = sha256(apk)
        // الـAPK يذهب إلى GitHub Releases عبر دالة upload-apk؛ سوبابيز نصوص فقط.
        val apkUpload = uploadApkFile(draft, apk, onProgress)
        if (apkUpload is AppResult.Failure) return apkUpload
        val uploaded = (apkUpload as AppResult.Success).data
        val apkPath = uploaded.url

        // الأيقونة لا تتغير مع كل إصدار؛ تُعدّل من بيانات التطبيق فقط (مذكور في README).
        onProgress(UploadProgress(UploadStage.SAVING, 90))
        val result = safeApiCall {
            api.versionsApi.create(
                com.mohamedshehata.store.core.data.remote.AppVersionInsert(
                    appId = current.id,
                    developerId = developerId,
                    versionCode = draft.versionCode,
                    versionName = draft.versionName,
                    apkPath = apkPath,
                    apkSha256 = uploaded.sha256.ifBlank { sha },
                    apkSizeBytes = uploaded.sizeBytes,
                    changelog = draft.changelog.trim()
                )
            )
        }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                onProgress(UploadProgress(UploadStage.DONE, 100))
                AppResult.Success(Unit)
            }
        }
    }

    /** الإصدارات المعلّقة (للأدمن). */
    suspend fun pendingVersions(limit: Int = 100): AppResult<List<com.mohamedshehata.store.core.data.model.AppVersion>> =
        safeApiCall { api.versionsApi.list(statusFilter = "eq.pending", limit = limit) }

    /** سجل إصدارات تطبيق واحد (للمطوّر أو الأدمن). */
    suspend fun versionsFor(appId: String): AppResult<List<com.mohamedshehata.store.core.data.model.AppVersion>> =
        safeApiCall { api.versionsApi.list(appIdFilter = "eq.$appId") }

    /** موافقة الأدمن: تُنسخ بيانات الإصدار إلى صف التطبيق، ثم يُطلب النشر من GitHub. */
    suspend fun approveVersion(versionId: String): AppResult<Unit> = safeApiCall {
        api.versionsApi.approve(
            com.mohamedshehata.store.core.data.remote.ApproveVersionRequest(versionId)
        )
    }

    suspend fun rejectVersion(versionId: String, reason: String): AppResult<Unit> = safeApiCall {
        api.versionsApi.reject(
            com.mohamedshehata.store.core.data.remote.RejectVersionRequest(versionId, reason)
        )
    }

    /** يعيد الإصدار للانتظار إذا تعذّر طلب النشر. */
    suspend fun unapproveVersion(versionId: String): AppResult<Unit> = safeApiCall {
        api.versionsApi.unapprove(
            com.mohamedshehata.store.core.data.remote.ApproveVersionRequest(versionId)
        )
    }

    // ===================== إدارة =====================

    suspend fun deleteApp(appId: String): AppResult<Unit> = safeApiCall {
        api.appsApi.delete("eq.$appId")
    }

    /** تسجيل تنزيل: يزيد العدّاد ويظهر في إحصائيات المطوّر. */
    suspend fun recordDownload(appId: String): AppResult<Unit> {
        // الزائر بلا جلسة يُحسب تنزيله أيضًا
        auth.ensureSession()
        val userId = sessionManager.cached()?.userId
            ?: return AppResult.Failure(StoreError.Unauthorized())
        return safeApiCall { api.appsApi.recordDownload(DownloadInsert(appId, userId)) }
    }

    /** قرار الأدمن: موافقة أو رفض أو إخفاء. */
    suspend fun setStatus(appId: String, status: String, reason: String = ""): AppResult<StoreApp> {
        val result = safeApiCall {
            api.appsApi.update("eq.$appId", AppUpdate(status = status, rejectionReason = reason))
        }
        return when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> result.data.firstOrNull()
                ?.let { AppResult.Success(it) }
                ?: AppResult.Failure(StoreError.NotFound())
        }
    }

    /** يطلب من GitHub Actions بناء الفهرس وتوقيعه ورفع الـAPK بعد الموافقة. */
    suspend fun requestPublish(appId: String): AppResult<String> = safeApiCall {
        api.publishApi.requestPublish(com.mohamedshehata.store.core.data.remote.PublishRequest(appId)).message
    }

    /** يحدّث فهرس F-Droid بعد الإخفاء أو الحذف أو الحظر. */
    suspend fun requestRebuild(): AppResult<Unit> = safeApiCall {
        api.publishApi.requestRebuild(com.mohamedshehata.store.core.data.remote.RebuildRequest(true))
        Unit
    }

    // ===================== مساعدات =====================

    private suspend fun uploadIcon(
        developerId: String,
        icon: File?,
        onProgress: (UploadProgress) -> Unit
    ): String? {
        if (icon == null) return null
        onProgress(UploadProgress(UploadStage.UPLOADING_ICON, 0))
        val path = "$developerId/icon-${System.currentTimeMillis()}.png"
        val result = storage.uploadPublic(
            bucket = BUCKET_ICONS,
            path = path,
            file = icon,
            contentType = "image/png",
            onProgress = { onProgress(UploadProgress(UploadStage.UPLOADING_ICON, it)) }
        )
        return (result as? AppResult.Success)?.data
    }

    private suspend fun uploadScreenshots(
        appId: String,
        developerId: String,
        screenshots: List<File>,
        onProgress: (UploadProgress) -> Unit
    ) {
        if (screenshots.isEmpty()) return
        val rows = mutableListOf<AppScreenshotInsert>()
        screenshots.forEachIndexed { index, file ->
            onProgress(UploadProgress(UploadStage.UPLOADING_SCREENSHOTS, (index * 100) / screenshots.size))
            val path = "$developerId/$appId/shot-$index-${System.currentTimeMillis()}.png"
            val result = storage.uploadPublic(
                bucket = BUCKET_SCREENSHOTS,
                path = path,
                file = file,
                contentType = "image/png"
            )
            if (result is AppResult.Success) {
                rows += AppScreenshotInsert(appId = appId, url = result.data, position = index)
            }
        }
        if (rows.isNotEmpty()) {
            safeApiCall { api.appsApi.addScreenshots(rows) }
        }
    }

    private suspend fun sha256(file: File): String = withContext(Dispatchers.IO) {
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
    }

    companion object {
        const val BUCKET_APK_STAGING = "apk-staging"
        const val BUCKET_ICONS = "icons"
        const val BUCKET_SCREENSHOTS = "screenshots"
        const val BUCKET_AVATARS = "avatars"
    }
}
