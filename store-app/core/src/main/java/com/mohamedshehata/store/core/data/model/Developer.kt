package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * صفحة مطوّر كما يراها أي زائر.
 * تأتي من العرض public_developers في Supabase، الذي لا يحتوي كلمة المرور ولا أي حقل خاص.
 */
@Serializable
data class Developer(
    val id: String = "",
    @SerialName("page_name") val pageName: String = "",
    @SerialName("page_slug") val pageSlug: String = "",
    @SerialName("full_name_ar") val fullNameAr: String = "",
    @SerialName("full_name_en") val fullNameEn: String = "",
    val username: String = "",
    val age: Int? = null,
    val gender: String? = null,
    val address: String? = null,
    @SerialName("contact_email") val contactEmail: String? = null,
    val whatsapp: String? = null,
    val telegram: String? = null,
    @SerialName("contact_phone") val contactPhone: String? = null,
    val website: String? = null,
    @SerialName("programming_language") val programmingLanguage: String? = null,
    @SerialName("app_types") val appTypes: List<String> = emptyList(),
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("apps_count") val appsCount: Int = 0,
    @SerialName("followers_count") val followersCount: Int = 0,
    @SerialName("created_at") val createdAt: String? = null
) {
    /** الاسم الذي يُعرض في القوائم: اسم الصفحة، وإلا الاسم العربي. */
    val displayName: String get() = pageName.ifBlank { fullNameAr.ifBlank { username } }
}
