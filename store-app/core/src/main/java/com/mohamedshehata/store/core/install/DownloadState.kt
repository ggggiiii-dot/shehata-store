package com.mohamedshehata.store.core.install

/** حالة تنزيل APK كما تُعرض في صفحة التطبيق. */
data class DownloadState(
    val status: Status,
    val downloadedBytes: Long = 0,
    val totalBytes: Long = 0,
    val localPath: String? = null
) {
    enum class Status { IDLE, RUNNING, PAUSED, SUCCESSFUL, FAILED, INSTALLING }

    /** نسبة التنزيل 0..100. */
    val percent: Int
        get() = when {
            status == Status.SUCCESSFUL -> 100
            totalBytes <= 0 -> 0
            else -> ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
        }
}
