package com.mohamedshehata.store.core.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

/** طلب تشغيل خط النشر (GitHub Actions) لتطبيق تمت الموافقة عليه. */
@Serializable
data class PublishRequest(
    @SerialName("app_id") val appId: String
)

@Serializable
data class RebuildRequest(val rebuild: Boolean)

@Serializable
data class PublishResponse(
    val status: String = "",
    val message: String = ""
)

/**
 * دالة Edge Function في Supabase: تتحقق أن المستخدم أدمن،
 * ثم ترسل repository_dispatch إلى GitHub لبناء الفهرس وتوقيعه ورفع الـAPK.
 */
interface PublishApi {

    @POST("functions/v1/publish-app")
    suspend fun requestPublish(@Body body: PublishRequest): PublishResponse

    @POST("functions/v1/publish-app")
    suspend fun requestRebuild(@Body body: RebuildRequest): PublishResponse
}
