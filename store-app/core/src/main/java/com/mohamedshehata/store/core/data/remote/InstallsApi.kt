package com.mohamedshehata.store.core.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * تسجيل تثبيت تطبيق المتجر نفسه، لمعرفة عدد من ثبّت المتجر
 * (يُستخدم في إحصائيات لوحة الإدارة فقط).
 */
@Serializable
data class InstallUpsert(
    @SerialName("user_id") val userId: String,
    @SerialName("app_version") val appVersion: String,
    @SerialName("device_model") val deviceModel: String,
    @SerialName("sdk_int") val sdkInt: Int
)

interface InstallsApi {

    /** upsert على المفتاح user_id: كل جهاز يظهر مرة واحدة. */
    @POST("rest/v1/store_installs")
    suspend fun register(
        @Body body: InstallUpsert,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal"
    )
}
