package com.mohamedshehata.store.core.domain

import com.mohamedshehata.store.core.data.remote.ProfileInsert

/**
 * بيانات تسجيل المطوّر كما تُجمع في الشاشة، قبل التحقق منها وقبل إنشاء الحساب.
 * كل الحقول إجبارية إلا ما هو معلَّم كاختياري في المواصفات.
 */
data class RegistrationDraft(
    val fullNameAr: String = "",
    val fullNameEn: String = "",
    val username: String = "",
    val password: String = "",
    val phone: String = "",
    val address: String = "",
    val gender: String = GENDER_MALE,
    val age: Int? = null,
    val programmingLanguage: String = "",
    val appTypes: Set<String> = emptySet(),
    val contactEmail: String = "",
    // اختيارية
    val whatsapp: String = "",
    val telegram: String = "",
    val contactPhone: String = "",
    val website: String = "",
    val extraNotes: String = "",
    // خطوة تالية
    val pageName: String = "",
    // الموافقات
    val isFullProgrammer: Boolean = true,
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false
) {
    /** اسم الصفحة النهائي: ما كتبه، وإلا اسم المستخدم. */
    val resolvedPageName: String get() = pageName.trim().ifBlank { username.trim() }

    /** المعرّف اللاتيني للصفحة (يُستخدم في الرابط) = اسم المستخدم. */
    val resolvedPageSlug: String get() = Validation.normalizeUsername(username)

    val aiDeclaration: String get() = if (isFullProgrammer) AI_FULL_PROGRAMMER else AI_ASSISTED

    fun toInsert(userId: String, nowIso: String): ProfileInsert = ProfileInsert(
        id = userId,
        fullNameAr = fullNameAr.trim(),
        fullNameEn = fullNameEn.trim(),
        username = Validation.normalizeUsername(username),
        phone = phone.trim(),
        address = address.trim(),
        gender = gender,
        age = age ?: 0,
        programmingLanguage = programmingLanguage.trim(),
        appTypes = appTypes.toList(),
        contactEmail = contactEmail.trim(),
        whatsapp = whatsapp.trim(),
        telegram = telegram.trim(),
        contactPhone = contactPhone.trim(),
        website = website.trim(),
        extraNotes = extraNotes.trim(),
        pageName = resolvedPageName,
        pageSlug = resolvedPageSlug,
        aiDeclaration = aiDeclaration,
        termsAcceptedAt = nowIso,
        privacyAcceptedAt = nowIso
    )

    companion object {
        const val GENDER_MALE = "male"
        const val GENDER_FEMALE = "female"
        const val AI_FULL_PROGRAMMER = "full_programmer"
        const val AI_ASSISTED = "ai_assisted"
    }
}
