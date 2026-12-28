package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** لقطة شاشة مرفقة بتطبيق (اختيارية). */
@Serializable
data class AppScreenshot(
    val id: String = "",
    @SerialName("app_id") val appId: String = "",
    val url: String = "",
    val position: Int = 0
)

/**
 * تطبيق في المتجر. الحقول تطابق جدول apps والعرض public_apps.
 * الحالة status: pending / approved / rejected / hidden
 */
@Serializable
data class StoreApp(
    val id: String = "",
    @SerialName("developer_id") val developerId: String = "",
    @SerialName("package_name") val packageName: String = "",
    @SerialName("store_name_ar") val storeNameAr: String = "",
    @SerialName("store_name_en") val storeNameEn: String = "",
    @SerialName("short_description") val shortDescription: String = "",
    @SerialName("long_description") val longDescription: String = "",
    @SerialName("icon_url") val iconUrl: String? = null,
    val category: String = "",
    @SerialName("age_min") val ageMin: Int? = null,
    @SerialName("age_max") val ageMax: Int? = null,
    val permissions: List<String> = emptyList(),
    @SerialName("privacy_policy_url") val privacyPolicyUrl: String? = null,
    @SerialName("website_url") val websiteUrl: String? = null,
    val tags: List<String> = emptyList(),
    @SerialName("version_code") val versionCode: Long = 0,
    @SerialName("version_name") val versionName: String = "",
    @SerialName("apk_url") val apkUrl: String? = null,
    @SerialName("apk_sha256") val apkSha256: String? = null,
    @SerialName("apk_size_bytes") val apkSizeBytes: Long = 0,
    val changelog: String? = null,
    val status: String = STATUS_PENDING,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("download_count") val downloadCount: Long = 0,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val developer: Developer? = null,
    val screenshots: List<AppScreenshot> = emptyList()
) {
    val displayName: String get() = storeNameAr.ifBlank { storeNameEn.ifBlank { packageName } }

    val isApproved: Boolean get() = status == STATUS_APPROVED

    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_APPROVED = "approved"
        const val STATUS_REJECTED = "rejected"
        const val STATUS_HIDDEN = "hidden"
    }
}
