package com.mohamedshehata.store.feature.util

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * نسخ ملف اختاره المستخدم من منتقي الملفات إلى ذاكرة التطبيق المؤقتة،
 * لأن الرفع يحتاج ملفًا حقيقيًا لا مجرد رابط URI.
 */
object MediaCopier {

    fun copyToCache(context: Context, uri: Uri, fileName: String): File? = try {
        val target = File(context.cacheDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        if (target.exists() && target.length() > 0) target else null
    } catch (_: Exception) {
        null
    }
}
