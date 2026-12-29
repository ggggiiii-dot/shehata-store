package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.data.session.Session
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * رفع الـAPK بالقطع: التطبيق يقسّم الملف إلى قطع 40 ميجا، يرفع كل قطعة على
 * bucket خاص (apk-chunks) تحت مجلد المستخدم، ثم ينادي دالة start-apk-publish
 * التي تتحقق من القطع وتبدأ خط النشر على GitHub.
 *
 * لماذا: الرفع لا يمر على دالة Edge Function لها مهلة 150 ثانية، ولا يوجد أي
 * توكن GitHub داخل التطبيق. الملف الواحد لا يمر كاملًا من أي سيرفر.
 */
class ChunkedApkUploader(
    httpClient: OkHttpClient,
    private val sessionProvider: () -> Session?
) {

    private val client = httpClient.newBuilder()
        .callTimeout(0, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.MINUTES)
        .readTimeout(2, TimeUnit.MINUTES)
        .build()

    /**
     * @param onProgress يُستدعى قبل رفع كل قطعة: (رقم القطعة، عدد القطع).
     */
    suspend fun upload(
        packageName: String,
        versionCode: Int,
        versionName: String,
        file: File,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): AppResult<UploadedApk> = withContext(Dispatchers.IO) {
        val session = sessionProvider()
            ?: return@withContext AppResult.Failure(StoreError.Unauthorized())
        try {
            val sha = sha256(file)
            val total = ((file.length() + CHUNK_SIZE - 1) / CHUNK_SIZE).toInt().coerceAtLeast(1)
            val uploadId = UUID.randomUUID().toString()
            val workDir = File(file.parentFile ?: File("."), "chunks-$uploadId").apply { mkdirs() }
            try {
                for (index in 1..total) {
                    onProgress(index, total)
                    val chunk = slice(file, index, workDir)
                    val ok = uploadChunk(session, uploadId, index, chunk)
                    chunk.delete()
                    if (!ok) return@withContext AppResult.Failure(StoreError.Upload())
                }
                finish(session, uploadId, packageName, versionCode, versionName, sha, total, file.length())
            } finally {
                workDir.deleteRecursively()
            }
        } catch (error: Exception) {
            AppResult.Failure(StoreError.from(error))
        }
    }

    /** يكتب القطعة رقم index في ملف مؤقت حتى لا يُحمَّل الملف كله في الذاكرة. */
    private fun slice(source: File, index: Int, workDir: File): File {
        val start = (index - 1).toLong() * CHUNK_SIZE
        val length = minOf(CHUNK_SIZE, source.length() - start)
        val target = File(workDir, "part-${index.toString().padStart(4, '0')}")
        RandomAccessFile(source, "r").use { input ->
            input.seek(start)
            target.outputStream().use { output ->
                val buffer = ByteArray(1 shl 20)
                var remaining = length
                while (remaining > 0) {
                    val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    remaining -= read
                }
            }
        }
        return target
    }

    /** رفع قطعة واحدة، مع إعادة المحاولة للقطعة نفسها فقط. */
    private fun uploadChunk(session: Session, uploadId: String, index: Int, chunk: File): Boolean {
        val path = "${session.userId}/$uploadId/part-${index.toString().padStart(4, '0')}"
        var attempt = 0
        while (attempt < MAX_ATTEMPTS) {
            attempt++
            val request = Request.Builder()
                .url("${AppConfig.supabaseUrl}/storage/v1/object/$BUCKET/$path")
                .header("apikey", AppConfig.supabaseAnonKey)
                .header("Authorization", "Bearer ${session.accessToken}")
                .header("x-upsert", "true")
                .post(chunk.asRequestBody("application/octet-stream".toMediaTypeOrNull()))
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) return true
                    // أخطاء العميل غير المؤقتة (صلاحية، حجم) لا تُعاد.
                    if (response.code in 400..499 && response.code != 408 && response.code != 429) return false
                }
            } catch (error: Exception) {
                if (attempt >= MAX_ATTEMPTS) return false
            }
        }
        return false
    }

    /** بعد رفع القطع: بدء خط النشر على GitHub. */
    private fun finish(
        session: Session,
        uploadId: String,
        packageName: String,
        versionCode: Int,
        versionName: String,
        sha256: String,
        chunkCount: Int,
        sizeBytes: Long
    ): AppResult<UploadedApk> {
        val body = JSONObject()
            .put("upload_id", uploadId)
            .put("package_name", packageName)
            .put("version_code", versionCode.toString())
            .put("version_name", versionName)
            .put("sha256", sha256)
            .put("chunk_count", chunkCount)
            .put("size_bytes", sizeBytes)
            .toString()
        val request = Request.Builder()
            .url("${AppConfig.supabaseUrl}/functions/v1/start-apk-publish")
            .header("apikey", AppConfig.supabaseAnonKey)
            .header("Authorization", "Bearer ${session.accessToken}")
            .post(body.toRequestBody("application/json".toMediaTypeOrNull()))
            .build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return AppResult.Failure(
                    when (response.code) {
                        401 -> StoreError.Unauthorized()
                        403 -> StoreError.Forbidden()
                        409 -> StoreError.Validation(com.mohamedshehata.store.core.R.string.error_upload_incomplete)
                        else -> StoreError.Upload()
                    }
                )
            }
            val json = runCatching { JSONObject(text) }.getOrNull()
                ?: return AppResult.Failure(StoreError.Upload())
            val url = json.optString("url")
            if (url.isBlank()) return AppResult.Failure(StoreError.Upload())
            return AppResult.Success(UploadedApk(url = url, sizeBytes = sizeBytes, sha256 = sha256))
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 20)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val BUCKET = "apk-chunks"
        const val CHUNK_SIZE = 40L * 1024L * 1024L
        const val MAX_ATTEMPTS = 3
    }
}
