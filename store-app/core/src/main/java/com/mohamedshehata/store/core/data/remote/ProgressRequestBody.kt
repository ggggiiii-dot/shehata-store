package com.mohamedshehata.store.core.data.remote

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.File

/**
 * جسم طلب يقرأ ملفًا من الجهاز ويبلّغ بنسبة الرفع.
 * يُستخدم لرفع APK والأيقونات ولقطات الشاشة إلى Supabase Storage.
 */
class ProgressRequestBody(
    private val file: File,
    private val contentType: MediaType,
    private val onProgress: (percent: Int) -> Unit
) : RequestBody() {

    override fun contentType(): MediaType = contentType

    override fun contentLength(): Long = file.length()

    override fun writeTo(sink: BufferedSink) {
        val total = file.length().coerceAtLeast(1L)
        var uploaded = 0L
        var lastPercent = -1

        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                sink.write(buffer, 0, read)
                uploaded += read
                val percent = ((uploaded * 100) / total).toInt()
                if (percent != lastPercent) {
                    lastPercent = percent
                    onProgress(percent)
                }
            }
        }
    }
}
