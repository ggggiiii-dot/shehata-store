package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * إصدار مرفوع لتطبيق: إما إصدار أول، أو تحديث ينتظر موافقة الأدمن.
 * التطبيق المنشور يظل ظاهرًا بنسخته الحالية حتى تُقبل النسخة الجديدة.
 */
@Serializable
data class AppVersion(
    val id: String = "",
    @SerialName("app_id") val appId: String = "",
    @SerialName("developer_id") val developerId: String = "",
    @SerialName("version_code") val versionCode: Long = 0,
    @SerialName("version_name") val versionName: String = "",
    @SerialName("apk_path") val apkPath: String = "",
    @SerialName("apk_url") val apkUrl: String = "",
    @SerialName("apk_sha256") val apkSha256: String = "",
    @SerialName("apk_size_bytes") val apkSizeBytes: Long = 0,
    val changelog: String = "",
    val status: String = STATUS_PENDING,
    @SerialName("rejection_reason") val rejectionReason: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("reviewed_at") val reviewedAt: String? = null
) {
    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_APPROVED = "approved"
        const val STATUS_REJECTED = "rejected"
    }
}
