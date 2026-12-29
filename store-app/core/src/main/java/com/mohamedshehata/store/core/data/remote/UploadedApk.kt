package com.mohamedshehata.store.core.data.remote

/** نتيجة رفع ملف APK: رابط التحميل المباشر والحجم والبصمة كما حسبها الخادم. */
data class UploadedApk(
    val url: String,
    val sizeBytes: Long,
    val sha256: String
)
