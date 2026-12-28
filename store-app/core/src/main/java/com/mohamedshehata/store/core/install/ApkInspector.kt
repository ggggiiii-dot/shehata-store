package com.mohamedshehata.store.core.install

import android.content.Context
import android.content.pm.PackageManager
import java.io.File

/**
 * قراءة بيانات ملف APK من الجهاز قبل رفعه:
 * اسم الحزمة، رقم الإصدار، اسم الإصدار، الاسم الظاهر، الحجم.
 * هذا هو مصدر الحقيقة لاسم الحزمة؛ المستخدم لا يكتبه بيده.
 */
class ApkInspector(private val context: Context) {

    data class ApkInfo(
        val packageName: String,
        val versionCode: Long,
        val versionName: String,
        val label: String,
        val sizeBytes: Long
    )

    /** يعيد null إذا لم يكن الملف حزمة صالحة. */
    fun inspect(file: File): ApkInfo? {
        if (!file.exists() || !file.name.lowercase().endsWith(".apk")) return null
        val packageManager = context.packageManager
        val info = packageManager.getPackageArchiveInfo(file.absolutePath, 0) ?: return null
        val applicationInfo = info.applicationInfo ?: return null

        // نحتاج ضبط المسارين ليستطيع مدير الحزم قراءة الاسم الظاهر من الملف.
        applicationInfo.sourceDir = file.absolutePath
        applicationInfo.publicSourceDir = file.absolutePath
        val label = packageManager.getApplicationLabel(applicationInfo).toString()

        return ApkInfo(
            packageName = info.packageName,
            versionCode = info.longVersionCode,
            versionName = info.versionName ?: "",
            label = label,
            sizeBytes = file.length()
        )
    }

    /** هل التطبيق مثبّت على هذا الجهاز؟ (يُستخدم لإظهار «تحديث» بدل «تثبيت»). */
    fun installedVersionCode(packageName: String): Long? = try {
        context.packageManager.getPackageInfo(packageName, 0).longVersionCode
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}
