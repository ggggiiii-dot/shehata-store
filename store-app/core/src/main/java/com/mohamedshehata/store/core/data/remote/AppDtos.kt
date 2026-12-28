package com.mohamedshehata.store.core.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * جسم إنشاء تطبيق جديد.
 * apk_path هو مسار الملف في مخزن Supabase المؤقت (bucket: apk-staging)،
 * وGitHub Actions تنقله إلى Release وتضع رابط apk_url النهائي.
 */
@Serializable
data class AppInsert(
    @SerialName("developer_id") val developerId: String,
    @SerialName("package_name") val packageName: String,
    @SerialName("store_name_ar") val storeNameAr: String,
    @SerialName("store_name_en") val storeNameEn: String,
    @SerialName("short_description") val shortDescription: String,
    @SerialName("long_description") val longDescription: String,
    val category: String,
    @SerialName("age_min") val ageMin: Int,
    @SerialName("age_max") val ageMax: Int,
    val permissions: List<String>,
    val tags: List<String>,
    @SerialName("icon_url") val iconUrl: String = "",
    @SerialName("privacy_policy_url") val privacyPolicyUrl: String = "",
    @SerialName("website_url") val websiteUrl: String = "",
    @SerialName("version_code") val versionCode: Long,
    @SerialName("version_name") val versionName: String,
    @SerialName("apk_path") val apkPath: String,
    @SerialName("apk_sha256") val apkSha256: String,
    @SerialName("apk_size_bytes") val apkSizeBytes: Long,
    val changelog: String = "",
    val status: String = "pending"
)

/** جسم تعديل تطبيق: يشمل التحديث (نسخة جديدة) وتغيير الحالة. */
@Serializable
data class AppUpdate(
    @SerialName("store_name_ar") val storeNameAr: String? = null,
    @SerialName("store_name_en") val storeNameEn: String? = null,
    @SerialName("short_description") val shortDescription: String? = null,
    @SerialName("long_description") val longDescription: String? = null,
    @SerialName("icon_url") val iconUrl: String? = null,
    val category: String? = null,
    @SerialName("age_min") val ageMin: Int? = null,
    @SerialName("age_max") val ageMax: Int? = null,
    val permissions: List<String>? = null,
    val tags: List<String>? = null,
    @SerialName("privacy_policy_url") val privacyPolicyUrl: String? = null,
    @SerialName("website_url") val websiteUrl: String? = null,
    @SerialName("version_code") val versionCode: Long? = null,
    @SerialName("version_name") val versionName: String? = null,
    @SerialName("apk_path") val apkPath: String? = null,
    @SerialName("apk_sha256") val apkSha256: String? = null,
    @SerialName("apk_size_bytes") val apkSizeBytes: Long? = null,
    val changelog: String? = null,
    val status: String? = null,
    @SerialName("rejection_reason") val rejectionReason: String? = null
)

/** صف جدول app_screenshots. */
@Serializable
data class AppScreenshotInsert(
    @SerialName("app_id") val appId: String,
    val url: String,
    val position: Int
)

/** صف جدول app_downloads: يُسجَّل عند كل تنزيل، ومُشغّل (trigger) يزيد عدّاد التطبيق. */
@Serializable
data class DownloadInsert(
    @SerialName("app_id") val appId: String,
    @SerialName("user_id") val userId: String
)
