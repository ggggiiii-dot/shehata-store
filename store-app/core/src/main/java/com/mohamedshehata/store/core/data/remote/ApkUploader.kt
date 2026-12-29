package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.R
import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.data.session.Session
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File

/**
 * رفع ملف APK إلى دالة upload-apk في Supabase، وهي التي ترفعه إلى GitHub Releases.
 * لا يُخزَّن أي APK في Supabase، ولا يوجد أي مفتاح GitHub داخل التطبيق:
 * المفتاح يعيش في أسرار الدالة على الخادم فقط.
 */
class ApkUploader(
    httpClient: OkHttpClient,
    private val sessionProvider: () -> Session?
) {

    /** نتيجة الرفع: رابط التحميل المباشر والحجم والبصمة كما حسبها الخادم. */
    data class UploadedApk(val url: String, val sizeBytes: Long, val sha256: String)

    // الرفع قد يطول: بلا سقف زمني إجمالي، ومهلة كتابة واسعة.
    private val uploadClient = httpClient.newBuilder()
        .callTimeout(0, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.MINUTES)
        .writeTimeout(10, TimeUnit.MINUTES)
        .build()

    suspend fun upload(
        packageName: String,
        versionCode: Int,
        versionName: String,
        file: File,
        onProgress: (Int) -> Unit = {}
    ): AppResult<UploadedApk> = withContext(Dispatchers.IO) {
        if (file.length() > AppConfig.MAX_APK_BYTES) {
            return@withContext AppResult.Failure(StoreError.Validation(R.string.error_apk_too_large))
        }
        try {
            val token = sessionProvider()?.accessToken
                ?: return@withContext AppResult.Failure(StoreError.Unauthorized())
            val body = ProgressRequestBody(
                file,
                "application/vnd.android.package-archive".toMediaTypeOrNull()!!,
                onProgress
            )
            val url = "${AppConfig.supabaseUrl}/functions/v1/upload-apk" +
                "?package=${encode(packageName)}" +
                "&version_code=$versionCode" +
                "&version_name=${encode(versionName)}"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .header("apikey", AppConfig.supabaseAnonKey)
                .post(body)
                .build()

            uploadClient.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@use AppResult.Failure(errorFor(response.code, text))
                }
                val json = runCatching { JSONObject(text) }.getOrNull()
                    ?: return@use AppResult.Failure(StoreError.Upload())
                val link = json.optString("url")
                if (link.isBlank()) return@use AppResult.Failure(StoreError.Upload())
                AppResult.Success(
                    UploadedApk(
                        url = link,
                        sizeBytes = json.optLong("size", file.length()),
                        sha256 = json.optString("sha256")
                    )
                )
            }
        } catch (error: Exception) {
            AppResult.Failure(StoreError.from(error))
        }
    }

    private fun encode(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8")

    private fun errorFor(code: Int, body: String): StoreError = when (code) {
        401 -> StoreError.Unauthorized()
        403 -> StoreError.Forbidden()
        413 -> StoreError.Validation(R.string.error_apk_too_large)
        429 -> StoreError.RateLimited()
        // 502 تعني أن الخادم لم يستطع الرفع إلى GitHub: رسالة رفع واضحة لا انهيار.
        502, 500 -> StoreError.Upload()
        else -> if (body.contains("github_auth")) StoreError.Upload() else StoreError.Upload()
    }
}
