package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.data.model.AppVersion
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

/** جسم رفع إصدار جديد (تحديث) لتطبيق منشور. */
@Serializable
data class AppVersionInsert(
    @SerialName("app_id") val appId: String,
    @SerialName("developer_id") val developerId: String,
    @SerialName("version_code") val versionCode: Long,
    @SerialName("version_name") val versionName: String,
    @SerialName("apk_path") val apkPath: String,
    @SerialName("apk_sha256") val apkSha256: String,
    @SerialName("apk_size_bytes") val apkSizeBytes: Long,
    val changelog: String = ""
)

@Serializable
data class ApproveVersionRequest(@SerialName("p_version_id") val versionId: String)

@Serializable
data class RejectVersionRequest(
    @SerialName("p_version_id") val versionId: String,
    @SerialName("p_reason") val reason: String
)

@Serializable
data class FinalizeVersionRequest(
    @SerialName("p_app_id") val appId: String,
    @SerialName("p_version_code") val versionCode: Long
)

/**
 * إصدارات التطبيقات. القراءة لصاحب التطبيق أو الأدمن، والكتابة عبر القواعد في 0007،
 * وقرارات الموافقة/الرفض عبر دوال في قاعدة البيانات تتحقق من دور الأدمن.
 */
interface VersionsApi {

    @GET("rest/v1/app_versions")
    suspend fun list(
        @Query("select") select: String = "*",
        @Query("status") statusFilter: String? = null,
        @Query("app_id") appIdFilter: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 100
    ): List<AppVersion>

    @POST("rest/v1/app_versions")
    suspend fun create(
        @Body body: AppVersionInsert,
        @Header("Prefer") prefer: String = "return=representation"
    ): List<AppVersion>

    @POST("rest/v1/rpc/approve_app_version")
    suspend fun approve(@Body body: ApproveVersionRequest)

    @POST("rest/v1/rpc/unapprove_app_version")
    suspend fun unapprove(@Body body: ApproveVersionRequest)

    @POST("rest/v1/rpc/reject_app_version")
    suspend fun reject(@Body body: RejectVersionRequest)

    @POST("rest/v1/rpc/finalize_app_version")
    suspend fun finalize(@Body body: FinalizeVersionRequest)
}
