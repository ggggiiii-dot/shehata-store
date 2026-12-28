package com.mohamedshehata.store.core.data.remote

import java.util.concurrent.TimeUnit
import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.data.session.Session
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

/**
 * رفع الملفات إلى Supabase Storage.
 * كل المخازن عامة للقراءة (أيقونات، لقطات، صور رمزية)، ما عدا apk-staging:
 * الملف المؤقت يُرفع ويُنقل بعد الموافقة إلى GitHub Release ثم يُحذف.
 */
class StorageUploader(
    private val httpClient: OkHttpClient,
    private val sessionProvider: () -> Session?
) {

    // الملفات الكبيرة تحتاج وقتًا مفتوحًا للرفع ومهلة أطول لرد الخادم
    private val uploadClient = httpClient.newBuilder()
        .callTimeout(0, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.MINUTES)
        .build()

    /** يرفع ملفًا ويعيد رابطه العام. */
    suspend fun uploadPublic(
        bucket: String,
        path: String,
        file: File,
        contentType: String,
        onProgress: (Int) -> Unit = {}
    ): AppResult<String> = withContext(Dispatchers.IO) {
        val result = upload(bucket, path, file, contentType, onProgress)
        when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(publicUrl(bucket, path))
        }
    }

    /** يرفع ملفًا بلا إرجاع رابط (للمخزن المؤقت). */
    suspend fun upload(
        bucket: String,
        path: String,
        file: File,
        contentType: String,
        onProgress: (Int) -> Unit = {}
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = sessionProvider()?.accessToken
                ?: return@withContext AppResult.Failure(StoreError.Unauthorized())
            val mediaType = contentType.toMediaTypeOrNull()
            val body = ProgressRequestBody(file, mediaType ?: "application/octet-stream".toMediaTypeOrNull()!!, onProgress)

            val request = Request.Builder()
                .url("${AppConfig.supabaseUrl}/storage/v1/object/$bucket/$path")
                .header("apikey", AppConfig.supabaseAnonKey)
                .header("Authorization", "Bearer $token")
                .header("x-upsert", "true")
                .header("cache-control", "3600")
                .post(body)
                .build()

            uploadClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) AppResult.Success(Unit)
                else AppResult.Failure(errorFor(response.code))
            }
        } catch (error: Exception) {
            AppResult.Failure(StoreError.from(error))
        }
    }

    /** رابط عام للقراءة من مخزن عام. */
    fun publicUrl(bucket: String, path: String): String =
        "${AppConfig.supabaseUrl}/storage/v1/object/public/$bucket/$path"

    private fun errorFor(code: Int): StoreError = when (code) {
        401 -> StoreError.Unauthorized()
        403 -> StoreError.Forbidden()
        404 -> StoreError.NotFound()
        413 -> StoreError.Validation(com.mohamedshehata.store.core.R.string.error_file_too_large)
        429 -> StoreError.RateLimited()
        else -> StoreError.Upload()
    }
}
