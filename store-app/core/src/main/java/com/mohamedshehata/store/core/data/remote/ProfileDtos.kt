package com.mohamedshehata.store.core.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * صف جدول profiles كاملًا (يشمل الحقول الخاصة)، يُقرأ فقط لصاحب الحساب أو للأدمن.
 * حقول الخصوصية والموافقات محفوظة هنا لأجل التدقيق.
 */
@Serializable
data class ProfileRow(
    val id: String = "",
    @SerialName("full_name_ar") val fullNameAr: String = "",
    @SerialName("full_name_en") val fullNameEn: String = "",
    val username: String = "",
    val phone: String? = null,
    val address: String? = null,
    val gender: String? = null,
    val age: Int? = null,
    @SerialName("programming_language") val programmingLanguage: String? = null,
    @SerialName("app_types") val appTypes: List<String> = emptyList(),
    @SerialName("contact_email") val contactEmail: String? = null,
    val whatsapp: String? = null,
    val telegram: String? = null,
    @SerialName("contact_phone") val contactPhone: String? = null,
    val website: String? = null,
    @SerialName("extra_notes") val extraNotes: String? = null,
    @SerialName("page_name") val pageName: String? = null,
    @SerialName("page_slug") val pageSlug: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val role: String = "developer",
    val status: String = "active",
    @SerialName("ai_declaration") val aiDeclaration: String? = null,
    @SerialName("terms_accepted_at") val termsAcceptedAt: String? = null,
    @SerialName("privacy_accepted_at") val privacyAcceptedAt: String? = null,
    @SerialName("show_personal_data") val showPersonalData: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

/** جسم إنشاء حساب مطوّر بعد نجاح Supabase Auth. */
@Serializable
data class ProfileInsert(
    val id: String,
    @SerialName("full_name_ar") val fullNameAr: String,
    @SerialName("full_name_en") val fullNameEn: String,
    val username: String,
    val phone: String,
    val address: String,
    val gender: String,
    val age: Int,
    @SerialName("programming_language") val programmingLanguage: String,
    @SerialName("app_types") val appTypes: List<String>,
    @SerialName("contact_email") val contactEmail: String,
    val whatsapp: String = "",
    val telegram: String = "",
    @SerialName("contact_phone") val contactPhone: String = "",
    val website: String = "",
    @SerialName("extra_notes") val extraNotes: String = "",
    @SerialName("page_name") val pageName: String,
    @SerialName("page_slug") val pageSlug: String,
    @SerialName("ai_declaration") val aiDeclaration: String,
    @SerialName("terms_accepted_at") val termsAcceptedAt: String,
    @SerialName("privacy_accepted_at") val privacyAcceptedAt: String
)

/**
 * جسم تحديث الملف الشخصي. كل الحقول اختيارية: ما لا يُرسل لا يتغير.
 * لتفريغ حقل نرسل "" بدل null (انظر SupabaseJson).
 */
@Serializable
data class ProfileUpdate(
    @SerialName("full_name_ar") val fullNameAr: String? = null,
    @SerialName("full_name_en") val fullNameEn: String? = null,
    val username: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val gender: String? = null,
    val age: Int? = null,
    @SerialName("programming_language") val programmingLanguage: String? = null,
    @SerialName("app_types") val appTypes: List<String>? = null,
    @SerialName("contact_email") val contactEmail: String? = null,
    val whatsapp: String? = null,
    val telegram: String? = null,
    @SerialName("contact_phone") val contactPhone: String? = null,
    val website: String? = null,
    @SerialName("extra_notes") val extraNotes: String? = null,
    @SerialName("page_name") val pageName: String? = null,
    @SerialName("page_slug") val pageSlug: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("show_personal_data") val showPersonalData: Boolean? = null
)
