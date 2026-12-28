package com.mohamedshehata.store.core.domain

/**
 * بيانات تطبيق كما تُجمع في شاشة الرفع أو التحديث.
 * اسم الحزمة ورقم الإصدار والحجم تُقرأ من ملف APK نفسه، لا من إدخال المستخدم.
 */
data class AppDraft(
    val storeNameAr: String = "",
    val storeNameEn: String = "",
    val shortDescription: String = "",
    val longDescription: String = "",
    val category: String = "",
    val ageMin: Int? = null,
    val ageMax: Int? = null,
    val permissions: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val privacyPolicyUrl: String = "",
    val websiteUrl: String = "",
    val changelog: String = "",
    /** اسم الحزمة كما قُرئ من الملف، ويُستخدم للتحقق من التحديث. */
    val packageName: String = "",
    val versionCode: Long = 0,
    val versionName: String = "",
    val apkSizeBytes: Long = 0
) {
    val isComplete: Boolean
        get() = storeNameAr.isNotBlank() &&
            storeNameEn.isNotBlank() &&
            shortDescription.isNotBlank() &&
            longDescription.isNotBlank() &&
            category.isNotBlank() &&
            ageMin != null && ageMax != null &&
            ageMin in 0..120 && ageMax in ageMin..120 &&
            shortDescription.trim().length <= 200 &&
            packageName.isNotBlank() &&
            versionCode > 0
}

/** التصنيفات المتاحة في المتجر. */
object Categories {
    val all: List<String> = listOf(
        "أدوات", "إنتاجية", "تعليم", "ترفيه", "صحة", "اتصالات",
        "صور وفيديو", "موسيقى وصوت", "ألعاب", "مال وأعمال", "وصولية", "أخرى"
    )
}
