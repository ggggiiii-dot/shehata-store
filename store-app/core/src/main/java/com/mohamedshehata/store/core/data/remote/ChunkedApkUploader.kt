package com.mohamedshehata.store.core.data.remote

import com.mohamedshehata.store.core.config.AppConfig
import com.mohamedshehata.store.core.data.session.Session
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody

/**
 * يقسّم ملف APK إلى قطع 40 ميجا ويرفعها على مخزن خاص (apk-chunks).
 * لا يُنشر شيء هنا: خط النشر يجمع القطع بعد موافقة الأدمن.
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

    /** يرجّع المسار المحفوظ في قاعدة البيانات: <user>/<upload>/chunks-<n> */
    suspend fun upload(
        file: File,
        onProgress: (Int) -> Unit = {}
    ): AppResult<String> = withContext(Dispatchers.IO) {
        val session = sessionProvider()
            ?: return@withContext AppResult.Failure(StoreError.Unauthorized())
        try {
            val total = ((file.length() + CHUNK_SIZE - 1) / CHUNK_SIZE).toInt().coerceAtLeast(1)
            val uploadId = UUID.randomUUID().toString()
            val workDir = File(file.parentFile ?: File("."), "chunks-$uploadId").apply { mkdirs() }
            try {
                for (index in 1..total) {
                    onProgress((index - 1) * 100 / total)
                    val chunk = slice(file, index, workDir)
                    val ok = uploadChunk(session, uploadId, index, chunk)
                    chunk.delete()
                    if (!ok) return@withContext AppResult.Failure(StoreError.Upload())
                }
                AppResult.Success("${session.userId}/$uploadId/chunks-$total")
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

    private companion object {
        const val BUCKET = "apk-chunks"
        const val CHUNK_SIZE = 40L * 1024L * 1024L
        const val MAX_ATTEMPTS = 3
    }
}
