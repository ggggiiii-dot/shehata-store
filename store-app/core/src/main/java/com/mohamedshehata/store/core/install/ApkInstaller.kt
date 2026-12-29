package com.mohamedshehata.store.core.install

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File

/**
 * تنزيل وتثبيت APK عبر DownloadManager (كما في المواصفات):
 * - التنزيل من الرابط المباشر على GitHub Release.
 * - نسبة تنزيل لحظية من DownloadManager نفسه.
 * - التثبيت عبر Intent على ملف نشاركه بـ FileProvider (بلا أذونات تخزين).
 */
class ApkInstaller(private val context: Context) {

    private val downloadManager: DownloadManager =
        context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    /** يبدأ تنزيلًا ويعيد معرّفه. */
    fun enqueue(appId: String, apkUrl: String, fileName: String, title: String): AppResult<Long> = try {
        val target = File(downloadDir(), fileName)
        if (target.exists()) target.delete()

        val request = DownloadManager.Request(Uri.parse(apkUrl))
            .setTitle(title)
            .setDescription(context.getString(R.string.download_notification_description))
            .setMimeType(APK_MIME)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "apk/$fileName")
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)

        // نمرّر معرّف التطبيق كبيانات إضافية لأجل تتبّع المصدر في التقارير.
        request.addRequestHeader("X-Store-App-Id", appId)
        AppResult.Success(downloadManager.enqueue(request))
    } catch (error: Exception) {
        AppResult.Failure(StoreError.Validation(R.string.error_download_failed))
    }

    /** متابعة الحالة كل ثلث ثانية حتى تنتهي. */
    fun observe(downloadId: Long, fileName: String): Flow<DownloadState> = flow {
        while (true) {
            val state = query(downloadId, fileName)
            emit(state)
            if (state.status == DownloadState.Status.SUCCESSFUL ||
                state.status == DownloadState.Status.FAILED
            ) {
                break
            }
            delay(POLL_INTERVAL_MS)
        }
    }

    fun query(downloadId: Long, fileName: String): DownloadState {
        val cursor = downloadManager.query(DownloadManager.Query().setFilterById(downloadId))
            ?: return DownloadState(DownloadState.Status.FAILED)
        cursor.use {
            if (!it.moveToFirst()) return DownloadState(DownloadState.Status.FAILED)
            val statusIndex = it.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val downloadedIndex = it.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val totalIndex = it.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val status = it.getInt(statusIndex)
            val downloaded = it.getLong(downloadedIndex)
            val total = it.getLong(totalIndex)

            return when (status) {
                DownloadManager.STATUS_SUCCESSFUL -> DownloadState(
                    status = DownloadState.Status.SUCCESSFUL,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    localPath = File(downloadDir(), fileName).absolutePath
                )
                DownloadManager.STATUS_RUNNING -> DownloadState(
                    DownloadState.Status.RUNNING, downloaded, total
                )
                DownloadManager.STATUS_PAUSED -> DownloadState(
                    DownloadState.Status.PAUSED, downloaded, total
                )
                DownloadManager.STATUS_PENDING -> DownloadState(
                    DownloadState.Status.RUNNING, downloaded, total
                )
                else -> DownloadState(DownloadState.Status.FAILED, downloaded, total)
            }
        }
    }

    /** هل يسمح النظام لهذا التطبيق بتثبيت الحزم؟ (Android 8+) */
    fun canInstallPackages(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    /** يفتح إعدادات «تثبيت تطبيقات غير معروفة» لهذا التطبيق. */
    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
            .setData(Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** يفتح شاشة تثبيت الحزمة. */
    fun install(filePath: String): AppResult<Unit> {
        if (!canInstallPackages()) {
            return AppResult.Failure(StoreError.Validation(R.string.error_install_permission))
        }
        val file = File(filePath)
        if (!file.exists()) return AppResult.Failure(StoreError.Validation(R.string.error_download_failed))
        return try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.files",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, APK_MIME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(intent)
            AppResult.Success(Unit)
        } catch (error: Exception) {
            AppResult.Failure(StoreError.Validation(R.string.error_invalid_apk))
        }
    }

    private fun downloadDir(): File {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "apk")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private companion object {
        const val APK_MIME = "application/vnd.android.package-archive"
        const val POLL_INTERVAL_MS = 300L
    }
}
