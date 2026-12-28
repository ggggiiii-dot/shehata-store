package com.mohamedshehata.store.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** جسم طلب تسجيل مستخدم جديد في Supabase Auth. */
@Serializable
data class SignUpRequest(
    val email: String,
    val password: String,
    val data: JsonObject? = null
)

/** جسم طلب تسجيل دخول بكلمة مرور. */
@Serializable
data class PasswordLoginRequest(
    val email: String,
    val password: String
)

/** جسم طلب تجديد الجلسة. */
@Serializable
data class RefreshTokenRequest(
    @SerialName("refresh_token") val refreshToken: String
)

/** مستخدم Supabase كما يعيده Auth. */
@Serializable
data class AuthUser(
    val id: String = "",
    val email: String? = null,
    @SerialName("is_anonymous") val isAnonymous: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

/** رد Auth: جلسة كاملة أو مستخدم بلا جلسة (عند تفعيل تأكيد البريد). */
@Serializable
data class AuthResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long? = null,
    @SerialName("token_type") val tokenType: String? = null,
    val user: AuthUser? = null
)
